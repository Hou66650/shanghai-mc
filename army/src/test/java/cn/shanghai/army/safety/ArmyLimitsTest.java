package cn.shanghai.army.safety;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ArmyLimitsTest {
    @Test
    void enforcesSoldierAndVehicleCaps() {
        assertTrue(ArmyLimits.canAdd(199, ArmyLimits.MAX_SOLDIERS_PER_OWNER));
        assertFalse(ArmyLimits.canAdd(200, ArmyLimits.MAX_SOLDIERS_PER_OWNER));
        assertTrue(ArmyLimits.canAdd(499, ArmyLimits.MAX_VEHICLES_PER_OWNER));
        assertFalse(ArmyLimits.canAdd(500, ArmyLimits.MAX_VEHICLES_PER_OWNER));
    }

    @Test
    void rejectsNegativeCounts() {
        assertThrows(IllegalArgumentException.class, () -> ArmyLimits.canAdd(-1, 200));
    }
}
