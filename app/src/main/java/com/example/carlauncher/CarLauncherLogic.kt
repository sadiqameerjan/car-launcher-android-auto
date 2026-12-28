package com.example.carlauncher

object CarLauncherLogic {
    fun calculateFuelCost(distanceKm: Float, kmpl: Float, pricePerLiter: Float): Float {
        val used = distanceKm / kmpl
        return used * pricePerLiter
    }

    fun filterOpenTodos(rawTodos: List<String>): List<String> {
        return rawTodos.filter { it.startsWith("0|") }.map { it.drop(2) }
    }

    fun isServiceDue(currentOdometer: Float, nextKm: Float?, currentDate: String, soonDate: String): Boolean {
        val kmDue = nextKm != null && currentOdometer >= nextKm - 500f
        val dateDue = currentDate.length == 10 && currentDate <= soonDate
        return kmDue || dateDue
    }

    fun isGpsJumpInvalid(distanceMeters: Float, timeDeltaMs: Long): Boolean {
        val timeDeltaSec = timeDeltaMs / 1000f
        if (timeDeltaSec <= 0f) {
            return distanceMeters > 50f
        }
        val speedMps = distanceMeters / timeDeltaSec
        return speedMps > 50f
    }
}
