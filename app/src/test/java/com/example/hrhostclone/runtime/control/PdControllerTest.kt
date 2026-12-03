package com.example.hrhostclone.runtime.control

import org.junit.Assert.assertEquals
import org.junit.Test

class PdControllerTest {
    @Test
    fun derivativeTerm_usesErrorDeltaAndResetClearsHistory() {
        val controller = PdController(kp = 0.2f, kd = 0.1f)

        assertEquals(3f, controller.next(10f), 0.0001f)
        assertEquals(1.4f, controller.next(8f), 0.0001f)
        controller.reset()
        assertEquals(2.4f, controller.next(8f), 0.0001f)
    }
}
