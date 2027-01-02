package cn.shanghai.highspeed.rail;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class RailNetwork {
    private static final Direction[] HORIZONTAL = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    public static List<BlockPos> neighbors(World world, BlockPos pos) {
        List<BlockPos> result = new ArrayList<>(4);
        for (Direction direction : HORIZONTAL) {
            for (int dy = -1; dy <= 1; dy++) {
                BlockPos candidate = pos.offset(direction).up(dy);
                if (TrackBlock.isTrack(world.getBlockState(candidate))) {
                    result.add(candidate);
                }
            }
        }
        result.sort(Comparator.comparingLong(BlockPos::asLong));
        return result;
    }

    public static Optional<BlockPos> next(ServerWorld world, BlockPos current, BlockPos previous) {
        List<BlockPos> candidates = neighbors(world, current);
        candidates.remove(previous);
        if (candidates.isEmpty()) {
            return Optional.empty();
        }
        Optional<BlockPos> selected = SwitchState.get(world).selected(current).filter(candidates::contains);
        return Optional.of(selected.orElse(candidates.get(0)));
    }

    public static Optional<BlockPos> cycle(ServerWorld world, BlockPos junction) {
        List<BlockPos> candidates = neighbors(world, junction);
        if (candidates.size() < 3) {
            return Optional.empty();
        }
        Optional<BlockPos> current = SwitchState.get(world).selected(junction);
        int index = current.map(candidates::indexOf).orElse(-1);
        BlockPos selected = candidates.get(Math.floorMod(index + 1, candidates.size()));
        SwitchState.get(world).select(junction, selected);
        return Optional.of(selected);
    }

    private RailNetwork() {
    }
}
