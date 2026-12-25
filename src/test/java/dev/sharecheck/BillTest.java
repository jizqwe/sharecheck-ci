package dev.sharecheck;

import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;

public class BillTest {
    @Test public void exact() { assertArrayEquals(new long[]{10,10}, Bill.split(20,2).shares()); }
    @Test public void remainder() { assertArrayEquals(new long[]{4,3,3}, Bill.split(10,3).shares()); }
    @Test public void small() { assertArrayEquals(new long[]{1,0,0}, Bill.split(1,3).shares()); }
    @Test public void invalid() {
        assertThrows(IllegalArgumentException.class, () -> Bill.split(0,1));
        assertThrows(IllegalArgumentException.class, () -> Bill.split(1,0));
        assertThrows(IllegalArgumentException.class, () -> Bill.split(1,101));
    }
    @Test public void preservesTotal() {
        for (int n = 1; n <= 100; n++) {
            for (long amount : new long[]{1,99,10000,Long.MAX_VALUE}) {
                long[] parts = Bill.split(amount,n).shares();
                assertEquals(amount, Arrays.stream(parts).sum());
                assertTrue(parts[0] - parts[n-1] <= 1);
            }
        }
    }
}
