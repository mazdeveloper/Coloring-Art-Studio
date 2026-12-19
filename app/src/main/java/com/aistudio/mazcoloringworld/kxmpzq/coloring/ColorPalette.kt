package com.aistudio.mazcoloringworld.kxmpzq.coloring

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

data class PaletteSwatch(
    val id: String,
    val color: Color,
    val argb: Int = color.toArgb(),
    val isPastel: Boolean = false
)

enum class BrushSize(val dpFactor: Float, val pixelRadius: Float) {
    SMALL(0.012f, 10f),
    MEDIUM(0.022f, 20f),
    LARGE(0.038f, 36f),
    XLARGE(0.058f, 56f)
}

enum class ColoringTool {
    FILL,
    PENCIL,
    DRAW,
    ERASER
}

object ColorPalette {
    val swatches: List<PaletteSwatch> = listOf(
        // Bright child-friendly primary & rainbow colors
        PaletteSwatch("red", Color(0xFFE63946)),
        PaletteSwatch("coral", Color(0xFFFF6B6B)),
        PaletteSwatch("orange", Color(0xFFFB8500)),
        PaletteSwatch("amber", Color(0xFFFFB703)),
        PaletteSwatch("yellow", Color(0xFFFFE600)),
        PaletteSwatch("lime", Color(0xFF8AC926)),
        PaletteSwatch("green", Color(0xFF2EC4B6)),
        PaletteSwatch("emerald", Color(0xFF198754)),
        PaletteSwatch("sky", Color(0xFF3A86FF)),
        PaletteSwatch("blue", Color(0xFF1D4ED8)),
        PaletteSwatch("indigo", Color(0xFF5E60CE)),
        PaletteSwatch("purple", Color(0xFF8338EC)),
        PaletteSwatch("magenta", Color(0xFFD946EF)),
        PaletteSwatch("pink", Color(0xFFFF5D8F)),
        PaletteSwatch("brown", Color(0xFF8D5524)),
        PaletteSwatch("tan", Color(0xFFC68642)),
        PaletteSwatch("black", Color(0xFF1E1E1E)),
        PaletteSwatch("white", Color(0xFFFFFFFF)),
        // Gentle pastel colors
        PaletteSwatch("pastel_rose", Color(0xFFFFB5C2), isPastel = true),
        PaletteSwatch("pastel_peach", Color(0xFFFFD6A5), isPastel = true),
        PaletteSwatch("pastel_lemon", Color(0xFFFDFFB6), isPastel = true),
        PaletteSwatch("pastel_mint", Color(0xFFCAFFBF), isPastel = true),
        PaletteSwatch("pastel_aqua", Color(0xFF9BF6FF), isPastel = true),
        PaletteSwatch("pastel_lavender", Color(0xFFBDB2FF), isPastel = true)
    )

    val defaultColor: Color = swatches.first().color
}
