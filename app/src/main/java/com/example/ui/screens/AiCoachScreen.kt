package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberMedication
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageNutrition
import com.example.ui.viewmodel.AiChatMessage
import com.example.ui.viewmodel.AiReportState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiCoachScreen(
    reportState: AiReportState,
    messages: List<AiChatMessage>,
    streamingReply: String?,
    isChatLoading: Boolean,
    chatError: String?,
    healthSnapshot: String,
    onGenerateReport: (topic: String, snapshot: String) -> Unit,
    onSendQuestion: (question: String, snapshot: String) -> Unit,
    onClearChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val topics = listOf(
        "Общий баланс здоровья",
        "Сон и энергия",
        "Питание и вода",
        "Активность и восстановление"
    )
    var selectedTopic by remember { mutableStateOf(topics.first()) }
    var questionText by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Banner & Focus Selector
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column {
                    Box {
                        Image(
                            painter = painterResource(id = R.drawable.img_ai_banner_1796909953074),
                            contentDescription = "ИИ-Аналитика здоровья",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MintPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("ИИ-Аналитик здоровья", style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Выберите фокус анализа — ИИ изучит ваши реальные данные из облака за последние 7 дней.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            topics.forEach { t ->
                                FilterChip(
                                    selected = selectedTopic == t,
                                    onClick = { selectedTopic = t },
                                    label = { Text(t) }
                                )
                            }
                        }
                        Button(
                            onClick = { onGenerateReport(selectedTopic, healthSnapshot) },
                            enabled = reportState !is AiReportState.Loading,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MintPrimary),
                            modifier = Modifier.fillMaxWidth().testTag("generate_ai_report_button")
                        ) {
                            if (reportState is AiReportState.Loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Анализирую показатели...")
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Сформировать персональный отчёт")
                            }
                        }
                    }
                }
            }
        }

        // Report Result
        when (reportState) {
            is AiReportState.Idle -> Unit
            is AiReportState.Loading -> Unit
            is AiReportState.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Не удалось получить ИИ-отчёт",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                reportState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            OutlinedButton(onClick = { onGenerateReport(selectedTopic, healthSnapshot) }) {
                                Text("Повторить")
                            }
                        }
                    }
                }
            }
            is AiReportState.Success -> {
                val r = reportState.report
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(54.dp).clip(CircleShape).background(MintContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${r.overallScore}",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MintPrimary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(r.headline, style = MaterialTheme.typography.titleMedium)
                                    Text(reportState.topic, style = MaterialTheme.typography.labelSmall, color = MintPrimary)
                                }
                            }
                            Text(r.summary, style = MaterialTheme.typography.bodyMedium)

                            if (r.strengths.isNotEmpty()) {
                                Text("Сильные стороны", style = MaterialTheme.typography.titleSmall)
                                r.strengths.forEach { s ->
                                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SageNutrition, modifier = Modifier.size(18.dp))
                                        Text(s, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }

                            if (r.watchOuts.isNotEmpty()) {
                                Text("Зоны внимания", style = MaterialTheme.typography.titleSmall)
                                r.watchOuts.forEach { w ->
                                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = AmberMedication, modifier = Modifier.size(18.dp))
                                        Text(w, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }

                            if (r.recommendations.isNotEmpty()) {
                                Text("План действий на сегодня", style = MaterialTheme.typography.titleSmall)
                                r.recommendations.forEach { rec ->
                                    val badgeColor = when (rec.priority) {
                                        "HIGH" -> CoralContainer
                                        "LOW" -> SageContainer
                                        else -> AmberContainer
                                    }
                                    val badgeTextColor = when (rec.priority) {
                                        "HIGH" -> CoralSecondary
                                        "LOW" -> SageNutrition
                                        else -> AmberMedication
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(rec.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                                Surface(shape = RoundedCornerShape(10.dp), color = badgeColor) {
                                                    Text(
                                                        rec.category,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = badgeTextColor,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            Text(rec.action, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }

                            Text(
                                text = r.disclaimer,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Interactive Follow-Up Q&A
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Уточняющий диалог с ИИ", style = MaterialTheme.typography.titleMedium)
                if (messages.isNotEmpty()) {
                    IconButton(onClick = onClearChat, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = "Очистить диалог")
                    }
                }
            }
        }

        items(messages, key = { it.id }) { msg ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (msg.isUser) MintContainer else MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = if (msg.isUser) "Вы" else "ИИ-Советник",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (msg.isUser) MintPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        if (streamingReply != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("ИИ-Советник печатает...", style = MaterialTheme.typography.labelSmall, color = MintPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = streamingReply.ifBlank { "Анализирую данные..." },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        if (chatError != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = chatError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = questionText,
                    onValueChange = { questionText = it },
                    label = { Text("Спросите про сон, питание, нагрузку...") },
                    modifier = Modifier.weight(1f).testTag("ai_chat_input"),
                    maxLines = 3
                )
                IconButton(
                    onClick = {
                        val q = questionText
                        questionText = ""
                        onSendQuestion(q, healthSnapshot)
                    },
                    enabled = questionText.isNotBlank() && !isChatLoading,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(if (questionText.isNotBlank() && !isChatLoading) MintPrimary else MaterialTheme.colorScheme.surfaceVariant)
                        .testTag("ai_chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Отправить вопрос",
                        tint = if (questionText.isNotBlank() && !isChatLoading) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
