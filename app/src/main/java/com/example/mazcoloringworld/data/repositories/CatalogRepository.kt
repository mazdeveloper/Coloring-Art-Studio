package com.example.mazcoloringworld.data.repositories

import com.example.R
import com.example.mazcoloringworld.core.theme.BerryPurple
import com.example.mazcoloringworld.core.theme.BerryPurpleLight
import com.example.mazcoloringworld.core.theme.CoralPink
import com.example.mazcoloringworld.core.theme.CoralPinkLight
import com.example.mazcoloringworld.core.theme.MintGreen
import com.example.mazcoloringworld.core.theme.MintGreenLight
import com.example.mazcoloringworld.core.theme.SkyBlue
import com.example.mazcoloringworld.core.theme.SkyBlueLight
import com.example.mazcoloringworld.core.theme.SunnyYellow
import com.example.mazcoloringworld.core.theme.SunnyYellowLight
import com.example.mazcoloringworld.data.models.AvailabilityStatus
import com.example.mazcoloringworld.data.models.CategoryId
import com.example.mazcoloringworld.data.models.ColoringCategory
import com.example.mazcoloringworld.data.models.ColoringPage

object CatalogRepository {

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

    fun getCategory(categoryId: CategoryId): ColoringCategory =
        categories.first { it.id == categoryId }

    fun getPagesByCategory(categoryId: CategoryId): List<ColoringPage> =
        pages.filter { it.categoryId == categoryId }

    fun getPageById(pageId: String): ColoringPage? =
        pages.firstOrNull { it.id == pageId }

    private fun page(
        id: String,
        categoryId: CategoryId,
        nameRes: Int,
        arabicName: String,
        englishName: String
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
            availability = AvailabilityStatus.FREE_INSTALLED
        )
    }
}
