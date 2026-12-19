package com.mango.pubserve;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TabScrubberTest {
    @Test
    public void positionFollowsFingerAndStaysInsideTabs() {
        assertEquals(0f, TabScrubber.positionAt(50, 600, 6), 0.001f);
        assertEquals(1.5f, TabScrubber.positionAt(200, 600, 6), 0.001f);
        assertEquals(0f, TabScrubber.positionAt(-80, 600, 6), 0.001f);
        assertEquals(5f, TabScrubber.positionAt(900, 600, 6), 0.001f);
    }
}
