package com.aistudio.mazcoloringworld.kxmpzq.features.store

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.mazcoloringworld.kxmpzq.R
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.CoralPink
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.MintGreen
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.MintGreenLight
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SkyBlue
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SkyBlueLight
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SoftOutline
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SunnyYellow
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SunnyYellowLight
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.Tangerine
import com.aistudio.mazcoloringworld.kxmpzq.core.ui.LocalHostActivity
import com.aistudio.mazcoloringworld.kxmpzq.core.ui.TopScreenBar
import com.aistudio.mazcoloringworld.kxmpzq.core.ui.findActivity
import com.aistudio.mazcoloringworld.kxmpzq.data.models.PurchaseFlowState
import com.aistudio.mazcoloringworld.kxmpzq.data.models.RestorePurchasesState
import com.aistudio.mazcoloringworld.kxmpzq.data.models.StorePack
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.BillingRepository
import com.aistudio.mazcoloringworld.kxmpzq.data.repositories.CatalogRepository
import java.util.UUID

private sealed interface StoreGateAction {
    data class OpenPurchaseDetails(val packId: String) : StoreGateAction
    data object RestorePurchases : StoreGateAction
}

@Composable
fun StoreScreen(
    billingRepository: BillingRepository,
    onBack: () -> Unit,
    onPlayTap: () -> Unit,
    modifier: Modifier = Modifier,
    initialPurchasePackId: String? = null,
    gateChallengeOverride: ParentGateChallenge? = null,
    onOpenPack: (String) -> Unit = {}
) {
    val packs by billingRepository.storePacks.collectAsStateWithLifecycle()
    val purchaseState by billingRepository.purchaseState.collectAsStateWithLifecycle()
    val restoreState by billingRepository.restoreState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val hostActivity = LocalHostActivity.current ?: remember(context) { context.findActivity() }

    // Transient, per-session authorization state. Never persisted across exits or completions.
    var gateNonce by remember { mutableIntStateOf(0) }
    var pendingGateAction by remember { mutableStateOf<StoreGateAction?>(null) }
    var verifiedPurchasePackId by remember { mutableStateOf<String?>(null) }
    var verifiedPurchaseToken by remember { mutableStateOf<String?>(null) }

    fun closePurchaseDetails() {
        verifiedPurchasePackId = null
        verifiedPurchaseToken = null
        billingRepository.resetPurchaseState()
    }

    LaunchedEffect(Unit) {
        billingRepository.connectAndSync()
    }

    // Even if navigated directly with initialPurchasePackId, ALWAYS require passing Parent Gate first.
    LaunchedEffect(initialPurchasePackId) {
        if (!initialPurchasePackId.isNullOrBlank() &&
            verifiedPurchaseToken == null &&
            pendingGateAction == null
        ) {
            gateNonce += 1
            pendingGateAction = StoreGateAction.OpenPurchaseDetails(initialPurchasePackId)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            verifiedPurchasePackId = null
            verifiedPurchaseToken = null
            billingRepository.resetPurchaseState()
            billingRepository.resetRestoreState()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            TopScreenBar(
                title = stringResource(R.string.store_title),
                onBack = {
                    onPlayTap()
                    closePurchaseDetails()
                    onBack()
                },
                actions = {
                    OutlinedButton(
                        onClick = {
                            onPlayTap()
                            gateNonce += 1
                            pendingGateAction = StoreGateAction.RestorePurchases
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("store_restore_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.store_restore_purchases))
                    }
                }
            )

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val columns = if (maxWidth >= 700.dp) 2 else 1

                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(span = { GridItemSpan(columns) }) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = SunnyYellowLight,
                            border = BorderStroke(2.dp, SunnyYellow),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = Tangerine,
                                    modifier = Modifier.size(38.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.store_banner_title),
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Text(
                                        text = stringResource(R.string.store_banner_subtitle),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (restoreState !is RestorePurchasesState.Idle) {
                        item(span = { GridItemSpan(columns) }) {
                            RestoreStatusBanner(
                                restoreState = restoreState,
                                onDismiss = { billingRepository.resetRestoreState() }
                            )
                        }
                    }

                    items(packs, key = { it.id }) { pack ->
                        val hasContent = CatalogRepository.categoryForPackId(pack.id) != null
                        StorePackCard(
                            pack = pack,
                            hasOpenableContent = hasContent,
                            onOpenPack = {
                                onPlayTap()
                                onOpenPack(pack.id)
                            },
                            onOpenGatedPurchase = {
                                onPlayTap()
                                gateNonce += 1
                                pendingGateAction = StoreGateAction.OpenPurchaseDetails(pack.id)
                            }
                        )
                    }
                }
            }
        }

        val activePack = verifiedPurchasePackId?.let { targetId ->
            packs.firstOrNull { it.id == targetId }
        }
        if (activePack != null && verifiedPurchaseToken != null && pendingGateAction == null) {
            val canOpen = activePack.isUnlocked && CatalogRepository.categoryForPackId(activePack.id) != null
            PurchaseDetailsModalOverlay(
                pack = activePack,
                purchaseState = purchaseState,
                onConfirmPurchase = {
                    billingRepository.launchPurchaseFlow(hostActivity, activePack.id)
                },
                onOpenPack = if (canOpen) {
                    {
                        closePurchaseDetails()
                        onOpenPack(activePack.id)
                    }
                } else null,
                onClose = { closePurchaseDetails() }
            )
        }

        pendingGateAction?.let { action ->
            ParentalGateModalOverlay(
                challengeKey = gateNonce,
                onPassed = {
                    pendingGateAction = null
                    when (action) {
                        is StoreGateAction.OpenPurchaseDetails -> {
                            billingRepository.resetPurchaseState()
                            verifiedPurchasePackId = action.packId
                            verifiedPurchaseToken = UUID.randomUUID().toString()
                        }
                        StoreGateAction.RestorePurchases -> {
                            billingRepository.restorePurchases()
                        }
                    }
                },
                onDismiss = {
                    pendingGateAction = null
                },
                challengeOverride = gateChallengeOverride
            )
        }
    }
}

@Composable
private fun RestoreStatusBanner(
    restoreState: RestorePurchasesState,
    onDismiss: () -> Unit
) {
    val text = when (restoreState) {
        RestorePurchasesState.Idle -> return
        RestorePurchasesState.Restoring -> stringResource(R.string.store_restore_purchases)
        is RestorePurchasesState.Restored -> {
            if (restoreState.count > 0) {
                stringResource(R.string.store_restore_success, restoreState.count)
            } else {
                stringResource(R.string.store_restore_none)
            }
        }
        is RestorePurchasesState.Error -> stringResource(R.string.store_restore_error)
    }
    val container = when (restoreState) {
        is RestorePurchasesState.Restored ->
            if (restoreState.count > 0) MintGreenLight else SkyBlueLight
        is RestorePurchasesState.Error -> MaterialTheme.colorScheme.errorContainer
        else -> SkyBlueLight
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = container,
        border = BorderStroke(1.5.dp, SoftOutline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("store_restore_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            if (restoreState !is RestorePurchasesState.Restoring) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.action_ok))
                }
            }
        }
    }
}

@Composable
private fun StorePackCard(
    pack: StorePack,
    hasOpenableContent: Boolean,
    onOpenPack: () -> Unit,
    onOpenGatedPurchase: () -> Unit
) {
    val isUnlocked = pack.isUnlocked
    val pagesLabelRes = if (pack.productSku != null && hasOpenableContent) {
        R.string.store_pack_premium_pages_label
    } else {
        R.string.store_pack_pages_label
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (isUnlocked) MintGreenLight else Color.White,
        shadowElevation = 4.dp,
        border = BorderStroke(2.dp, if (isUnlocked) MintGreen else SoftOutline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("store_pack_${pack.id}")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isUnlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (isUnlocked) MintGreen else Tangerine,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pack.liveTitle ?: stringResource(pack.titleRes),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = stringResource(pagesLabelRes, pack.pageCount),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!isUnlocked && !pack.formattedPrice.isNullOrBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = SunnyYellowLight,
                        border = BorderStroke(1.dp, SunnyYellow),
                        modifier = Modifier.testTag("store_price_${pack.id}")
                    ) {
                        Text(
                            text = pack.formattedPrice,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = pack.liveDescription ?: stringResource(pack.descriptionRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isUnlocked) MintGreen else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.testTag("store_status_${pack.id}")
                ) {
                    Text(
                        text = when {
                            pack.isInstalled -> stringResource(R.string.store_pack_installed)
                            pack.isPurchased && hasOpenableContent -> stringResource(R.string.store_pack_unlocked)
                            pack.isPurchased -> stringResource(R.string.store_pack_purchased)
                            else -> stringResource(R.string.store_coming_soon)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isUnlocked) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                if (isUnlocked && hasOpenableContent) {
                    Button(
                        onClick = onOpenPack,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("store_open_${pack.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.store_pack_open))
                    }
                } else if (!isUnlocked && pack.productSku != null) {
                    Button(
                        onClick = onOpenGatedPurchase,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("store_inspect_${pack.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingBag,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.store_pack_view_details))
                    }
                }
            }
        }
    }
}

@Composable
fun PurchaseDetailsModalOverlay(
    pack: StorePack,
    purchaseState: PurchaseFlowState,
    onConfirmPurchase: () -> Unit,
    onClose: () -> Unit,
    onOpenPack: (() -> Unit)? = null
) {
    BackHandler(onBack = onClose)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .pointerInput(Unit) { detectTapGestures {} }
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 500.dp)
                .testTag("purchase_details_dialog"),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = MintGreen,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.purchase_details_title),
                        style = MaterialTheme.typography.headlineSmall
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = pack.liveTitle ?: stringResource(pack.titleRes),
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = pack.liveDescription ?: stringResource(pack.descriptionRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SkyBlueLight,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = stringResource(R.string.store_pack_pages_label, pack.pageCount),
                            style = MaterialTheme.typography.labelLarge,
                            color = SkyBlue
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${stringResource(R.string.purchase_details_price_label)}: " +
                                (pack.formattedPrice
                                    ?: stringResource(R.string.purchase_details_price_unavailable)),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.purchase_details_one_time),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val relevantStatus = purchaseState.takeIf { state ->
                    when (state) {
                        PurchaseFlowState.Idle -> false
                        is PurchaseFlowState.Launching -> state.packId == pack.id
                        is PurchaseFlowState.Pending -> state.packId == pack.id
                        is PurchaseFlowState.Purchased -> state.packId == pack.id
                        is PurchaseFlowState.Cancelled -> state.packId == pack.id
                        is PurchaseFlowState.Error -> state.packId == pack.id
                    }
                }

                relevantStatus?.let { status ->
                    Spacer(modifier = Modifier.height(10.dp))
                    val (statusText, statusBg) = when (status) {
                        PurchaseFlowState.Idle -> "" to Color.Transparent
                        is PurchaseFlowState.Launching ->
                            stringResource(R.string.purchase_status_launching) to SkyBlueLight
                        is PurchaseFlowState.Pending ->
                            stringResource(R.string.purchase_status_pending) to SunnyYellowLight
                        is PurchaseFlowState.Purchased ->
                            stringResource(R.string.purchase_status_success) to MintGreenLight
                        is PurchaseFlowState.Cancelled ->
                            stringResource(R.string.purchase_status_cancelled) to MaterialTheme.colorScheme.surfaceVariant
                        is PurchaseFlowState.Error ->
                            stringResource(R.string.purchase_status_error, status.message) to
                                CoralPink.copy(alpha = 0.14f)
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = statusBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("purchase_status_banner")
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onClose,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("purchase_details_close")
                    ) {
                        Text(stringResource(R.string.parent_gate_cancel))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    val isLaunching = relevantStatus is PurchaseFlowState.Launching
                    if (pack.isUnlocked && onOpenPack != null) {
                        Button(
                            onClick = onOpenPack,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("purchase_open_pack_button")
                        ) {
                            Text(stringResource(R.string.store_pack_open))
                        }
                    } else {
                        Button(
                            onClick = onConfirmPurchase,
                            enabled = !pack.isUnlocked && !isLaunching,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("purchase_confirm_button")
                        ) {
                            Text(
                                text = if (pack.isUnlocked) {
                                    stringResource(R.string.purchase_action_owned)
                                } else {
                                    stringResource(R.string.purchase_action_buy)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
