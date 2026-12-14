package fr.antoinehory.greenbeedarts.domain

import fr.antoinehory.greenbeedarts.domain.board.DartPhysicsConfig
import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.board.DartboardGeometry
import fr.antoinehory.greenbeedarts.domain.physics.BallisticsRng
import fr.antoinehory.greenbeedarts.domain.physics.DartBallisticsEngine
import fr.antoinehory.greenbeedarts.domain.physics.DifficultyLevel
import fr.antoinehory.greenbeedarts.domain.physics.PlantedDart
import fr.antoinehory.greenbeedarts.domain.physics.ThrowInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DartBallisticsEngineTest {

    private class ZeroGaussianRng(private val fixedFloat: Float = 0.5f) : BallisticsRng {
        override fun nextFloat(): Float = fixedFloat
        override fun nextGaussian(): Float = 0f
    }

    private val engine = DartBallisticsEngine()

    @Test
    fun sweetSpotThrowWithZeroDispersionHitsExactTarget() {
        val (tx, ty) = DartboardGeometry.centerPointOf(DartSegment.triple(20))
        val result = engine.simulateThrow(
            input = ThrowInput(tx, ty, DifficultyLevel.SWEET_SPOT_CENTER_POWER),
            difficulty = DifficultyLevel.EASY,
            physicsConfig = DartPhysicsConfig(wireBounceEnabled = false, dartCollisionEnabled = false),
            rngOverride = ZeroGaussianRng(),
        )
        assertEquals(DartSegment.triple(20), result.segment)
        assertFalse(result.isBounceOut)
        assertFalse(result.isRobinHood)
        assertTrue(result.flightCurve.size >= 8)
    }

    @Test
    fun underPowerDropsDartLowerAndOverPowerLiftsHigher() {
        val low = engine.simulateThrow(
            input = ThrowInput(0f, 0f, power01 = 0.1f),
            difficulty = DifficultyLevel.NORMAL,
            physicsConfig = DartPhysicsConfig(wireBounceEnabled = false, dartCollisionEnabled = false),
            rngOverride = ZeroGaussianRng(),
        )
        val high = engine.simulateThrow(
            input = ThrowInput(0f, 0f, power01 = 1.0f),
            difficulty = DifficultyLevel.NORMAL,
            physicsConfig = DartPhysicsConfig(wireBounceEnabled = false, dartCollisionEnabled = false),
            rngOverride = ZeroGaussianRng(),
        )
        assertTrue("Low power should land lower (+Y)", low.finalY > 0.25f)
        assertTrue("High power should land higher (-Y)", high.finalY < -0.15f)
    }

    @Test
    fun wireBounceTriggersWhenEnabledAndRollIsLow() {
        val result = engine.simulateThrow(
            input = ThrowInput(0f, -DartboardGeometry.TRIPLE_OUTER_RADIUS, DifficultyLevel.SWEET_SPOT_CENTER_POWER),
            difficulty = DifficultyLevel.EASY,
            physicsConfig = DartPhysicsConfig(wireBounceEnabled = true, dartCollisionEnabled = false),
            rngOverride = ZeroGaussianRng(fixedFloat = 0.05f),
        )
        assertTrue(result.isBounceOut)
        assertEquals(DartSegment.MISS, result.segment)
    }

    @Test
    fun wireBounceDisabledPreventsBounceOut() {
        val result = engine.simulateThrow(
            input = ThrowInput(0f, -DartboardGeometry.TRIPLE_OUTER_RADIUS, DifficultyLevel.SWEET_SPOT_CENTER_POWER),
            difficulty = DifficultyLevel.EASY,
            physicsConfig = DartPhysicsConfig(wireBounceEnabled = false, dartCollisionEnabled = false),
            rngOverride = ZeroGaussianRng(fixedFloat = 0.05f),
        )
        assertFalse(result.isBounceOut)
    }

    @Test
    fun collisionTriggersRobinHoodWhenEnabledAndRollLow() {
        val existing = listOf(PlantedDart(0f, 0f, DartSegment.DOUBLE_BULL))
        val result = engine.simulateThrow(
            input = ThrowInput(0f, 0f, DifficultyLevel.SWEET_SPOT_CENTER_POWER),
            difficulty = DifficultyLevel.EASY,
            physicsConfig = DartPhysicsConfig(wireBounceEnabled = false, dartCollisionEnabled = true),
            existingDarts = existing,
            rngOverride = ZeroGaussianRng(fixedFloat = 0.02f),
        )
        assertTrue(result.isRobinHood)
        assertNotNull(result.collidedDartIndex)
        assertEquals(0, result.collidedDartIndex)
        assertEquals(DartSegment.MISS, result.segment)
    }
}
