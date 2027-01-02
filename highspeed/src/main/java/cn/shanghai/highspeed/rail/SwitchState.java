package cn.shanghai.highspeed.rail;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Persists the selected exit for every junction in a world. */
public final class SwitchState extends PersistentState {
    private static final String DATA_NAME = "yunhai_hsr_switches";
    private final Map<Long, Long> selections = new HashMap<>();

    public static SwitchState get(ServerWorld world) {
        return world.getPersistentStateManager().getOrCreate(SwitchState::fromNbt, SwitchState::new, DATA_NAME);
    }

    public Optional<BlockPos> selected(BlockPos junction) {
        long selected = selections.getOrDefault(junction.asLong(), Long.MIN_VALUE);
        return selected == Long.MIN_VALUE ? Optional.empty() : Optional.of(BlockPos.fromLong(selected));
    }

    public void select(BlockPos junction, BlockPos selected) {
        selections.put(junction.asLong(), selected.asLong());
        markDirty();
    }

    static SwitchState fromNbt(NbtCompound nbt) {
        SwitchState state = new SwitchState();
        NbtList list = nbt.getList("Junctions", 10);
        for (int i = 0; i < list.size(); i++) {
            NbtCompound entry = list.getCompound(i);
            state.selections.put(entry.getLong("Pos"), entry.getLong("Exit"));
        }
        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        NbtList list = new NbtList();
        selections.forEach((pos, exit) -> {
            NbtCompound entry = new NbtCompound();
            entry.putLong("Pos", pos);
            entry.putLong("Exit", exit);
            list.add(entry);
        });
        nbt.put("Junctions", list);
        return nbt;
    }
}
