package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.GeminiClient
import com.example.data.RecapDatabase
import com.example.data.RecapEntity
import com.example.data.RecapRepository
import com.example.model.TemplateDataProvider
import com.example.model.VideoTemplate
import com.example.utils.VideoMuxerHelper
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File

sealed interface TranslationState {
    object Idle : TranslationState
    object Translating : TranslationState
    data class Success(val script: String) : TranslationState
    data class Error(val message: String) : TranslationState
}

sealed interface MuxingState {
    object Idle : MuxingState
    data class Muxing(val progress: Float, val statusText: String) : MuxingState
    data class Success(val outputFile: File) : MuxingState
    data class Error(val message: String) : MuxingState
}

class RecapViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: RecapRepository

    init {
        val database = RecapDatabase.getDatabase(application)
        repository = RecapRepository(database.recapDao())
    }

    // List of history items from Room
    val historyItems: StateFlow<List<RecapEntity>> = repository.allRecaps
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Active workflow values
    private val _selectedTemplate = MutableStateFlow<VideoTemplate?>(TemplateDataProvider.templates.first())
    val selectedTemplate: StateFlow<VideoTemplate?> = _selectedTemplate.asStateFlow()

    private val _customVideoUri = MutableStateFlow<String?>(null)
    val customVideoUri: StateFlow<String?> = _customVideoUri.asStateFlow()

    private val _videoTitle = MutableStateFlow("Sci-Fi Odyssey (Sintel)")
    val videoTitle: StateFlow<String> = _videoTitle.asStateFlow()

    private val _originalVideoUrl = MutableStateFlow(TemplateDataProvider.templates.first().videoUrl)
    val originalVideoUrl: StateFlow<String> = _originalVideoUrl.asStateFlow()

    // Tone and Voiceover Voice customization parameters
    private val _selectedGenre = MutableStateFlow("Dramatic Short (ဒရာမာ)")
    val selectedGenre: StateFlow<String> = _selectedGenre.asStateFlow()

    private val _selectedVoice = MutableStateFlow("Golden Male Narrator (ရွှေရောင်အသံရှင်)")
    val selectedVoice: StateFlow<String> = _selectedVoice.asStateFlow()

    private val _narratorSpeed = MutableStateFlow(1.0f)
    val narratorSpeed: StateFlow<Float> = _narratorSpeed.asStateFlow()

    // Processing States
    private val _translationState = MutableStateFlow<TranslationState>(TranslationState.Idle)
    val translationState: StateFlow<TranslationState> = _translationState.asStateFlow()

    private val _muxingState = MutableStateFlow<MuxingState>(MuxingState.Idle)
    val muxingState: StateFlow<MuxingState> = _muxingState.asStateFlow()

    fun selectTemplate(template: VideoTemplate) {
        _selectedTemplate.value = template
        _customVideoUri.value = null
        _videoTitle.value = template.title
        _originalVideoUrl.value = template.videoUrl
        resetWorkflowStates()
    }

    fun selectCustomVideo(uri: String, fileName: String) {
        _customVideoUri.value = uri
        _selectedTemplate.value = null
        _videoTitle.value = fileName
        _originalVideoUrl.value = uri
        resetWorkflowStates()
    }

    fun changeGenre(genre: String) {
        _selectedGenre.value = genre
    }

    fun changeVoice(voice: String) {
        _selectedVoice.value = voice
    }

    fun changeSpeed(speed: Float) {
        _narratorSpeed.value = speed
    }

    private fun resetWorkflowStates() {
        _translationState.value = TranslationState.Idle
        _muxingState.value = MuxingState.Idle
    }

    /**
     * Translates video details to Burmese recap script using direct REST Gemini API
     */
    fun startTranslationWorkflow() {
        val currentTitle = _videoTitle.value
        val currentGenre = _selectedGenre.value
        val currentVoice = _selectedVoice.value
        
        val contextPrompt = if (_selectedTemplate.value != null) {
            _selectedTemplate.value!!.description
        } else {
            "A custom user uploaded video file. Translate and summarize this in Burmese like an action trailer voiceover."
        }

        _translationState.value = TranslationState.Translating
        
        viewModelScope.launch {
            try {
                val script = GeminiClient.generateBurmeseRecap(
                    videoTitle = currentTitle,
                    contextPrompt = contextPrompt,
                    genre = currentGenre,
                    tone = currentVoice
                )
                _translationState.value = TranslationState.Success(script)
            } catch (e: Exception) {
                Log.e("RecapViewModel", "Translation failed", e)
                _translationState.value = TranslationState.Error("Translation failed: ${e.message}")
            }
        }
    }

    /**
     * Mute original sound, apply vocal overlays, run MediaMuxer, and output combined MP4
     */
    fun startMuxingWorkflow() {
        val scriptState = _translationState.value
        if (scriptState !is TranslationState.Success) {
            _muxingState.value = MuxingState.Error("Please translate the video script to Burmese first.")
            return
        }

        val videoSource = _originalVideoUrl.value
        val burmeseScript = scriptState.script
        
        viewModelScope.launch {
            try {
                VideoMuxerHelper.muxVideoAndVoiceover(
                    context = getApplication(),
                    inputVideoUriStr = videoSource,
                    burmeseText = burmeseScript,
                    onProgress = { progress, statusText ->
                        _muxingState.value = MuxingState.Muxing(progress, statusText)
                    }
                ).let { generatedFile ->
                    _muxingState.value = MuxingState.Success(generatedFile)
                    
                    // Save successfully generated recap to local SQLite Room DB
                    saveToHistory(
                        title = _videoTitle.value,
                        burmeseScript = burmeseScript,
                        originalPath = videoSource,
                        muxedPath = generatedFile.absolutePath
                    )
                }
            } catch (e: Exception) {
                Log.e("RecapViewModel", "Muxing failed", e)
                _muxingState.value = MuxingState.Error("Muxing pipeline failed: ${e.message}")
            }
        }
    }

    private fun saveToHistory(
        title: String,
        burmeseScript: String,
        originalPath: String,
        muxedPath: String
    ) {
        viewModelScope.launch {
            try {
                val entity = RecapEntity(
                    title = title,
                    originalLanguage = _selectedTemplate.value?.originalLanguage ?: "English",
                    burmeseScript = burmeseScript,
                    voiceType = _selectedVoice.value,
                    toneType = _selectedGenre.value,
                    originalVideoPath = originalPath,
                    finalMuxedVideoPath = muxedPath
                )
                repository.insert(entity)
            } catch (e: Exception) {
                Log.e("RecapViewModel", "Error saving record to Room Database", e)
            }
        }
    }

    fun deleteHistoryItem(entity: RecapEntity) {
        viewModelScope.launch {
            try {
                repository.deleteById(entity.id)
                // Also attempt to delete the physical generated MP4 file if it exists
                val file = File(entity.finalMuxedVideoPath)
                if (file.exists()) {
                    file.delete()
                }
            } catch (e: Exception) {
                Log.e("RecapViewModel", "Error deleting record", e)
            }
        }
    }
}
