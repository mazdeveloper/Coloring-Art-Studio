package com.aistudio.mazcoloringworld.kxmpzq.data.repositories

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.aistudio.mazcoloringworld.kxmpzq.data.local.SettingsDataStore
import com.aistudio.mazcoloringworld.kxmpzq.data.models.BillingConnectionState
import com.aistudio.mazcoloringworld.kxmpzq.data.models.PurchaseFlowState
import com.aistudio.mazcoloringworld.kxmpzq.data.models.RestorePurchasesState
import com.aistudio.mazcoloringworld.kxmpzq.data.models.StorePack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

data class LiveProductMetadata(
    val productId: String,
    val formattedPrice: String?,
    val title: String?,
    val description: String?
)

/**
 * Official Google Play Billing Library 8.x repository for non-consumable art pack purchases,
 * live Play Store price lookup, acknowledgment, purchase restoration, and persistent unlock status.
 */
class PlayBillingRepository(
    context: Context,
    private val settingsDataStore: SettingsDataStore,
    private val scope: CoroutineScope
) : BillingRepository {

    private val appContext = context.applicationContext

    private val _storePacks = MutableStateFlow(StoreCatalogDefaults.basePacks)
    override val storePacks: StateFlow<List<StorePack>> = _storePacks.asStateFlow()

    private val _purchasedSkus = MutableStateFlow<Set<String>>(emptySet())
    override val purchasedSkus: StateFlow<Set<String>> = _purchasedSkus.asStateFlow()

    private val _connectionState = MutableStateFlow(BillingConnectionState.IDLE)
    override val connectionState: StateFlow<BillingConnectionState> = _connectionState.asStateFlow()

    private val _purchaseState = MutableStateFlow<PurchaseFlowState>(PurchaseFlowState.Idle)
    override val purchaseState: StateFlow<PurchaseFlowState> = _purchaseState.asStateFlow()

    private val _restoreState = MutableStateFlow<RestorePurchasesState>(RestorePurchasesState.Idle)
    override val restoreState: StateFlow<RestorePurchasesState> = _restoreState.asStateFlow()

    private val productDetailsMap = ConcurrentHashMap<String, ProductDetails>()
    private val liveMetadataMap = ConcurrentHashMap<String, LiveProductMetadata>()
    private val processedPurchaseTokens: MutableSet<String> = ConcurrentHashMap.newKeySet()

    @Volatile
    private var activeLaunchPackId: String? = null

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        val packId = activeLaunchPackId
            ?: purchases?.firstOrNull()?.products?.firstOrNull()?.let { findPackIdForSku(it) }
            ?: ""
        scope.launch {
            onPurchasesUpdatedResult(
                responseCode = billingResult.responseCode,
                debugMessage = billingResult.debugMessage,
                purchases = purchases,
                fallbackPackId = packId
            )
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    init {
        // Hydrate persisted verified purchases immediately so unlocked packs survive offline restarts.
        scope.launch {
            settingsDataStore.unlockedPackSkusFlow.collectLatest { persistedSkus ->
                _purchasedSkus.value = persistedSkus
                rebuildCatalogState()
            }
        }
    }

    override fun isPlayBillingActive(): Boolean =
        _connectionState.value == BillingConnectionState.CONNECTED

    override fun connectAndSync() {
        if (billingClient.isReady) {
            _connectionState.value = BillingConnectionState.CONNECTED
            refreshCatalogAndPurchases()
            return
        }
        if (_connectionState.value == BillingConnectionState.CONNECTING) return

        _connectionState.value = BillingConnectionState.CONNECTING
        runCatching {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        _connectionState.value = BillingConnectionState.CONNECTED
                        refreshCatalogAndPurchases()
                    } else {
                        _connectionState.value = mapDisconnectState(billingResult.responseCode)
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _connectionState.value = BillingConnectionState.IDLE
                }
            })
        }.onFailure {
            _connectionState.value = BillingConnectionState.UNAVAILABLE
        }
    }

    override fun refreshCatalogAndPurchases() {
        scope.launch {
            if (!ensureConnected()) return@launch
            queryAvailableProducts()
            syncOwnedPurchasesFromPlay(isUserRestore = false)
        }
    }

    override fun launchPurchaseFlow(activity: Activity?, packId: String) {
        val pack = _storePacks.value.firstOrNull { it.id == packId } ?: return
        val sku = pack.productSku ?: return
        if (pack.isUnlocked) {
            _purchaseState.value = PurchaseFlowState.Purchased(packId)
            return
        }
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            _purchaseState.value = PurchaseFlowState.Error(
                packId = packId,
                message = "No active Android window for Google Play checkout"
            )
            return
        }

        activeLaunchPackId = packId
        _purchaseState.value = PurchaseFlowState.Launching(packId)

        scope.launch {
            if (!ensureConnected()) {
                _purchaseState.value = PurchaseFlowState.Error(
                    packId = packId,
                    message = "Play Store unavailable"
                )
                return@launch
            }

            if (!productDetailsMap.containsKey(sku)) {
                queryAvailableProducts()
            }

            val productDetails = productDetailsMap[sku]
            if (productDetails == null) {
                _purchaseState.value = PurchaseFlowState.Error(
                    packId = packId,
                    message = "Product not configured in Google Play Console ($sku)"
                )
                return@launch
            }

            val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(productDetails)
            val offerToken = extractOneTimeOfferToken(productDetails)
            if (!offerToken.isNullOrBlank()) {
                productParamsBuilder.setOfferToken(offerToken)
            }

            val flowParams = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
                .build()

            val launchResult = withContext(Dispatchers.Main.immediate) {
                billingClient.launchBillingFlow(activity, flowParams)
            }
            if (launchResult.responseCode != BillingClient.BillingResponseCode.OK) {
                activeLaunchPackId = null
                _purchaseState.value = if (launchResult.responseCode == BillingClient.BillingResponseCode.USER_CANCELED) {
                    PurchaseFlowState.Cancelled(packId)
                } else {
                    PurchaseFlowState.Error(
                        packId = packId,
                        message = launchResult.debugMessage.ifBlank { "Code ${launchResult.responseCode}" }
                    )
                }
            }
        }
    }

    override fun restorePurchases() {
        _restoreState.value = RestorePurchasesState.Restoring
        scope.launch {
            if (!ensureConnected()) {
                _restoreState.value = RestorePurchasesState.Error("Google Play unavailable")
                return@launch
            }
            syncOwnedPurchasesFromPlay(isUserRestore = true)
        }
    }

    override fun resetPurchaseState() {
        activeLaunchPackId = null
        _purchaseState.value = PurchaseFlowState.Idle
    }

    override fun resetRestoreState() {
        _restoreState.value = RestorePurchasesState.Idle
    }

    override fun endConnection() {
        runCatching { billingClient.endConnection() }
        _connectionState.value = BillingConnectionState.IDLE
    }

    private suspend fun ensureConnected(): Boolean {
        if (billingClient.isReady) {
            _connectionState.value = BillingConnectionState.CONNECTED
            return true
        }
        _connectionState.value = BillingConnectionState.CONNECTING
        val resumed = AtomicBoolean(false)
        return suspendCancellableCoroutine { continuation ->
            runCatching {
                billingClient.startConnection(object : BillingClientStateListener {
                    override fun onBillingSetupFinished(billingResult: BillingResult) {
                        val ok = billingResult.responseCode == BillingClient.BillingResponseCode.OK
                        _connectionState.value = if (ok) {
                            BillingConnectionState.CONNECTED
                        } else {
                            mapDisconnectState(billingResult.responseCode)
                        }
                        if (resumed.compareAndSet(false, true) && continuation.isActive) {
                            continuation.resume(ok)
                        }
                    }

                    override fun onBillingServiceDisconnected() {
                        _connectionState.value = BillingConnectionState.IDLE
                        if (resumed.compareAndSet(false, true) && continuation.isActive) {
                            continuation.resume(false)
                        }
                    }
                })
            }.onFailure {
                _connectionState.value = BillingConnectionState.UNAVAILABLE
                if (resumed.compareAndSet(false, true) && continuation.isActive) {
                    continuation.resume(false)
                }
            }
        }
    }

    private suspend fun queryAvailableProducts() {
        val productList = StoreCatalogDefaults.paidProductIds.map { productId ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(productId)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }
        if (productList.isEmpty()) return

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        val resumed = AtomicBoolean(false)
        suspendCancellableCoroutine { continuation ->
            billingClient.queryProductDetailsAsync(params) { billingResult, queryResult ->
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    queryResult.productDetailsList.forEach { details ->
                        productDetailsMap[details.productId] = details
                        val price = extractFormattedPrice(details)
                        liveMetadataMap[details.productId] = LiveProductMetadata(
                            productId = details.productId,
                            formattedPrice = price,
                            title = details.name.takeIf { it.isNotBlank() },
                            description = details.description.takeIf { it.isNotBlank() }
                        )
                    }
                    rebuildCatalogState()
                }
                if (resumed.compareAndSet(false, true) && continuation.isActive) {
                    continuation.resume(Unit)
                }
            }
        }
    }

    private suspend fun syncOwnedPurchasesFromPlay(isUserRestore: Boolean) {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        val resumed = AtomicBoolean(false)
        val queryResult = suspendCancellableCoroutine<Pair<BillingResult, List<Purchase>>> { continuation ->
            billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
                if (resumed.compareAndSet(false, true) && continuation.isActive) {
                    continuation.resume(billingResult to purchases)
                }
            }
        }

        val billingResult = queryResult.first
        val purchases = queryResult.second
        if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
            if (isUserRestore) {
                _restoreState.value = RestorePurchasesState.Error(
                    billingResult.debugMessage.ifBlank { "Code ${billingResult.responseCode}" }
                )
            }
            return
        }

        val validSkus = mutableSetOf<String>()
        val knownSkus = StoreCatalogDefaults.paidProductIds.toSet()

        for (purchase in purchases) {
            if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                val ownedMatching = purchase.products.filter { it in knownSkus }
                if (ownedMatching.isNotEmpty()) {
                    validSkus += ownedMatching
                    if (!purchase.isAcknowledged) {
                        acknowledgePurchaseToken(purchase.purchaseToken)
                    }
                    processedPurchaseTokens.add(purchase.purchaseToken)
                }
            }
        }

        // Authoritative sync when Play Services responded OK
        settingsDataStore.setUnlockedPackSkus(validSkus)
        _purchasedSkus.value = validSkus
        rebuildCatalogState()

        if (isUserRestore) {
            _restoreState.value = RestorePurchasesState.Restored(validSkus.size)
        }
    }

    internal suspend fun onPurchasesUpdatedResult(
        responseCode: Int,
        debugMessage: String,
        purchases: List<Purchase>?,
        fallbackPackId: String
    ) {
        when (responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (purchases.isNullOrEmpty()) {
                    activeLaunchPackId = null
                    return
                }
                handleVerifiedPurchases(purchases, fallbackPackId)
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                activeLaunchPackId = null
                _purchaseState.value = PurchaseFlowState.Cancelled(fallbackPackId)
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                // Re-query Google Play to verify actual ownership before unlocking
                syncOwnedPurchasesFromPlay(isUserRestore = false)
                activeLaunchPackId = null
                val sku = StoreCatalogDefaults.basePacks.firstOrNull { it.id == fallbackPackId }?.productSku
                if (sku != null && sku in _purchasedSkus.value) {
                    _purchaseState.value = PurchaseFlowState.Purchased(fallbackPackId)
                } else {
                    _purchaseState.value = PurchaseFlowState.Error(
                        packId = fallbackPackId,
                        message = debugMessage.ifBlank { "Item already owned" }
                    )
                }
            }
            else -> {
                activeLaunchPackId = null
                _purchaseState.value = PurchaseFlowState.Error(
                    packId = fallbackPackId,
                    message = debugMessage.ifBlank { "Billing error $responseCode" }
                )
            }
        }
    }

    /**
     * Processes returned [Purchase] records strictly checking [Purchase.PurchaseState.PURCHASED],
     * preventing duplicate token handling, acknowledging non-consumable items, and persisting SKUs.
     * Can also be exercised directly in unit tests via [processPurchaseRecord].
     */
    private suspend fun handleVerifiedPurchases(purchases: List<Purchase>, fallbackPackId: String) {
        for (purchase in purchases) {
            val packId = purchase.products.firstOrNull()?.let { findPackIdForSku(it) } ?: fallbackPackId
            processPurchaseRecord(
                products = purchase.products,
                purchaseState = purchase.purchaseState,
                purchaseToken = purchase.purchaseToken,
                isAcknowledged = purchase.isAcknowledged,
                fallbackPackId = packId,
                acknowledgeAction = { token -> acknowledgePurchaseToken(token) }
            )
        }
        activeLaunchPackId = null
    }

    internal suspend fun processPurchaseRecord(
        products: List<String>,
        purchaseState: Int,
        purchaseToken: String,
        isAcknowledged: Boolean,
        fallbackPackId: String,
        acknowledgeAction: suspend (String) -> Boolean
    ) {
        when (purchaseState) {
            Purchase.PurchaseState.PENDING -> {
                // Never unlock while payment is still pending approval.
                _purchaseState.value = PurchaseFlowState.Pending(fallbackPackId)
            }
            Purchase.PurchaseState.PURCHASED -> {
                val knownSkus = StoreCatalogDefaults.paidProductIds.toSet()
                val purchasedKnownSkus = products.filter { it in knownSkus }.toSet()
                if (purchasedKnownSkus.isEmpty()) return

                // Prevent duplicate processing for identical purchase tokens
                val firstSeen = processedPurchaseTokens.add(purchaseToken)
                if (!isAcknowledged) {
                    val ackOk = acknowledgeAction(purchaseToken)
                    if (!ackOk) {
                        processedPurchaseTokens.remove(purchaseToken)
                        _purchaseState.value = PurchaseFlowState.Error(
                            packId = fallbackPackId,
                            message = "Could not acknowledge purchase"
                        )
                        return
                    }
                }

                if (firstSeen || !(_purchasedSkus.value.containsAll(purchasedKnownSkus))) {
                    settingsDataStore.addUnlockedPackSkus(purchasedKnownSkus)
                    _purchasedSkus.value = _purchasedSkus.value + purchasedKnownSkus
                    rebuildCatalogState()
                }
                _purchaseState.value = PurchaseFlowState.Purchased(fallbackPackId)
            }
            else -> {
                // UNSPECIFIED_STATE or unknown: do not grant entitlement
                _purchaseState.value = PurchaseFlowState.Error(
                    packId = fallbackPackId,
                    message = "Purchase state not verified"
                )
            }
        }
    }

    private suspend fun acknowledgePurchaseToken(purchaseToken: String): Boolean {
        if (!billingClient.isReady || purchaseToken.isBlank()) return false
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchaseToken)
            .build()
        val resumed = AtomicBoolean(false)
        return suspendCancellableCoroutine { continuation ->
            billingClient.acknowledgePurchase(params) { billingResult ->
                if (resumed.compareAndSet(false, true) && continuation.isActive) {
                    continuation.resume(
                        billingResult.responseCode == BillingClient.BillingResponseCode.OK
                    )
                }
            }
        }
    }

    private fun extractOneTimeOfferToken(productDetails: ProductDetails): String? {
        return productDetails.oneTimePurchaseOfferDetailsList?.firstOrNull()?.offerToken
    }

    private fun extractFormattedPrice(productDetails: ProductDetails): String? {
        return productDetails.oneTimePurchaseOfferDetailsList?.firstOrNull()?.formattedPrice
            ?: productDetails.oneTimePurchaseOfferDetails?.formattedPrice
    }

    private fun findPackIdForSku(sku: String): String? =
        StoreCatalogDefaults.basePacks.firstOrNull { it.productSku == sku }?.id

    private fun mapDisconnectState(responseCode: Int): BillingConnectionState =
        when (responseCode) {
            BillingClient.BillingResponseCode.BILLING_UNAVAILABLE,
            BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
            BillingClient.BillingResponseCode.FEATURE_NOT_SUPPORTED -> BillingConnectionState.UNAVAILABLE
            else -> BillingConnectionState.ERROR
        }

    private fun rebuildCatalogState() {
        val owned = _purchasedSkus.value
        _storePacks.value = StoreCatalogDefaults.basePacks.map { pack ->
            val sku = pack.productSku
            val meta = sku?.let { liveMetadataMap[it] }
            val isOwned = pack.isInstalled || (sku != null && sku in owned)
            pack.copy(
                isPurchased = isOwned,
                formattedPrice = meta?.formattedPrice ?: pack.formattedPrice,
                liveTitle = meta?.title ?: pack.liveTitle,
                liveDescription = meta?.description ?: pack.liveDescription
            )
        }
    }
}
