package com.mango.pubserve;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SwipeDirectionLockTest {
    @Test
    public void onlyMostlyHorizontalMovesChangeTab() {
        assertTrue(SwipeDirectionLock.isSideways(-100, 20));
        assertTrue(SwipeDirectionLock.isSideways(100, -60));
        assertFalse(SwipeDirectionLock.isSideways(-60, -100));
        assertFalse(SwipeDirectionLock.isSideways(100, 100));
        assertFalse(SwipeDirectionLock.isSideways(0, 100));
    }
}
