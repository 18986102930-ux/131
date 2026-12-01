package com.example.mentalmathtrainer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mentalmathtrainer.model.AttemptRecord
import com.example.mentalmathtrainer.model.Operator
import com.example.mentalmathtrainer.model.OperatorStats
import com.example.mentalmathtrainer.viewmodel.MentalMathUiState
import java.util.Locale

private val PassGreen = Color(0xFF2E7D32)
private val FailRed = Color(0xFFC62828)

@Composable
fun StatsScreen(
    state: MentalMathUiState,
    onPracticeOperator: (Operator) -> Unit,
    onClearRecords: () -> Unit
) {
    var showConfirmDialog by remember { mutableStateOf(false) }
    val analysis = state.analysis

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("清空训练记录？") },
            text = { Text("清空后将重置所有题型统计与历史记录，无法恢复。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearRecords()
                        showConfirmDialog = false
                    }
                ) { Text("确认清空", color = FailRed) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) { Text("取消") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "训练统计与弱项分析",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (state.records.isNotEmpty()) {
                    TextButton(onClick = { showConfirmDialog = true }) {
                        Text("清空", color = FailRed)
                    }
                }
            }
        }

        // 总体概览卡片
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryCard(
                    title = "总题数",
                    value = "${analysis.totalCount}",
                    modifier = Modifier.weight(1f)
                )
                SummaryCard(
                    title = "总正确率",
                    value = String.format(Locale.CHINA, "%.1f%%", analysis.overallAccuracyPercent),
                    modifier = Modifier.weight(1f)
                )
                SummaryCard(
                    title = "平均耗时",
                    value = String.format(Locale.CHINA, "%.2fs", analysis.overallAvgTimeSec),
                    modifier = Modifier.weight(1f)
                )
                SummaryCard(
                    title = "最佳连对",
                    value = "${analysis.bestStreak}",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 弱项诊断卡片
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "薄弱点诊断",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    analysis.insights.forEach { line ->
                        Text(
                            text = "• $line",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    val targetOp = analysis.highestErrorOperator?.operator
                        ?: analysis.slowestOperator?.operator
                    if (targetOp != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = { onPracticeOperator(targetOp) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("一键专练【${targetOp.label}】")
                        }
                    }
                }
            }
        }

        // 分题型统计
        item {
            Text(
                text = "各题型表现",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(analysis.perOperatorStats) { opStats ->
            OperatorStatCard(
                stats = opStats,
                isSlowest = analysis.slowestOperator?.operator == opStats.operator && opStats.totalCount > 0,
                isMostError = analysis.highestErrorOperator?.operator == opStats.operator && opStats.wrongCount > 0,
                onPractice = { onPracticeOperator(opStats.operator) }
            )
        }

        // 最近答题记录
        if (state.records.isNotEmpty()) {
            item {
                Text(
                    text = "最近答题记录（最新 30 条）",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            items(state.records.takeLast(30).reversed()) { rec ->
                RecordRow(rec)
            }
        }
    }
}

@Composable
private fun SummaryCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OperatorStatCard(
    stats: OperatorStats,
    isSlowest: Boolean,
    isMostError: Boolean,
    onPractice: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${stats.operator.symbol} ${stats.operator.label}",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (isSlowest) {
                        Badge(containerColor = Color(0xFFEF6C00)) {
                            Text("耗时最久", color = Color.White)
                        }
                    }
                    if (isMostError) {
                        Badge(containerColor = FailRed) {
                            Text("最易出错", color = Color.White)
                        }
                    }
                }
                TextButton(onClick = onPractice) {
                    Text("只练此项")
                }
            }

            if (stats.totalCount == 0) {
                Text(
                    text = "暂无练习记录",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LinearProgressIndicator(
                    progress = { (stats.accuracyPercent / 100.0).toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                    color = if (stats.accuracyPercent >= 80.0) PassGreen else FailRed
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = String.format(
                            Locale.CHINA,
                            "正确率 %.1f%%（%d/%d）",
                            stats.accuracyPercent,
                            stats.correctCount,
                            stats.totalCount
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = String.format(
                            Locale.CHINA,
                            "均耗 %.2fs · 最长 %.2fs",
                            stats.avgTimeSec,
                            stats.maxTimeSec
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun RecordRow(rec: AttemptRecord) {
    val color = if (rec.isCorrect) PassGreen else FailRed
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "${rec.question.expression()} = ${rec.question.formattedCorrectAnswer()}",
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = String.format(
                        Locale.CHINA,
                        "你的答案：%s · %s",
                        rec.userAnswerText,
                        rec.relativeErrorPercent?.let {
                            String.format(Locale.CHINA, "误差 %.2f%%", it)
                        } ?: "精确匹配"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = color
                )
            }
            Text(
                text = String.format(Locale.CHINA, "%.2fs", rec.elapsedMs / 1000.0),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
