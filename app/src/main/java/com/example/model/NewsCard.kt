package com.example.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "news_card_drafts")
data class NewsCard(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "Draft Card",
    
    // Core details
    val headline: String = "ঐতিহাসিক জয়ে উচ্ছ্বসিত ক্রিকেটপ্রেমীরা: উন্মাদনার নতুন মাত্রা",
    val subheadline: String = "The historic triumph sparks nationwide jubilations as the national team clinches the championship status.",
    val reporterName: String = "শাহরিয়ার রাজু",
    val categoryTag: String = "খেলার খবর",
    val locationLabel: String = "ঢাকা, বাংলাদেশ",
    val dateText: String = "২৯ মে, ২০২৬",
    val logoText: String = "BAY OF BENGAL NEWS",
    val watermarkText: String = "PHOTO CARD STUDIO",
    val qrCodeText: String = "https://bobnews.com/special-report",
    val socialHandle: String = "@bobnews_official",
    val sourceText: String = "সূত্র: বি ও বি ক্রীড়া ডেস্ক",
    
    // Visibilities
    val showHeadline: Boolean = true,
    val showSubheadline: Boolean = true,
    val showReporter: Boolean = true,
    val showCategory: Boolean = true,
    val showLocation: Boolean = true,
    val showDate: Boolean = true,
    val showBreakingBadge: Boolean = true,
    val showLogo: Boolean = true,
    val showWatermark: Boolean = true,
    val showQrCode: Boolean = true,
    val showSocialHandle: Boolean = true,
    val showSource: Boolean = true,
    
    // Image
    val imageUrl: String = "https://images.unsplash.com/photo-1540747737956-378724044432?w=800", // Default beautiful cricket stadium
    val bgBlur: Float = 4.0f, // 0 to 25
    val imageBrightness: Float = 1.0f, // 0.5 to 1.5
    val imageContrast: Float = 1.0f, // 0.5 to 1.5
    val imageFilter: String = "NORMAL", // NORMAL, CINEMATIC, COLD, BENGAL_GOLD, VINTAGE, MONOCHROME
    
    // Layout template & presets
    val templateId: String = "dark_cinematic", // dark_cinematic, glassmorphism, minimal_clean, breaking_news, bangla_newsprint, insta_viral
    val layoutPreset: String = "FACEBOOK_POST", // FACEBOOK_POST, INSTAGRAM_SQUARE, INSTAGRAM_PORTRAIT, INSTAGRAM_STORY, YOUTUBE_THUMBNAIL, TWITTER_X
    
    // Typography controls
    val englishFontFamily: String = "Roboto", // Roboto, SpaceGrotesk, Inter, PlayfairDisplay
    val banglaFontFamily: String = "SolaimanLipi", // SolaimanLipi, Kalpurush, AdorshoLipi
    val headlineFontSize: Float = 22f, // sp
    val subheadlineFontSize: Float = 14f, // sp
    val useGradientHeadline: Boolean = true,
    val fontLetterSpacing: Float = 0f,
    
    // Colors (hex string formats)
    val badgeBgColor: String = "#FF5500",
    val badgeTextColor: String = "#FFFFFF",
    val categoryBgColor: String = "#0A2540",
    val categoryTextColor: String = "#00D4B2",
    val headlineColor: String = "#FFFFFF",
    val headlineGradientStart: String = "#FF8800",
    val headlineGradientEnd: String = "#FF3300",
    val cardBgColor: String = "#121214",
    val cardAccentColor: String = "#FF5722",
    
    // Effects & Overlays
    val enableGlow: Boolean = true,
    val glowIntensity: Float = 0.5f,
    val enableNoise: Boolean = true,
    val overlayIntensity: Float = 0.7f,
    val enableBorderGlow: Boolean = true,
    
    // Positional coords (Offsets normalized to percentage -100f to 100f from their anchor path)
    // To support drag-and-drop or sliders cleanly
    val headlineYOffset: Float = 0f,
    val headlineXOffset: Float = 0f,
    val logoYOffset: Float = 0f,
    val logoXOffset: Float = 0f,
    
    // Timestamp for ordering drafts
    val updatedAt: Long = System.currentTimeMillis()
)

data class CardTemplate(
    val id: String,
    val name: String,
    val description: String,
    val badgeColorHex: String,
    val categoryColorHex: String,
    val cardBgHex: String,
    val accentColorHex: String,
    val bgBlurDefault: Float,
    val startColorHex: String,
    val endColorHex: String,
    val useGradientHeadline: Boolean,
    val language: String = "BILINGUAL", // BENGALI, ENGLISH, BILINGUAL
    val fontNameBangla: String = "SolaimanLipi",
    val fontNameEnglish: String = "SpaceGrotesk"
) {
    companion object {
        val ALL_TEMPLATES = listOf(
            CardTemplate(
                id = "dark_cinematic",
                name = "Dark Cinematic News",
                description = "Premium Black + Vibrant Orange cinematic media look. Perfect for major reports.",
                badgeColorHex = "#FF5500",
                categoryColorHex = "#261500",
                accentColorHex = "#FF8C00",
                cardBgHex = "#0B0C10",
                bgBlurDefault = 2f,
                startColorHex = "#FFFFFF",
                endColorHex = "#FFAB40",
                useGradientHeadline = true
            ),
            CardTemplate(
                id = "glassmorphism",
                name = "Modern Glassmorphism",
                description = "Frosted glass container, transparent panels with vibrant neon glow accents.",
                badgeColorHex = "#E0115F",
                categoryColorHex = "#2E1B4E",
                accentColorHex = "#00F0FF",
                cardBgHex = "#1E1B29",
                bgBlurDefault = 12f,
                startColorHex = "#00FFE0",
                endColorHex = "#007BFF",
                useGradientHeadline = true
            ),
            CardTemplate(
                id = "minimal_clean",
                name = "Minimal Clean UI",
                description = "Apple-style elegant aesthetic with soft high-fidelity spacing.",
                badgeColorHex = "#1A1A1A",
                categoryColorHex = "#F4F4F6",
                accentColorHex = "#0E76FD",
                cardBgHex = "#FFFFFF",
                bgBlurDefault = 0f,
                startColorHex = "#111111",
                endColorHex = "#444444",
                useGradientHeadline = false,
                fontNameEnglish = "Inter"
            ),
            CardTemplate(
                id = "breaking_news",
                name = "Breaking news Alert",
                description = "Bold red broadcasting template. High excitement, action-oriented layout.",
                badgeColorHex = "#E50914",
                categoryColorHex = "#1F1F23",
                accentColorHex = "#E50914",
                cardBgHex = "#0D0D11",
                bgBlurDefault = 5f,
                startColorHex = "#FFFFFF",
                endColorHex = "#FF4C54",
                useGradientHeadline = true
            ),
            CardTemplate(
                id = "bangla_newsprint",
                name = "Bangla Newspaper Hybrid",
                description = "Traditional newsprint texture meets modern dynamic digital layouts.",
                badgeColorHex = "#005F73",
                categoryColorHex = "#F4F1DE",
                accentColorHex = "#005F73",
                cardBgHex = "#EFECE1",
                bgBlurDefault = 0f,
                startColorHex = "#1D1E2C",
                endColorHex = "#1D1E2C",
                useGradientHeadline = false,
                fontNameBangla = "Kalpurush"
            ),
            CardTemplate(
                id = "insta_viral",
                name = "Instagram Reels Style",
                description = "Trendy, visual-heavy portrait layout for Gen-Z engagement.",
                badgeColorHex = "#F72585",
                categoryColorHex = "#3F37C9",
                accentColorHex = "#4CC9F0",
                cardBgHex = "#0F0F1A",
                bgBlurDefault = 8f,
                startColorHex = "#F72585",
                endColorHex = "#7209B7",
                useGradientHeadline = true
            )
        )
    }
}
