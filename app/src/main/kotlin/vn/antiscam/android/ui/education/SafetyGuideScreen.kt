package vn.antiscam.android.ui.education

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import vn.antiscam.android.alert.VoiceAlertPlayer
import vn.antiscam.android.education.EducationCategory
import vn.antiscam.android.education.SafetyGuideRepository
import vn.antiscam.android.education.SafetyTipCard
import vn.antiscam.android.ui.theme.CautionOnSurface
import vn.antiscam.android.ui.theme.CautionSurface
import vn.antiscam.android.ui.theme.SafeOnSurface
import vn.antiscam.android.ui.theme.SafeSurface

@Composable
fun SafetyGuideScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val voicePlayer = remember { VoiceAlertPlayer(context) }

    DisposableEffect(Unit) {
        onDispose { voicePlayer.release() }
    }

    var selectedCategory by remember { mutableStateOf<EducationCategory?>(null) }
    val visibleGuides = remember(selectedCategory) {
        SafetyGuideRepository.getByCategory(selectedCategory)
    }

    Scaffold { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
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
                        Text("← Quay lại", style = MaterialTheme.typography.bodyLarge)
                    }
                    Text(
                        text = "Cẩm Nang An Toàn",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }

            item {
                Text(
                    text = "Mở xem bất cứ lúc nào — không cần mạng. Mỗi tình huống chỉ gồm " +
                        "3 ý ngắn gọn, dễ nhớ.",
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = {
                                val totalCount = SafetyGuideRepository.getAllGuides().size
                                Text("Tất cả ($totalCount)")
                            }
                        )
                    }
                    items(EducationCategory.entries) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category.labelVi) }
                        )
                    }
                }
            }

            items(visibleGuides, key = { it.id }) { card ->
                SafetyTipCardView(
                    card = card,
                    onSpeak = {
                        voicePlayer.speak(SafetyGuideRepository.buildGuideSpeech(card))
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun SafetyTipCardView(card: SafetyTipCard, onSpeak: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = CautionSurface,
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = card.category.labelVi,
                    color = CautionOnSurface,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Text(
                text = card.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Dấu hiệu hay gặp: ${card.warningSign}",
                style = MaterialTheme.typography.bodyLarge
            )

            card.tips.forEach { tip ->
                Text(
                    text = "• $tip",
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = SafeSurface,
                    contentColor = SafeOnSurface
                )
            ) {
                Text(
                    text = "💡 Ghi nhớ: ${card.rememberRule}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(12.dp)
                )
            }

            OutlinedButton(
                onClick = onSpeak,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = "🔊 NGHE ĐỌC MẸO NÀY",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
