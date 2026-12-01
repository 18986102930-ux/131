package com.example.mentalmathtrainer.logic

import com.example.mentalmathtrainer.model.AttemptRecord
import com.example.mentalmathtrainer.model.EvaluationResult
import com.example.mentalmathtrainer.model.Operator
import com.example.mentalmathtrainer.model.OperatorStats
import com.example.mentalmathtrainer.model.Question
import com.example.mentalmathtrainer.model.TrainingAnalysis
import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random

object MathEngine {
    private const val EXACT_EPSILON = 1e-9
    private const val ONE_PERCENT_LIMIT = 0.01 + 1e-9
    private const val TINY_ABS_LIMIT = 0.005 + 1e-9

    /**
     * 按规则生成题目：
     * - 加法：a, b ∈ [0, 100]
     * - 减法：a, b ∈ [0, 100]，允许结果为负数
     * - 乘法：a, b ∈ [1, 100]，排除结果为 0 的乘法
     * - 除法：a, b ∈ [1, 100]，排除除数为 0 与结果为 0 的除法
     */
    fun generateQuestion(
        enabledOperators: Set<Operator>,
        random: Random = Random.Default
    ): Question {
        val pool = if (enabledOperators.isEmpty()) Operator.entries else enabledOperators.toList()
        val op = pool[random.nextInt(pool.size)]
        return when (op) {
            Operator.ADD, Operator.SUB -> Question(
                a = random.nextInt(0, 101),
                b = random.nextInt(0, 101),
                op = op
            )
            Operator.MUL, Operator.DIV -> {
                when (random.nextInt(3)) {
                    0 -> Question(
                        a = random.nextInt(1, 101),
                        b = random.nextInt(1, 101),
                        op = op
                    )
                    1 -> {
                        val oneDigit = random.nextInt(1, 10)
                        val threeDigit = random.nextInt(100, 1000)
                        if (random.nextBoolean()) {
                            Question(a = oneDigit, b = threeDigit, op = op)
                        } else {
                            Question(a = threeDigit, b = oneDigit, op = op)
                        }
                    }
                    else -> {
                        val twoDigit = random.nextInt(10, 100)
                        val threeDigit = random.nextInt(100, 1000)
                        if (random.nextBoolean()) {
                            Question(a = twoDigit, b = threeDigit, op = op)
                        } else {
                            Question(a = threeDigit, b = twoDigit, op = op)
                        }
                    }
                }
            }
        }
    }

    /**
     * 判分规则：
     * - 答案为整数时：必须精准输入，有任何误差都算错
     * - 答案为小数（非整除除法）时：以原始高精度结果为准，相对误差 <= 1% 算对
     */
    fun evaluateAnswer(question: Question, userAnswer: Double): EvaluationResult {
        val correct = question.correctAnswer
        val absErr = abs(userAnswer - correct)

        if (question.isExactInteger) {
            val isExact = absErr < EXACT_EPSILON
            val relPct = when {
                isExact -> 0.0
                abs(correct) < EXACT_EPSILON -> null
                else -> (absErr / abs(correct)) * 100.0
            }
            val reason = when {
                isExact -> "精准命中（误差 0.00%）"
                relPct != null -> String.format(
                    Locale.CHINA,
                    "相对误差 %.2f%%（整数题须精确输入）",
                    relPct
                )
                else -> String.format(
                    Locale.CHINA,
                    "绝对误差 %.2f（正确答案为 0，须精确输入）",
                    absErr
                )
            }
            return EvaluationResult(
                isCorrect = isExact,
                relativeErrorPercent = relPct,
                absoluteError = absErr,
                reasonText = reason
            )
        } else if (abs(correct) < 0.1) {
            val ratio = absErr / abs(correct)
            val relPct = ratio * 100.0
            val passed = absErr <= TINY_ABS_LIMIT
            val reason = String.format(
                Locale.CHINA,
                "绝对误差 %.4f（%s，相对误差 %.2f%%）",
                absErr,
                if (passed) "≤ 0.005 通过" else "超过 0.005",
                relPct
            )
            return EvaluationResult(
                isCorrect = passed,
                relativeErrorPercent = relPct,
                absoluteError = absErr,
                reasonText = reason
            )
        } else {
            val ratio = absErr / abs(correct)
            val relPct = ratio * 100.0
            val passed = ratio <= ONE_PERCENT_LIMIT
            val reason = String.format(
                Locale.CHINA,
                "相对误差 %.2f%%（%s）",
                relPct,
                if (passed) "1% 以内" else "超过 1%"
            )
            return EvaluationResult(
                isCorrect = passed,
                relativeErrorPercent = relPct,
                absoluteError = absErr,
                reasonText = reason
            )
        }
    }

    /**
     * 统计与弱项分析：识别思考时间最久与最容易出错的题型及细分薄弱点
     */
    fun analyze(records: List<AttemptRecord>): TrainingAnalysis {
        if (records.isEmpty()) {
            // 细分维度诊断：1 位数与 3 位数乘除
        val oneByThree = records.filter { it.question.isOneByThree }
        if (oneByThree.size >= 2) {
            val acc13 = oneByThree.count { it.isCorrect } * 100.0 / oneByThree.size
            val avg13 = oneByThree.map { it.elapsedMs }.average() / 1000.0
            insights.add(
                String.format(
                    Locale.CHINA,
                    "1位与3位乘除：共 %d 题，正确率 %.1f%%，平均耗时 %.2f 秒。",
                    oneByThree.size,
                    acc13,
                    avg13
                )
            )
        }

        // 细分维度诊断：2 位数与 3 位数乘除
        val twoByThree = records.filter { it.question.isTwoByThree }
        if (twoByThree.size >= 2) {
            val acc23 = twoByThree.count { it.isCorrect } * 100.0 / twoByThree.size
            val avg23 = twoByThree.map { it.elapsedMs }.average() / 1000.0
            insights.add(
                String.format(
                    Locale.CHINA,
                    "2位与3位乘除：共 %d 题，正确率 %.1f%%，平均耗时 %.2f 秒。",
                    twoByThree.size,
                    acc23,
                    avg23
                )
            )
        }

        return TrainingAnalysis(
                totalCount = 0,
                correctCount = 0,
                overallAccuracyPercent = 0.0,
                overallAvgTimeSec = 0.0,
                currentStreak = 0,
                bestStreak = 0,
                perOperatorStats = Operator.entries.map {
                    OperatorStats(it, 0, 0, 0.0, 0.0)
                },
                slowestOperator = null,
                highestErrorOperator = null,
                insights = listOf("完成几道练习后，这里会自动分析你的耗时瓶颈和易错题型。")
            )
        }

        val total = records.size
        val correct = records.count { it.isCorrect }
        val overallAccuracy = correct * 100.0 / total
        val overallAvgSec = records.map { it.elapsedMs }.average() / 1000.0

        var bestStreak = 0
        var running = 0
        for (rec in records) {
            if (rec.isCorrect) {
                running++
                if (running > bestStreak) bestStreak = running
            } else {
                running = 0
            }
        }
        var currentStreak = 0
        for (rec in records.asReversed()) {
            if (rec.isCorrect) currentStreak++ else break
        }

        val perOp = Operator.entries.map { op ->
            val list = records.filter { it.question.op == op }
            if (list.isEmpty()) {
                OperatorStats(op, 0, 0, 0.0, 0.0)
            } else {
                val avgSec = list.map { it.elapsedMs }.average() / 1000.0
                val maxSec = (list.maxOf { it.elapsedMs }) / 1000.0
                OperatorStats(
                    operator = op,
                    totalCount = list.size,
                    correctCount = list.count { it.isCorrect },
                    avgTimeSec = avgSec,
                    maxTimeSec = maxSec
                )
            }
        }

        val activeOps = perOp.filter { it.totalCount > 0 }
        val slowest = activeOps.maxByOrNull { it.avgTimeSec }
        val highestError = activeOps
            .filter { it.wrongCount > 0 }
            .maxWithOrNull(compareBy<OperatorStats> { it.errorRatePercent }.thenBy { it.wrongCount })

        val insights = mutableListOf<String>()

        if (slowest != null) {
            insights.add(
                String.format(
                    Locale.CHINA,
                    "思考最久：【%s】平均耗时 %.2f 秒（整体平均 %.2f 秒），最长单题 %.2f 秒。",
                    slowest.operator.label,
                    slowest.avgTimeSec,
                    overallAvgSec,
                    slowest.maxTimeSec
                )
            )
        }

        if (highestError != null) {
            insights.add(
                String.format(
                    Locale.CHINA,
                    "最易出错：【%s】错误率 %.1f%%（错 %d / %d 题），建议重点专项练习。",
                    highestError.operator.label,
                    highestError.errorRatePercent,
                    highestError.wrongCount,
                    highestError.totalCount
                )
            )
        } else {
            insights.add("目前保持全对记录！可以尝试加快答题节奏或开启全部四则运算挑战。")
        }

        // 细分维度诊断：负数减法
        val negSubs = records.filter { it.question.isNegativeSubtraction }
        val posSubs = records.filter { it.question.op == Operator.SUB && !it.question.isNegativeSubtraction }
        if (negSubs.size >= 2) {
            val negAcc = negSubs.count { it.isCorrect } * 100.0 / negSubs.size
            val negAvgSec = negSubs.map { it.elapsedMs }.average() / 1000.0
            val posAvgSec = if (posSubs.isNotEmpty()) posSubs.map { it.elapsedMs }.average() / 1000.0 else null
            if (negAcc < 80.0 || (posAvgSec != null && negAvgSec > posAvgSec * 1.25)) {
                insights.add(
                    String.format(
                        Locale.CHINA,
                        "细分提醒：负数减法正确率 %.1f%%，平均耗时 %.2f 秒，注意符号切换与借位。",
                        negAcc,
                        negAvgSec
                    )
                )
            }
        }

        // 细分维度诊断：非整除除法估算
        val nonIntDivs = records.filter { it.question.isNonIntegerDivision }
        if (nonIntDivs.size >= 2) {
            val avgErr = nonIntDivs.mapNotNull { it.relativeErrorPercent }.average()
            val divAcc = nonIntDivs.count { it.isCorrect } * 100.0 / nonIntDivs.size
            insights.add(
                String.format(
                    Locale.CHINA,
                    "小数除法估算：共 %d 题，1%% 以内达标率 %.1f%%，平均相对误差 %.2f%%。",
                    nonIntDivs.size,
                    divAcc,
                    avgErr
                )
            )
        }

        return TrainingAnalysis(
            totalCount = total,
            correctCount = correct,
            overallAccuracyPercent = overallAccuracy,
            overallAvgTimeSec = overallAvgSec,
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            perOperatorStats = perOp,
            slowestOperator = slowest,
            highestErrorOperator = highestError,
            insights = insights
        )
    }
}
