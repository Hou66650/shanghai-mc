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
        result.removeIf(candidate -> !connected(world, pos, candidate));
        result.sort(Comparator.comparingLong(BlockPos::asLong));
        return result;
    }

    private static boolean connected(World world, BlockPos from, BlockPos to) {
        int dx = to.getX() - from.getX();
        int dz = to.getZ() - from.getZ();
        Direction direction = dx > 0 ? Direction.EAST : dx < 0 ? Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
        return accepts(world.getBlockState(from), direction) && accepts(world.getBlockState(to), direction.getOpposite());
    }

    private static boolean accepts(net.minecraft.block.BlockState state, Direction direction) {
        if (state.getBlock() != ModBlocks.CURVE_TRACK) return true;
        Direction facing = state.get(TrackBlock.FACING);
        return direction == facing || direction == facing.rotateYClockwise();
    }

    private static boolean isCurve(World world, BlockPos pos) {
        return world.getBlockState(pos).getBlock() == ModBlocks.CURVE_TRACK;
    }

    private static Vec3d boundary(BlockPos pos, BlockPos neighbor) {
        return Vec3d.ofCenter(pos).add(Math.signum(neighbor.getX() - pos.getX()) * .5, 0,
                Math.signum(neighbor.getZ() - pos.getZ()) * .5);
    }

    /** Position on a rail segment, including a continuous quarter-circle inside curve blocks. */
    public static Vec3d position(World world, BlockPos current, BlockPos previous, BlockPos next, double progress) {
        double amount = Math.max(0, Math.min(1, progress));
        if (isCurve(world, current) && previous != null && next != null) {
            Direction facing = world.getBlockState(current).get(TrackBlock.FACING);
            return curvePosition(current, facing, facing.rotateYClockwise(), amount, previous, next);
        }
        Vec3d from = previous != null && isCurve(world, previous) ? boundary(current, previous) : Vec3d.ofCenter(current);
        Vec3d to = next == null ? Vec3d.ofCenter(current) : isCurve(world, next) ? boundary(current, next) : Vec3d.ofCenter(next);
        return from.lerp(to, amount);
    }

    private static Vec3d curvePosition(BlockPos pos, Direction first, Direction second, double progress,
                                       BlockPos previous, BlockPos next) {
        Direction entry = directionBetween(pos, previous);
        Direction exit = directionBetween(pos, next);
        if (entry == null || exit == null || (entry != first && entry != second) || (exit != first && exit != second) || entry == exit) {
            return Vec3d.ofCenter(pos);
        }
        return curvePosition(pos, entry, exit, progress);
    }

    private static Direction directionBetween(BlockPos from, BlockPos to) {
        int dx = to.getX() - from.getX();
        int dz = to.getZ() - from.getZ();
        if (dx > 0) return Direction.EAST;
        if (dx < 0) return Direction.WEST;
        if (dz > 0) return Direction.SOUTH;
        if (dz < 0) return Direction.NORTH;
        return null;
    }

    /** Public for deterministic geometry tests; entry and exit must be perpendicular. */
    public static Vec3d curvePosition(BlockPos pos, Direction entry, Direction exit, double progress) {
        Vec3d center = Vec3d.ofCenter(pos).add(entry.getOffsetX() * .5, 0, entry.getOffsetZ() * .5)
                .add(exit.getOffsetX() * .5, 0, exit.getOffsetZ() * .5);
        double start = Math.atan2(-exit.getOffsetZ(), -exit.getOffsetX());
        double end = Math.atan2(-entry.getOffsetZ(), -entry.getOffsetX());
        double delta = end - start;
        while (delta > Math.PI) delta -= Math.PI * 2;
        while (delta < -Math.PI) delta += Math.PI * 2;
        double angle = start + delta * Math.max(0, Math.min(1, progress));
        return center.add(Math.cos(angle) * .5, 0, Math.sin(angle) * .5);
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
