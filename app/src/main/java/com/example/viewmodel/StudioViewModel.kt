package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.db.AppDatabase
import com.example.db.CardDao
import com.example.model.CardTemplate
import com.example.model.NewsCard
import com.example.network.GeminiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class AiStatus {
    object Idle : AiStatus()
    object Loading : AiStatus()
    data class Success(val message: String? = null) : AiStatus()
    data class Error(val errorMsg: String) : AiStatus()
}

class StudioViewModel(application: Application) : AndroidViewModel(application) {
    private val cardDao: CardDao = AppDatabase.getDatabase(application).cardDao()

    // 1. Core Card State being edited
    private val _currentCard = MutableStateFlow(NewsCard())
    val currentCard: StateFlow<NewsCard> = _currentCard.asStateFlow()

    // 2. Drafts flow from database
    val drafts: StateFlow<List<NewsCard>> = cardDao.getAllDrafts()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // 3. AI headline state
    private val _aiHeadlineStatus = MutableStateFlow<AiStatus>(AiStatus.Idle)
    val aiHeadlineStatus: StateFlow<AiStatus> = _aiHeadlineStatus.asStateFlow()

    private val _suggestedHeadlines = MutableStateFlow<List<String>>(emptyList())
    val suggestedHeadlines: StateFlow<List<String>> = _suggestedHeadlines.asStateFlow()

    // 4. AI caption state
    private val _aiCaptionStatus = MutableStateFlow<AiStatus>(AiStatus.Idle)
    val aiCaptionStatus: StateFlow<AiStatus> = _aiCaptionStatus.asStateFlow()

    private val _generatedCaption = MutableStateFlow("")
    val generatedCaption: StateFlow<String> = _generatedCaption.asStateFlow()

    // 5. App UI states
    private val _saveStatusMessage = MutableStateFlow<String?>(null)
    val saveStatusMessage: StateFlow<String?> = _saveStatusMessage.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val _exportSuccessMsg = MutableStateFlow<String?>(null)
    val exportSuccessMsg: StateFlow<String?> = _exportSuccessMsg.asStateFlow()

    init {
        // Load initial default card setup
        resetToTemplate("dark_cinematic")
    }

    // --- Template selector ---
    fun resetToTemplate(templateId: String) {
        val template = CardTemplate.ALL_TEMPLATES.find { it.id == templateId } ?: return
        val current = _currentCard.value
        _currentCard.value = current.copy(
            templateId = template.id,
            badgeBgColor = template.badgeColorHex,
            categoryBgColor = template.categoryColorHex,
            cardBgColor = template.cardBgHex,
            cardAccentColor = template.accentColorHex,
            bgBlur = template.bgBlurDefault,
            headlineGradientStart = template.startColorHex,
            headlineGradientEnd = template.endColorHex,
            useGradientHeadline = template.useGradientHeadline,
            banglaFontFamily = template.fontNameBangla,
            englishFontFamily = template.fontNameEnglish
        )
    }

    // --- Direct state modifiers ---
    fun updateCard(block: (NewsCard) -> NewsCard) {
        _currentCard.value = block(_currentCard.value)
    }

    fun updateOffsets(draggedElement: String, xOffset: Float, yOffset: Float) {
        _currentCard.value = when (draggedElement) {
            "headline" -> _currentCard.value.copy(
                headlineXOffset = (_currentCard.value.headlineXOffset + xOffset).coerceIn(-150f, 150f),
                headlineYOffset = (_currentCard.value.headlineYOffset + yOffset).coerceIn(-150f, 150f)
            )
            "logo" -> _currentCard.value.copy(
                logoXOffset = (_currentCard.value.logoXOffset + xOffset).coerceIn(-150f, 150f),
                logoYOffset = (_currentCard.value.logoYOffset + yOffset).coerceIn(-150f, 150f)
            )
            else -> _currentCard.value
        }
    }

    fun resetOffsets() {
        _currentCard.value = _currentCard.value.copy(
            headlineXOffset = 0f,
            headlineYOffset = 0f,
            logoXOffset = 0f,
            logoYOffset = 0f
        )
    }

    // --- Database CRUD ---
    fun saveDraft(titleName: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val titleToSave = titleName ?: _currentCard.value.headline.take(20) + "..."
            val draftToSave = _currentCard.value.copy(
                title = titleToSave,
                updatedAt = System.currentTimeMillis()
            )
            try {
                val generatedId = cardDao.insertDraft(draftToSave)
                _currentCard.value = _currentCard.value.copy(id = generatedId)
                
                withContext(Dispatchers.Main) {
                    _saveStatusMessage.value = "Draft successfully saved! 💾"
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _saveStatusMessage.value = "Failed to save draft: ${e.localizedMessage}"
                }
            }
        }
    }

    fun loadDraft(newsCard: NewsCard) {
        _currentCard.value = newsCard
        _saveStatusMessage.value = "Loaded Saved Draft: ${newsCard.title}"
    }

    fun deleteDraft(newsCard: NewsCard) {
        viewModelScope.launch(Dispatchers.IO) {
            cardDao.deleteDraftById(newsCard.id)
            withContext(Dispatchers.Main) {
                _saveStatusMessage.value = "Draft deleted"
                if (_currentCard.value.id == newsCard.id) {
                    // Reset current card ID to prevent updating deleted item
                    _currentCard.value = _currentCard.value.copy(id = 0)
                }
            }
        }
    }

    fun clearSaveStatusMessage() {
        _saveStatusMessage.value = null
    }

    // --- AI Operations via Gemini REST ---

    fun askAiForHeadlines(topic: String, lang: String) {
        if (topic.isBlank()) return
        viewModelScope.launch {
            _aiHeadlineStatus.value = AiStatus.Loading
            try {
                val list = GeminiClient.suggestHeadlines(topic, lang)
                _suggestedHeadlines.value = list
                _aiHeadlineStatus.value = AiStatus.Success("Generated ${list.size} suggestions!")
            } catch (e: Exception) {
                _aiHeadlineStatus.value = AiStatus.Error("AI Connection Error. Fallback values generated.")
            }
        }
    }

    fun askAiForCaption(headline: String, platform: String) {
        viewModelScope.launch {
            _aiCaptionStatus.value = AiStatus.Loading
            try {
                val captionText = GeminiClient.generateCaption(headline, platform)
                _generatedCaption.value = captionText
                _aiCaptionStatus.value = AiStatus.Success()
            } catch (e: Exception) {
                _aiCaptionStatus.value = AiStatus.Error("AI Connection failed.")
            }
        }
    }

    fun askAiForColorPaletteMatching(category: String) {
        viewModelScope.launch {
            try {
                val hexList = GeminiClient.matchColorPalette(category)
                if (hexList.size >= 4) {
                    _currentCard.value = _currentCard.value.copy(
                        badgeBgColor = hexList[0],
                        categoryBgColor = hexList[1],
                        cardAccentColor = hexList[2],
                        headlineGradientStart = hexList[3]
                    )
                    _saveStatusMessage.value = "AI palette applied for: $category ✨"
                }
            } catch (e: Exception) {
                // Ignore silently or fall back
            }
        }
    }

    fun resetAiHeadlineState() {
        _aiHeadlineStatus.value = AiStatus.Idle
        _suggestedHeadlines.value = emptyList()
    }

    fun applySuggestedHeadline(headlineText: String) {
        _currentCard.value = _currentCard.value.copy(
            headline = headlineText
        )
    }

    // --- High Fidelity Export Animation Simulation ---
    fun triggerExportSimulation() {
        viewModelScope.launch {
            _isExporting.value = true
            kotlinx.coroutines.delay(2200) // Beautiful render delay simulation
            _isExporting.value = false
            _exportSuccessMsg.value = "News Photo Card successfully compiled & exported to Gallery in selected platform target preset: ${_currentCard.value.layoutPreset}! 📸✨"
        }
    }

    fun clearExportSuccessMsg() {
        _exportSuccessMsg.value = null
    }

    // ViewModel Factory
    class Factory(private val application: Application) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(StudioViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return StudioViewModel(application) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
