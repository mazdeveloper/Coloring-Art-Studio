package com.aistudio.mazcoloringworld.kxmpzq.data.repositories

import com.aistudio.mazcoloringworld.kxmpzq.R
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.BerryPurple
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.BerryPurpleLight
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.CoralPink
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.CoralPinkLight
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.MintGreen
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.MintGreenLight
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SkyBlue
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SkyBlueLight
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SunnyYellow
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SunnyYellowLight
import com.aistudio.mazcoloringworld.kxmpzq.data.models.AvailabilityStatus
import com.aistudio.mazcoloringworld.kxmpzq.data.models.CategoryId
import com.aistudio.mazcoloringworld.kxmpzq.data.models.ColoringCategory
import com.aistudio.mazcoloringworld.kxmpzq.data.models.ColoringPage

object CatalogRepository {

    const val WHITEBOARD_PAGE_ID = "whiteboard"
    const val SPACE_ADVENTURE_SKU = "pack_space_adventure"
    const val SPACE_ADVENTURE_PACK_ID = "space_adventure"

    val whiteboardCategory: ColoringCategory = ColoringCategory(
        id = CategoryId.WHITEBOARD,
        nameRes = R.string.category_whiteboard,
        arabicName = "السبورة البيضاء",
        englishName = "Whiteboard",
        thumbnailAssetPath = "",
        accentColor = SkyBlue,
        containerColor = SkyBlueLight,
        drawingCount = 0
    )

    val whiteboardPage: ColoringPage = ColoringPage(
        id = WHITEBOARD_PAGE_ID,
        categoryId = CategoryId.WHITEBOARD,
        nameRes = R.string.whiteboard_title,
        arabicName = "السبورة البيضاء",
        englishName = "Whiteboard",
        assetPath = "",
        thumbnailAssetPath = "",
        availability = AvailabilityStatus.FREE_INSTALLED
    )

    val categories: List<ColoringCategory> = listOf(
        ColoringCategory(
            id = CategoryId.ANIMALS,
            nameRes = R.string.category_animals,
            arabicName = "الحيوانات",
            englishName = "Animals",
            thumbnailAssetPath = "coloring_pages/animals/butterfly.png",
            accentColor = CoralPink,
            containerColor = CoralPinkLight,
            drawingCount = 5
        ),
        ColoringCategory(
            id = CategoryId.FRUITS_VEGETABLES,
            nameRes = R.string.category_fruits_vegetables,
            arabicName = "الفواكه والخضروات",
            englishName = "Fruits & Vegetables",
            thumbnailAssetPath = "coloring_pages/fruits_vegetables/strawberry.png",
            accentColor = MintGreen,
            containerColor = MintGreenLight,
            drawingCount = 4
        ),
        ColoringCategory(
            id = CategoryId.VEHICLES,
            nameRes = R.string.category_vehicles,
            arabicName = "المركبات",
            englishName = "Vehicles",
            thumbnailAssetPath = "coloring_pages/vehicles/fire_truck.png",
            accentColor = SkyBlue,
            containerColor = SkyBlueLight,
            drawingCount = 4
        ),
        ColoringCategory(
            id = CategoryId.NATURE,
            nameRes = R.string.category_nature,
            arabicName = "الطبيعة",
            englishName = "Nature",
            thumbnailAssetPath = "coloring_pages/nature/rainbow_clouds.png",
            accentColor = SunnyYellow,
            containerColor = SunnyYellowLight,
            drawingCount = 4
        ),
        ColoringCategory(
            id = CategoryId.TOYS_OBJECTS,
            nameRes = R.string.category_toys_objects,
            arabicName = "الألعاب والأشياء",
            englishName = "Toys & Objects",
            thumbnailAssetPath = "coloring_pages/toys_objects/teddy_bear.png",
            accentColor = BerryPurple,
            containerColor = BerryPurpleLight,
            drawingCount = 3
        )
    )

    val pages: List<ColoringPage> = listOf(
        // Animals (5)
        page("butterfly", CategoryId.ANIMALS, R.string.page_butterfly, "فراشة", "Butterfly"),
        page("elephant", CategoryId.ANIMALS, R.string.page_elephant, "فيل", "Elephant"),
        page("cat", CategoryId.ANIMALS, R.string.page_cat, "قطة", "Cat"),
        page("lion", CategoryId.ANIMALS, R.string.page_lion, "أسد", "Lion"),
        page("rabbit", CategoryId.ANIMALS, R.string.page_rabbit, "أرنب", "Rabbit"),

        // Fruits and Vegetables (4)
        page("apple", CategoryId.FRUITS_VEGETABLES, R.string.page_apple, "تفاحة", "Apple"),
        page("banana", CategoryId.FRUITS_VEGETABLES, R.string.page_banana, "موزة", "Banana"),
        page("strawberry", CategoryId.FRUITS_VEGETABLES, R.string.page_strawberry, "فراولة", "Strawberry"),
        page("carrot", CategoryId.FRUITS_VEGETABLES, R.string.page_carrot, "جزرة", "Carrot"),

        // Vehicles (4)
        page("car", CategoryId.VEHICLES, R.string.page_car, "سيارة", "Car"),
        page("airplane", CategoryId.VEHICLES, R.string.page_airplane, "طائرة", "Airplane"),
        page("train", CategoryId.VEHICLES, R.string.page_train, "قطار", "Train"),
        page("fire_truck", CategoryId.VEHICLES, R.string.page_fire_truck, "سيارة إطفاء", "Fire truck"),

        // Nature (4)
        page("flower", CategoryId.NATURE, R.string.page_flower, "زهرة", "Flower"),
        page("tree", CategoryId.NATURE, R.string.page_tree, "شجرة", "Tree"),
        page("sun", CategoryId.NATURE, R.string.page_sun, "شمس", "Sun"),
        page("rainbow_clouds", CategoryId.NATURE, R.string.page_rainbow_clouds, "قوس قزح وغيوم", "Rainbow with clouds"),

        // Toys and Objects (3)
        page("teddy_bear", CategoryId.TOYS_OBJECTS, R.string.page_teddy_bear, "دب لعبة", "Teddy bear"),
        page("ball", CategoryId.TOYS_OBJECTS, R.string.page_ball, "كرة", "Ball"),
        page("toy_house", CategoryId.TOYS_OBJECTS, R.string.page_toy_house, "بيت ألعاب", "Toy house")
    )

    val spaceAdventureCategory: ColoringCategory = ColoringCategory(
        id = CategoryId.SPACE_ADVENTURE,
        nameRes = R.string.category_space_adventure,
        arabicName = "مغامرة الفضاء",
        englishName = "Space Adventure",
        thumbnailAssetPath = "coloring_pages/space_adventure/space_rocket.png",
        accentColor = BerryPurple,
        containerColor = BerryPurpleLight,
        drawingCount = 20,
        requiredProductSku = SPACE_ADVENTURE_SKU
    )

    val spaceAdventurePages: List<ColoringPage> = listOf(
        page("space_rocket", CategoryId.SPACE_ADVENTURE, R.string.page_space_rocket, "صاروخ فضاء لطيف", "Cute Space Rocket", SPACE_ADVENTURE_SKU),
        page("astronaut", CategoryId.SPACE_ADVENTURE, R.string.page_astronaut, "رائد فضاء ودود", "Friendly Astronaut", SPACE_ADVENTURE_SKU),
        page("cute_alien", CategoryId.SPACE_ADVENTURE, R.string.page_cute_alien, "كائن فضائي لطيف", "Cute Alien", SPACE_ADVENTURE_SKU),
        page("saturn", CategoryId.SPACE_ADVENTURE, R.string.page_saturn, "كوكب زحل بحلقاته", "Saturn with Rings", SPACE_ADVENTURE_SKU),
        page("earth_and_moon", CategoryId.SPACE_ADVENTURE, R.string.page_earth_and_moon, "الأرض والقمر", "Earth and Moon", SPACE_ADVENTURE_SKU),
        page("space_station", CategoryId.SPACE_ADVENTURE, R.string.page_space_station, "محطة الفضاء", "Space Station", SPACE_ADVENTURE_SKU),
        page("space_rover", CategoryId.SPACE_ADVENTURE, R.string.page_space_rover, "مركبة استكشاف الفضاء", "Space Rover", SPACE_ADVENTURE_SKU),
        page("satellite", CategoryId.SPACE_ADVENTURE, R.string.page_satellite, "قمر صناعي في المدار", "Satellite in Orbit", SPACE_ADVENTURE_SKU),
        page("moon_landing", CategoryId.SPACE_ADVENTURE, R.string.page_moon_landing, "الهبوط على القمر", "Moon Landing", SPACE_ADVENTURE_SKU),
        page("alien_family", CategoryId.SPACE_ADVENTURE, R.string.page_alien_family, "عائلة الكائنات الفضائية", "Alien Family", SPACE_ADVENTURE_SKU),
        page("galaxy", CategoryId.SPACE_ADVENTURE, R.string.page_galaxy, "المجرة والنجوم", "Galaxy and Stars", SPACE_ADVENTURE_SKU),
        page("comet", CategoryId.SPACE_ADVENTURE, R.string.page_comet, "مذنب مبتسم", "Smiling Comet", SPACE_ADVENTURE_SKU),
        page("spaceship", CategoryId.SPACE_ADVENTURE, R.string.page_spaceship, "مركبة فضائية ودودة", "Friendly Spaceship", SPACE_ADVENTURE_SKU),
        page("space_robot", CategoryId.SPACE_ADVENTURE, R.string.page_space_robot, "روبوت فضاء لطيف", "Cute Space Robot", SPACE_ADVENTURE_SKU),
        page("astronaut_on_moon", CategoryId.SPACE_ADVENTURE, R.string.page_astronaut_on_moon, "رائد فضاء يمشي على القمر", "Astronaut on the Moon", SPACE_ADVENTURE_SKU),
        page("rocket_launch", CategoryId.SPACE_ADVENTURE, R.string.page_rocket_launch, "انطلاق الصاروخ إلى الفضاء", "Rocket Launch", SPACE_ADVENTURE_SKU),
        page("ringed_planet", CategoryId.SPACE_ADVENTURE, R.string.page_ringed_planet, "كوكب خيالي بحلقات", "Ringed Planet", SPACE_ADVENTURE_SKU),
        page("space_laboratory", CategoryId.SPACE_ADVENTURE, R.string.page_space_laboratory, "مختبر الفضاء", "Space Laboratory", SPACE_ADVENTURE_SKU),
        page("alien_meeting", CategoryId.SPACE_ADVENTURE, R.string.page_alien_meeting, "لقاء الكائنات الفضائية", "Meeting Friendly Aliens", SPACE_ADVENTURE_SKU),
        page("space_adventure_scene", CategoryId.SPACE_ADVENTURE, R.string.page_space_adventure_scene, "مشهد مغامرة الفضاء", "Space Adventure Scene", SPACE_ADVENTURE_SKU)
    )

    val allCategories: List<ColoringCategory> = categories + spaceAdventureCategory
    val allPages: List<ColoringPage> = pages + spaceAdventurePages

    fun getCategory(categoryId: CategoryId): ColoringCategory = when (categoryId) {
        CategoryId.WHITEBOARD -> whiteboardCategory
        CategoryId.SPACE_ADVENTURE -> spaceAdventureCategory
        else -> categories.first { it.id == categoryId }
    }

    fun getPagesByCategory(categoryId: CategoryId): List<ColoringPage> = when (categoryId) {
        CategoryId.SPACE_ADVENTURE -> spaceAdventurePages
        else -> pages.filter { it.categoryId == categoryId }
    }

    fun getPageById(pageId: String): ColoringPage? = when (pageId) {
        WHITEBOARD_PAGE_ID -> whiteboardPage
        else -> pages.firstOrNull { it.id == pageId }
            ?: spaceAdventurePages.firstOrNull { it.id == pageId }
    }

    fun isCategoryUnlocked(categoryId: CategoryId, unlockedSkus: Set<String>): Boolean {
        val sku = getCategory(categoryId).requiredProductSku ?: return true
        return unlockedSkus.contains(sku)
    }

    fun isPageUnlocked(pageId: String, unlockedSkus: Set<String>): Boolean {
        val page = getPageById(pageId) ?: return false
        val sku = page.requiredProductSku ?: return true
        return unlockedSkus.contains(sku)
    }

    fun categoryForPackId(packId: String): CategoryId? = when (packId) {
        SPACE_ADVENTURE_PACK_ID -> CategoryId.SPACE_ADVENTURE
        else -> null
    }

    private fun page(
        id: String,
        categoryId: CategoryId,
        nameRes: Int,
        arabicName: String,
        englishName: String,
        requiredProductSku: String? = null
    ): ColoringPage {
        val path = "coloring_pages/${categoryId.folderName}/$id.png"
        return ColoringPage(
            id = id,
            categoryId = categoryId,
            nameRes = nameRes,
            arabicName = arabicName,
            englishName = englishName,
            assetPath = path,
            thumbnailAssetPath = path,
            availability = AvailabilityStatus.FREE_INSTALLED,
            requiredProductSku = requiredProductSku
        )
    }
}
