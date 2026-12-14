package fr.antoinehory.greenbeedarts.domain

import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.board.DartboardGeometry
import fr.antoinehory.greenbeedarts.domain.board.RingType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DartboardGeometryTest {

    @Test
    fun centerResolvesToDoubleBull() {
        val seg = DartboardGeometry.resolveSegment(0f, 0f)
        assertEquals(DartSegment.DOUBLE_BULL, seg)
        assertEquals(50, seg.points)
    }

    @Test
    fun singleBullRingResolvesProperly() {
        val seg = DartboardGeometry.resolveSegment(0f, -0.06f)
        assertEquals(DartSegment.BULL, seg)
        assertEquals(25, seg.points)
    }

    @Test
    fun outsideDoubleOuterResolvesToMiss() {
        val seg = DartboardGeometry.resolveSegment(0f, -1.05f)
        assertEquals(DartSegment.MISS, seg)
        assertEquals(0, seg.points)
    }

    @Test
    fun allTwentySectorCentersRoundTripToCorrectSegments() {
        for (number in DartboardGeometry.SECTOR_ORDER) {
            val singleInner = DartSegment(number, RingType.SINGLE_INNER)
            val triple = DartSegment.triple(number)
            val singleOuter = DartSegment(number, RingType.SINGLE_OUTER)
            val double = DartSegment.double(number)

            for (expected in listOf(singleInner, triple, singleOuter, double)) {
                val (x, y) = DartboardGeometry.centerPointOf(expected)
                val resolved = DartboardGeometry.resolveSegment(x, y)
                assertEquals("Failed round-trip for $expected", expected, resolved)
            }
        }
    }

    @Test
    fun topCenterIsTwentyRightIsSixBottomIsThreeLeftIsEleven() {
        assertEquals(20, DartboardGeometry.resolveSegment(0f, -0.5f).number)
        assertEquals(6, DartboardGeometry.resolveSegment(0.5f, 0f).number)
        assertEquals(3, DartboardGeometry.resolveSegment(0f, 0.5f).number)
        assertEquals(11, DartboardGeometry.resolveSegment(-0.5f, 0f).number)
    }

    @Test
    fun detectsCircularWireAndRadialWire() {
        // Fil circulaire externe du Triple
        assertNotNull(DartboardGeometry.distanceToNearestWire(0f, -DartboardGeometry.TRIPLE_OUTER_RADIUS))
        // Centre large d'un single loin de tout fil
        val (cx, cy) = DartboardGeometry.centerPointOf(DartSegment.single(20, inner = true))
        assertNull(DartboardGeometry.distanceToNearestWire(cx, cy))
        // Fil radial à +9° du centre du 20 (frontière 20/1)
        val angleRad = Math.toRadians(-81.0)
        val rx = (Math.cos(angleRad) * 0.45).toFloat()
        val ry = (Math.sin(angleRad) * 0.45).toFloat()
        val d = DartboardGeometry.distanceToNearestWire(rx, ry)
        assertNotNull(d)
        assertTrue(d!! <= DartboardGeometry.DEFAULT_WIRE_HALF_WIDTH)
    }
}
