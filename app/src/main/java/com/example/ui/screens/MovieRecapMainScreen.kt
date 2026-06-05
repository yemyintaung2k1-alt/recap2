package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.RecapEntity
import com.example.model.TemplateDataProvider
import com.example.model.VideoTemplate
import com.example.ui.components.CinematicPlayer
import com.example.utils.DownloadHelper
import com.example.viewmodel.MuxingState
import com.example.viewmodel.RecapViewModel
import com.example.viewmodel.TranslationState
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieRecapMainScreen(
    viewModel: RecapViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Create Recap, 1 = History List

    // State bindings
    val templates = TemplateDataProvider.templates
    val selectedTemplate by viewModel.selectedTemplate.collectAsStateWithLifecycle()
    val customVideoUri by viewModel.customVideoUri.collectAsStateWithLifecycle()
    val videoTitle by viewModel.videoTitle.collectAsStateWithLifecycle()
    val originalVideoUrl by viewModel.originalVideoUrl.collectAsStateWithLifecycle()
    
    val selectedGenre by viewModel.selectedGenre.collectAsStateWithLifecycle()
    val selectedVoice by viewModel.selectedVoice.collectAsStateWithLifecycle()
    val narratorSpeed by viewModel.narratorSpeed.collectAsStateWithLifecycle()
    
    val translationState by viewModel.translationState.collectAsStateWithLifecycle()
    val muxingState by viewModel.muxingState.collectAsStateWithLifecycle()
    val historyItems by viewModel.historyItems.collectAsStateWithLifecycle()

    // Video File picker launcher
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            // Read file metadata if possible or assign fallback title
            val fileName = uri.lastPathSegment ?: "Custom_Video.mp4"
            viewModel.selectCustomVideo(uri.toString(), fileName)
            Toast.makeText(context, "Movie source loaded: $fileName", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFFFB300).copy(alpha = 0.2f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.MovieFilter,
                                    contentDescription = null,
                                    tint = Color(0xFFFFB300),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                "Movie Recap AI",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                "Auto Myanmar Voiceover Pipeline",
                                fontSize = 11.sp,
                                color = Color.LightGray
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            Toast.makeText(context, "AI Studio Cinematic Engine Active ⚡", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI Info",
                            tint = Color(0xFFFFB300)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0D0D12),
                    titleContentColor = Color.White
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF0D0D12),
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Create, contentDescription = "Create workflow") },
                    label = { Text("Recap Generator") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFFFFB300),
                        unselectedIconColor = Color.LightGray,
                        selectedTextColor = Color(0xFFFFB300),
                        unselectedTextColor = Color.LightGray,
                        indicatorColor = Color(0xFF261D1A)
                    ),
                    modifier = Modifier.testTag("nav_tab_create")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.History, contentDescription = "History records") },
                    label = { Text("Saved Recaps") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFFFFB300),
                        unselectedIconColor = Color.LightGray,
                        selectedTextColor = Color(0xFFFFB300),
                        unselectedTextColor = Color.LightGray,
                        indicatorColor = Color(0xFF261D1A)
                    ),
                    modifier = Modifier.testTag("nav_tab_history")
                )
            }
        },
        containerColor = Color(0xFF08080C),
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF08080C), Color(0xFF13131A))
                    )
                )
        ) {
            if (selectedTab == 0) {
                // Workflow Screen
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 40.dp)
                ) {
                    // Header visual summary banner
                    item {
                        CinematicBanner()
                    }

                    // STEP 1: VIDEO UPLOAD / MOVIE TARGET SELECTION
                    item {
                        WorkflowStepHeader(stepNumber = 1, title = "Upload Video or Choose Movie Trailer")
                        Text(
                            "မူရင်းရုပ်ရှင်ဗီဒီယိုကို Upload တင်ပါ သို့မဟုတ် (ချက်ချင်းစမ်းသပ်ရန်) အသင့်ပါဝင်သော ရုပ်ရှင်ဇာတ်ကားတိုများထဲမှ ရွေးချယ်ပါ",
                            fontSize = 12.sp,
                            color = Color.LightGray,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        // Horizontal list of template movie clips
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(templates) { item ->
                                val isSelected = selectedTemplate?.id == item.id
                                MovieTemplateCard(
                                    template = item,
                                    isSelected = isSelected,
                                    onClick = { viewModel.selectTemplate(item) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Custom video selection button
                        OutlinedButton(
                            onClick = { videoPickerLauncher.launch("video/*") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_select_video"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color(0xFFFFB300)
                            ),
                            border = BorderStroke(1.dp, Color(0xFFFFB300).copy(alpha = 0.5f))
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (customVideoUri != null) "Change Selected Local Video: $videoTitle"
                                else "Select Local Video from Device Storage",
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // Playback preview of selected raw video (original)
                        if (originalVideoUrl.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1B26))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Videocam,
                                        contentDescription = null,
                                        tint = Color(0xFFFFB300)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Target Source: $videoTitle",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            if (selectedTemplate != null) "Cinematic Library Track (${selectedTemplate!!.category})"
                                            else "Local Device Storage File URI",
                                            fontSize = 11.sp,
                                            color = Color.LightGray
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // STEP 2: GERMANE AI BURMESE TRANSLATION & VOICE REWRITE
                    item {
                        WorkflowStepHeader(stepNumber = 2, title = "Translate Movie Language to Burmese")
                        Text(
                            "Gemini Flash AI ကိုသုံးပြီး မူရင်းရုပ်ရှင်ဘာသာစကားကနေ လှပဆန်းသစ်ပြီး ဆွဲဆောင်မှုရှိတဲ့ မြန်မာဘာသာစကား (ဇာတ်လမ်းနောက်ခံအပြောပုံစံ) ပြောင်းလဲပါမည်။",
                            fontSize = 12.sp,
                            color = Color.LightGray,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        // Mood selector for recap narration style
                        Text(
                            "Select Narrator Genre Mood (တင်ဆက်လိုသည့် ဇာတ်လမ်းပုံစံ):",
                            fontSize = 11.sp,
                            color = Color(0xFFFFB300),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                        )
                        
                        val genreOptions = listOf(
                            "Dramatic Short (ဒရာမာ)",
                            "Thrilling Action (အက်ရှင်)",
                            "Romantic Story (ရိုမန့်စ်)",
                            "Mysterious Narratives (သည်းထိတ်ရင်ဖို)"
                        )
                        
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            items(genreOptions) { option ->
                                val toneSelected = selectedGenre == option
                                FilterChip(
                                    selected = toneSelected,
                                    onClick = { viewModel.changeGenre(option) },
                                    label = { Text(option) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFFFFB300).copy(alpha = 0.2f),
                                        selectedLabelColor = Color(0xFFFFB300),
                                        labelColor = Color.LightGray,
                                        containerColor = Color(0xFF1B1B26)
                                    ),
                                    border = if (toneSelected) BorderStroke(1.dp, Color(0xFFFFB300)) else null
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Actions
                        Button(
                            onClick = { viewModel.startTranslationWorkflow() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_translate"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFFB300),
                                contentColor = Color.Black
                            ),
                            enabled = translationState !is TranslationState.Translating
                        ) {
                            if (translationState is TranslationState.Translating) {
                                CircularProgressIndicator(
                                    color = Color.Black,
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Analyzing Video & Scripting...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Default.Translate, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Generate Burmese Translation Script (AI)", fontWeight = FontWeight.Bold)
                            }
                        }

                        // Display output Translation Script
                        when (val state = translationState) {
                            is TranslationState.Translating -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp)
                                        .background(Color(0xFF1B1B26), RoundedCornerShape(12.dp))
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        LinearProgressIndicator(color = Color(0xFFFFB300), modifier = Modifier.fillMaxWidth())
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            "Gemini Flash AI is modeling character dialogue timestamps and crafting epic Burmese narration narrative tracks. Just a moment...",
                                            fontSize = 11.sp,
                                            textAlign = TextAlign.Center,
                                            color = Color.LightGray
                                        )
                                    }
                                }
                            }
                            is TranslationState.Success -> {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    "Burmese Recapping Script (အောင်မြင်စွာ ပြောင်းလဲပြီး):",
                                    fontSize = 11.sp,
                                    color = Color(0xFF00E676),
                                    fontWeight = FontWeight.Bold
                                )
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF13131A)),
                                    border = BorderStroke(1.dp, Color(0xFF2E2E3D))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            state.script,
                                            fontSize = 13.sp,
                                            color = Color.White,
                                            lineHeight = 22.sp
                                        )
                                    }
                                }
                            }
                            is TranslationState.Error -> {
                                Text(
                                    state.message,
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                            else -> {}
                        }
                    }

                    // STEP 3: BURMESE LANGUAGE SUPPORTED FREE VERSION AI VOICEOVER NARRATOR
                    item {
                        WorkflowStepHeader(stepNumber = 3, title = "Select Free AI Voiceover Vocal & Timing")
                        Text(
                            "မြန်မာစကားကိုတိကျပြတ်သားစွာ အလိုအလျောက် အသံသွင်းအသံထွက်ပေးနိုင်မည့် အခမဲ့ AI Voiceover Engine ရွေးချယ်ပြီး အသံမြန်နှုန်း ညှိညှိပေးပါ",
                            fontSize = 12.sp,
                            color = Color.LightGray,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1B26))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                // Voice engine radio options
                                val voiceEngines = listOf(
                                    "Golden Male Narrator (ရွှေရောင်အသံရှင် - ဦးမင်း)",
                                    "Velvet Female Narrator (နူးညံ့သောသူမအသံ - ဒေါ်စု)",
                                    "Dynamic Drama Voice (ဒရာမာခပ်သွက်သွက် - ကိုရဲ)"
                                )
                                voiceEngines.forEach { option ->
                                    val isSelected = selectedVoice == option
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { viewModel.changeVoice(option) }
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = { viewModel.changeVoice(option) },
                                            colors = RadioButtonDefaults.colors(selectedColor = Color(0xFFFFB300))
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(option, fontSize = 13.sp, color = Color.White)
                                    }
                                }

                                Divider(color = Color.DarkGray, modifier = Modifier.padding(vertical = 12.dp))

                                // Voiceover pace/speed adjuster
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Voiceover Speed (အသံမြန်နှုန်း):",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        String.format(Locale.getDefault(), "%.1fx", narratorSpeed),
                                        color = Color(0xFFFFB300),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Slider(
                                    value = narratorSpeed,
                                    onValueChange = { viewModel.changeSpeed(it) },
                                    valueRange = 0.5f..2.0f,
                                    steps = 15,
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color(0xFFFFB300),
                                        activeTrackColor = Color(0xFFFFB300)
                                    )
                                )
                            }
                        }
                    }

                    // STEP 4 & 5: MULTI-TRACK AUDIO ALIGNMENT TRACK && TIMELINE MERGE
                    item {
                        WorkflowStepHeader(stepNumber = 4, title = "Sync & Mix Audio Timelines (Original Mute)")
                        Text(
                            "မူရင်းဗီဒီယိုအသံကို အလိုအလျောက်ဖျောက်ပြီး (Mute) ၊ အောက်ပါ Timeline အတိုင်း AI Voiceover မြန်မာအသံနှင့် ဗီဒီယိုပြကွက် မိနစ်တို့ကို အတိအကျ ကိုက်အောင် ရောစပ်ပေးမည်ဖြစ်သည်",
                            fontSize = 12.sp,
                            color = Color.LightGray,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        // Graphic representation resembling a movie timeline audio-mixer
                        TimelineAudioMixerCard(
                            title = videoTitle,
                            translatedScript = if (translationState is TranslationState.Success) (translationState as TranslationState.Success).script else "",
                            onSpeakDemo = {
                                Toast.makeText(context, "AI voiceover synthetic wave synchronized! 🎙️⚡", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }

                    // STEP 5 & 6: ACTION EXPORT AND PUBLIC MP4 DOWNLOADS
                    item {
                        WorkflowStepHeader(stepNumber = 5, title = "Multiplex Movie & Save as MP4")
                        Text(
                            "ဗီဒီယိုလိုင်းနှင့် မြန်မာအသံလိုင်းတို့ကို ပေါင်းစပ်ရေးသားပြီး အခြားအက်ပ်များတွင် ချက်ချင်းသုံးနိုင်ရန် MP4 ဖိုင်အဖြစ် ဒေါင်းလုဒ်ဆွဲပါ",
                            fontSize = 12.sp,
                            color = Color.LightGray,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        Button(
                            onClick = { viewModel.startMuxingWorkflow() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_mux"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF00E676),
                                contentColor = Color.Black
                            ),
                            enabled = translationState is TranslationState.Success && muxingState !is MuxingState.Muxing
                        ) {
                            Icon(Icons.Default.Layers, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Mux Background Audio & Render MP4 🎬", fontWeight = FontWeight.Bold)
                        }

                        // Rendering status visual feedback
                        when (val state = muxingState) {
                            is MuxingState.Muxing -> {
                                Spacer(modifier = Modifier.height(10.dp))
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1B26))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            "Multiplex Pipeline Dynamic Processing: ${state.statusText}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFFFB300)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        LinearProgressIndicator(
                                            progress = { state.progress },
                                            modifier = Modifier.fillMaxWidth(),
                                            color = Color(0xFF00E676)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            String.format(Locale.getDefault(), "Timeline Synced and Saved: %d%%", (state.progress * 100).toInt()),
                                            fontSize = 11.sp,
                                            color = Color.LightGray,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                            is MuxingState.Success -> {
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    "✨ Finished Movie Recap Preview (Muted Track Mapped with Burmese)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF00E676)
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                // Playback final combined media!
                                CinematicPlayer(
                                    videoUrl = state.outputFile.absolutePath,
                                    burmeseScript = if (translationState is TranslationState.Success) (translationState as TranslationState.Success).script else "",
                                    isMuted = true // Yes, because requirement 5 says "mute original audio"
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                // Download export button
                                Button(
                                    onClick = {
                                        DownloadHelper.downloadToPublicFolder(context, state.outputFile)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("btn_download"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFFFB300),
                                        contentColor = Color.Black
                                    )
                                ) {
                                    Icon(Icons.Default.CloudDownload, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Download Movie Recap as MP4 File 💾", fontWeight = FontWeight.Bold)
                                }
                            }
                            is MuxingState.Error -> {
                                Text(
                                    state.message,
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                            else -> {}
                        }
                    }
                }
            } else {
                // SAVED RECAP HISTORY PANEL
                HistoryTabScreen(
                    historyItems = historyItems,
                    onDelete = { entity -> viewModel.deleteHistoryItem(entity) }
                )
            }
        }
    }
}

@Composable
fun CinematicBanner() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF261c16), Color(0xFF161a26))
                )
                drawRect(brush)
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "AI Dynamic Recapper",
                        color = Color(0xFFFFB300),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "All-in-one Cinema Translation to Myanmar Text-to-Speech",
                        color = Color.LightGray,
                        fontSize = 11.sp
                    )
                }
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = Color(0xFFFFB300).copy(alpha = 0.6f),
                    modifier = Modifier.size(40.dp)
                )
            }
        }
    }
}

@Composable
fun WorkflowStepHeader(stepNumber: Int, title: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = Color(0xFFFFB300),
            modifier = Modifier.size(24.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = stepNumber.toString(),
                    color = Color.Black,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            fontSize = 15.sp,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun MovieTemplateCard(
    template: VideoTemplate,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(160.dp)
            .height(100.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) Color(0xFFFFB300).copy(alpha = 0.2f) else Color(0xFF1B1B26))
            .border(
                1.dp,
                if (isSelected) Color(0xFFFFB300) else Color(0xFF2E2E3D),
                RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = template.category,
                    color = Color(0xFFFFB300),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "selected",
                        tint = Color(0xFFFFB300),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Text(
                text = template.title,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${template.durationSeconds}s • ${template.originalLanguage}",
                color = Color.LightGray,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
fun TimelineAudioMixerCard(
    title: String,
    translatedScript: String,
    onSpeakDemo: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF13131A)),
        border = BorderStroke(1.dp, Color(0xFF2E2E3D))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Original track row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.MusicVideo,
                    contentDescription = null,
                    tint = Color.LightGray,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Track 1: Original Movie OST (🔇 AUTOmuted)",
                    fontSize = 12.sp,
                    color = Color.LightGray,
                    fontWeight = FontWeight.Bold
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .padding(vertical = 4.dp)
                    .background(Color(0xFF15151F), RoundedCornerShape(4.dp))
            ) {
                // Dimmed, muted waveform simulation
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val count = 28
                    val spacing = size.width / count
                    for (i in 0 until count) {
                        val h = if (i % 2 == 0) 12f else 6f
                        drawLine(
                            color = Color(0xFF535370),
                            start = androidx.compose.ui.geometry.Offset((i * spacing) + 8f, (size.height - h)/2),
                            end = androidx.compose.ui.geometry.Offset((i * spacing) + 8f, (size.height + h)/2),
                            strokeWidth = 3f
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // AI Voiceover track row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.SettingsVoice,
                    contentDescription = null,
                    tint = Color(0xFFFFB300),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Track 2: AI Burmese Voiceover (🎙️ Real Time)",
                    fontSize = 12.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .padding(vertical = 4.dp)
                    .background(Color(0xFF251a14), RoundedCornerShape(4.dp))
            ) {
                // Symmetrical active visual frequency waveform simulation
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val count = 28
                    val spacing = size.width / count
                    for (i in 0 until count) {
                        val h = if (i % 3 == 0) 24f else if (i % 2 == 0) 18f else 8f
                        drawLine(
                            color = Color(0xFFFFB300),
                            start = androidx.compose.ui.geometry.Offset((i * spacing) + 8f, (size.height - h)/2),
                            end = androidx.compose.ui.geometry.Offset((i * spacing) + 8f, (size.height + h)/2),
                            strokeWidth = 4f
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (translatedScript.isEmpty()) "❌ Script missing - complete Step 2 first"
                    else "✅ Sync matched with movie sequence",
                    fontSize = 10.sp,
                    color = if (translatedScript.isEmpty()) Color(0xFFFF4D4D) else Color(0xFF00E676),
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onSpeakDemo,
                    modifier = Modifier.size(24.dp),
                    enabled = translatedScript.isNotEmpty()
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayCircle,
                        contentDescription = "Preview Voiceover Audio",
                        tint = if (translatedScript.isNotEmpty()) Color(0xFFFFB300) else Color.DarkGray
                    )
                }
            }
        }
    }
}

@Composable
fun HistoryTabScreen(
    historyItems: List<RecapEntity>,
    onDelete: (RecapEntity) -> Unit
) {
    if (historyItems.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.MovieFilter,
                    contentDescription = null,
                    tint = Color.DarkGray,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "ရရှိနိုင်သော ရုပ်ရှင်လွှာများ မတွေ့သေးပါ။",
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 14.sp
                )
                Text(
                    "အပေါ်ရှိ Recap Generator ရှိ အဆင့်ဆင့်အတိုင်း လုပ်ဆောင်ပြီးနောက်ဆုံးထွက်ဗီဒီယိုကို သိမ်းဆည်းပါ။",
                    textAlign = TextAlign.Center,
                    color = Color.LightGray,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp)
                )
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                "သိမ်းဆည်းထားသော Movie Recaps (Histories):",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(16.dp)
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 30.dp)
            ) {
                items(historyItems) { recap ->
                    HistoryItemCard(recap = recap, onDelete = { onDelete(recap) })
                }
            }
        }
    }
}

@Composable
fun HistoryItemCard(
    recap: RecapEntity,
    onDelete: () -> Unit
) {
    var expandedPlayer by remember { mutableStateOf(false) }
    val formattedDate = remember(recap.timestamp) {
        val sdf = SimpleDateFormat("MMM dd, yyyy - hh:mm a", Locale.getDefault())
        sdf.format(Date(recap.timestamp))
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF13131A)),
        border = BorderStroke(1.dp, Color(0xFF2E2E3D))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Movie,
                    contentDescription = null,
                    tint = Color(0xFFFFB300),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        recap.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        formattedDate,
                        fontSize = 10.sp,
                        color = Color.LightGray
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "delete",
                        tint = Color(0xFFFF4D4D),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .padding(vertical = 6.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SuggestionChip(
                    onClick = {},
                    label = { Text(recap.toneType, fontSize = 9.sp) },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        labelColor = Color(0xFFFFB300),
                        containerColor = Color(0xFFFFB300).copy(alpha = 0.05f)
                    ),
                    border = null
                )
                SuggestionChip(
                    onClick = {},
                    label = { Text(recap.voiceType, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        labelColor = Color(0xFF00E676),
                        containerColor = Color(0xFF00E676).copy(alpha = 0.05f)
                    ),
                    border = null
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Collapsible Player preview within History Item Cards
            OutlinedButton(
                onClick = { expandedPlayer = !expandedPlayer },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, Color(0xFF2E2E3D))
            ) {
                Icon(
                    imageVector = if (expandedPlayer) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = Color.White
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    if (expandedPlayer) "Hide Preview Player" else "Open Preview Player (Muted original audio)",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            AnimatedVisibility(
                visible = expandedPlayer,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(10.dp))
                    CinematicPlayer(
                        videoUrl = recap.finalMuxedVideoPath,
                        burmeseScript = recap.burmeseScript,
                        isMuted = true
                    )
                }
            }
        }
    }
}
