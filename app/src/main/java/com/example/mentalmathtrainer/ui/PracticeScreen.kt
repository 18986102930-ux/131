package com.example.mentalmathtrainer.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mentalmathtrainer.model.Operator
import com.example.mentalmathtrainer.viewmodel.MentalMathUiState
import java.util.Locale

private val PassGreen = Color(0xFF2E7D32)
private val FailRed = Color(0xFFC62828)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeScreen(
    state: MentalMathUiState,
    onToggleOperator: (Operator) -> Unit,
    onSetDelay: (Long) -> Unit,
    onKeyPress: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit,
    onSkipWait: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // 顶部：运算筛选 + 自动切题停留时长
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Operator.entries.forEach { op ->
                    val selected = op in state.enabledOperators
                    FilterChip(
                        selected = selected,
                        onClick = { onToggleOperator(op) },
                        label = { Text("${op.symbol} ${op.label}") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = String.format(
                        Locale.CHINA,
                        "已练 %d 题 · 正确率 %.0f%% · 连对 %d",
                        state.analysis.totalCount,
                        state.analysis.overallAccuracyPercent,
                        state.analysis.currentStreak
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                TextButton(
                    onClick = {
                        val nextDelay = when (state.autoAdvanceDelayMs) {
                            1200L -> 1800L
                            1800L -> 2600L
                            else -> 1200L
                        }
                        onSetDelay(nextDelay)
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = String.format(Locale.CHINA, "切题 %.1fs", state.autoAdvanceDelayMs / 1000.0),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        // 中部：题目展示、用户输入与红绿反馈
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            border = BorderStroke(
                width = 1.dp,
                color = when (state.feedback?.evaluation?.isCorrect) {
                    true -> PassGreen.copy(alpha = 0.6f)
                    false -> FailRed.copy(alpha = 0.6f)
                    null -> MaterialTheme.colorScheme.outlineVariant
                }
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AssistChip(
                        onClick = {},
                        enabled = false,
                        label = {
                            Text(
                                when {
                                    state.currentQuestion.isExactInteger -> "整数题 · 须精确输入"
                                    state.currentQuestion.isTinyDecimal -> "极小数题 · 误差 ≤ 0.005 通过"
                                    else -> "小数题 · 1% 误差内通过"
                                }
                            )
                        }
                    )
                    Text(
                        text = String.format(
                            Locale.CHINA,
                            "%.1fs",
                            state.feedback?.elapsedSec ?: state.currentElapsedSec
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "${state.currentQuestion.expression()} =",
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                val answerColor = when (state.feedback?.evaluation?.isCorrect) {
                    true -> PassGreen
                    false -> FailRed
                    null -> MaterialTheme.colorScheme.primary
                }

                Text(
                    text = state.userInput.ifEmpty { "?" },
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (state.userInput.isEmpty() && state.feedback == null) {
                        MaterialTheme.colorScheme.outline
                    } else {
                        answerColor
                    }
                )

                if (state.inputError != null) {
                    Text(
                        text = state.inputError,
                        color = FailRed,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                val fb = state.feedback
                if (fb != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(12.dp))

                    val fbColor = if (fb.evaluation.isCorrect) PassGreen else FailRed
                    Text(
                        text = "正确答案：${fb.correctAnswerText}",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = fb.evaluation.reasonText,
                        fontSize = 15.sp,
                        color = fbColor,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (fb.evaluation.isCorrect) {
                        LinearProgressIndicator(
                            progress = { state.autoAdvanceProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            color = fbColor
                        )
                        TextButton(onClick = onSkipWait) {
                            Text("自动下一题中…（点此立即继续）")
                        }
                    } else {
                        Button(
                            onClick = onSkipWait,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("下一题", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 底部：内置口算键盘（含负号与小数点，提交顺手）
        NumericKeypad(
            enabled = state.feedback == null,
            onKeyPress = onKeyPress,
            onBackspace = onBackspace,
            onClear = onClear,
            onSubmit = onSubmit
        )
    }
}

@Composable
private fun NumericKeypad(
    enabled: Boolean,
    onKeyPress: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit
) {
    val rows = listOf(
        listOf("7", "8", "9"),
        listOf("4", "5", "6"),
        listOf("1", "2", "3"),
        listOf("-", "0", ".")
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { key ->
                    FilledTonalButton(
                        onClick = { onKeyPress(key) },
                        enabled = enabled,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                    ) {
                        Text(
                            text = if (key == "-") "± / -" else key,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onClear,
                enabled = enabled,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
            ) {
                Text("清空", fontSize = 16.sp)
            }
            OutlinedButton(
                onClick = onBackspace,
                enabled = enabled,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "退格")
            }
            Button(
                onClick = onSubmit,
                enabled = enabled,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(2f)
                    .height(54.dp)
            ) {
                Text("提交", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
