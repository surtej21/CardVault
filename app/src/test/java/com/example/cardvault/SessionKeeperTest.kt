package com.example.cardvault

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionKeeperTest {
    @Test fun resumeDoesNotExtendTheDeadline() {
        SessionKeeper.start(100L)
        assertEquals(20_000L, SessionKeeper.remaining(40_100L))
        assertEquals(0L, SessionKeeper.remaining(60_100L))
        assertFalse(SessionKeeper.interact(60_100L))
        assertEquals(0L, SessionKeeper.remaining(180_000L))
    }

    @Test fun activityBeforeTimeoutExtendsTheDeadline() {
        SessionKeeper.start(100L)
        assertTrue(SessionKeeper.interact(60_099L))
        assertEquals(59_999L, SessionKeeper.remaining(60_100L))
        assertFalse(SessionKeeper.interact(125_000L))
    }
}
