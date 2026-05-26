package com.example.ui.viewmodel

import android.app.Application
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.database.LetterProgress
import com.example.data.database.NumberProgress
import com.example.data.database.UserProgress
import com.example.data.model.ArabicData
import com.example.data.model.ArabicLetter
import com.example.data.model.ArabicNumber
import com.example.data.repository.ProgressRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale

sealed class QuizType {
    object FindLetter : QuizType()
    object CountItems : QuizType()
    object MatchFirstLetter : QuizType()
}

data class QuizQuestion(
    val type: QuizType,
    val questionText: String,
    val spokenText: String,
    val options: List<String>,
    val correctAnswerIndex: Int,
    val letterHint: ArabicLetter? = null,
    val numberHint: ArabicNumber? = null,
    val animalCountEmoji: String = "",
    val animalCount: Int = 0
)

class KidsLearningViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = ProgressRepository(db.progressDao())

    // Observables from Database
    val userProgress: StateFlow<UserProgress> = repository.userProgress
        .map { it ?: UserProgress() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProgress())

    val letterProgressList: StateFlow<List<LetterProgress>> = repository.allLetters
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val numberProgressList: StateFlow<List<NumberProgress>> = repository.allNumbers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active UI Selection
    private val _currentTab = MutableStateFlow(0) // 0: Letters, 1: Numbers, 2: Quiz, 3: Tracing
    val currentTab: StateFlow<Int> = _currentTab.asStateFlow()

    private val _selectedLetter = MutableStateFlow<ArabicLetter?>(null)
    val selectedLetter: StateFlow<ArabicLetter?> = _selectedLetter.asStateFlow()

    private val _selectedNumber = MutableStateFlow<ArabicNumber?>(null)
    val selectedNumber: StateFlow<ArabicNumber?> = _selectedNumber.asStateFlow()

    // Tracing State
    private val _tracingLetter = MutableStateFlow<ArabicLetter?>(null)
    val tracingLetter: StateFlow<ArabicLetter?> = _tracingLetter.asStateFlow()

    private val _tracingNumber = MutableStateFlow<ArabicNumber?>(null)
    val tracingNumber: StateFlow<ArabicNumber?> = _tracingNumber.asStateFlow()

    // Active Quiz State
    private val _currentQuiz = MutableStateFlow<QuizQuestion?>(null)
    val currentQuiz: StateFlow<QuizQuestion?> = _currentQuiz.asStateFlow()

    private val _quizAnswerState = MutableStateFlow<Boolean?>(null) // null: uncompleted, true: correct, false: incorrect
    val quizAnswerState: StateFlow<Boolean?> = _quizAnswerState.asStateFlow()

    private val _balloonPoppedIndices = MutableStateFlow<Set<Int>>(emptySet())
    val balloonPoppedIndices: StateFlow<Set<Int>> = _balloonPoppedIndices.asStateFlow()

    // TTS voice support
    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    init {
        // Initialize User Progress on background thread
        viewModelScope.launch {
            repository.initializeUserIfNeeded()
        }

        // Initialize Native Arabic Text to Speech
        tts = TextToSpeech(application) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = tts?.setLanguage(Locale("ar"))
                if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                    isTtsReady = true
                    // Friendly greeting
                    speak("أهلاً بك يا بطل في روضة الحروف والأرقام! دعنا نتعلم ونلعب معاً!")
                }
            }
        }

        // Automatically create a Quiz
        generateNextQuiz()
    }

    fun selectTab(tab: Int) {
        _currentTab.value = tab
        if (tab == 2 && _currentQuiz.value == null) {
            generateNextQuiz()
        } else if (tab == 2) {
            _currentQuiz.value?.let { speak(it.spokenText) }
        }
    }

    fun selectLetter(letter: ArabicLetter?) {
        _selectedLetter.value = letter
        letter?.let {
            speak("${it.name}! ${it.letter}،تبدأ به كلمة ${it.exampleWord}")
            viewModelScope.launch {
                repository.incrementLetterClick(it.letter)
            }
        }
    }

    fun selectNumber(number: ArabicNumber?) {
        _selectedNumber.value = number
        number?.let {
            speak("${it.name}! الرقم ${it.arabicDigit}، ${it.value}")
            viewModelScope.launch {
                repository.incrementNumberClick(it.value)
            }
        }
    }

    fun startTracingLetter(letter: ArabicLetter) {
        _tracingLetter.value = letter
        _tracingNumber.value = null
        _currentTab.value = 3
        speak("دعنا نكتب حرف ${letter.name}")
    }

    fun startTracingNumber(number: ArabicNumber) {
        _tracingNumber.value = number
        _tracingLetter.value = null
        _currentTab.value = 3
        speak("دعنا نكتب رقم ${number.name}")
    }

    fun completeTracing() {
        speak("عمل رائع يا فنان! تلوينك ممتاز جداً!")
        viewModelScope.launch {
            repository.incrementStars(3) // 3 stars for tracing task
            _tracingLetter.value?.let {
                repository.recordLetterQuizCorrect(it.letter)
            }
            _tracingNumber.value?.let {
                repository.recordNumberQuizCorrect(it.value)
            }
            _tracingLetter.value = null
            _tracingNumber.value = null
            _currentTab.value = if (_tracingLetter.value != null) 0 else 1
        }
    }

    fun cancelTracing() {
        _tracingLetter.value = null
        _tracingNumber.value = null
        _currentTab.value = 0
    }

    fun speak(text: String) {
        if (isTtsReady) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "kids_speak_id")
        }
    }

    // Dynamic Quiz generator
    fun generateNextQuiz() {
        _quizAnswerState.value = null
        _balloonPoppedIndices.value = emptySet()

        val quizTypes = listOf(QuizType.FindLetter, QuizType.CountItems, QuizType.MatchFirstLetter)
        val selectedType = quizTypes.random()

        when (selectedType) {
            QuizType.FindLetter -> {
                val target = ArabicData.letters.random()
                val wrongOptions = ArabicData.letters.filter { it.letter != target.letter }.shuffled().take(3)
                val options = (wrongOptions + target).shuffled()
                val correctIndex = options.indexOf(target)

                _currentQuiz.value = QuizQuestion(
                    type = QuizType.FindLetter,
                    questionText = "أين هو حرف (${target.letter})؟",
                    spokenText = "أين هو حرف ${target.name}؟ ابحث عنه وقُم بفرقعة البالون السحري!",
                    options = options.map { it.letter },
                    correctAnswerIndex = correctIndex,
                    letterHint = target
                )
            }
            QuizType.CountItems -> {
                val targetNumber = ArabicData.numbers.random()
                val wrongOptions = ArabicData.numbers.filter { it.value != targetNumber.value }.shuffled().take(2)
                val optionsNumbers = (wrongOptions + targetNumber).shuffled()
                val correctIndex = optionsNumbers.indexOf(targetNumber)

                // Select a random fun emoji to let them count
                val funEmojis = listOf("🦁", "🦆", "🍎", "🚗", "⭐", "🐝", "🎈", "🐟", "🍓", "🌸", "🍔", "🦋")
                val selectedEmoji = funEmojis.random()

                _currentQuiz.value = QuizQuestion(
                    type = QuizType.CountItems,
                    questionText = "كم عدد الأشكال الكرتونية أمامك؟",
                    spokenText = "عدّ معي الأشكال اللطيفة في الصندوق واختَر الرقم الصحيح!",
                    options = optionsNumbers.map { it.arabicDigit },
                    correctAnswerIndex = correctIndex,
                    numberHint = targetNumber,
                    animalCountEmoji = selectedEmoji,
                    animalCount = targetNumber.value
                )
            }
            QuizType.MatchFirstLetter -> {
                val target = ArabicData.letters.random()
                // Make sure there is wide letters diversity
                val wrongOptions = ArabicData.letters.filter { it.letter != target.letter }.shuffled().take(3)
                val options = (wrongOptions + target).shuffled()
                val correctIndex = options.indexOf(target)

                _currentQuiz.value = QuizQuestion(
                    type = QuizType.MatchFirstLetter,
                    questionText = "ما هو الحرف الأول لصورة { ${target.emoji} ${target.exampleWord} } ؟",
                    spokenText = "ما هو الحرف الذي تبدأ به كلمة ${target.exampleWord}؟",
                    options = options.map { it.letter },
                    correctAnswerIndex = correctIndex,
                    letterHint = target
                )
            }
        }

        // Speak the question text immediately
        _currentQuiz.value?.let {
            speak(it.spokenText)
        }
    }

    fun submitQuizAnswer(chosenIndex: Int) {
        val quiz = _currentQuiz.value ?: return

        if (chosenIndex == quiz.correctAnswerIndex) {
            _quizAnswerState.value = true
            val successCheering = listOf(
                "أحسنت يا بطل! إجابة صحيحة ورائعة!",
                "ممتاز ومبدع جداً! فخور بك!",
                "ذكاء خارق! إجابة سريعة وصحيحة!",
                "عمل مدهش! كسبت خمسة نجوم ذهبية!"
            ).random()
            speak(successCheering)

            viewModelScope.launch {
                repository.incrementStars(5) // Awarding 5 stars!
                // Update achievements record in DB
                quiz.letterHint?.let {
                    repository.recordLetterQuizCorrect(it.letter)
                }
                quiz.numberHint?.let {
                    repository.recordNumberQuizCorrect(it.value)
                }

                // If high score
                val newStarsTotal = userProgress.value.starsCount + 5
                repository.updateHighScore(newStarsTotal)
            }
        } else {
            // Balloon pop or mistake
            _balloonPoppedIndices.value = _balloonPoppedIndices.value + chosenIndex
            _quizAnswerState.value = false
            val retryProtreptics = listOf(
                "حاول مرة أخرى برفق! أنت تستطيع!",
                "جرب بالونًا آخر، ستجده بالتأكيد!",
                "إجابة متقاربة، جرب ثانيةً يا ذكي!"
            ).random()
            speak(retryProtreptics)
        }
    }

    override fun onCleared() {
        super.onCleared()
        tts?.stop()
        tts?.shutdown()
    }
}
