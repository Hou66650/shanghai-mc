package cn.shanghai.army.unit;

import cn.shanghai.army.safety.ArmyRelations;
import net.minecraft.entity.Entity;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ArmyLifecycleTest {
    @Test void environmentalDamageIsNotFriendlyFire() {
        assertFalse(ArmyRelations.isFriendly(null, null));
        assertFalse(ArmyRelations.blocksFriendlyDamage(null, null));
    }

    @Test void transfersAndChunkUnloadsKeepTheirSlot() {
        assertFalse(ArmyRosterState.releasesSlot(null));
        assertFalse(ArmyRosterState.releasesSlot(Entity.RemovalReason.UNLOADED_TO_CHUNK));
        assertFalse(ArmyRosterState.releasesSlot(Entity.RemovalReason.UNLOADED_WITH_PLAYER));
        assertFalse(ArmyRosterState.releasesSlot(Entity.RemovalReason.CHANGED_DIMENSION));
    }

    @Test void deathAndDismissalFreeTheirSlot() {
        assertTrue(ArmyRosterState.releasesSlot(Entity.RemovalReason.KILLED));
        assertTrue(ArmyRosterState.releasesSlot(Entity.RemovalReason.DISCARDED));
    }

    @Test void holdDisablesMovement() {
        assertFalse(ArmyMode.HOLD.allowsMovement());
        assertTrue(ArmyMode.FOLLOW.allowsMovement());
    }
}
