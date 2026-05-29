package com.example

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.CardTemplate
import com.example.model.NewsCard
import com.example.network.GeminiClient
import com.example.ui.components.NewsCardCanvas
import com.example.ui.components.safeParseColor
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.AiStatus
import com.example.viewmodel.StudioViewModel

// Pre-defined curated Unsplash news backgrounds to let graphics sparkle
data class PresetBackground(val name: String, val url: String, val category: String)

val PRESET_BACKGROUNDS = listOf(
    PresetBackground("City Skyline (Dhaka Sunset)", "https://images.unsplash.com/photo-1596422846543-75c6fc18a523?w=800", "GENERAL"),
    PresetBackground("Vibrant Sports Arena", "https://images.unsplash.com/photo-1540747737956-378724044432?w=800", "SPORTS"),
    PresetBackground("Futuristic Cybersecurity Matrix", "https://images.unsplash.com/photo-1518770660439-4636190af475?w=800", "TECH"),
    PresetBackground("International Press Assembly", "https://images.unsplash.com/photo-1541872703-74c5e44368f9?w=800", "POLITICS"),
    PresetBackground("Thunderous Extreme Storm", "https://images.unsplash.com/photo-1527482797697-8795b05a13fe?w=800", "WEATHER"),
    PresetBackground("Glitzy Entertainment Awards", "https://images.unsplash.com/photo-1492691527719-9d1e07e534b4?w=800", "ENTERTAINMENT"),
    PresetBackground("Cryptocurrency Fluctuations", "https://images.unsplash.com/photo-1621761191319-c6fb62004040?w=800", "FINANCE"),
    PresetBackground("Modern Law & Integrity", "https://images.unsplash.com/photo-1589829545856-d10d557cf95f?w=800", "CRIME")
)

class MainActivity : ComponentActivity() {
    private val viewModel: StudioViewModel by viewModels {
        StudioViewModel.Factory(application)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    StudioAppScreen(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun StudioAppScreen(
    viewModel: StudioViewModel,
    modifier: Modifier = Modifier
) {
    val currentCard by viewModel.currentCard.collectAsStateWithLifecycle()
    val drafts by viewModel.drafts.collectAsStateWithLifecycle()
    val isExporting by viewModel.isExporting.collectAsStateWithLifecycle()
    val exportSuccessMsg by viewModel.exportSuccessMsg.collectAsStateWithLifecycle()
    val saveMsg by viewModel.saveStatusMessage.collectAsStateWithLifecycle()

    val context = LocalContext.current

    // Handle incoming Room / Save notification alerts
    LaunchedEffect(saveMsg) {
        saveMsg?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearSaveStatusMessage()
        }
    }

    // Interactive safe-zone overlay toggle
    var showSafeZones by remember { mutableStateOf(false) }
    
    // Bangla UI Translation Toggle (Feature 10: Bengali UI Option)
    var isBanglaUiMode by remember { mutableStateOf(false) }

    // Selected navigation tab state (Lofited for the new custom editor navigation dock)
    var selectedTab by remember { mutableStateOf(0) }

    // Translations Dictionary
    val uiText = remember(isBanglaUiMode) {
        if (isBanglaUiMode) {
            mapOf(
                "title" to "বক্স অব বেঙ্গল • নিউজ কার্ড স্টুডিও",
                "ai_headline" to "এআই জেনারেটর",
                "custom" to "কাস্টমাইজ",
                "design" to "রং ও স্টাইল",
                "preset" to "টেমপ্লেট",
                "media" to "ফিল্টার ও ইমেজ",
                "drafts" to "সংরক্ষিত ড্রাফট",
                "export" to "এক্সপোর্ট Preset",
                "safe_zone" to "সেফ জোন",
                "reset" to "রিসেট পজিশন",
                "save_draft" to "ড্রাফট সংরক্ষণ",
                "ai_active" to "এআই সক্রিয়",
                "smart_active" to "স্মার্ট ইঞ্জিন রেডি",
                "headline_lbl" to "মূল শিরোনাম",
                "subheadline_lbl" to "উপ-শিরোনাম (ঐচ্ছিক)",
                "reporter_lbl" to "প্রতিবেদকের নাম",
                "category_lbl" to "ক্যাটাগরি ট্যাগ",
                "location_lbl" to "স্থান লেবেল",
                "date_lbl" to "তারিখ টেক্সট",
                "logo_lbl" to "লোগো লেখা",
                "watermark_lbl" to "ওয়াটারমার্ক",
                "qrcode_lbl" to "কিউআর সোর্স লিঙ্ক",
                "handle_lbl" to "সোশ্যাল হ্যান্ডেল",
                "source_lbl" to "সংবাদের সোর্স তথ্য",
                "effects_lbl" to "ডিজাইন ইফেক্ট ও লেয়ার",
                "gradient_h" to "শিরোনামে গ্রাডিয়েন্ট ব্যবহার করুন",
                "glow_pulse" to "পালসিং গ্লো ইফেক্ট সক্রিয়",
                "noise_tex" to "ডিজিটাল নোইজ গ্রিড টেক্সচার",
                "border_glow" to "বর্ডার নিয়ন গ্লোয়িং",
                "bg_blur" to "ব্যাকগ্রাউন্ড ব্লার লেভেল (Frosted Glass)",
                "darkness_overlay" to "ডার্কনেস ওভারলে ঘনত্ব",
                "image_filters" to "সিনেমাটিক ইমেজ ফিল্টার",
                "apply_palette" to "টপিক অনুযায়ী এআই কালার ম্যাচিং",
                "ai_headline_maker" to "এআই হেডলাইন লেকচারার",
                "topic_input" to "শিরোনামের বিষয়বস্তু লিখুন",
                "ask_headline" to "✨ পাঁচ জোড়া এআই শিরোনাম খুঁজুন",
                "select_ai" to "নিচের যেকোনো এআই শিরোনামে ট্যাপ করে ক্যানভাসে বসান:",
                "caption_maker" to "সোশ্যাল মিডিয়া ক্যাপশন এবং হ্যাশট্যাগ সহকারী",
                "fb_post" to "ফেসবুক পোস্ট",
                "ig_post" to "ইন্সটাগ্রাম স্কয়ার",
                "copy_success" to "ক্লিপবোর্ডে কপি করা হয়েছে!",
                "empty_drafts" to "কোনো সংরক্ষিত ড্রাফট পাওয়া যায়নি।"
            )
        } else {
            mapOf(
                "title" to "BAY OF BENGAL NEWS • PHOTO CARD STUDIO",
                "ai_headline" to "AI Assistant",
                "custom" to "Customize",
                "design" to "Color & Style",
                "preset" to "Templates",
                "media" to "Filter & Photo",
                "drafts" to "Saved Drafts",
                "export" to "Export Preset",
                "safe_zone" to "Safe Zones",
                "reset" to "Reset Offsets",
                "save_draft" to "Save Draft",
                "ai_active" to "AI ENGINE ACTIVE",
                "smart_active" to "SMART ENGINE ONLINE",
                "headline_lbl" to "Headline",
                "subheadline_lbl" to "Subheadline",
                "reporter_lbl" to "Reporter Name",
                "category_lbl" to "Category Tag",
                "location_lbl" to "Location Label",
                "date_lbl" to "Date Text",
                "logo_lbl" to "Logo Brand Text",
                "watermark_lbl" to "Watermark Label",
                "qrcode_lbl" to "QR Code Metadata",
                "handle_lbl" to "Social Handle",
                "source_lbl" to "Source Label",
                "effects_lbl" to "Adjust Effects & Sizing",
                "gradient_h" to "Apply Gradient Headline Brush",
                "glow_pulse" to "Enable Ambient Glowing Pulse",
                "noise_tex" to "Overlay Digital Noise Texture Grid",
                "border_glow" to "Glowing Border Neon Frame",
                "bg_blur" to "Background Defocus Blur (Frosted Glass)",
                "darkness_overlay" to "Overlay Tint Darkness Density",
                "image_filters" to "Cinematic Image Filter Presets",
                "apply_palette" to "Match Aesthetic Palette",
                "ai_headline_maker" to "AI Headline suggestions",
                "topic_input" to "Explain what the article/news is about...",
                "ask_headline" to "✨ Suggest 5 High-Impact Headlines",
                "select_ai" to "Select one of these expert headlines to apply instantly:",
                "caption_maker" to "Social Copy Assistant & Hashtags",
                "fb_post" to "Facebook Feed",
                "ig_post" to "Instagram Feed",
                "copy_success" to "Copied to clipboard!",
                "empty_drafts" to "No drafts found. Try saving one above!"
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0A))
    ) {
        // Main Dashboard structure
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // -- GLASSMORPHIC HEADER BAR (Sleek Theme Brand Node) --
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF121212))
                    .drawBehind {
                        // Drawing professional 1dp separator bottom line
                        drawLine(
                            color = Color.White.copy(0.12f),
                            start = Offset(0f, size.height),
                            end = Offset(size.width, size.height),
                            strokeWidth = 3f
                        )
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Accent brand emblem logo box "B" in orange
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(Color(0xFFEA580C), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "B",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Column {
                        Text(
                            text = if (isBanglaUiMode) "বঙ্গোপসাগর নিউজ" else "BAY OF BENGAL",
                            style = TextStyle(
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        )
                        Text(
                            text = if (isBanglaUiMode) "ফটোকার্ড স্টুডিও প্রো" else "PHOTO CARD PRO",
                            style = TextStyle(
                                color = Color.White.copy(0.5f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 2.sp
                            )
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Language Switcher Globe Badge (Bengali UI Feature)
                    IconButton(
                        onClick = { isBanglaUiMode = !isBanglaUiMode },
                        modifier = Modifier
                            .size(32.dp)
                            .background(Color(0xFF1E1E26), CircleShape)
                    ) {
                        Text(
                            text = if (isBanglaUiMode) "EN" else "বাং",
                            style = TextStyle(
                                color = Color(0xFFFFCC00),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                    }

                    // PUBLISH White Pill Button (Ties to Render Compiler block)
                    Button(
                        onClick = { viewModel.triggerExportSimulation() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black
                        ),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text(
                            text = if (isBanglaUiMode) "পাবলিশ" else "PUBLISH",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }

            // -- WORKSPACE CANVAS SECTION --
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.9f)
                    .background(Color(0xFF0A0A0A))
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // The Live rendering canvas with rounded design borders
                    NewsCardCanvas(
                        newsCard = currentCard,
                        showSafeZones = showSafeZones,
                        isAnimated = true,
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .padding(bottom = 6.dp),
                        onElementDragged = { element, dx, dy ->
                            viewModel.updateOffsets(element, dx, dy)
                        }
                    )

                    // Quick AI Action Pill (M3 Sleek Theme Floating badge)
                    Row(
                        modifier = Modifier
                            .padding(top = 10.dp, bottom = 4.dp)
                            .background(Color.White.copy(0.05f), RoundedCornerShape(50))
                            .border(1.dp, Color.White.copy(0.12f), RoundedCornerShape(50))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "✨ AI",
                            color = Color(0xFFFF9F1C),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isBanglaUiMode) "এই শিরোনামের জন্য সোশ্যাল ক্যাপশন বানাবেন?" else "Write copy/captions for this headline?",
                            color = Color(0xFFCBD5E1),
                            fontSize = 10.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFFF5500).copy(0.2f))
                                .clickable {
                                    selectedTab = 2 // Redirect to AI Lab Tab
                                    viewModel.askAiForCaption(currentCard.headline, "Facebook")
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "YES",
                                color = Color(0xFFFF9F1C),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }

            // -- BOTTOM EDITOR CONTROL SHEET (M3 Sleek Curved Dashboard) --
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.1f)
                    .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                    .background(Color(0xFF121212))
                    .drawBehind {
                        // Drawing very subtle white highlight line on curved collar
                        drawLine(
                            color = Color.White.copy(0.08f),
                            start = Offset(0f, 0f),
                            end = Offset(size.width, 0f),
                            strokeWidth = 2f
                        )
                    }
            ) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    // 1. Current Active Inner Editor content area
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(14.dp)
                    ) {
                        when (selectedTab) {
                            0 -> LayoutStylesTab(currentCard, viewModel, uiText)
                            1 -> CustomizeContentTab(currentCard, viewModel, uiText)
                            2 -> AiLabTab(currentCard, viewModel, uiText)
                            3 -> ColorStylesTab(currentCard, viewModel, uiText)
                            4 -> SettingsConfigTab(currentCard, viewModel, drafts, showSafeZones, onSafeZonesChange = { showSafeZones = it }, uiText)
                        }
                    }

                    // Separation boundary
                    Spacer(modifier = Modifier.height(1.dp).fillMaxWidth().background(Color.White.copy(0.06f)))

                    // 2. Action Toolbar Dock (5-Button responsive navigation bar matching HTML)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF121212))
                            .navigationBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // LAYOUT Nav Option
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedTab = 0 }
                                .padding(vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Layers,
                                contentDescription = "Layout Tab",
                                tint = if (selectedTab == 0) Color(0xFFFF5500) else Color.White.copy(0.4f),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (isBanglaUiMode) "লেআউট" else "LAYOUT",
                                color = if (selectedTab == 0) Color(0xFFFF5500) else Color.White.copy(0.4f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // TEXT Nav Option
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedTab = 1 }
                                .padding(vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Title,
                                contentDescription = "Text Content Tab",
                                tint = if (selectedTab == 1) Color(0xFFFF5500) else Color.White.copy(0.4f),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (isBanglaUiMode) "টেক্সট" else "TEXT",
                                color = if (selectedTab == 1) Color(0xFFFF5500) else Color.White.copy(0.4f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Giant Custom Orange ADD (+) Circle button in Center (AI Lab generator)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1.2f)
                                .clickable { selectedTab = 2 }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .background(Color(0xFFEA580C), CircleShape)
                                    .border(2.dp, Color.White.copy(0.2f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "AI Sparkle",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        // BRAND Style Nav Option
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedTab = 3 }
                                .padding(vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = "Brand Aesthetics Tab",
                                tint = if (selectedTab == 3) Color(0xFFFF5500) else Color.White.copy(0.4f),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (isBanglaUiMode) "ব্র্যান্ড" else "BRAND",
                                color = if (selectedTab == 3) Color(0xFFFF5500) else Color.White.copy(0.4f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // SETTINGS & DRAFTS Nav Option
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedTab = 4 }
                                .padding(vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings Tab",
                                tint = if (selectedTab == 4) Color(0xFFFF5500) else Color.White.copy(0.4f),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (isBanglaUiMode) "সেটিংস" else "SETTINGS",
                                color = if (selectedTab == 4) Color(0xFFFF5500) else Color.White.copy(0.4f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Animated Export Success Dialog Modal (SaaS platform feel)
        AnimatedVisibility(
            visible = isExporting || exportSuccessMsg != null,
            enter = fadeIn(animationSpec = tween(200)),
            exit = fadeOut(animationSpec = tween(200))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f))
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF16161D)),
                    border = BorderStroke(1.dp, Color(0xFFFF5500).copy(0.3f)),
                    modifier = Modifier.fillMaxWidth(0.95f)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (isExporting) {
                            CircularProgressIndicator(color = Color(0xFFFF5500))
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "RENDERING PHOTO GRAPHIC...",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Applying glassmorphism blur layers and color grade filters...",
                                color = Color.Gray,
                                fontSize = 10.sp,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Success",
                                tint = Color(0xFF00FFCC),
                                modifier = Modifier.size(54.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "EXPORT COMPLETE",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = exportSuccessMsg ?: "",
                                color = Color.LightGray,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            
                            Button(
                                onClick = { viewModel.clearExportSuccessMsg() },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2C39))
                            ) {
                                Text("Great, Return to Studio", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ================== TAB COMPOSABLES ==================

@Composable
fun TemplatesTab(
    viewModel: StudioViewModel,
    uiText: Map<String, String>
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(CardTemplate.ALL_TEMPLATES) { template ->
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E26)),
                border = BorderStroke(1.dp, Color(android.graphics.Color.parseColor(template.accentColorHex)).copy(0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.resetToTemplate(template.id) }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(
                                safeParseColor(template.badgeColorHex, Color.Red),
                                RoundedCornerShape(6.dp)
                            )
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = template.name,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = template.description,
                            color = Color.Gray,
                            fontSize = 10.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CustomizeContentTab(
    card: NewsCard,
    viewModel: StudioViewModel,
    uiText: Map<String, String>
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Headline
        item {
            CustomTextFieldWithToggle(
                value = card.headline,
                onValueChange = { s -> viewModel.updateCard { it.copy(headline = s) } },
                label = uiText["headline_lbl"] ?: "",
                checked = card.showHeadline,
                onCheckedChange = { b -> viewModel.updateCard { it.copy(showHeadline = b) } }
            )
        }

        // Subheadline
        item {
            CustomTextFieldWithToggle(
                value = card.subheadline,
                onValueChange = { s -> viewModel.updateCard { it.copy(subheadline = s) } },
                label = uiText["subheadline_lbl"] ?: "",
                checked = card.showSubheadline,
                onCheckedChange = { b -> viewModel.updateCard { it.copy(showSubheadline = b) } }
            )
        }

        // Reporter
        item {
            CustomTextFieldWithToggle(
                value = card.reporterName,
                onValueChange = { s -> viewModel.updateCard { it.copy(reporterName = s) } },
                label = uiText["reporter_lbl"] ?: "",
                checked = card.showReporter,
                onCheckedChange = { b -> viewModel.updateCard { it.copy(showReporter = b) } }
            )
        }

        // Location & Category
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    CustomTextFieldWithToggle(
                        value = card.categoryTag,
                        onValueChange = { s -> viewModel.updateCard { it.copy(categoryTag = s) } },
                        label = uiText["category_lbl"] ?: "",
                        checked = card.showCategory,
                        onCheckedChange = { b -> viewModel.updateCard { it.copy(showCategory = b) } }
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    CustomTextFieldWithToggle(
                        value = card.locationLabel,
                        onValueChange = { s -> viewModel.updateCard { it.copy(locationLabel = s) } },
                        label = uiText["location_lbl"] ?: "",
                        checked = card.showLocation,
                        onCheckedChange = { b -> viewModel.updateCard { it.copy(showLocation = b) } }
                    )
                }
            }
        }

        // Date text
        item {
            CustomTextFieldWithToggle(
                value = card.dateText,
                onValueChange = { s -> viewModel.updateCard { it.copy(dateText = s) } },
                label = uiText["date_lbl"] ?: "",
                checked = card.showDate,
                onCheckedChange = { b -> viewModel.updateCard { it.copy(showDate = b) } }
            )
        }

        // Logo Placement details
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    CustomTextFieldWithToggle(
                        value = card.logoText,
                        onValueChange = { s -> viewModel.updateCard { it.copy(logoText = s) } },
                        label = uiText["logo_lbl"] ?: "",
                        checked = card.showLogo,
                        onCheckedChange = { b -> viewModel.updateCard { it.copy(showLogo = b) } }
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    CustomTextFieldWithToggle(
                        value = card.watermarkText,
                        onValueChange = { s -> viewModel.updateCard { it.copy(watermarkText = s) } },
                        label = uiText["watermark_lbl"] ?: "",
                        checked = card.showWatermark,
                        onCheckedChange = { b -> viewModel.updateCard { it.copy(showWatermark = b) } }
                    )
                }
            }
        }

        // QR source and social tags
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    CustomTextFieldWithToggle(
                        value = card.qrCodeText,
                        onValueChange = { s -> viewModel.updateCard { it.copy(qrCodeText = s) } },
                        label = uiText["qrcode_lbl"] ?: "",
                        checked = card.showQrCode,
                        onCheckedChange = { b -> viewModel.updateCard { it.copy(showQrCode = b) } }
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    CustomTextFieldWithToggle(
                        value = card.socialHandle,
                        onValueChange = { s -> viewModel.updateCard { it.copy(socialHandle = s) } },
                        label = uiText["handle_lbl"] ?: "",
                        checked = card.showSocialHandle,
                        onCheckedChange = { b -> viewModel.updateCard { it.copy(showSocialHandle = b) } }
                    )
                }
            }
        }

        // Source Label
        item {
            CustomTextFieldWithToggle(
                value = card.sourceText,
                onValueChange = { s -> viewModel.updateCard { it.copy(sourceText = s) } },
                label = uiText["source_lbl"] ?: "",
                checked = card.showSource,
                onCheckedChange = { b -> viewModel.updateCard { it.copy(showSource = b) } }
            )
        }
    }
}

@Composable
fun ColorStylesTab(
    card: NewsCard,
    viewModel: StudioViewModel,
    uiText: Map<String, String>
) {
    val presetColors = listOf(
        "#FF5500" to "Electric Orange",
        "#E50914" to "Crimson Red",
        "#00E1D9" to "Cyber Teal",
        "#7209B7" to "Royal Purple",
        "#F72585" to "Metro Pink",
        "#005F73" to "Baltic Slate",
        "#00D4B2" to "Vibrant Jade",
        "#111115" to "Onyx Dark"
    )

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = uiText["effects_lbl"] ?: "",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Switch selectors
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                CustomSwitchRow(
                    label = uiText["gradient_h"] ?: "",
                    checked = card.useGradientHeadline,
                    onCheckedChange = { b -> viewModel.updateCard { it.copy(useGradientHeadline = b) } }
                )
                CustomSwitchRow(
                    label = uiText["glow_pulse"] ?: "",
                    checked = card.enableGlow,
                    onCheckedChange = { b -> viewModel.updateCard { it.copy(enableGlow = b) } }
                )
                CustomSwitchRow(
                    label = uiText["noise_tex"] ?: "",
                    checked = card.enableNoise,
                    onCheckedChange = { b -> viewModel.updateCard { it.copy(enableNoise = b) } }
                )
                CustomSwitchRow(
                    label = uiText["border_glow"] ?: "",
                    checked = card.enableBorderGlow,
                    onCheckedChange = { b -> viewModel.updateCard { it.copy(enableBorderGlow = b) } }
                )
            }
        }

        // Accent Presets Color Grid
        item {
            Column {
                Text(
                    text = "Select Accent Color Palette:",
                    color = Color.Gray,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(presetColors) { item ->
                        val itemColor = remember { Color(android.graphics.Color.parseColor(item.first)) }
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(itemColor, CircleShape)
                                .border(
                                    2.dp,
                                    if (card.cardAccentColor.lowercase() == item.first.lowercase()) Color.White else Color.Transparent,
                                    CircleShape
                                )
                                .clickable {
                                    viewModel.updateCard {
                                        it.copy(
                                            cardAccentColor = item.first,
                                            badgeBgColor = item.first,
                                            headlineGradientStart = item.first
                                        )
                                    }
                                }
                        )
                    }
                }
            }
        }

        // Custom Typography sizes Sliders
        item {
            Column {
                Text(
                    text = "Headline Text Size: ${card.headlineFontSize.toInt()}sp",
                    color = Color.LightGray,
                    fontSize = 11.sp
                )
                Slider(
                    value = card.headlineFontSize,
                    onValueChange = { f -> viewModel.updateCard { it.copy(headlineFontSize = f) } },
                    valueRange = 16f..38f,
                    colors = SliderDefaults.colors(activeTrackColor = Color(0xFFFF5500), thumbColor = Color(0xFFFF5500))
                )
            }
        }

        item {
            Column {
                Text(
                    text = "Subheadline Text Size: ${card.subheadlineFontSize.toInt()}sp",
                    color = Color.LightGray,
                    fontSize = 11.sp
                )
                Slider(
                    value = card.subheadlineFontSize,
                    onValueChange = { f -> viewModel.updateCard { it.copy(subheadlineFontSize = f) } },
                    valueRange = 10f..22f,
                    colors = SliderDefaults.colors(activeTrackColor = Color(0xFFFF5500), thumbColor = Color(0xFFFF5500))
                )
            }
        }

        // Dynamic API match palette button
        item {
            Button(
                onClick = { viewModel.askAiForColorPaletteMatching(card.categoryTag) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E1E26)),
                border = BorderStroke(1.dp, Color(0xFFFF5500).copy(0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Palette, contentDescription = "", tint = Color(0xFFFF5500))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = uiText["apply_palette"] ?: "", color = Color.White, fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun FilterBackgroundsTab(
    card: NewsCard,
    viewModel: StudioViewModel,
    uiText: Map<String, String>
) {
    val filters = listOf(
        "NORMAL" to "Normal Feed",
        "CINEMATIC" to "Teal & Orange",
        "BENGAL_GOLD" to "Bengal Gold (Sepia)",
        "COLD" to "Blue Frost",
        "VINTAGE" to "Vintage Matte",
        "MONOCHROME" to "Noir Grayscale"
    )

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Defocus and overlays
        item {
            Column {
                Text(
                    text = "${uiText["bg_blur"]}: ${card.bgBlur.toInt()}dp",
                    color = Color.LightGray,
                    fontSize = 11.sp
                )
                Slider(
                    value = card.bgBlur,
                    onValueChange = { f -> viewModel.updateCard { it.copy(bgBlur = f) } },
                    valueRange = 0f..25f,
                    colors = SliderDefaults.colors(activeTrackColor = Color(0xFFFF5500), thumbColor = Color(0xFFFF5500))
                )
            }
        }

        item {
            Column {
                Text(
                    text = "${uiText["darkness_overlay"]}: ${(card.overlayIntensity * 100).toInt()}%",
                    color = Color.LightGray,
                    fontSize = 11.sp
                )
                Slider(
                    value = card.overlayIntensity,
                    onValueChange = { f -> viewModel.updateCard { it.copy(overlayIntensity = f) } },
                    valueRange = 0.2f..1.0f,
                    colors = SliderDefaults.colors(activeTrackColor = Color(0xFFFF5500), thumbColor = Color(0xFFFF5500))
                )
            }
        }

        // Image Filters
        item {
            Column {
                Text(
                    text = uiText["image_filters"] ?: "",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filters) { f ->
                        FilterChip(
                            selected = card.imageFilter == f.first,
                            onClick = { viewModel.updateCard { it.copy(imageFilter = f.first) } },
                            label = { Text(f.second, fontSize = 10.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFFF5500).copy(0.2f),
                                selectedLabelColor = Color(0xFFFF5500)
                            )
                        )
                    }
                }
            }
        }

        // Premium backgrounds select list
        item {
            Column {
                Text(
                    text = "Pick Premium Press Background Image:",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(PRESET_BACKGROUNDS) { bg ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E26)),
                            border = BorderStroke(
                                2.dp,
                                if (card.imageUrl == bg.url) Color(0xFFFF5500) else Color.Transparent
                            ),
                            modifier = Modifier
                                .width(120.dp)
                                .clickable { viewModel.updateCard { it.copy(imageUrl = bg.url) } }
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .height(60.dp)
                                        .fillMaxWidth()
                                        .background(Color.DarkGray)
                                ) {
                                    // Previews list item backdrop
                                    coil.compose.AsyncImage(
                                        model = bg.url,
                                        contentDescription = "",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Box(modifier = Modifier.padding(6.dp)) {
                                    Text(
                                        text = bg.name,
                                        color = Color.White,
                                        fontSize = 8.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Custom URL text box input for backgrounds
        item {
            Column {
                Text(text = "Or Paste Custom Image URL:", color = Color.Gray, fontSize = 11.sp)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = card.imageUrl,
                    onValueChange = { s -> viewModel.updateCard { it.copy(imageUrl = s) } },
                    textStyle = TextStyle(color = Color.White, fontSize = 11.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFFF5500),
                        unfocusedBorderColor = Color.DarkGray
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun AiLabTab(
    card: NewsCard,
    viewModel: StudioViewModel,
    uiText: Map<String, String>
) {
    val aiHdStatus by viewModel.aiHeadlineStatus.collectAsStateWithLifecycle()
    val headlinesList by viewModel.suggestedHeadlines.collectAsStateWithLifecycle()

    val aiCpStatus by viewModel.aiCaptionStatus.collectAsStateWithLifecycle()
    val gCaption by viewModel.generatedCaption.collectAsStateWithLifecycle()

    var topicQuery by remember { mutableStateOf("") }
    var aiLangMode by remember { mutableStateOf("BANGLA") } // BANGLA, ENGLISH

    val context = LocalContext.current

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Headline Suggester subsection
        item {
            Column {
                Text(
                    text = uiText["ai_headline_maker"] ?: "",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = topicQuery,
                    onValueChange = { topicQuery = it },
                    placeholder = { Text(uiText["topic_input"] ?: "", color = Color.Gray, fontSize = 11.sp) },
                    textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFFF5500),
                        unfocusedBorderColor = Color.DarkGray
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Suggest buttons
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .background(Color(0xFF1E1E26), RoundedCornerShape(6.dp))
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Button(
                            onClick = { aiLangMode = "BANGLA" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (aiLangMode == "BANGLA") Color(0xFFFF5500) else Color.Transparent
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text("🇧🇩 বাংলা", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { aiLangMode = "ENGLISH" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (aiLangMode == "ENGLISH") Color(0xFFFF5500) else Color.Transparent
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text("🇺🇸 Eng", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Button(
                        onClick = { viewModel.askAiForHeadlines(topicQuery, aiLangMode) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5500)),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text("✨ Generate", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Output suggested list
        item {
            when (val st = aiHdStatus) {
                is AiStatus.Loading -> {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color(0xFFFF5500), modifier = Modifier.size(24.dp))
                    }
                }
                is AiStatus.Success -> {
                    if (headlinesList.isNotEmpty()) {
                        Column {
                            Text(
                                text = uiText["select_ai"] ?: "",
                                color = Color.Gray,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )

                            headlinesList.forEach { hd ->
                                Button(
                                    onClick = { viewModel.applySuggestedHeadline(hd) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E1E26)),
                                    border = BorderStroke(1.dp, Color.White.copy(0.1f)),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 6.dp)
                                ) {
                                    Text(
                                        text = hd,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        textAlign = TextAlign.Start,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
                is AiStatus.Error -> {
                    Text(st.errorMsg, color = Color.Red, fontSize = 10.sp)
                }
                else -> {}
            }
        }

        // Caption Studio section
        item {
            Column {
                HorizontalDivider(color = Color.DarkGray)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = uiText["caption_maker"] ?: "",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = { viewModel.askAiForCaption(card.headline, "Facebook") },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3F37C9)),
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(uiText["fb_post"] ?: "", fontSize = 9.sp)
                    }
                    Button(
                        onClick = { viewModel.askAiForCaption(card.headline, "Instagram") },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF72585)),
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(uiText["ig_post"] ?: "", fontSize = 9.sp)
                    }
                }
            }
        }

        // Caption Output Result Block
        item {
            when (aiCpStatus) {
                is AiStatus.Loading -> {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color(0xFFFF5500), modifier = Modifier.size(24.dp))
                    }
                }
                is AiStatus.Success -> {
                    if (gCaption.isNotBlank()) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E26)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = gCaption,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    style = TextStyle(fontFamily = FontFamily.Monospace)
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                IconButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        val clip = ClipData.newPlainText("Copied Caption", gCaption)
                                        clipboard.setPrimaryClip(clip)
                                        Toast.makeText(context, uiText["copy_success"], Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier
                                        .align(Alignment.End)
                                        .size(34.dp)
                                        .background(Color.White.copy(0.1f), CircleShape)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "", tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
                is AiStatus.Error -> {
                    Text("Error fetching captions.", color = Color.Red, fontSize = 10.sp)
                }
                else -> {}
            }
        }
    }
}

@Composable
fun DraftsTab(
    drafts: List<NewsCard>,
    viewModel: StudioViewModel,
    uiText: Map<String, String>
) {
    if (drafts.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = uiText["empty_drafts"] ?: "",
                color = Color.Gray,
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )
        }
    } else {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(drafts) { draft ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E26)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.7f)
                                .clickable { viewModel.loadDraft(draft) }
                        ) {
                            Text(
                                text = draft.title,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Category: ${draft.categoryTag} • Preset: ${draft.layoutPreset}",
                                color = Color.Gray,
                                fontSize = 9.sp
                            )
                        }

                        Row(
                            modifier = Modifier.weight(0.3f),
                            horizontalArrangement = Arrangement.End
                        ) {
                            // Quick Load Clickable icon
                            IconButton(onClick = { viewModel.loadDraft(draft) }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Draft", tint = Color(0xFF00FFCC), modifier = Modifier.size(16.dp))
                            }
                            // Delete from DB
                            IconButton(onClick = { viewModel.deleteDraft(draft) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Draft", tint = Color.Red, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LayoutStylesTab(
    card: NewsCard,
    viewModel: StudioViewModel,
    uiText: Map<String, String>
) {
    val presets = listOf(
        "FACEBOOK_POST" to ("FB Post (16:9)" to "16:9 cinematic widescreen layout"),
        "INSTAGRAM_SQUARE" to ("IG Square (1:1)" to "1:1 optimal square grid overlay"),
        "INSTAGRAM_PORTRAIT" to ("IG Portrait (4:5)" to "4:5 elegant portrait canvas"),
        "INSTAGRAM_STORY" to ("IG Story (9:16)" to "9:16 full-screen immersive story"),
        "YOUTUBE_THUMBNAIL" to ("YT Thumbnail (16:9)" to "16:9 bold visual preview card"),
        "TWITTER_X" to ("Twitter / X" to "1.91:1 high impact social post")
    )

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "SELECT LAYOUT PRESET ASPECT RATIO",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }

        items(presets) { p ->
            val isSelected = card.layoutPreset == p.first
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) Color(0xFFFF5500).copy(0.12f) else Color(0xFF1E1E26)
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) Color(0xFFFF5500) else Color.White.copy(0.08f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.updateCard { it.copy(layoutPreset = p.first) } }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = p.second.first,
                            color = if (isSelected) Color(0xFFFF5500) else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = p.second.second,
                            color = Color.Gray,
                            fontSize = 10.sp
                        )
                    }

                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = Color(0xFFFF5500),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsConfigTab(
    card: NewsCard,
    viewModel: StudioViewModel,
    drafts: List<NewsCard>,
    showSafeZones: Boolean,
    onSafeZonesChange: (Boolean) -> Unit,
    uiText: Map<String, String>
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Safe Zone toggling
        item {
            Column {
                Text(
                    text = "SAFE ZONES & UTILITIES",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                CustomSwitchRow(
                    label = "Show Safe Zone Layout Overlay Borders",
                    checked = showSafeZones,
                    onCheckedChange = { onSafeZonesChange(it) }
                )

                CustomSwitchRow(
                    label = "Sync Theme to Dynamic Auto Colors",
                    checked = card.imageUrl.contains("gold"),
                    onCheckedChange = { _ -> }
                )
            }
        }

        // Quick Reset element dragging offsets
        item {
            Column {
                Text(
                    text = "DRAGGABLE ALIGNMENTS",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                Button(
                    onClick = { viewModel.resetOffsets() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E1E26)),
                    border = BorderStroke(1.dp, Color.White.copy(0.1f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = "Reset", tint = Color(0xFFFF5500), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset Card Text Drag Offsets", fontSize = 11.sp, color = Color.White)
                }
            }
        }

        // Drafts Database section quick dashboard
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SAVED PROJECT DRAFTS (${drafts.size})",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )

                    Button(
                        onClick = { viewModel.saveDraft() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEA580C)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                        modifier = Modifier.height(26.dp),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Save, contentDescription = "Save", tint = Color.White, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("SAVE CURRENT", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (drafts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF16161D), RoundedCornerShape(8.dp))
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No drafts saved yet. Press 'SAVE CURRENT' above to keep a draft in database.", color = Color.Gray, fontSize = 10.sp, textAlign = TextAlign.Center)
                    }
                } else {
                    DraftsTab(drafts = drafts, viewModel = viewModel, uiText = uiText)
                }
            }
        }
    }
}

// ================== HELPER UI CORE WIDGETS ==================

@Composable
fun CustomTextFieldWithToggle(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = Color.LightGray,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFFFF5500),
                    checkedTrackColor = Color(0xFFFF5500).copy(0.3f),
                    uncheckedThumbColor = Color.DarkGray,
                    uncheckedTrackColor = Color.Transparent
                ),
                modifier = Modifier.scale(0.6f)
            )
        }

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFFFF5500),
                unfocusedBorderColor = Color.DarkGray
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp)
        )
    }
}

@Composable
fun CustomSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = Color.LightGray, fontSize = 11.sp)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFFFF5500),
                checkedTrackColor = Color(0xFFFF5500).copy(0.3f)
            ),
            modifier = Modifier.scale(0.6f)
        )
    }
}

@Composable
fun BaseIconLabelChip(
    onClick: () -> Unit,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF2C2C39))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = "", tint = Color.LightGray, modifier = Modifier.size(11.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = label, color = Color.LightGray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}
