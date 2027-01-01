package cn.shanghai.army.unit;

import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ArmyRosterStateTest {
    @Test
    void persistsCapsEvenWhenEntitiesAreNotLoaded() {
        ArmyRosterState roster = new ArmyRosterState();
        UUID owner = UUID.randomUUID();
        for (int i = 0; i < 200; i++) {
            assertTrue(roster.register(UUID.randomUUID(), owner, ArmyRosterState.UnitType.SOLDIER));
        }
        UUID extra = UUID.randomUUID();
        assertFalse(roster.register(extra, owner, ArmyRosterState.UnitType.SOLDIER));
        assertEquals(200, roster.count(owner, ArmyRosterState.UnitType.SOLDIER));

        NbtCompound saved = roster.writeNbt(new NbtCompound());
        ArmyRosterState reloaded = ArmyRosterState.fromNbt(saved);
        assertEquals(200, reloaded.count(owner, ArmyRosterState.UnitType.SOLDIER));
        assertFalse(reloaded.register(extra, owner, ArmyRosterState.UnitType.SOLDIER));
    }

    @Test
    void registrationIsIdempotentAndReleasedSlotCanBeReused() {
        ArmyRosterState roster = new ArmyRosterState();
        UUID owner = UUID.randomUUID();
        UUID unit = UUID.randomUUID();
        assertTrue(roster.register(unit, owner, ArmyRosterState.UnitType.VEHICLE));
        assertTrue(roster.register(unit, owner, ArmyRosterState.UnitType.VEHICLE));
        assertEquals(1, roster.count(owner, ArmyRosterState.UnitType.VEHICLE));
        roster.unregister(unit);
        assertEquals(0, roster.count(owner, ArmyRosterState.UnitType.VEHICLE));
        assertTrue(roster.register(UUID.randomUUID(), owner, ArmyRosterState.UnitType.VEHICLE));
    }

    @Test
    void ownersHaveIndependentCaps() {
        ArmyRosterState roster = new ArmyRosterState();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        for (int i = 0; i < 200; i++) {
            roster.register(UUID.randomUUID(), first, ArmyRosterState.UnitType.SOLDIER);
        }
        assertTrue(roster.register(UUID.randomUUID(), second, ArmyRosterState.UnitType.SOLDIER));
        assertEquals(1, roster.count(second, ArmyRosterState.UnitType.SOLDIER));
    }
}
