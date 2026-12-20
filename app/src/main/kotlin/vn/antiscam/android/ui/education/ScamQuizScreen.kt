package vn.antiscam.android.ui.education

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import vn.antiscam.android.alert.VoiceAlertPlayer
import vn.antiscam.android.education.QuizSpeechBuilder
import vn.antiscam.android.education.ScamEducationRepository
import vn.antiscam.android.education.ScamQuizScenario
import vn.antiscam.android.ui.theme.CautionOnSurface
import vn.antiscam.android.ui.theme.CautionSurface
import vn.antiscam.android.ui.theme.CriticalOnRed
import vn.antiscam.android.ui.theme.CriticalRed
import vn.antiscam.android.ui.theme.SafeOnSurface
import vn.antiscam.android.ui.theme.SafeSurface
import vn.antiscam.core.data.preferences.SecurityPreferencesDataStore
import vn.antiscam.core.data.preferences.SecuritySettings

@Composable
fun ScamQuizScreen(
    repository: ScamEducationRepository,
    preferencesDataStore: SecurityPreferencesDataStore,
    settings: SecuritySettings,
    onOpenSafetyGuide: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scenarios = remember { repository.getScenarios() }
    val voicePlayer = remember { VoiceAlertPlayer(context) }

    DisposableEffect(Unit) {
        onDispose { voicePlayer.release() }
    }

    var currentIndex by remember {
        val firstUnanswered = scenarios.indexOfFirst { it.id !in settings.quizCompletedIds }
        mutableIntStateOf(if (firstUnanswered >= 0) firstUnanswered else 0)
    }
    var selectedIsScam by remember { mutableStateOf<Boolean?>(null) }
    var showSummary by remember { mutableStateOf(false) }

    val total = scenarios.size
    val currentScenario = scenarios.getOrNull(currentIndex)

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        voicePlayer.stop()
                        onBack()
                    },
                    modifier = Modifier.height(52.dp)
                ) {
                    Text("← Về nhà", style = MaterialTheme.typography.bodyLarge)
                }
                Text(
                    text = "Luyện Nhận Diện",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            QuizProgressCard(
                completedCount = settings.quizCompletedIds.size,
                correctCount = settings.quizCorrectIds.size,
                bestScore = settings.quizBestScore,
                total = total,
                onOpenSafetyGuide = {
                    voicePlayer.stop()
                    onOpenSafetyGuide()
                },
                onRestart = {
                    voicePlayer.stop()
                    scope.launch { preferencesDataStore.resetQuizProgress() }
                    currentIndex = 0
                    selectedIsScam = null
                    showSummary = false
                }
            )

            if (showSummary || currentScenario == null) {
                QuizSummaryCard(
                    correctCount = settings.quizCorrectIds.size,
                    bestScore = settings.quizBestScore,
                    total = total,
                    onPracticeAgain = {
                        voicePlayer.stop()
                        scope.launch { preferencesDataStore.resetQuizProgress() }
                        currentIndex = 0
                        selectedIsScam = null
                        showSummary = false
                    },
                    onBackHome = {
                        voicePlayer.stop()
                        onBack()
                    }
                )
            } else {
                Text(
                    text = "Câu ${currentIndex + 1} / $total — ${currentScenario.category.labelVi}",
                    style = MaterialTheme.typography.titleMedium
                )

                SimulatedMessageCard(
                    scenario = currentScenario,
                    revealHighlights = selectedIsScam != null
                )

                OutlinedButton(
                    onClick = {
                        val speech = if (selectedIsScam == null) {
                            QuizSpeechBuilder.buildQuestionSpeech(
                                currentScenario,
                                currentIndex,
                                total
                            )
                        } else {
                            QuizSpeechBuilder.buildFeedbackSpeech(
                                currentScenario,
                                selectedIsScam == true
                            )
                        }
                        voicePlayer.speak(speech)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    val label = if (selectedIsScam == null) {
                        "🔊 NGHE ĐỌC CÂU HỎI"
                    } else {
                        "🔊 NGHE ĐỌC GIẢI THÍCH"
                    }
                    Text(label, style = MaterialTheme.typography.labelLarge)
                }

                val answer = selectedIsScam
                if (answer == null) {
                    Button(
                        onClick = {
                            selectedIsScam = true
                            val isCorrect = currentScenario.isScam
                            scope.launch {
                                preferencesDataStore.recordQuizAnswer(
                                    currentScenario.id,
                                    isCorrect
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CriticalRed,
                            contentColor = CriticalOnRed
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                    ) {
                        Text(
                            text = "🚨 ĐÂY LÀ LỪA ĐẢO",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Button(
                        onClick = {
                            selectedIsScam = false
                            val isCorrect = !currentScenario.isScam
                            scope.launch {
                                preferencesDataStore.recordQuizAnswer(
                                    currentScenario.id,
                                    isCorrect
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SafeOnSurface,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                    ) {
                        Text(
                            text = "✅ ĐÂY LÀ TIN THẬT",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                } else {
                    QuizFeedbackCard(
                        scenario = currentScenario,
                        userSelectedScam = answer
                    )

                    Button(
                        onClick = {
                            voicePlayer.stop()
                            selectedIsScam = null
                            if (currentIndex + 1 < total) {
                                currentIndex++
                            } else {
                                showSummary = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                    ) {
                        val nextText = if (currentIndex + 1 < total) {
                            "CÂU TIẾP THEO →"
                        } else {
                            "XEM TỔNG KẾT →"
                        }
                        Text(nextText, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizProgressCard(
    completedCount: Int,
    correctCount: Int,
    bestScore: Int,
    total: Int,
    onOpenSafetyGuide: () -> Unit,
    onRestart: () -> Unit
) {
    val progress = if (total > 0) completedCount.toFloat() / total.toFloat() else 0f
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Đã làm: $completedCount/$total  •  Đúng: $correctCount",
                    style = MaterialTheme.typography.bodyLarge
                )
                OutlinedButton(
                    onClick = onRestart,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Làm lại")
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Kỷ lục cao nhất: $bestScore / $total câu đúng (lưu trên máy)",
                style = MaterialTheme.typography.bodyMedium
            )
            OutlinedButton(
                onClick = onOpenSafetyGuide,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("📖 Xem Cẩm nang mẹo an toàn")
            }
        }
    }
}

@Composable
private fun SimulatedMessageCard(scenario: ScamQuizScenario, revealHighlights: Boolean) {
    val isZalo = scenario.channel.equals("Zalo", ignoreCase = true)
    val badgeBg = if (isZalo) Color(0xFF0068FF) else SafeOnSurface

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = badgeBg,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = scenario.channel.uppercase(),
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = scenario.timestamp,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Text(
                text = "Người gửi: ${scenario.senderName}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            val messageAnnotated = buildHighlightedMessage(
                text = scenario.messageText,
                highlights = if (revealHighlights) scenario.suspiciousHighlights else emptyList(),
                isScam = scenario.isScam
            )
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = messageAnnotated,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

private fun buildHighlightedMessage(
    text: String,
    highlights: List<String>,
    isScam: Boolean
): AnnotatedString = buildAnnotatedString {
    append(text)
    val bgColor = if (isScam) Color(0xFFFFD6D6) else Color(0xFFD8F5E0)
    val fgColor = if (isScam) Color(0xFF8C0000) else Color(0xFF0A5C2B)
    for (phrase in highlights) {
        if (phrase.isBlank()) continue
        var startIndex = text.indexOf(phrase, ignoreCase = false)
        while (startIndex >= 0) {
            addStyle(
                style = SpanStyle(
                    background = bgColor,
                    color = fgColor,
                    fontWeight = FontWeight.Bold
                ),
                start = startIndex,
                end = startIndex + phrase.length
            )
            startIndex = text.indexOf(phrase, startIndex + phrase.length, ignoreCase = false)
        }
    }
}

@Composable
private fun QuizFeedbackCard(scenario: ScamQuizScenario, userSelectedScam: Boolean) {
    val isCorrect = userSelectedScam == scenario.isScam
    val container = if (isCorrect) SafeSurface else CautionSurface
    val content = if (isCorrect) SafeOnSurface else CautionOnSurface

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = container,
            contentColor = content
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (isCorrect) {
                    "✓ CHÍNH XÁC! Bạn nhận diện rất tốt."
                } else {
                    "⚠ CHƯA ĐÚNG — hãy chú ý các dấu hiệu tô màu ở trên!"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = scenario.explanationTitle,
                style = MaterialTheme.typography.titleMedium
            )
            scenario.clueBullets.forEach { bullet ->
                Text(
                    text = "• $bullet",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Nên làm gì: ${scenario.safeAction}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun QuizSummaryCard(
    correctCount: Int,
    bestScore: Int,
    total: Int,
    onPracticeAgain: () -> Unit,
    onBackHome: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = SafeSurface,
            contentColor = SafeOnSurface
        )
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "🎉 Hoàn thành $total tình huống!",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Bạn trả lời đúng $correctCount / $total câu. Kỷ lục: $bestScore / $total.",
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = "Bạn có thể luyện lại bất cứ lúc nào kể cả khi không có mạng.",
                style = MaterialTheme.typography.bodyLarge
            )
            Button(
                onClick = onPracticeAgain,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
            ) {
                Text("LUYỆN LẠI TỪ ĐẦU", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onBackHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text("QUAY VỀ MÀN HÌNH CHÍNH", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
