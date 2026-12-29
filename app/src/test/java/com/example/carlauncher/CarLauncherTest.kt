package com.example.carlauncher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class CarLauncherTest {

    @Test
    fun testDieselCostCalculation() {
        val cost = CarLauncherLogic.calculateFuelCost(150.0f, 15.0f, 99.0f)
        assertEquals(990.0f, cost, 0.001f)
    }

    @Test
    fun testTodoListFiltering() {
        val rawTodos = listOf("0|Buy milk", "1|Change oil", "0|Check tires")
        val openTasks = CarLauncherLogic.filterOpenTodos(rawTodos)
        assertEquals(2, openTasks.size)
        assertEquals("Buy milk", openTasks[0])
        assertEquals("Check tires", openTasks[1])
    }

    @Test
    fun testServiceDueLogic() {
        assertTrue(CarLauncherLogic.isServiceDue(9600f, 10000f, "2025-01-01", "2025-01-15"))
        assertFalse(CarLauncherLogic.isServiceDue(9000f, 10000f, "2025-01-20", "2025-01-15"))
    }

    @Test
    fun testGpsSpeedJumpRejection() {
        assertTrue(CarLauncherLogic.isGpsJumpInvalid(200.0f, 2000L)) // 100 m/s
        assertTrue(CarLauncherLogic.isGpsJumpInvalid(60.0f, 0L))     // Zero time with large distance
        assertFalse(CarLauncherLogic.isGpsJumpInvalid(20.0f, 2000L))  // 10 m/s (valid)
    }

    @Test
    fun testGpsSpeedFilteringAndZeroClamp() {
        // Test accuracy gate (>15m accuracy ignored)
        val filtered1 = CarLauncherLogic.filterGpsSpeed(10f, 20f, true, 50f)
        assertEquals(50f, filtered1, 0.001f)

        // Test zero clamp (<3 km/h clamped to 0)
        val filtered2 = CarLauncherLogic.filterGpsSpeed(0.5f, 5f, true, 10f)
        // 0.4 * 0 + 0.6 * 10 = 6.0
        assertEquals(6.0f, filtered2, 0.001f)
    }
}
