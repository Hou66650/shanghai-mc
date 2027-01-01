package cn.shanghai.army.unit;

import cn.shanghai.army.safety.ArmyLimits;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Persistent roster: unloaded units continue to count against their owner's cap. */
public final class ArmyRosterState extends PersistentState {
    private static final String STATE_NAME = "shanghai_army_roster";
    private final Map<UUID, UnitRecord> units = new HashMap<>();

    public enum UnitType {
        SOLDIER(ArmyLimits.MAX_SOLDIERS_PER_OWNER),
        VEHICLE(ArmyLimits.MAX_VEHICLES_PER_OWNER);

        private final int limit;

        UnitType(int limit) {
            this.limit = limit;
        }
    }

    private record UnitRecord(UUID owner, UnitType type) {
    }

    public static ArmyRosterState get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(
                ArmyRosterState::fromNbt, ArmyRosterState::new, STATE_NAME);
    }

    public static UnitType typeOf(Entity entity) {
        if (entity instanceof ArmySoldierEntity) {
            return UnitType.SOLDIER;
        }
        if (entity instanceof ArmyVehicleEntity) {
            return UnitType.VEHICLE;
        }
        return null;
    }

    /** Registration is idempotent so command pre-registration and entity loading do not double-count. */
    public boolean register(UUID unitId, UUID owner, UnitType type) {
        UnitRecord existing = units.get(unitId);
        if (existing != null) {
            return existing.owner.equals(owner) && existing.type == type;
        }
        if (count(owner, type) >= type.limit) {
            return false;
        }
        units.put(unitId, new UnitRecord(owner, type));
        markDirty();
        return true;
    }

    // A chunk unload and a dimension transfer both remove the current entity instance.
    // The UUID still owns its slot until death or an explicit discard.
    public static boolean releasesSlot(Entity.RemovalReason reason) {
        return reason != null && reason.shouldDestroy();
    }

    public void unregister(UUID unitId) {
        if (units.remove(unitId) != null) {
            markDirty();
        }
    }

    public int count(UUID owner, UnitType type) {
        int count = 0;
        for (UnitRecord record : units.values()) {
            if (record.owner.equals(owner) && record.type == type) {
                count++;
            }
        }
        return count;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        NbtList list = new NbtList();
        for (Map.Entry<UUID, UnitRecord> entry : units.entrySet()) {
            NbtCompound value = new NbtCompound();
            value.putUuid("Unit", entry.getKey());
            value.putUuid("Owner", entry.getValue().owner);
            value.putString("Type", entry.getValue().type.name());
            list.add(value);
        }
        nbt.put("Units", list);
        return nbt;
    }

    static ArmyRosterState fromNbt(NbtCompound nbt) {
        ArmyRosterState state = new ArmyRosterState();
        NbtList list = nbt.getList("Units", NbtElement.COMPOUND_TYPE);
        for (NbtElement element : list) {
            NbtCompound value = (NbtCompound) element;
            try {
                UnitType type = UnitType.valueOf(value.getString("Type"));
                UUID owner = value.getUuid("Owner");
                state.register(value.getUuid("Unit"), owner, type);
            } catch (IllegalArgumentException ignored) {
                // Skip malformed records rather than preventing the world from loading.
            }
        }
        state.setDirty(false);
        return state;
    }
}
