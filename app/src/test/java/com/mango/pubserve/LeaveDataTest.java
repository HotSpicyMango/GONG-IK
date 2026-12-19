package com.mango.pubserve;

import static org.junit.Assert.*;

import com.mango.pubserve.MainActivity.LeaveData;
import org.junit.Test;

public class LeaveDataTest {
    @Test
    public void subtract_borrowsAcrossUnits() {
        LeaveData leave = new LeaveData(2, 0, 0);
        assertTrue(leave.subtract(LeaveData.toMinutes(0, 9, 30)));
        assertEquals(0, leave.getDays());
        assertEquals(6, leave.getHours());
        assertEquals(30, leave.getMinutes());
    }

    @Test
    public void subtract_allowsExactlyRemaining() {
        LeaveData leave = new LeaveData(1, 0, 0);
        assertTrue(leave.subtract(LeaveData.toMinutes(1, 0, 0)));
        assertEquals(0, leave.toMinutes());
    }

    @Test
    public void subtract_rejectsMoreThanRemainingWithoutOverflow() {
        LeaveData leave = new LeaveData(1, 0, 0);
        assertFalse(leave.subtract(LeaveData.toMinutes(1, 0, 1)));
        int max = Integer.MAX_VALUE;
        assertFalse(leave.subtract(LeaveData.toMinutes(max, max, max)));
        assertEquals(480, leave.toMinutes());
    }
}
