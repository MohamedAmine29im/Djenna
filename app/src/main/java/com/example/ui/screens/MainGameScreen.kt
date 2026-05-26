@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.example.ui.screens


import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ArabicData
import com.example.data.model.ArabicLetter
import com.example.data.model.ArabicNumber
import com.example.ui.viewmodel.KidsLearningViewModel
import com.example.ui.viewmodel.QuizType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

// Kid-friendly bright pastel color options
val PastelOrange = Color(0xFFFFB74D)
val PastelBlue = Color(0xFF64B5F6)
val PastelGreen = Color(0xFF81C784)
val PastelPink = Color(0xFFF06292)
val PastelPurple = Color(0xFFBA68C8)
val PastelYellow = Color(0xFFFFF176)
val ChalkboardBg = Color(0xFF263238)

val pastelColorsList = listOf(PastelOrange, PastelBlue, PastelGreen, PastelPink, PastelPurple, PastelYellow)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainGameScreen(
    viewModel: KidsLearningViewModel,
    modifier: Modifier = Modifier
) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val progress by viewModel.userProgress.collectAsStateWithLifecycle()
    val letterMasteries by viewModel.letterProgressList.collectAsStateWithLifecycle()
    val numberMasteries by viewModel.numberProgressList.collectAsStateWithLifecycle()

    val selectedLetter by viewModel.selectedLetter.collectAsStateWithLifecycle()
    val selectedNumber by viewModel.selectedNumber.collectAsStateWithLifecycle()

    val tracingLetter by viewModel.tracingLetter.collectAsStateWithLifecycle()
    val tracingNumber by viewModel.tracingNumber.collectAsStateWithLifecycle()

    val coroutineScope = rememberCoroutineScope()

    // Screen height/width responsive sizing
    val configuration = LocalConfiguration.current
    val isTablet = configuration.screenWidthDp >= 600

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("main_game_scaffold"),
        bottomBar = {
            if (currentTab != 3) { // Hide navigation in tracing mode
                KidsBottomNavigation(
                    selectedTab = currentTab,
                    onTabSelected = { viewModel.selectTab(it) }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFF0F4F9))
        ) {
            when (currentTab) {
                0 -> LettersGridTab(
                    progress = progress,
                    letters = ArabicData.letters,
                    masteries = letterMasteries.associateBy { it.letterChar },
                    onLetterClick = { viewModel.selectLetter(it) },
                    onQuizClick = { viewModel.selectTab(2) },
                    onDrawingClick = {
                        viewModel.startTracingLetter(ArabicData.letters[0])
                    },
                    onVoiceClick = {
                        viewModel.speak("أهلاً بك يا بطل! لنتعلم الحروف العربيّة الجميلة معاً، وبصوت واضح ونطق سليم!")
                    },
                    isTablet = isTablet
                )
                1 -> NumbersGridTab(
                    progress = progress,
                    numbers = ArabicData.numbers,
                    masteries = numberMasteries.associateBy { it.numberValue },
                    onNumberClick = { viewModel.selectNumber(it) },
                    onQuizClick = { viewModel.selectTab(2) },
                    onVoiceClick = {
                        viewModel.speak("رائع جداً! لندرس معاً الأرقام العربيّة ونتعلم العد معاً!")
                    },
                    isTablet = isTablet
                )
                2 -> QuizArenaTab(
                    viewModel = viewModel,
                    progress = progress,
                    isTablet = isTablet
                )
                3 -> TracingCanvasView(
                    letter = tracingLetter,
                    number = tracingNumber,
                    onSaveClick = { viewModel.completeTracing() },
                    onCancelClick = { viewModel.cancelTracing() }
                )
            }

            // Letter detail Popup Card
            selectedLetter?.let { letter ->
                LetterDetailDialog(
                    letter = letter,
                    isMastered = letterMasteries.any { it.letterChar == letter.letter && it.isMastered },
                    onDismiss = { viewModel.selectLetter(null) },
                    onSpeakClick = { viewModel.speak("${letter.name}! ${letter.letter}، تبدأ به كلمة ${letter.exampleWord}") },
                    onTraceClick = {
                        viewModel.selectLetter(null)
                        viewModel.startTracingLetter(letter)
                    }
                )
            }

            // Number detail Popup Card
            selectedNumber?.let { number ->
                NumberDetailDialog(
                    number = number,
                    isMastered = numberMasteries.any { it.numberValue == number.value && it.isMastered },
                    onDismiss = { viewModel.selectNumber(null) },
                    onSpeakClick = { viewModel.speak("${number.name}! الرقم ${number.arabicDigit}") },
                    onTraceClick = {
                        viewModel.selectNumber(null)
                        viewModel.startTracingNumber(number)
                    },
                    speakNumberCount = { currentCount ->
                        viewModel.speak(currentCount)
                    }
                )
            }
        }
    }
}

@Composable
fun AnimatedStarsBadge(starsCount: Int) {
    var previousStars by remember { mutableStateOf(starsCount) }
    val isIncreased = starsCount > previousStars

    val scale by animateFloatAsState(
        targetValue = if (isIncreased) 1.4f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessLow),
        finishedListener = { previousStars = starsCount }
    )

    Row(
        modifier = Modifier
            .scale(scale)
            .shadow(4.dp, RoundedCornerShape(20.dp))
            .background(Color(0xFFFFA000), RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("⭐", fontSize = 18.sp)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "$starsCount",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
    }
}

@Composable
fun KidsBottomNavigation(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    NavigationBar(
        modifier = Modifier
            .navigationBarsPadding()
            .shadow(12.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
        containerColor = Color.White
    ) {
        NavigationBarItem(
            icon = { Text("🔠", fontSize = 24.sp) },
            label = { Text("الحروف", fontWeight = FontWeight.Bold) },
            selected = selectedTab == 0,
            onClick = { onTabSelected(0) },
            modifier = Modifier.testTag("nav_letters_tab")
        )
        NavigationBarItem(
            icon = { Text("🔢", fontSize = 24.sp) },
            label = { Text("الأرقام", fontWeight = FontWeight.Bold) },
            selected = selectedTab == 1,
            onClick = { onTabSelected(1) },
            modifier = Modifier.testTag("nav_numbers_tab")
        )
        NavigationBarItem(
            icon = { Text("🎈", fontSize = 24.sp) },
            label = { Text("المسابقات", fontWeight = FontWeight.Bold) },
            selected = selectedTab == 2,
            onClick = { onTabSelected(2) },
            modifier = Modifier.testTag("nav_quiz_tab")
        )
    }
}

// ======================== TABS ========================

@Composable
fun BentoHeader(
    starsCount: Int,
    isTablet: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = "مرحباً بك، يا بطل! 👋",
                color = Color(0xFF44474E),
                fontSize = if (isTablet) 15.sp else 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "عالم الحروف والأرقام",
                color = Color(0xFF001D35),
                fontSize = if (isTablet) 28.sp else 24.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Stars Badge + Profile Mascot circle
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedStarsBadge(starsCount = starsCount)

            Box(
                modifier = Modifier
                    .size(if (isTablet) 56.dp else 48.dp)
                    .background(Color(0xFFD3E4FF), CircleShape)
                    .border(3.dp, Color.White, CircleShape)
                    .shadow(2.dp, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("🦁", fontSize = if (isTablet) 28.sp else 23.sp)
            }
        }
    }
}

@Composable
fun BentoDashboard(
    starsCount: Int,
    onQuizClick: () -> Unit,
    onDrawingClick: () -> Unit,
    onVoiceClick: () -> Unit,
    isTablet: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Large Row Hero Bento Card in Indigo/Blue -> `#D3E4FF`
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(2.dp, RoundedCornerShape(28.dp))
                .clickable { onVoiceClick() },
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFD3E4FF))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .background(Color.White, RoundedCornerShape(16.dp))
                            .shadow(2.dp, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🚀", fontSize = 22.sp)
                    }
                    Box(
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "المستوى السحري 5",
                            color = Color(0xFF004A77),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "رحلة الحروف المفقودة ✨",
                    color = Color(0xFF001D35),
                    fontSize = if (isTablet) 23.sp else 19.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "تعلم بطريقة تفاعلية ممتعة واكسب جوائز ونجوم بالفرقعة والتلوين السحري!",
                    color = Color(0xFF004A77),
                    fontSize = if (isTablet) 14.sp else 12.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        // Two rows of flexible Bento Cards matching the pastel colors palette
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card 1: تحدي الأرقام (Pink/Red `#F2B8B5`)
            BentoSmallCard(
                title = "تحدي الأرقام",
                subtext = "عدّ وفرقع للمرح",
                icon = "1️⃣",
                bgColor = Color(0xFFF2B8B5),
                textColor = Color(0xFF370B0B),
                modifier = Modifier.weight(1f),
                onClick = onQuizClick
            )

            // Card 2: لوحة الرسم (Blue `#C2E7FF`)
            BentoSmallCard(
                title = "لوحة الرسم",
                subtext = "اكتب بيدك ولون",
                icon = "🎨",
                bgColor = Color(0xFFC2E7FF),
                textColor = Color(0xFF001D35),
                modifier = Modifier.weight(1f),
                onClick = onDrawingClick
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card 3: أصوات الحيوانات (Green `#D0F4E0`)
            BentoSmallCard(
                title = "أصوات الحيوانات",
                subtext = "الحرف مع الكلمات",
                icon = "🦁",
                bgColor = Color(0xFFD0F4E0),
                textColor = Color(0xFF072714),
                modifier = Modifier.weight(1f),
                onClick = onVoiceClick
            )

            // Card 4: صندوق الجوائز (Yellow `#FFD966`)
            BentoSmallCard(
                title = "صندوق الجوائز",
                subtext = "$starsCount نجمة مكتسبة",
                icon = "🏆",
                bgColor = Color(0xFFFFD966),
                textColor = Color(0xFF3A2D00),
                modifier = Modifier.weight(1f),
                onClick = onVoiceClick
            )
        }
    }
}

@Composable
fun BentoSmallCard(
    title: String,
    subtext: String,
    icon: String,
    bgColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .aspectRatio(1.25f)
            .shadow(2.dp, RoundedCornerShape(26.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Color.White.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = icon, fontSize = 20.sp)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                color = textColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtext,
                color = textColor.copy(alpha = 0.7f),
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 1.dp)
            )
        }
    }
}

@Composable
fun LettersGridTab(
    progress: com.example.data.database.UserProgress,
    letters: List<ArabicLetter>,
    masteries: Map<String, com.example.data.database.LetterProgress>,
    onLetterClick: (ArabicLetter) -> Unit,
    onQuizClick: () -> Unit,
    onDrawingClick: () -> Unit,
    onVoiceClick: () -> Unit,
    isTablet: Boolean
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = if (isTablet) 90.dp else 75.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Header
        item(span = { GridItemSpan(maxLineSpan) }) {
            BentoHeader(starsCount = progress.starsCount, isTablet = isTablet)
        }

        // Bento Dashboard
        item(span = { GridItemSpan(maxLineSpan) }) {
            BentoDashboard(
                starsCount = progress.starsCount,
                onQuizClick = onQuizClick,
                onDrawingClick = onDrawingClick,
                onVoiceClick = onVoiceClick,
                isTablet = isTablet
            )
        }

        // Section Title
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)) {
                Text(
                    text = "الحروف الهجائية التفاعلية 🔠",
                    color = Color(0xFF001D35),
                    fontSize = if (isTablet) 20.sp else 16.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "اختر الحرف لتبدأ التدريب ونطق الكلمات وحل ألغاز الذكاء!",
                    color = Color(0xFF44474E),
                    fontSize = if (isTablet) 12.sp else 11.sp,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Items
        items(letters) { item ->
            val mastered = masteries[item.letter]?.isMastered == true
            val colorIndex = item.letter.hashCode().coerceAtLeast(0) % pastelColorsList.size
            val paintColor = pastelColorsList[colorIndex]

            LetterCard(
                item = item,
                bgColor = paintColor,
                isMastered = mastered,
                onClick = { onLetterClick(item) }
            )
        }
    }
}

@Composable
fun LetterCard(
    item: ArabicLetter,
    bgColor: Color,
    isMastered: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .aspectRatio(1f)
            .shadow(2.dp, RoundedCornerShape(26.dp))
            .clickable(onClick = onClick)
            .testTag("letter_card_${item.letter}"),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = item.letter,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.DarkGray
                )
                Text(
                    text = item.name,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.DarkGray.copy(alpha = 0.8f)
                )
            }
            if (isMastered) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(20.dp)
                        .background(Color(0xFFFFA000), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("⭐", fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
fun NumbersGridTab(
    progress: com.example.data.database.UserProgress,
    numbers: List<ArabicNumber>,
    masteries: Map<Int, com.example.data.database.NumberProgress>,
    onNumberClick: (ArabicNumber) -> Unit,
    onQuizClick: () -> Unit,
    onVoiceClick: () -> Unit,
    isTablet: Boolean
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = if (isTablet) 110.dp else 95.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Header
        item(span = { GridItemSpan(maxLineSpan) }) {
            BentoHeader(starsCount = progress.starsCount, isTablet = isTablet)
        }

        // Compact Hero Bento representing Numbers learning
        item(span = { GridItemSpan(maxLineSpan) }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(2.dp, RoundedCornerShape(28.dp))
                    .clickable { onQuizClick() },
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF2B8B5)) // Pastel red/bento red
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "لعبة عد الأرقام والألعاب 🔢",
                            color = Color(0xFF370B0B),
                            fontSize = if (isTablet) 20.sp else 16.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "اضغط على أي رقم لتتعلم العد بفرقعة الأشكال والأصوات السحرية!",
                            color = Color(0xFF370B0B).copy(alpha = 0.8f),
                            fontSize = if (isTablet) 13.sp else 11.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .background(Color.White, RoundedCornerShape(16.dp))
                            .shadow(1.dp, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🎲", fontSize = 24.sp)
                    }
                }
            }
        }

        // Section Title for Numbers
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)) {
                Text(
                    text = "الأرقام وأشكالها الكرتونية 🔟",
                    color = Color(0xFF001D35),
                    fontSize = if (isTablet) 20.sp else 16.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Numbers grid
        items(numbers) { item ->
            val mastered = masteries[item.value]?.isMastered == true
            val colorIndex = item.value % pastelColorsList.size
            val paintColor = pastelColorsList[colorIndex]

            NumberCard(
                item = item,
                bgColor = paintColor,
                isMastered = mastered,
                onClick = { onNumberClick(item) }
            )
        }
    }
}

@Composable
fun NumberCard(
    item: ArabicNumber,
    bgColor: Color,
    isMastered: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .aspectRatio(1f)
            .shadow(2.dp, RoundedCornerShape(26.dp))
            .clickable(onClick = onClick)
            .testTag("number_card_${item.value}"),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor)
    ) {
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.arabicDigit,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.DarkGray
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "(${item.value})",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.DarkGray.copy(alpha = 0.6f)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.DarkGray
                )
            }
            if (isMastered) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(20.dp)
                        .background(Color(0xFFFFA000), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("⭐", fontSize = 11.sp)
                }
            }
        }
    }
}

// ======================== DIALOGS ========================

@Composable
fun LetterDetailDialog(
    letter: ArabicLetter,
    isMastered: Boolean,
    onDismiss: () -> Unit,
    onSpeakClick: () -> Unit,
    onTraceClick: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .shadow(16.dp, RoundedCornerShape(28.dp))
                .border(4.dp, PastelOrange, RoundedCornerShape(28.dp)),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "اغلاق")
                    }
                    if (isMastered) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("متقن!", color = Color(0xFFC49000), fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("⭐", fontSize = 16.sp)
                        }
                    }
                }

                // Large Arabic Font Representation
                Box(
                    modifier = Modifier
                        .size(130.dp)
                        .background(PastelOrange.copy(alpha = 0.2f), CircleShape)
                        .clip(CircleShape)
                        .clickable { onSpeakClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = letter.letter,
                        fontSize = 80.sp,
                        fontWeight = FontWeight.Black,
                        color = PastelOrange.darken(0.3f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "الحرف: ${letter.name}",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.DarkGray
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Fun example card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(2.dp, RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = PastelBlue.copy(alpha = 0.1f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = letter.emoji,
                            fontSize = 50.sp
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = letter.exampleWord,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.DarkGray
                            )
                            Text(
                                text = "يبدأ بـحرف ${letter.letter}",
                                fontSize = 14.sp,
                                color = Color.Gray
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Action Buttons to trace
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onSpeakClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PastelBlue)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "استمع")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("استمع 🔊", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }

                    Button(
                        onClick = onTraceClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("dialog_trace_letter_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = PastelGreen)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Edit, contentDescription = "اكتب")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("اكتب ولون 🖍️", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NumberDetailDialog(
    number: ArabicNumber,
    isMastered: Boolean,
    onDismiss: () -> Unit,
    onSpeakClick: () -> Unit,
    onTraceClick: () -> Unit,
    speakNumberCount: (String) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .shadow(16.dp, RoundedCornerShape(28.dp))
                .border(4.dp, PastelGreen, RoundedCornerShape(28.dp)),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "اغلاق")
                    }
                    if (isMastered) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("متقن!", color = Color(0xFFC49000), fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("⭐", fontSize = 16.sp)
                        }
                    }
                }

                // Digits
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.clickable { onSpeakClick() }
                ) {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .background(PastelGreen.copy(alpha = 0.2f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = number.arabicDigit,
                            fontSize = 62.sp,
                            fontWeight = FontWeight.Black,
                            color = PastelGreen.darken(0.3f)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "=",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.LightGray
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .background(PastelBlue.copy(alpha = 0.15f), RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = number.englishDigit,
                            fontSize = 50.sp,
                            fontWeight = FontWeight.Black,
                            color = PastelBlue.darken(0.3f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "الرقم: ${number.name}",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.DarkGray
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "عدّ معي والمس الأشكال الكرتونية! 👇",
                    fontSize = 13.sp,
                    color = Color.Gray
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Responsive Emojis box for counting
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PastelYellow.copy(alpha = 0.15f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalArrangement = Arrangement.Center,
                        maxItemsInEachRow = 5
                    ) {
                        repeat(number.value) { itemIdx ->
                            var itemScale by remember { mutableStateOf(1.0f) }
                            val animatedScale by animateFloatAsState(
                                targetValue = itemScale,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioHighBouncy),
                                label = "number_particle_scale"
                            )

                            LaunchedEffect(itemScale) {
                                if (itemScale > 1.0f) {
                                    delay(400)
                                    itemScale = 1.0f
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .padding(4.dp)
                                    .scale(animatedScale)
                                    .clickable {
                                        itemScale = 1.4f
                                        val countInArabic = when (itemIdx + 1) {
                                            1 -> "واحد"
                                            2 -> "اِثْنَان"
                                            3 -> "ثَلَاثَة"
                                            4 -> "أَرْبَعَة"
                                            5 -> "خَمْسَة"
                                            6 -> "سِتَّة"
                                            7 -> "سَبْعَة"
                                            8 -> "ثَمَانِيَة"
                                            9 -> "تِسْعَة"
                                            10 -> "عَشَرَة"
                                            else -> "${itemIdx + 1}"
                                        }
                                        speakNumberCount(countInArabic)
                                    }
                            ) {
                                Text(
                                    text = number.emoji,
                                    fontSize = if (number.value > 5) 30.sp else 42.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onSpeakClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PastelBlue)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "استمع")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("استمع 🔊", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }

                    Button(
                        onClick = onTraceClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("dialog_trace_number_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = PastelGreen)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Edit, contentDescription = "اكتب")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("اكتب ولون 🖍️", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }
}

// Extension to darken colors
fun Color.darken(factor: Float): Color {
    return Color(
        red = this.red * (1f - factor),
        green = this.green * (1f - factor),
        blue = this.blue * (1f - factor),
        alpha = this.alpha
    )
}

// ======================== TRACING BLACKBOARD ========================

data class LineStroke(
    val points: List<Offset>,
    val color: Color,
    val width: Float
)

@Composable
fun TracingCanvasView(
    letter: ArabicLetter?,
    number: ArabicNumber?,
    onSaveClick: () -> Unit,
    onCancelClick: () -> Unit
) {
    var strokes = remember { mutableStateListOf<LineStroke>() }
    var currentPoints = remember { mutableStateOf<List<Offset>>(emptyList()) }

    var selectedColor by remember { mutableStateOf(Color.Red) }
    var selectedWidth by remember { mutableFloatStateOf(14f) }

    val colors = listOf(Color.Red, Color.Green, Color.Blue, Color.Yellow, Color.Magenta, Color.White)

    val guidanceText = if (letter != null) letter.letter else number?.arabicDigit ?: ""

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Upper Status
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onCancelClick,
                colors = ButtonDefaults.buttonColors(containerColor = Color.LightGray)
            ) {
                Text("تراجع ↩️", color = Color.White)
            }

            Text(
                text = "قُم بتتبع الخط الرمادي المُنقّط بدقّة 🎨",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.DarkGray
            )

            Button(
                onClick = onSaveClick,
                colors = ButtonDefaults.buttonColors(containerColor = PastelGreen),
                modifier = Modifier.testTag("tracing_save_button")
            ) {
                Text("حفظ وربح نجوم ⭐", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Active Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(ChalkboardBg)
                .border(6.dp, Color.Gray, RoundedCornerShape(24.dp))
                .testTag("drawing_board_canvas")
        ) {
            val density = LocalDensity.current

            // Guidance letter in background
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = guidanceText,
                    fontSize = 240.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White.copy(alpha = 0.08f), // faint guidance
                    textAlign = TextAlign.Center
                )
            }

            // Finger drawing interaction
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(selectedColor, selectedWidth) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                currentPoints.value = listOf(offset)
                            },
                            onDrag = { change, _ ->
                                currentPoints.value = currentPoints.value + change.position
                            },
                            onDragEnd = {
                                if (currentPoints.value.isNotEmpty()) {
                                    strokes.add(
                                        LineStroke(
                                            points = currentPoints.value,
                                            color = selectedColor,
                                            width = selectedWidth
                                        )
                                    )
                                    currentPoints.value = emptyList()
                                }
                            }
                        )
                    }
            ) {
                // Draw historic strokes
                strokes.forEach { stroke ->
                    val path = Path().apply {
                        if (stroke.points.isNotEmpty()) {
                            moveTo(stroke.points.first().x, stroke.points.first().y)
                            for (i in 1 until stroke.points.size) {
                                lineTo(stroke.points[i].x, stroke.points[i].y)
                            }
                        }
                    }
                    drawPath(
                        path = path,
                        color = stroke.color,
                        style = Stroke(width = stroke.width, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                // Draw active stroke
                val activePoints = currentPoints.value
                if (activePoints.isNotEmpty()) {
                    val path = Path().apply {
                        moveTo(activePoints.first().x, activePoints.first().y)
                        for (i in 1 until activePoints.size) {
                            lineTo(activePoints[i].x, activePoints[i].y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = selectedColor,
                        style = Stroke(width = selectedWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Tool controls: Pen color, width, eraser, clear
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Colors list
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                colors.forEach { color ->
                    val isPicked = selectedColor == color
                    Box(
                        modifier = Modifier
                            .size(if (isPicked) 34.dp else 28.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (isPicked) 3.dp else 1.dp,
                                color = if (isPicked) Color.LightGray else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable { selectedColor = color }
                    )
                }
            }

            // Eraser & Clear ALL
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { selectedColor = ChalkboardBg }, // Erasing is painting with background color
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedColor == ChalkboardBg) Color.Yellow else Color.DarkGray
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(text = "ممحاة 🧽", color = if (selectedColor == ChalkboardBg) Color.Black else Color.White)
                }

                Button(
                    onClick = { strokes.clear() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("tracing_clear_button")
                ) {
                    Text(text = "مسح السبورة 🧹", color = Color.White)
                }
            }
        }
    }
}

// ======================== QUIZ ARENA ========================

@Composable
fun QuizArenaTab(
    viewModel: KidsLearningViewModel,
    progress: com.example.data.database.UserProgress,
    isTablet: Boolean
) {
    val quiz by viewModel.currentQuiz.collectAsStateWithLifecycle()
    val answerState by viewModel.quizAnswerState.collectAsStateWithLifecycle()
    val poppedSet by viewModel.balloonPoppedIndices.collectAsStateWithLifecycle()

    var showStarsCelebration by remember { mutableStateOf(false) }

    LaunchedEffect(answerState) {
        if (answerState == true) {
            showStarsCelebration = true
            delay(1500)
            showStarsCelebration = false
            viewModel.generateNextQuiz()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Unify with Bento Header
            BentoHeader(starsCount = progress.starsCount, isTablet = isTablet)

            quiz?.let { currentQuestion ->
                // Quest Title Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(2.dp, RoundedCornerShape(26.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(26.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "مسابقة التحدي والذكاء 🧠",
                            color = PastelOrange.darken(0.3f),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = currentQuestion.questionText,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.DarkGray,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Dynamic Visual Clue depending on Type
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when (currentQuestion.type) {
                        QuizType.FindLetter -> {
                            // Find Letter UI
                            FindBetterBalloonsArea(
                                options = currentQuestion.options,
                                poppedSet = poppedSet,
                                onOptionSelected = { viewModel.submitQuizAnswer(it) }
                            )
                        }
                        QuizType.CountItems -> {
                            // Count Items UI
                            CountItemsBasket(
                                count = currentQuestion.animalCount,
                                emoji = currentQuestion.animalCountEmoji,
                                options = currentQuestion.options,
                                onOptionSelected = { viewModel.submitQuizAnswer(it) }
                            )
                        }
                        QuizType.MatchFirstLetter -> {
                            // Match letters UI
                            MatchLetterVisuals(
                                letterHint = currentQuestion.letterHint,
                                options = currentQuestion.options,
                                onOptionSelected = { viewModel.submitQuizAnswer(it) }
                            )
                        }
                    }
                }

                // Voice Guide helper button
                Button(
                    onClick = { viewModel.speak(currentQuestion.spokenText) },
                    colors = ButtonDefaults.buttonColors(containerColor = PastelBlue.copy(alpha = 0.8f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🔊 اسمع السؤال مرة أخرى", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(80.dp)) // Avoid navigation cutoff
            } ?: Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        // Particle floating golden stars celebration
        if (showStarsCelebration) {
            ConfettiGoldenStars()
        }
    }
}

@Composable
fun FindBetterBalloonsArea(
    options: List<String>,
    poppedSet: Set<Int>,
    onOptionSelected: (Int) -> Unit
) {
    // 4 Balloons layout floating
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            repeat(2) { rowId ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    repeat(2) { colId ->
                        val index = rowId * 2 + colId
                        if (index < options.size) {
                            val candidate = options[index]
                            val isPopped = poppedSet.contains(index)

                            // Animated Balloon
                            val scale by animateFloatAsState(
                                targetValue = if (isPopped) 0.0f else 1.0f,
                                animationSpec = spring()
                            )

                            val color = pastelColorsList[index % pastelColorsList.size]

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.85f)
                                    .scale(scale)
                                    .shadow(4.dp, RoundedCornerShape(topStart = 45.dp, topEnd = 45.dp, bottomStart = 45.dp, bottomEnd = 6.dp))
                                    .background(color, RoundedCornerShape(topStart = 45.dp, topEnd = 45.dp, bottomStart = 45.dp, bottomEnd = 6.dp))
                                    .clip(RoundedCornerShape(topStart = 45.dp, topEnd = 45.dp, bottomStart = 45.dp, bottomEnd = 6.dp))
                                    .clickable { onOptionSelected(index) }
                                    .testTag("quiz_balloon_$index"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = candidate,
                                    fontSize = 46.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CountItemsBasket(
    count: Int,
    emoji: String,
    options: List<String>,
    onOptionSelected: (Int) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Items Display panel
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(3.dp, Color(0xFF8D6E63), RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5)),
            shape = RoundedCornerShape(16.dp)
        ) {
            FlowRow(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalArrangement = Arrangement.Center,
                maxItemsInEachRow = 5
            ) {
                repeat(count) {
                    Text(
                        text = emoji,
                        fontSize = if (count > 5) 32.sp else 46.sp,
                        modifier = Modifier.padding(4.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Options
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            options.forEachIndexed { index, option ->
                val color = pastelColorsList[index % pastelColorsList.size]
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp)
                        .shadow(4.dp, RoundedCornerShape(16.dp))
                        .background(color, RoundedCornerShape(16.dp))
                        .clickable { onOptionSelected(index) }
                        .testTag("quiz_option_count_$index"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.DarkGray
                    )
                }
            }
        }
    }
}

@Composable
fun MatchLetterVisuals(
    letterHint: ArabicLetter?,
    options: List<String>,
    onOptionSelected: (Int) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        letterHint?.let { target ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(8.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = target.emoji,
                        fontSize = 76.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = target.exampleWord,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.DarkGray
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Candidate balloon cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                options.forEachIndexed { index, option ->
                    val color = pastelColorsList[index % pastelColorsList.size]
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .shadow(4.dp, RoundedCornerShape(18.dp))
                            .background(color, RoundedCornerShape(18.dp))
                            .clickable { onOptionSelected(index) }
                            .testTag("quiz_option_match_$index"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.DarkGray
                        )
                    }
                }
            }
        }
    }
}

// Sparkly floating falling/rising stars particle animation in Canvas
@Composable
fun ConfettiGoldenStars() {
    val particlesCount = 20
    val infiniteTransition = rememberInfiniteTransition()

    val offsets = remember {
        List(particlesCount) {
            Offset(
                x = Random.nextFloat(),
                y = Random.nextFloat()
            )
        }
    }

    val animatedProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        for (i in 0 until particlesCount) {
            val startOffset = offsets[i]
            val x = startOffset.x * width
            val initialY = startOffset.y * height
            val currentY = (initialY + (animatedProgress * height)) % height

            // Draw beautiful shiny star
            val path = Path().apply {
                val outerRadius = 16f
                val innerRadius = 7f
                val centerX = x
                val centerY = currentY
                var angle = 0.0
                val angleIncrement = Math.PI / 5

                moveTo(
                    (centerX + outerRadius * Math.cos(angle)).toFloat(),
                    (centerY + outerRadius * Math.sin(angle)).toFloat()
                )

                for (j in 0 until 10) {
                    val r = if (j % 2 == 0) innerRadius else outerRadius
                    angle += angleIncrement
                    lineTo(
                        (centerX + r * Math.cos(angle)).toFloat(),
                        (centerY + r * Math.sin(angle)).toFloat()
                    )
                }
                close()
            }
            drawPath(path = path, color = Color(0xFFFFD54F))
        }
    }
}
