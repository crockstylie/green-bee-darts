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

    @Test
    fun suggestRoutesIncludesPreferredDoubleAndValidSums() {
        val routes121D16 = CheckoutCalculator.suggestRoutes(
            remaining = 121,
            outMode = X01OutMode.DOUBLE_OUT,
            preferredDouble = 16,
            dartsLeft = 3,
            maxRoutes = 3,
        )
        assertTrue(routes121D16.size >= 2)
        assertTrue(routes121D16.any { it.isStandardPro })
        assertTrue(routes121D16.any { it.isPreferredDouble && it.segments.last().label == "D16" })
        for (route in routes121D16) {
            assertEquals(121, route.segments.sumOf { it.points })
            assertTrue(route.segments.last().isDoubleOutValid)
        }

        val routes64D20 = CheckoutCalculator.suggestRoutes(
            remaining = 64,
            outMode = X01OutMode.DOUBLE_OUT,
            preferredDouble = 20,
            dartsLeft = 3,
            maxRoutes = 3,
        )
        assertTrue(routes64D20.any { it.isPreferredDouble && it.segments.last().label == "D20" })
        for (route in routes64D20) {
            assertEquals(64, route.segments.sumOf { it.points })
        }
    }

    @Test
    fun suggestRoutesReturnsEmptyForBogeysAndRespectsMaxRoutes() {
        assertTrue(CheckoutCalculator.suggestRoutes(169, X01OutMode.DOUBLE_OUT, preferredDouble = 16).isEmpty())
        assertTrue(CheckoutCalculator.suggestRoutes(159, X01OutMode.DOUBLE_OUT, preferredDouble = 20).isEmpty())
        val limited = CheckoutCalculator.suggestRoutes(80, X01OutMode.DOUBLE_OUT, preferredDouble = 16, maxRoutes = 2)
        assertTrue(limited.size in 1..2)
        assertEquals(limited.map { CheckoutCalculator.format(it.segments) }.distinct().size, limited.size)
    }

    @Test
    fun suggestRoutesSupportsStraightOut() {
        val routes = CheckoutCalculator.suggestRoutes(
            remaining = 60,
            outMode = X01OutMode.STRAIGHT_OUT,
            preferredDouble = 16,
            dartsLeft = 3,
            maxRoutes = 3,
        )
        assertTrue(routes.isNotEmpty())
        for (route in routes) {
            assertEquals(60, route.segments.sumOf { it.points })
        }
    }
}
