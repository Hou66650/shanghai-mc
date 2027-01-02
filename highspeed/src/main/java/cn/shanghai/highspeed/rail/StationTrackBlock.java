package cn.shanghai.highspeed.rail;

import net.minecraft.util.math.BlockPos;

public final class StationTrackBlock extends TrackBlock {
    public StationTrackBlock(Settings settings) {
        super(settings);
    }

    public static String stationName(BlockPos pos) {
        return "云海站 " + pos.getX() + " / " + pos.getZ();
    }
}
