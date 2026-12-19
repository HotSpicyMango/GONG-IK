package com.mango.pubserve;

import static org.junit.Assert.assertEquals;

import java.util.Calendar;
import java.util.GregorianCalendar;
import org.junit.Test;

public class FirstYearLockTest {
    @Test
    public void locksOnFirstAnniversary() {
        assertLockStart(new GregorianCalendar(2023, Calendar.MAY, 15),
                new GregorianCalendar(2024, Calendar.MAY, 15));
    }

    @Test
    public void leapDayLocksOnMarchFirst() {
        assertLockStart(new GregorianCalendar(2028, Calendar.FEBRUARY, 29),
                new GregorianCalendar(2029, Calendar.MARCH, 1));
    }

    private static void assertLockStart(Calendar enlist, Calendar expected) {
        assertEquals(expected.getTime(), MainActivity.firstYearLockStart(enlist).getTime());
    }
}
