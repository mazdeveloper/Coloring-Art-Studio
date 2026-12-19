package com.aistudio.mazcoloringworld.kxmpzq.features.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.mazcoloringworld.kxmpzq.BuildConfig
import com.aistudio.mazcoloringworld.kxmpzq.R
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.BerryPurple
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.CoralPink
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.MintGreen
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.MintGreenLight
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SkyBlue
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SkyBlueLight
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SoftOutline
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SunnyYellowLight
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.Tangerine
import com.aistudio.mazcoloringworld.kxmpzq.core.ui.TopScreenBar
import com.aistudio.mazcoloringworld.kxmpzq.data.models.AppLanguage
import com.aistudio.mazcoloringworld.kxmpzq.data.models.RestorePurchasesState
import androidx.compose.foundation.layout.Box
import com.aistudio.mazcoloringworld.kxmpzq.features.store.ParentGateChallenge
import com.aistudio.mazcoloringworld.kxmpzq.features.store.ParentalGateModalOverlay

private enum class SettingsParentAction {
    RESTORE_PURCHASES,
    OPEN_STORE
}

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onPlayTap: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenStore: () -> Unit = {},
    gateChallengeOverride: ParentGateChallenge? = null
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val purchasedSkus by viewModel.purchasedSkus.collectAsStateWithLifecycle()
    val restoreState by viewModel.restoreState.collectAsStateWithLifecycle()

    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    var pendingParentAction by remember { mutableStateOf<SettingsParentAction?>(null) }
    var gateNonce by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.resetRestoreState()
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
                title = stringResource(R.string.settings_title),
                onBack = {
                    onPlayTap()
                    onBack()
                }
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                val isTwoColumn = maxWidth >= 700.dp

                if (isTwoColumn) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            LanguageCard(
                                currentLanguage = settings.language,
                                onLanguageSelected = viewModel::setLanguage
                            )
                            AudioCard(
                                soundEffectsEnabled = settings.soundEffectsEnabled,
                                musicEnabled = settings.musicEnabled,
                                musicVolume = settings.musicVolume,
                                onSoundToggle = viewModel::setSoundEffectsEnabled,
                                onMusicToggle = viewModel::setMusicEnabled,
                                onVolumeChange = viewModel::setMusicVolume
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ParentalControlsCard(
                                purchasedCount = purchasedSkus.size,
                                restoreState = restoreState,
                                onRestorePurchases = {
                                    onPlayTap()
                                    gateNonce += 1
                                    pendingParentAction = SettingsParentAction.RESTORE_PURCHASES
                                },
                                onOpenStore = {
                                    onPlayTap()
                                    gateNonce += 1
                                    pendingParentAction = SettingsParentAction.OPEN_STORE
                                }
                            )
                            InfoLinkCard(
                                icon = Icons.Rounded.PrivacyTip,
                                accent = MintGreen,
                                title = stringResource(R.string.settings_privacy_policy),
                                summary = stringResource(R.string.settings_privacy_summary),
                                onClick = {
                                    onPlayTap()
                                    showPrivacyDialog = true
                                },
                                testTag = "settings_privacy_card"
                            )
                            InfoLinkCard(
                                icon = Icons.Rounded.Description,
                                accent = SkyBlue,
                                title = stringResource(R.string.settings_terms),
                                summary = stringResource(R.string.settings_terms_summary),
                                onClick = {
                                    onPlayTap()
                                    showTermsDialog = true
                                },
                                testTag = "settings_terms_card"
                            )
                            InfoLinkCard(
                                icon = Icons.Rounded.Info,
                                accent = BerryPurple,
                                title = stringResource(R.string.settings_about),
                                summary = stringResource(
                                    R.string.settings_about_summary,
                                    BuildConfig.VERSION_NAME
                                ),
                                onClick = {
                                    onPlayTap()
                                    showAboutDialog = true
                                },
                                testTag = "settings_about_card"
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LanguageCard(
                            currentLanguage = settings.language,
                            onLanguageSelected = viewModel::setLanguage
                        )
                        AudioCard(
                            soundEffectsEnabled = settings.soundEffectsEnabled,
                            musicEnabled = settings.musicEnabled,
                            musicVolume = settings.musicVolume,
                            onSoundToggle = viewModel::setSoundEffectsEnabled,
                            onMusicToggle = viewModel::setMusicEnabled,
                            onVolumeChange = viewModel::setMusicVolume
                        )
                        ParentalControlsCard(
                            purchasedCount = purchasedSkus.size,
                            restoreState = restoreState,
                            onRestorePurchases = {
                                onPlayTap()
                                gateNonce += 1
                                pendingParentAction = SettingsParentAction.RESTORE_PURCHASES
                            },
                            onOpenStore = {
                                onPlayTap()
                                gateNonce += 1
                                pendingParentAction = SettingsParentAction.OPEN_STORE
                            }
                        )
                        InfoLinkCard(
                            icon = Icons.Rounded.PrivacyTip,
                            accent = MintGreen,
                            title = stringResource(R.string.settings_privacy_policy),
                            summary = stringResource(R.string.settings_privacy_summary),
                            onClick = {
                                onPlayTap()
                                showPrivacyDialog = true
                            },
                            testTag = "settings_privacy_card"
                        )
                        InfoLinkCard(
                            icon = Icons.Rounded.Description,
                            accent = SkyBlue,
                            title = stringResource(R.string.settings_terms),
                            summary = stringResource(R.string.settings_terms_summary),
                            onClick = {
                                onPlayTap()
                                showTermsDialog = true
                            },
                            testTag = "settings_terms_card"
                        )
                        InfoLinkCard(
                            icon = Icons.Rounded.Info,
                            accent = BerryPurple,
                            title = stringResource(R.string.settings_about),
                            summary = stringResource(
                                R.string.settings_about_summary,
                                BuildConfig.VERSION_NAME
                            ),
                            onClick = {
                                onPlayTap()
                                showAboutDialog = true
                            },
                            testTag = "settings_about_card"
                        )
                    }
                }
            }
        }

        pendingParentAction?.let { action ->
            ParentalGateModalOverlay(
                onPassed = {
                    pendingParentAction = null
                    when (action) {
                        SettingsParentAction.RESTORE_PURCHASES -> viewModel.restorePurchases()
                        SettingsParentAction.OPEN_STORE -> onOpenStore()
                    }
                },
                onDismiss = { pendingParentAction = null },
                challengeKey = gateNonce,
                challengeOverride = gateChallengeOverride
            )
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(stringResource(R.string.privacy_policy_title)) },
            text = { Text(stringResource(R.string.privacy_policy_body)) },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            title = { Text(stringResource(R.string.terms_title)) },
            text = { Text(stringResource(R.string.terms_body)) },
            confirmButton = {
                TextButton(onClick = { showTermsDialog = false }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text(stringResource(R.string.about_title)) },
            text = { Text(stringResource(R.string.about_body)) },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }
}

@Composable
private fun ParentalControlsCard(
    purchasedCount: Int,
    restoreState: RestorePurchasesState,
    onRestorePurchases: () -> Unit,
    onOpenStore: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 4.dp,
        border = BorderStroke(1.5.dp, SoftOutline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_parental_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = Tangerine,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.settings_parental_section),
                        style = MaterialTheme.typography.titleLarge
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = SunnyYellowLight
                ) {
                    Text(
                        text = stringResource(R.string.settings_parental_badge),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Purchased Content summary
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MintGreenLight,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_purchased_content")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = MintGreen,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_purchased_content),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = if (purchasedCount > 0) {
                                stringResource(R.string.settings_purchased_count, purchasedCount)
                            } else {
                                stringResource(R.string.settings_purchased_starter_only)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Parent-gated Restore Purchases action
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onRestorePurchases)
                    .testTag("settings_restore_purchases_button"),
                shape = RoundedCornerShape(16.dp),
                color = SkyBlueLight
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = SkyBlue,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.store_restore_purchases),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = stringResource(R.string.settings_restore_purchases_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (restoreState !is RestorePurchasesState.Idle) {
                val statusText = when (restoreState) {
                    RestorePurchasesState.Idle -> ""
                    RestorePurchasesState.Restoring -> stringResource(R.string.store_restore_purchases)
                    is RestorePurchasesState.Restored -> if (restoreState.count > 0) {
                        stringResource(R.string.store_restore_success, restoreState.count)
                    } else {
                        stringResource(R.string.store_restore_none)
                    }
                    is RestorePurchasesState.Error -> stringResource(R.string.store_restore_error)
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("settings_restore_status")
                )
            }

            // Parent-gated Art Packs & Store entry
            OutlinedButton(
                onClick = onOpenStore,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_open_store_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ShoppingBag,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.settings_open_store_packs))
            }
        }
    }
}

@Composable
private fun LanguageCard(
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 4.dp,
        border = BorderStroke(1.5.dp, SoftOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = null,
                    tint = SkyBlue,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.settings_language),
                    style = MaterialTheme.typography.titleLarge
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LanguageChoiceChip(
                    label = stringResource(R.string.settings_language_english),
                    selected = currentLanguage == AppLanguage.ENGLISH,
                    onClick = { onLanguageSelected(AppLanguage.ENGLISH) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lang_english")
                )
                LanguageChoiceChip(
                    label = stringResource(R.string.settings_language_arabic),
                    selected = currentLanguage == AppLanguage.ARABIC,
                    onClick = { onLanguageSelected(AppLanguage.ARABIC) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lang_arabic")
                )
            }
        }
    }
}

@Composable
private fun LanguageChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) SkyBlue else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(text = label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun AudioCard(
    soundEffectsEnabled: Boolean,
    musicEnabled: Boolean,
    musicVolume: Float,
    onSoundToggle: (Boolean) -> Unit,
    onMusicToggle: (Boolean) -> Unit,
    onVolumeChange: (Float) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 4.dp,
        border = BorderStroke(1.5.dp, SoftOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = CoralPink,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_sound_effects),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(R.string.settings_sound_effects_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = soundEffectsEnabled,
                    onCheckedChange = onSoundToggle,
                    modifier = Modifier.testTag("switch_sound_effects")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = BerryPurple,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_music),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(R.string.settings_music_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = musicEnabled,
                    onCheckedChange = onMusicToggle,
                    modifier = Modifier.testTag("switch_music")
                )
            }

            if (musicEnabled) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.settings_music_volume),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = musicVolume,
                        onValueChange = onVolumeChange,
                        valueRange = 0f..1f,
                        modifier = Modifier.testTag("slider_music_volume")
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoLinkCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    summary: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 4.dp,
        border = BorderStroke(1.5.dp, SoftOutline)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
