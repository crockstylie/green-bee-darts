package fr.antoinehory.greenbeedarts.data.sensors

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Vérifie l'absence totale de gimbal lock dans [AimSensorController.computeLocalRelativeAim],
 * en particulier lorsque le smartphone est tenu "debout" à 90° ou incliné en arrière dans un canapé (> 90°).
 */
class AimSensorControllerMathTest {

    @Test
    fun `identical reference and current matrices yield exact zero aim`() {
        val upright90 = rotX(degToRad(90.0))
        val aim = AimSensorController.computeLocalRelativeAim(upright90, upright90, sensitivity = 1.0f)
        assertEquals(0f, aim.x, 1e-5f)
        assertEquals(0f, aim.y, 1e-5f)
    }

    @Test
    fun `pitching across 90 degrees vertical has zero gimbal lock and zero lateral flip`() {
        // Téléphone calibré presque vertical (88°) puis incliné vers l'arrière (95°) en visant le 20
        val ref88 = rotX(degToRad(88.0))
        val curr95 = multiply3x3(ref88, rotX(degToRad(7.0)))

        val aim = AimSensorController.computeLocalRelativeAim(ref88, curr95, sensitivity = 1.0f)

        // Aucun saut parasite sur X (contrairement à SensorManager.getOrientation qui basculait de ±180°)
        assertEquals(0f, aim.x, 1e-4f)
        // Visée franchement vers le haut de la cible (aimY < 0 vers le secteur 20)
        assertTrue("Expected aim.y < -0.35f when pitching up 7 deg across vertical, got ${aim.y}", aim.y < -0.35f)
    }

    @Test
    fun `couch reclined posture at 112 degrees responds smoothly in all 4 directions`() {
        val refCouch = rotX(degToRad(112.0))

        val pitchUp = multiply3x3(refCouch, rotX(degToRad(10.0)))
        val pitchDown = multiply3x3(refCouch, rotX(degToRad(-10.0)))
        val rollRight = multiply3x3(refCouch, rotY(degToRad(10.0)))
        val rollLeft = multiply3x3(refCouch, rotY(degToRad(-10.0)))
        val leanRight = multiply3x3(refCouch, rotZ(degToRad(-12.0)))

        val aimUp = AimSensorController.computeLocalRelativeAim(refCouch, pitchUp, sensitivity = 1.0f)
        val aimDown = AimSensorController.computeLocalRelativeAim(refCouch, pitchDown, sensitivity = 1.0f)
        val aimRight = AimSensorController.computeLocalRelativeAim(refCouch, rollRight, sensitivity = 1.0f)
        val aimLeft = AimSensorController.computeLocalRelativeAim(refCouch, rollLeft, sensitivity = 1.0f)
        val aimLeanRight = AimSensorController.computeLocalRelativeAim(refCouch, leanRight, sensitivity = 1.0f)

        assertTrue("Upward wrist tilt must move reticle up (y < 0)", aimUp.y < -0.5f)
        assertTrue("Downward wrist tilt must move reticle down (y > 0)", aimDown.y > 0.5f)
        assertTrue("Rightward wrist roll must move reticle right (x > 0)", aimRight.x > 0.5f)
        assertTrue("Leftward wrist roll must move reticle left (x < 0)", aimLeft.x < -0.5f)
        assertTrue("In-plane rightward phone lean must assist rightward aim (x > 0)", aimLeanRight.x > 0.2f)
    }

    private fun degToRad(deg: Double): Double = deg * PI / 180.0

    private fun rotX(a: Double): FloatArray {
        val c = cos(a).toFloat()
        val s = sin(a).toFloat()
        return floatArrayOf(
            1f, 0f, 0f,
            0f, c, -s,
            0f, s, c,
        )
    }

    private fun rotY(a: Double): FloatArray {
        val c = cos(a).toFloat()
        val s = sin(a).toFloat()
        return floatArrayOf(
            c, 0f, s,
            0f, 1f, 0f,
            -s, 0f, c,
        )
    }

    private fun rotZ(a: Double): FloatArray {
        val c = cos(a).toFloat()
        val s = sin(a).toFloat()
        return floatArrayOf(
            c, -s, 0f,
            s, c, 0f,
            0f, 0f, 1f,
        )
    }

    private fun multiply3x3(a: FloatArray, b: FloatArray): FloatArray {
        val out = FloatArray(9)
        for (r in 0..2) {
            for (c in 0..2) {
                out[r * 3 + c] =
                    a[r * 3 + 0] * b[0 * 3 + c] +
                    a[r * 3 + 1] * b[1 * 3 + c] +
                    a[r * 3 + 2] * b[2 * 3 + c]
            }
        }
        return out
    }
}
