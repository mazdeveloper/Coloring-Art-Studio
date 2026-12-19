# Coloring Art Studio

**Coloring Art Studio** (**استوديو فن التلوين**) is a native Android children's 2D coloring and free-drawing application built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, Google Play Billing Library, and Android Canvas for kids aged 2–10. All starter coloring worlds work **100% offline**, support **English (LTR)** and **Arabic (RTL)**, and are designed for landscape phones and 7-inch / 10-inch tablets.

---

## Features

- **5 Categories & 20 Original 2048×2048 Coloring Pages**
  - **Animals (5):** Butterfly, Elephant, Cat, Lion, Rabbit
  - **Fruits & Vegetables (4):** Apple, Banana, Strawberry, Carrot
  - **Vehicles (4):** Car, Airplane, Train, Fire Truck
  - **Nature (4):** Flower, Tree, Sun, Rainbow with Clouds
  - **Toys & Objects (3):** Teddy Bear, Ball, Toy House
- **Smart Scanline Flood Fill Engine:** Iterative non-recursive scanline algorithm combining color tolerance with an immutable line-art luminance barrier plus 1px anti-aliased fringe smoothing.
- **3-Layer Rendering Architecture:**
  - **Layer 1:** Flood-filled coloring bitmap (`colorLayer`)
  - **Layer 2:** Freehand finger/stylus strokes (`strokeLayer`)
  - **Layer 3:** Preprocessed transparent black-ink line art (`lineArtOverlay`) rendered strictly on top so outlines are never covered.
- **Free Drawing & Eraser:** Smooth quadratic Bézier curves with rounded caps/joins, 4 brush sizes (`S`, `M`, `L`, `XL`), clipped strictly inside the coloring page bounds.
- **24-Color Child-Friendly Palette + Custom HSV Color Picker.**
- **Memory-Bounded Multi-Layer Undo & Redo:** Dirty-rect pixel deltas preserve Layer 1 when undoing Layer 2 strokes and vice versa.
- **Automatic Saving & Local Gallery Persistence:** Debounced automatic background saving on every fill/brush/eraser/clear action using Room + atomic `.tmp` + `fsync` internal PNG storage.
- **MediaStore PNG Export & Sharing:** Exports high-resolution composited PNGs to `Pictures/ColoringArtStudio` via `MediaStore` (zero storage permissions on Android 10+) and supports FileProvider sharing.
- **Parent-Gated Google Play Billing:** Non-consumable expansion packs with live Play Store product queries (`com.android.billingclient:billing-ktx:8.3.0`), explicit Purchase Details confirmation, purchase acknowledgment, persistent unlock status across restarts, and Restore Purchases — all guarded behind a randomized multiplication Parent Gate (`11..19 × 4..9 = ?`).
- **Parental Controls in Settings:** Shows unlocked content summary, parent-gated Restore Purchases, parent-gated Store link, Child Privacy Policy, and Terms & Conditions (zero personal data collection, zero ads).
- **Bilingual Localization:** Full English (LTR) and Arabic (RTL) strings, bundled `Fredoka`, `Nunito`, and `Cairo` fonts.

---

## Project Architecture

```text
app/src/main/java/com/aistudio/mazcoloringworld/kxmpzq/
├── MainActivity.kt
├── MazColoringApp.kt
├── coloring/
    │   ├── ColorPalette.kt
    │   ├── DrawingLayerManager.kt
    │   ├── FloodFillEngine.kt
    │   ├── FreeDrawingEngine.kt
    │   ├── ImageProcessor.kt
    │   └── UndoRedoManager.kt
    ├── core/
    │   ├── audio/SoundManager.kt
    │   ├── localization/LocaleHelper.kt
    │   ├── navigation/AppNavHost.kt
    │   ├── storage/LocalArtworkStorage.kt
    │   ├── storage/MediaStoreExporter.kt
    │   ├── theme/{Color,Theme,Type}.kt
    │   └── ui/Components.kt
    ├── data/
    │   ├── local/{AppDatabase,SavedDrawingDao,SavedDrawingEntity,SettingsDataStore}.kt
    │   ├── models/ColoringModels.kt
    │   └── repositories/{BillingRepository,CatalogRepository,DrawingRepository,PlayBillingRepository,SettingsRepository}.kt
    └── features/
        ├── categories/{CategoriesScreen,CategoryPagesScreen}.kt
        ├── coloring/{ColoringCanvas,ColorPickerDialog,ColoringScreen,ColoringViewModel}.kt
        ├── gallery/{GalleryScreen,GalleryViewModel}.kt
        ├── home/HomeScreen.kt
        ├── settings/{SettingsScreen,SettingsViewModel}.kt
        └── store/{ParentalGateDialog,StoreScreen}.kt
```

---

## Google Play Billing Setup

Expansion pack SKUs queried by `PlayBillingRepository`:
- `pack_space_adventure` (Space Adventure Pack — 12 pages)
- `pack_happy_dinosaurs` (Happy Dinosaurs Pack — 12 pages)
- `pack_ocean_friends` (Ocean Friends Pack — 12 pages)

Configure these three managed non-consumable one-time product IDs in Google Play Console before testing live Google Play checkout.

---

## Building, Testing & Release Signing

### Open in Android Studio
Open the project root folder in Android Studio (AGP 9.1.1 / Gradle 9.3.1 / JDK 21).

### Run Unit & Robolectric Tests
```bash
./gradlew :app:testDebugUnitTest
```

### Build Debug APK
```bash
./gradlew :app:assembleDebug
```
Output: `app/build/outputs/apk/debug/app-debug.apk`

### Build Release APK & App Bundle (`.aab`)
Before publishing to Google Play:
1. Keep the `applicationId` (`com.aistudio.mazcoloringworld.kxmpzq`) consistent when shipping updates to your Google Play listing.
2. Supply upload keystore credentials via environment variables:
   ```bash
   export KEYSTORE_PATH=/path/to/my-upload-key.jks
   export STORE_PASSWORD=your_store_password
   export KEY_PASSWORD=your_key_password
   ```
3. Build the release bundle and APK:
   ```bash
   ./gradlew :app:bundleRelease :app:assembleRelease
   ```
   Outputs:
   - `app/build/outputs/bundle/release/app-release.aab`
   - `app/build/outputs/apk/release/app-release.apk`
