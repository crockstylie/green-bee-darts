package fr.antoinehory.greenbeedarts.domain

import fr.antoinehory.greenbeedarts.domain.rules.CheckoutCalculator
import fr.antoinehory.greenbeedarts.domain.rules.X01OutMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CheckoutCalculatorTest {

    @Test
    fun iconic170DoubleOutMatchesProRoute() {
        val path = CheckoutCalculator.suggest(170, X01OutMode.DOUBLE_OUT, dartsLeft = 3)
        assertEquals("T20 • T20 • DBULL", CheckoutCalculator.format(path))
        assertEquals(170, path.sumOf { it.points })
        assertTrue(path.last().isDoubleOutValid)
    }

    @Test
    fun bogeyNumbersReturnEmptyForDoubleOut() {
        val bogeys = listOf(169, 168, 166, 165, 163, 162, 159, 1)
        for (score in bogeys) {
            assertTrue(
                "Bogey $score should have no double-out",
                CheckoutCalculator.suggest(score, X01OutMode.DOUBLE_OUT, 3).isEmpty(),
            )
        }
    }

    @Test
    fun allValidDoubleOutScoresHaveExactFinishingSequence() {
        val bogeys = setOf(169, 168, 166, 165, 163, 162, 159)
        for (score in 2..170) {
            if (score in bogeys) continue
            val path = CheckoutCalculator.suggest(score, X01OutMode.DOUBLE_OUT, dartsLeft = 3)
            assertTrue("Expected checkout for $score", path.isNotEmpty())
            assertEquals("Sum mismatch for $score", score, path.sumOf { it.points })
            assertTrue("Must finish on double for $score", path.last().isDoubleOutValid)
        }
    }

    @Test
    fun dartsLeftConstraintIsRespected() {
        assertTrue(CheckoutCalculator.suggest(100, X01OutMode.DOUBLE_OUT, dartsLeft = 1).isEmpty())
        val twoDarts = CheckoutCalculator.suggest(100, X01OutMode.DOUBLE_OUT, dartsLeft = 2)
        assertEquals("T20 • D20", CheckoutCalculator.format(twoDarts))
    }

    @Test
    fun masterOutAllowsTripleFinishOn180() {
        val path = CheckoutCalculator.suggest(180, X01OutMode.MASTER_OUT, dartsLeft = 3)
        assertEquals(3, path.size)
        assertEquals(180, path.sumOf { it.points })
        assertTrue(path.last().isMasterOutValid)
    }
}
