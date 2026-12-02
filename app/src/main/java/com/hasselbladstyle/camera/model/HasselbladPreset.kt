package com.hasselbladstyle.camera.model

data class HasselbladPreset(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val contrast: Float,          // Live preview contrast
    val saturation: Float,        // 1.0 = natural, 0.0 = monochrome
    val warmth: Float,            // Subtle neutral-warm balance
    val shadowLift: Float,        // Shadow recovery (+ lifts shadows like HNCS HDR)
    val vignetteStrength: Float,  // Subtle optical falloff
    val softBlurRadius: Float,    // Tame Samsung's harsh digital sharpening
    val midtoneExpansion: Float,  // HNCS midtone separation (0.0 .. 0.5)
    val highlightRolloff: Float,  // Smooth highlight protection (0.0 .. 0.6)
    val skinProtect: Float,       // Protect natural skin hues from oversaturation
    val greenNaturalize: Float,   // Shift neon greens to authentic botanical greens
    val grainStrength: Float      // Very fine medium-format sensor texture
)

object HasselbladPresets {
    // 1. HNCS Natural: X2D 100C flagship true-to-life natural color science
    val HNCS_NATURAL = HasselbladPreset(
        id = "hncs_natural",
        displayName = "HNCS",
        subtitle = "실물 자연색 · 피부톤 보호",
        contrast = 1.08f,
        saturation = 0.98f,
        warmth = 0.01f,
        shadowLift = 4f,
        vignetteStrength = 0.12f,
        softBlurRadius = 0.24f,
        midtoneExpansion = 0.28f,
        highlightRolloff = 0.36f,
        skinProtect = 0.35f,
        greenNaturalize = 0.20f,
        grainStrength = 0.008f
    )

    // 2. HNCS HDR: X2D II 100C 15.3-stop dynamic range look (open shadows + protected highlights)
    val HNCS_HDR = HasselbladPreset(
        id = "hncs_hdr",
        displayName = "HNCS HDR",
        subtitle = "넓은 계조 · 암부 디테일",
        contrast = 1.04f,
        saturation = 1.02f,
        warmth = 0.02f,
        shadowLift = 12f,
        vignetteStrength = 0.08f,
        softBlurRadius = 0.20f,
        midtoneExpansion = 0.34f,
        highlightRolloff = 0.48f,
        skinProtect = 0.30f,
        greenNaturalize = 0.16f,
        grainStrength = 0.006f
    )

    // 3. XPan Film: Classic Hasselblad XPan analog film rendition
    val XPAN_FILM = HasselbladPreset(
        id = "xpan_film",
        displayName = "XPan",
        subtitle = "파노라마 필름 · 중후한 톤",
        contrast = 1.16f,
        saturation = 0.90f,
        warmth = 0.04f,
        shadowLift = -4f,
        vignetteStrength = 0.22f,
        softBlurRadius = 0.32f,
        midtoneExpansion = 0.30f,
        highlightRolloff = 0.38f,
        skinProtect = 0.25f,
        greenNaturalize = 0.24f,
        grainStrength = 0.022f
    )

    // 4. B&W Medium: Smooth 16-bit medium-format monochrome gradation
    val BW_MEDIUM = HasselbladPreset(
        id = "bw_medium",
        displayName = "B&W 16",
        subtitle = "중형 모노크롬 · 부드러운 계조",
        contrast = 1.18f,
        saturation = 0.0f,
        warmth = 0.0f,
        shadowLift = 2f,
        vignetteStrength = 0.20f,
        softBlurRadius = 0.20f,
        midtoneExpansion = 0.36f,
        highlightRolloff = 0.40f,
        skinProtect = 0f,
        greenNaturalize = 0f,
        grainStrength = 0.018f
    )

    // 5. Original: Bypass filter at full resolution
    val ORIGINAL = HasselbladPreset(
        id = "original",
        displayName = "Original",
        subtitle = "원본 최대 화소",
        contrast = 1.0f,
        saturation = 1.0f,
        warmth = 0f,
        shadowLift = 0f,
        vignetteStrength = 0f,
        softBlurRadius = 0f,
        midtoneExpansion = 0f,
        highlightRolloff = 0f,
        skinProtect = 0f,
        greenNaturalize = 0f,
        grainStrength = 0f
    )

    val ALL = listOf(HNCS_NATURAL, HNCS_HDR, XPAN_FILM, BW_MEDIUM, ORIGINAL)
}
