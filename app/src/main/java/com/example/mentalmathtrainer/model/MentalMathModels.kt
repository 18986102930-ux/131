package com.example.mentalmathtrainer.model

import java.math.BigDecimal
import java.math.RoundingMode

enum class Operator(val symbol: String, val label: String) {
    ADD("+", "加法"),
    SUB("-", "减法"),
    MUL("×", "乘法"),
    DIV("÷", "除法")
}

data class Question(
    val a: Int,
    val b: Int,
    val op: Operator
) {
    /** 原始高精度正确答案 */
    val correctAnswer: Double
        get() = when (op) {
            Operator.ADD -> (a + b).toDouble()
            Operator.SUB -> (a - b).toDouble()
            Operator.MUL -> (a * b).toDouble()
            Operator.DIV -> a.toDouble() / b.toDouble()
        }

    /** 答案是否为精确整数（加减乘恒为整数，除法看是否整除） */
    val isExactInteger: Boolean
        get() = when (op) {
            Operator.ADD, Operator.SUB, Operator.MUL -> true
            Operator.DIV -> b != 0 && a % b == 0
        }

    /** 减法结果是否为负数（用于弱项细分分析） */
    val isNegativeSubtraction: Boolean
        get() = op == Operator.SUB && a < b

    /** 除法是否为非整除小数（用于弱项细分分析） */
    val isNonIntegerDivision: Boolean
        get() = op == Operator.DIV && !isExactInteger

    /** 是否为结果小于 0.1 的极小数 */
    val isTinyDecimal: Boolean
        get() = !isExactInteger && kotlin.math.abs(correctAnswer) < 0.1

    /** 是否为 1 位数与 3 位数的乘除法 */
    val isOneByThree: Boolean
        get() = (op == Operator.MUL || op == Operator.DIV) &&
            ((a in 1..9 && b in 100..999) || (b in 1..9 && a in 100..999))

    /** 是否为 2 位数与 3 位数的乘除法 */
    val isTwoByThree: Boolean
        get() = (op == Operator.MUL || op == Operator.DIV) &&
            ((a in 10..99 && b in 100..999) || (b in 10..99 && a in 100..999))

    /** 展示用正确答案：整数直接显示整数，小数四舍五入保留两位小数（极小数附高精度参考） */
    fun formattedCorrectAnswer(): String {
        return if (isExactInteger) {
            when (op) {
                Operator.ADD -> (a + b).toString()
                Operator.SUB -> (a - b).toString()
                Operator.MUL -> (a * b).toString()
                Operator.DIV -> (a / b).toString()
            }
        } else {
            val rounded2 = BigDecimal.valueOf(correctAnswer)
                .setScale(2, RoundingMode.HALF_UP)
                .toPlainString()
            if (kotlin.math.abs(correctAnswer) < 0.1) {
                val sig4 = BigDecimal.valueOf(correctAnswer)
                    .round(java.math.MathContext(4, RoundingMode.HALF_UP))
                    .stripTrailingZeros()
                    .toPlainString()
                "$rounded2（高精度约 $sig4）"
            } else {
                rounded2
            }
        }
    }

    fun expression(): String = "$a ${op.symbol} $b"
}

data class EvaluationResult(
    val isCorrect: Boolean,
    val relativeErrorPercent: Double?,
    val absoluteError: Double,
    val reasonText: String
)

data class AttemptRecord(
    val question: Question,
    val userAnswer: Double,
    val userAnswerText: String,
    val isCorrect: Boolean,
    val relativeErrorPercent: Double?,
    val elapsedMs: Long,
    val timestampMs: Long
)

data class OperatorStats(
    val operator: Operator,
    val totalCount: Int,
    val correctCount: Int,
    val avgTimeSec: Double,
    val maxTimeSec: Double
) {
    val wrongCount: Int get() = totalCount - correctCount
    val accuracyPercent: Double
        get() = if (totalCount == 0) 0.0 else correctCount * 100.0 / totalCount
    val errorRatePercent: Double
        get() = if (totalCount == 0) 0.0 else wrongCount * 100.0 / totalCount
}

data class TrainingAnalysis(
    val totalCount: Int,
    val correctCount: Int,
    val overallAccuracyPercent: Double,
    val overallAvgTimeSec: Double,
    val currentStreak: Int,
    val bestStreak: Int,
    val perOperatorStats: List<OperatorStats>,
    val slowestOperator: OperatorStats?,
    val highestErrorOperator: OperatorStats?,
    val insights: List<String>
)
