package com.example.mentalmathtrainer

import com.example.mentalmathtrainer.logic.MathEngine
import com.example.mentalmathtrainer.model.AttemptRecord
import com.example.mentalmathtrainer.model.Operator
import com.example.mentalmathtrainer.model.Question
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class MathEngineTest {

    @Test
    fun divisionAndMultiplicationExcludeZeroResult() {
        val random = Random(42)
        repeat(500) {
            val mulQ = MathEngine.generateQuestion(setOf(Operator.MUL), random)
            assertTrue(mulQ.a in 1..999 && mulQ.b in 1..999)
            assertNotEquals(0.0, mulQ.correctAnswer, 0.0)

            val divQ = MathEngine.generateQuestion(setOf(Operator.DIV), random)
            assertTrue(divQ.a in 1..999 && divQ.b in 1..999)
            assertNotEquals(0.0, divQ.correctAnswer, 0.0)
        }
    }

    @Test
    fun integerAnswersRequireExactInput() {
        val addQ = Question(50, 50, Operator.ADD)
        assertTrue(MathEngine.evaluateAnswer(addQ, 100.0).isCorrect)
        // 100.5 相对误差 0.5% < 1%，但答案为整数必须精确输入，应判错
        assertFalse(MathEngine.evaluateAnswer(addQ, 100.5).isCorrect)

        val exactDivQ = Question(10, 2, Operator.DIV)
        assertTrue(exactDivQ.isExactInteger)
        assertFalse(MathEngine.evaluateAnswer(exactDivQ, 5.01).isCorrect)
        assertTrue(MathEngine.evaluateAnswer(exactDivQ, 5.0).isCorrect)
    }

    @Test
    fun nonIntegerDivisionUsesHighPrecisionOnePercentTolerance() {
        // 10 / 3 = 3.333333...，展示为 3.33
        val divQ = Question(10, 3, Operator.DIV)
        assertFalse(divQ.isExactInteger)
        assertEquals("3.33", divQ.formattedCorrectAnswer())
        // 3.33 与 3.333333... 的误差约 0.1%，应通过
        assertTrue(MathEngine.evaluateAnswer(divQ, 3.33).isCorrect)
        // 3.40 误差约 2%，应不通过
        assertFalse(MathEngine.evaluateAnswer(divQ, 3.40).isCorrect)
    }

    @Test
    fun tinyDecimalUsesAbsoluteErrorPointZeroZeroFive() {
        // 5 / 210 ≈ 0.02381，输入 0.02 绝对误差 0.00381 <= 0.005 应通过
        val tinyQ = Question(5, 210, Operator.DIV)
        assertTrue(tinyQ.isTinyDecimal)
        assertTrue(MathEngine.evaluateAnswer(tinyQ, 0.02).isCorrect)
        assertFalse(MathEngine.evaluateAnswer(tinyQ, 0.03).isCorrect)
    }

    @Test
    fun negativeSubtractionWorks() {
        val subQ = Question(12, 50, Operator.SUB)
        assertEquals("-38", subQ.formattedCorrectAnswer())
        assertTrue(MathEngine.evaluateAnswer(subQ, -38.0).isCorrect)
        assertFalse(MathEngine.evaluateAnswer(subQ, 38.0).isCorrect)
    }

    @Test
    fun analysisIdentifiesSlowestAndHighestErrorOperators() {
        val records = listOf(
            AttemptRecord(Question(10, 20, Operator.ADD), 30.0, "30", true, 0.0, 1000L, 1L),
            AttemptRecord(Question(15, 50, Operator.SUB), -30.0, "-30", false, 14.28, 2500L, 2L),
            AttemptRecord(Question(73, 19, Operator.DIV), 3.84, "3.84", true, 0.05, 5200L, 3L)
        )
        val analysis = MathEngine.analyze(records)
        assertEquals(Operator.DIV, analysis.slowestOperator?.operator)
        assertEquals(Operator.SUB, analysis.highestErrorOperator?.operator)
    }
}
