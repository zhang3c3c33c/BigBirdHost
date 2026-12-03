package com.example.hrhostclone.runtime.tracking

import com.example.hrhostclone.runtime.control.TrackingConfig
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TargetTrackerTest {
    @Before
    fun setUp() {
        TargetTracker.reset()
        TrackingConfig.enabled = true
        TrackingConfig.confirmThreshold = 2
        TrackingConfig.vanishThreshold = 3
        TrackingConfig.edgeMargin = 0f
    }

    @After
    fun tearDown() {
        TargetTracker.reset()
    }

    @Test
    fun target_isPublishedOnlyAfterConfirmationThreshold() {
        val detection = DetectionBox(100f, 100f, 40f, 60f, label = 2, score = 0.9f)

        assertTrue(TargetTracker.update(listOf(detection), 640f, 480f).isEmpty())
        val confirmed = TargetTracker.update(listOf(detection), 640f, 480f)

        assertEquals(1, confirmed.size)
        assertTrue(confirmed.single().trackId > 0)
    }
}
