package cn.shanghai.army.safety;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DamageLimiterTest {
    @Test
    void fullHealthPlayerNeedsAtLeastFourHits() {
        assertEquals(5.0f, DamageLimiter.limit(500.0f, 20.0f));
    }

    @Test
    void soldierDamageIsLimitedByRequestedDamage() {
        assertEquals(40.0f, DamageLimiter.limit(40.0f, 1_000.0f));
    }

    @Test
    void largeHitAgainstVehicleIsCapped() {
        assertEquals(1_250.0f, DamageLimiter.limit(50_000.0f, 5_000.0f));
    }

    @Test
    void invalidValuesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> DamageLimiter.limit(-1.0f, 20.0f));
        assertThrows(IllegalArgumentException.class, () -> DamageLimiter.limit(1.0f, 0.0f));
        assertThrows(IllegalArgumentException.class, () -> DamageLimiter.limit(Float.NaN, 20.0f));
    }
}
