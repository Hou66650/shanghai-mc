package cn.shanghai.highspeed.rail;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class RailConstruction {
    public static final int MAX_BLOCKS = 2048;

    public record Result(int placed, int skipped, boolean elevated) {
    }

    public static Result build(ServerWorld world, BlockPos start, BlockPos end, boolean elevated) {
        List<BlockPos> route = route(start, end);
        if (route.isEmpty() || route.size() > MAX_BLOCKS) {
            return new Result(0, route.size(), elevated);
        }
        int placed = 0;
        int skipped = 0;
        for (int i = 0; i < route.size(); i++) {
            BlockPos pos = route.get(i);
            BlockPos before = i > 0 ? route.get(i - 1) : null;
            BlockPos after = i + 1 < route.size() ? route.get(i + 1) : null;
            Direction facing = direction(pos, after != null ? after : before);
            if (facing == null) facing = Direction.NORTH;
            RailSlope slope = slope(pos, after != null ? after : before);
            BlockState existing = world.getBlockState(pos);
            if (!existing.isAir() && !(existing.getBlock() instanceof TrackBlock)) {
                skipped++;
                continue;
            }
            if (existing.getBlock() != ModBlocks.CURVE_TRACK) {
                Block block = existing.getBlock() instanceof StationTrackBlock ? ModBlocks.STATION_TRACK : ModBlocks.TRACK;
                world.setBlockState(pos, block.getDefaultState().with(TrackBlock.FACING, facing).with(TrackBlock.SLOPE, slope));
            }
            placed++;
            if (elevated && world.getBlockState(pos.down()).isAir()) {
                world.setBlockState(pos.down(), ModBlocks.BRIDGE.getDefaultState().with(BridgeBlock.FACING, facing));
            }
            if (i % 6 == 0 && world.getBlockState(pos.up()).isAir()) {
                world.setBlockState(pos.up(), ModBlocks.CATENARY.getDefaultState().with(CatenaryBlock.FACING, facing));
            }
        }
        return new Result(placed, skipped, elevated);
    }

    public static List<BlockPos> route(BlockPos start, BlockPos end) {
        Set<BlockPos> route = new LinkedHashSet<>();
        if (start.getX() != end.getX() && start.getZ() != end.getZ()) {
            BlockPos corner = new BlockPos(end.getX(), start.getY(), start.getZ());
            segment(start, corner, route);
            segment(corner, end, route);
        } else {
            segment(start, end, route);
        }
        return new ArrayList<>(route);
    }

    private static void segment(BlockPos start, BlockPos end, Set<BlockPos> output) {
        int dx = end.getX() - start.getX();
        int dy = end.getY() - start.getY();
        int dz = end.getZ() - start.getZ();
        int steps = Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz)));
        for (int i = 0; i <= steps; i++) {
            output.add(new BlockPos(
                    start.getX() + Math.round((float) dx * i / Math.max(1, steps)),
                    start.getY() + Math.round((float) dy * i / Math.max(1, steps)),
                    start.getZ() + Math.round((float) dz * i / Math.max(1, steps))));
        }
    }

    private static Direction direction(BlockPos from, BlockPos to) {
        if (to == null) return null;
        int dx = to.getX() - from.getX();
        int dz = to.getZ() - from.getZ();
        if (Math.abs(dx) > Math.abs(dz)) return dx > 0 ? Direction.EAST : Direction.WEST;
        if (dz != 0) return dz > 0 ? Direction.SOUTH : Direction.NORTH;
        if (dx != 0) return dx > 0 ? Direction.EAST : Direction.WEST;
        return null;
    }

    private static RailSlope slope(BlockPos from, BlockPos to) {
        if (to == null || to.getY() == from.getY()) return RailSlope.FLAT;
        return to.getY() > from.getY() ? RailSlope.ASCENDING : RailSlope.DESCENDING;
    }

    private RailConstruction() {
    }
}
