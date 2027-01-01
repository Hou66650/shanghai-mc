package cn.shanghai.army.unit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AmmoStateTest {
    @Test
    void consumesToExactlyZeroAndNeverNegative() {
        AmmoState ammo = new AmmoState(2);
        assertTrue(ammo.consumeOne());
        assertTrue(ammo.consumeOne());
        assertTrue(ammo.depleted());
        assertFalse(ammo.consumeOne());
        assertEquals(0, ammo.remaining());
    }

    @Test
    void resupplyRestoresCapacity() {
        AmmoState ammo = new AmmoState(120);
        ammo.remaining(0);
        ammo.resupply();
        assertEquals(120, ammo.remaining());
        assertFalse(ammo.depleted());
    }

    @Test
    void persistedValuesAreClamped() {
        AmmoState ammo = new AmmoState(80);
        ammo.remaining(500);
        assertEquals(80, ammo.remaining());
        ammo.remaining(-5);
        assertEquals(0, ammo.remaining());
    }
}
