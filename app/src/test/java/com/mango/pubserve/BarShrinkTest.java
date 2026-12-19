package com.mango.pubserve;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BarShrinkTest {
    private final BarShrink bar = new BarShrink(1f);

    @Test
    public void shrinksWhileReadingDownAndGrowsOnlyAfterScrollingBackEnough() {
        bar.scrolled(12, false);
        assertFalse(bar.isCompact());
        bar.scrolled(1, false);
        assertTrue(bar.isCompact());

        bar.scrolled(-24, false);
        assertTrue(bar.isCompact());
        bar.scrolled(5, false); // 방향이 바뀌면 되올린 거리를 새로 센다
        bar.scrolled(-24, false);
        assertTrue(bar.isCompact());
        bar.scrolled(-1, false);
        assertFalse(bar.isCompact());
    }

    @Test
    public void growsAtEdgeAndStartsCountingAgainAfterGrow() {
        bar.scrolled(100, false);
        bar.scrolled(5, true);
        assertFalse(bar.isCompact());

        bar.scrolled(100, false);
        bar.grow();
        bar.scrolled(1, false); // 누른 직후 조금 움직였다고 바로 다시 작아지지 않는다
        assertFalse(bar.isCompact());
    }
}
