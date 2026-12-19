package com.aistudio.mazcoloringworld.kxmpzq.data.models

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color

enum class CategoryId(val folderName: String) {
    WHITEBOARD("whiteboard"),
    ANIMALS("animals"),
    FRUITS_VEGETABLES("fruits_vegetables"),
    VEHICLES("vehicles"),
    NATURE("nature"),
    TOYS_OBJECTS("toys_objects"),
    SPACE_ADVENTURE("space_adventure")
}

data class ColoringCategory(
    val id: CategoryId,
    @StringRes val nameRes: Int,
    val arabicName: String,
    val englishName: String,
    val thumbnailAssetPath: String,
    val accentColor: Color,
    val containerColor: Color,
    val drawingCount: Int,
    val requiredProductSku: String? = null
)

enum class AvailabilityStatus {
    FREE_INSTALLED,
    COMING_SOON
}

data class ColoringPage(
    val id: String,
    val categoryId: CategoryId,
    @StringRes val nameRes: Int,
    val arabicName: String,
    val englishName: String,
    val assetPath: String,
    val thumbnailAssetPath: String,
    val availability: AvailabilityStatus = AvailabilityStatus.FREE_INSTALLED,
    val requiredProductSku: String? = null
)

enum class DrawingStatus {
    NOT_STARTED,
    IN_PROGRESS,
    COMPLETED;

    companion object {
        fun fromName(value: String?): DrawingStatus =
            entries.firstOrNull { it.name == value } ?: IN_PROGRESS
    }
}

data class SavedDrawing(
    val id: String,
    val pageId: String,
    val categoryId: CategoryId,
    val sourceAssetPath: String,
    val titleEn: String,
    val titleAr: String,
    val thumbnailPath: String,
    val colorLayerPath: String,
    val strokeLayerPath: String,
    val width: Int,
    val height: Int,
    val status: DrawingStatus,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

enum class AppLanguage(val code: String, val isRtl: Boolean) {
    ENGLISH("en", false),
    ARABIC("ar", true);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

data class AppSettings(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val soundEffectsEnabled: Boolean = true,
    val musicEnabled: Boolean = false,
    val musicVolume: Float = 0.45f
)

data class StorePack(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val pageCount: Int,
    val isInstalled: Boolean,
    val isComingSoon: Boolean,
    val productSku: String? = null,
    val isPurchased: Boolean = false,
    val formattedPrice: String? = null,
    val liveTitle: String? = null,
    val liveDescription: String? = null
) {
    val isUnlocked: Boolean
        get() = isInstalled || isPurchased
}

enum class BillingConnectionState {
    IDLE,
    CONNECTING,
    CONNECTED,
    UNAVAILABLE,
    ERROR
}

sealed interface PurchaseFlowState {
    data object Idle : PurchaseFlowState
    data class Launching(val packId: String) : PurchaseFlowState
    data class Pending(val packId: String) : PurchaseFlowState
    data class Purchased(val packId: String) : PurchaseFlowState
    data class Cancelled(val packId: String) : PurchaseFlowState
    data class Error(val packId: String, val message: String) : PurchaseFlowState
}

sealed interface RestorePurchasesState {
    data object Idle : RestorePurchasesState
    data object Restoring : RestorePurchasesState
    data class Restored(val count: Int) : RestorePurchasesState
    data class Error(val message: String) : RestorePurchasesState
}
