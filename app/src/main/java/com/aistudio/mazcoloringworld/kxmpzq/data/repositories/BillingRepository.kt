package com.aistudio.mazcoloringworld.kxmpzq.data.repositories

import android.app.Activity
import com.aistudio.mazcoloringworld.kxmpzq.R
import com.aistudio.mazcoloringworld.kxmpzq.data.models.BillingConnectionState
import com.aistudio.mazcoloringworld.kxmpzq.data.models.PurchaseFlowState
import com.aistudio.mazcoloringworld.kxmpzq.data.models.RestorePurchasesState
import com.aistudio.mazcoloringworld.kxmpzq.data.models.StorePack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object StoreCatalogDefaults {
    val basePacks: List<StorePack> = listOf(
        StorePack(
            id = "starter_world",
            titleRes = R.string.store_pack_starter,
            descriptionRes = R.string.store_pack_starter_desc,
            pageCount = 20,
            isInstalled = true,
            isComingSoon = false,
            productSku = null,
            isPurchased = true
        ),
        StorePack(
            id = "space_adventure",
            titleRes = R.string.store_pack_space,
            descriptionRes = R.string.store_pack_space_desc,
            pageCount = 20,
            isInstalled = false,
            isComingSoon = false,
            productSku = "pack_space_adventure"
        ),
        StorePack(
            id = "happy_dinosaurs",
            titleRes = R.string.store_pack_dinosaurs,
            descriptionRes = R.string.store_pack_dinosaurs_desc,
            pageCount = 12,
            isInstalled = false,
            isComingSoon = false,
            productSku = "pack_happy_dinosaurs"
        ),
        StorePack(
            id = "ocean_friends",
            titleRes = R.string.store_pack_ocean,
            descriptionRes = R.string.store_pack_ocean_desc,
            pageCount = 12,
            isInstalled = false,
            isComingSoon = false,
            productSku = "pack_ocean_friends"
        )
    )

    val paidProductIds: List<String> = basePacks.mapNotNull { it.productSku }
}

interface BillingRepository {
    val storePacks: StateFlow<List<StorePack>>
    val purchasedSkus: StateFlow<Set<String>>
    val connectionState: StateFlow<BillingConnectionState>
    val purchaseState: StateFlow<PurchaseFlowState>
    val restoreState: StateFlow<RestorePurchasesState>

    fun getStorePacks(): List<StorePack> = storePacks.value
    fun isPlayBillingActive(): Boolean
    fun connectAndSync()
    fun refreshCatalogAndPurchases()
    fun launchPurchaseFlow(activity: Activity?, packId: String)
    fun restorePurchases()
    fun resetPurchaseState()
    fun resetRestoreState()
    fun endConnection()
}

/**
 * Lightweight catalog repository without live BillingClient, useful when running UI unit tests
 * that do not exercise Play Billing APIs.
 */
class OfflineStoreCatalogRepository : BillingRepository {
    private val _storePacks = MutableStateFlow(StoreCatalogDefaults.basePacks)
    override val storePacks: StateFlow<List<StorePack>> = _storePacks.asStateFlow()

    private val _purchasedSkus = MutableStateFlow<Set<String>>(emptySet())
    override val purchasedSkus: StateFlow<Set<String>> = _purchasedSkus.asStateFlow()

    private val _connectionState = MutableStateFlow(BillingConnectionState.UNAVAILABLE)
    override val connectionState: StateFlow<BillingConnectionState> = _connectionState.asStateFlow()

    private val _purchaseState = MutableStateFlow<PurchaseFlowState>(PurchaseFlowState.Idle)
    override val purchaseState: StateFlow<PurchaseFlowState> = _purchaseState.asStateFlow()

    private val _restoreState = MutableStateFlow<RestorePurchasesState>(RestorePurchasesState.Idle)
    override val restoreState: StateFlow<RestorePurchasesState> = _restoreState.asStateFlow()

    override fun isPlayBillingActive(): Boolean = false

    override fun connectAndSync() = Unit

    override fun refreshCatalogAndPurchases() = Unit

    override fun launchPurchaseFlow(activity: Activity?, packId: String) {
        _purchaseState.value = PurchaseFlowState.Error(
            packId = packId,
            message = "Google Play Billing unavailable"
        )
    }

    override fun restorePurchases() {
        _restoreState.value = RestorePurchasesState.Error("Google Play Billing unavailable")
    }

    override fun resetPurchaseState() {
        _purchaseState.value = PurchaseFlowState.Idle
    }

    override fun resetRestoreState() {
        _restoreState.value = RestorePurchasesState.Idle
    }

    override fun endConnection() = Unit
}
