package com.shortsforge.app.model

enum class TextAnimation {
    POP_BOUNCE,
    TYPEWRITER,
    SLIDE_UP,
    KARAOKE_GLOW,
    ZOOM_PUNCH,
    WAVE_FLOAT,
    SHAKE_IMPACT,
    FADE_SCALE,
    GLITCH_FLICKER,
    SPRING_DROP,
    NEON_PULSE,
    WHIP_PAN,
    FLIP_REVEAL,
    STROBE_HIGHLIGHT,
    RUBBER_BAND,
    ELASTIC_RISE,
    SPLIT_REVEAL,
    BEAT_BOUNCE,
    CINEMA_DRIFT,
    WORD_SLAM
}

data class CaptionTextStyle(
    val id: String,
    val name: String,
    val animation: TextAnimation,
    val primaryColorHex: Long,
    val accentColorHex: Long,
    val previewSample: String,
    val isPro: Boolean
)

data class ShortVisualStyle(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val badgeColorHex: Long,
    val isPro: Boolean
)

object StyleCatalog {

    const val PRO_MONTHLY_PRODUCT_ID = "shortsforge_pro_monthly"
    const val PRO_MONTHLY_PRICE_LABEL = "$10/month"

    /**
     * 20 animated caption text styles:
     * - 10 Free
     * - 10 Paid (Pro - $10/month)
     */
    val textStyles: List<CaptionTextStyle> = listOf(
        // --- 10 FREE ---
        CaptionTextStyle("txt_clean_pop", "Clean Pop", TextAnimation.POP_BOUNCE, 0xFFFFFFFF, 0xFFFFD600, "WATCH THIS", false),
        CaptionTextStyle("txt_simple_type", "Simple Typewriter", TextAnimation.TYPEWRITER, 0xFFF3F4F6, 0xFF38BDF8, "WAIT FOR IT", false),
        CaptionTextStyle("txt_slide_caption", "Slide Up Classic", TextAnimation.SLIDE_UP, 0xFFFFFFFF, 0xFFFF3352, "DON'T SKIP", false),
        CaptionTextStyle("txt_fade_minimal", "Minimal Fade", TextAnimation.FADE_SCALE, 0xFFE5E7EB, 0xFF94A3B8, "BIG SECRET", false),
        CaptionTextStyle("txt_bold_white", "Bold White Punch", TextAnimation.ZOOM_PUNCH, 0xFFFFFFFF, 0xFFFFFFFF, "HUGE TIP", false),
        CaptionTextStyle("txt_soft_wave", "Gentle Wave", TextAnimation.WAVE_FLOAT, 0xFFE0F2FE, 0xFF7DD3FC, "LISTEN UP", false),
        CaptionTextStyle("txt_drop_in", "Spring Drop", TextAnimation.SPRING_DROP, 0xFFFEF08A, 0xFFFACC15, "KEY MOMENT", false),
        CaptionTextStyle("txt_basic_karaoke", "Highlighter Yellow", TextAnimation.KARAOKE_GLOW, 0xFF111827, 0xFFFDE047, "STOP NOW", false),
        CaptionTextStyle("txt_cinema_sub", "Cinema Subtitle", TextAnimation.CINEMA_DRIFT, 0xFFF8FAFC, 0xFFCBD5E1, "TRUE STORY", false),
        CaptionTextStyle("txt_beat_tap", "Creator Beat", TextAnimation.BEAT_BOUNCE, 0xFFFFFFFF, 0xFF4ADE80, "SO GOOD", false),

        // --- 10 PAID (PRO) ---
        CaptionTextStyle("txt_hormozi_slam", "Hormozi Slam", TextAnimation.WORD_SLAM, 0xFFFFFFFF, 0xFF22C55E, "NO EXCUSES", true),
        CaptionTextStyle("txt_mrbeast_impact", "Viral Impact Shake", TextAnimation.SHAKE_IMPACT, 0xFFFFEA00, 0xFFFF2E4C, "INSANE!", true),
        CaptionTextStyle("txt_cyber_glitch", "Cyber Glitch RGB", TextAnimation.GLITCH_FLICKER, 0xFF00F5D4, 0xFFFF006E, "GAME OVER", true),
        CaptionTextStyle("txt_neon_pulse", "Tokyo Neon Pulse", TextAnimation.NEON_PULSE, 0xFFF5D0FE, 0xFFD946EF, "LEVEL UP", true),
        CaptionTextStyle("txt_whip_speed", "Whip Pan Flash", TextAnimation.WHIP_PAN, 0xFFFFFFFF, 0xFF38BDF8, "FAST CUT", true),
        CaptionTextStyle("txt_3d_flip", "3D Flip Reveal", TextAnimation.FLIP_REVEAL, 0xFFFFFBEB, 0xFFF59E0B, "PLOT TWIST", true),
        CaptionTextStyle("txt_strobe_hype", "Strobe Hype", TextAnimation.STROBE_HIGHLIGHT, 0xFF0F172A, 0xFFFF5E5B, "VIRAL HOOK", true),
        CaptionTextStyle("txt_rubber_hook", "Elastic Rubber", TextAnimation.RUBBER_BAND, 0xFFECFEFF, 0xFF06B6D4, "MIND BLOWN", true),
        CaptionTextStyle("txt_elastic_fire", "Fire Elastic Rise", TextAnimation.ELASTIC_RISE, 0xFFFFFFFF, 0xFFF97316, "BOOM!", true),
        CaptionTextStyle("txt_split_gold", "Luxury Split Gold", TextAnimation.SPLIT_REVEAL, 0xFFFEF3C7, 0xFFD97706, "PRO ONLY", true)
    )

    /**
     * 30 Shorts visual styles:
     * - 10 Free
     * - 20 Paid (Pro - $10/month) — best viral & cinematic looks
     */
    val shortStyles: List<ShortVisualStyle> = listOf(
        // --- 10 FREE ---
        ShortVisualStyle("sh_clean_center", "Clean Center Crop", "Essential", "Standard 9:16 center crop with crisp natural colors.", 0xFF64748B, false),
        ShortVisualStyle("sh_bright_vlog", "Bright Vlog", "Essential", "Light exposure lift with balanced warm skin tones.", 0xFF38BDF8, false),
        ShortVisualStyle("sh_blur_bg", "Blurred Pillar Frame", "Layout", "Full landscape frame over a soft blurred vertical backdrop.", 0xFF818CF8, false),
        ShortVisualStyle("sh_soft_warm", "Soft Warmth", "Color", "Gentle golden tint for lifestyle & talking-head videos.", 0xFFF59E0B, false),
        ShortVisualStyle("sh_cool_day", "Cool Daylight", "Color", "Clean daylight blue shift for tech & tutorials.", 0xFF0EA5E9, false),
        ShortVisualStyle("sh_bw_classic", "Classic Monochrome", "Color", "Timeless black-and-white contrast for storytelling.", 0xFF94A3B8, false),
        ShortVisualStyle("sh_crisp_hd", "Crisp HD Sharp", "Essential", "Light sharpening for screen recordings and product demos.", 0xFF10B981, false),
        ShortVisualStyle("sh_matte_fade", "Matte Fade", "Color", "Lifted shadows with relaxed editorial contrast.", 0xFFA78BFA, false),
        ShortVisualStyle("sh_simple_podcast", "Simple Podcast Frame", "Layout", "Centered speaker crop with clean top title space.", 0xFF2DD4BF, false),
        ShortVisualStyle("sh_natural_doc", "Natural Docu", "Essential", "True-to-life dynamic range with zero heavy grading.", 0xFF6EE7B7, false),

        // --- 20 PAID (PRO) ---
        ShortVisualStyle("sh_pro_hormozi", "Viral Podcast Pro", "Retention", "Auto face-punch zoom cuts, progress bar & bold bottom safe zone.", 0xFFFF3352, true),
        ShortVisualStyle("sh_pro_teal_orange", "Hollywood Teal & Orange", "Cinema", "Blockbuster color grading with rich shadows and skin pop.", 0xFFF97316, true),
        ShortVisualStyle("sh_pro_split_react", "Split-Screen Reaction", "Layout", "Top hook visual with bottom speaker cutout & divider glow.", 0xFFE11D48, true),
        ShortVisualStyle("sh_pro_cyberpunk", "Cyberpunk Night", "Cinema", "Magenta/cyan neon LUT ideal for gaming & tech Shorts.", 0xFFD946EF, true),
        ShortVisualStyle("sh_pro_mrbeast_pop", "Ultra Saturation Punch", "Retention", "High-energy vivid colors engineered for scroll-stopping CTR.", 0xFFFACC15, true),
        ShortVisualStyle("sh_pro_noir_crime", "Dark Noir Thriller", "Cinema", "Moody deep contrast and vignette for mystery & true crime.", 0xFF475569, true),
        ShortVisualStyle("sh_pro_gold_luxury", "Luxury Gold Editorial", "Brand", "Warm champagne highlights and subtle letterbox elegance.", 0xFFD97706, true),
        ShortVisualStyle("sh_pro_kinetic_zoom", "Dynamic Beat Zoom", "Retention", "Periodic subtle zoom pulses every 3 seconds to hold APV.", 0xFF22C55E, true),
        ShortVisualStyle("sh_pro_anime_vivid", "Vibrant Anime Grade", "Color", "Punchy skies, bright midtones, and crisp line contrast.", 0xFF06B6D4, true),
        ShortVisualStyle("sh_pro_film_35mm", "Vintage 35mm Film", "Cinema", "Organic film grain, warm halation, and soft fade.", 0xFFB45309, true),
        ShortVisualStyle("sh_pro_docu_vox", "Explainer Dark Studio", "Retention", "High-clarity dark matte backdrop built for text overlays.", 0xFF6366F1, true),
        ShortVisualStyle("sh_pro_fitness_grit", "Fitness Grit HDR", "Energy", "High micro-contrast and punchy textures for gym & sports.", 0xFFEF4444, true),
        ShortVisualStyle("sh_pro_gaming_hud", "Esports Gaming Frame", "Layout", "Facecam-top + gameplay-bottom 9:16 layout with neon trim.", 0xFF8B5CF6, true),
        ShortVisualStyle("sh_pro_sunset_dream", "Golden Hour Dream", "Color", "Soft peach-to-violet sunset bloom for travel Shorts.", 0xFFFB7185, true),
        ShortVisualStyle("sh_pro_emerald_mood", "Emerald Moody", "Color", "Deep forest greens and cinematic low-key lighting.", 0xFF059669, true),
        ShortVisualStyle("sh_pro_news_alert", "Breaking News Banner", "Layout", "Top ticker bar & urgent accent frame for news commentary.", 0xFFDC2626, true),
        ShortVisualStyle("sh_pro_pastel_aes", "Soft Pastel Aesthetic", "Color", "Clean airy pastel curve tailored for beauty & lifestyle.", 0xFFF472B6, true),
        ShortVisualStyle("sh_pro_glitch_vhs", "Retro VHS Glitch", "Energy", "Analog tape scanlines and chromatic edge accents.", 0xFF14B8A6, true),
        ShortVisualStyle("sh_pro_minimal_apple", "Studio Minimal Glass", "Brand", "Ultra-clean studio neutral grade with sleek rounded frame.", 0xFFCBD5E1, true),
        ShortVisualStyle("sh_pro_hyper_hook", "3-Sec Hyper Hook", "Retention", "Dramatic opening flash cut + top progress indicator bar.", 0xFFEC4899, true)
    )
}
