package com.example.cardvault

import org.junit.Assert.*
import org.junit.Test

class CardMotionTest {
    @Test fun separatesTapsFromVerticalAndDiagonalMovement() {
        assertEquals(CardGesture.PENDING, CardMotion.gesture(-7f, 5f, 8))
        assertEquals(CardGesture.SCROLL, CardMotion.gesture(-15f, 16f, 8))
        assertEquals(CardGesture.SCROLL, CardMotion.gesture(1f, -18f, 8))
        assertEquals(CardGesture.SWIPE, CardMotion.gesture(-44f, 12f, 8))
    }

    @Test fun smallNudgesPreserveTheCurrentState() {
        assertFalse(CardMotion.shouldOpen(false, 0.25f, -20f))
        assertTrue(CardMotion.shouldOpen(true, 0.8f, 10f))
        assertTrue(CardMotion.shouldOpen(false, 0.5f, 0f))
        assertFalse(CardMotion.shouldOpen(true, 0.5f, 0f))
    }

    @Test fun fastFlicksOverrideDistanceInBothDirections() {
        assertTrue(CardMotion.shouldOpen(false, 0.1f, -900f))
        assertFalse(CardMotion.shouldOpen(true, 0.9f, 900f))
    }

    @Test fun tiltIsBoundedAtEdgesAndNeutralInTheCenter() {
        assertEquals(-1f, CardMotion.tilt(-50f, 100), 0f)
        assertEquals(1f, CardMotion.tilt(200f, 100), 0f)
        assertEquals(0f, CardMotion.tilt(50f, 100), 0f)
        assertEquals(0f, CardMotion.tilt(50f, 0), 0f)
    }
}
