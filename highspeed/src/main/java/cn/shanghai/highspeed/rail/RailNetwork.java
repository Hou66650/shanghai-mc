package cn.shanghai.highspeed.rail;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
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

    public static Optional<TrackPoint> pointBehind(ServerWorld world, BlockPos start, BlockPos preferredForward, double distance) {
        List<BlockPos> path = new ArrayList<>();
        BlockPos current = start;
        BlockPos previous = preferredForward;
        for (int i = 0; i < 256; i++) {
            path.add(current);
            Optional<BlockPos> next = next(world, current, previous);
            if (next.isEmpty()) break;
            previous = current;
            current = next.get();
        }
        if (distance == 0) return Optional.of(new TrackPoint(Vec3d.ofCenter(start), start));
        double traversed = 0;
        for (int i = 1; i < path.size(); i++) {
            Vec3d from = Vec3d.ofCenter(path.get(i - 1));
            Vec3d to = Vec3d.ofCenter(path.get(i));
            double segment = from.distanceTo(to);
            if (traversed + segment >= distance) {
                double amount = (distance - traversed) / segment;
                return Optional.of(new TrackPoint(from.lerp(to, amount), path.get(i - 1)));
            }
            traversed += segment;
        }
        return Optional.empty();
    }

    public static double distanceToStop(ServerWorld world, BlockPos current, BlockPos previous, double progress, int lookahead) {
        double distance = -progress;
        BlockPos node = current;
        BlockPos behind = previous;
        for (int i = 0; i < lookahead; i++) {
            Optional<BlockPos> next = next(world, node, behind);
            if (next.isEmpty()) return Math.max(0, distance);
            BlockPos following = next.get();
            distance += Vec3d.ofCenter(node).distanceTo(Vec3d.ofCenter(following));
            behind = node;
            node = following;
            if (world.getBlockState(node).getBlock() instanceof StationTrackBlock) return Math.max(0, distance);
        }
        return Double.POSITIVE_INFINITY;
    }

    public record TrackPoint(Vec3d position, BlockPos node) {
    }

    private RailNetwork() {
    }
}
