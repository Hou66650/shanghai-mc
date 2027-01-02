package cn.shanghai.highspeed.rail;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RailConstructionTest {
    @Test
    void straightRouteIncludesBothEndpoints() {
        List<BlockPos> route = RailConstruction.route(new BlockPos(0, 70, 0), new BlockPos(10, 70, 0));
        assertEquals(11, route.size());
        assertEquals(new BlockPos(0, 70, 0), route.get(0));
        assertEquals(new BlockPos(10, 70, 0), route.get(10));
    }

    @Test
    void diagonalRouteUsesOneContinuousLShapedCorner() {
        List<BlockPos> route = RailConstruction.route(new BlockPos(0, 70, 0), new BlockPos(8, 70, 5));
        assertEquals(14, route.size());
        assertEquals(new BlockPos(8, 70, 0), route.get(8));
        assertEquals(new BlockPos(8, 70, 5), route.get(13));
    }

    @Test
    void slopeIsDistributedAlongTheRoute() {
        List<BlockPos> route = RailConstruction.route(new BlockPos(0, 70, 0), new BlockPos(8, 74, 0));
        assertEquals(9, route.size());
        assertEquals(70, route.get(0).getY());
        assertEquals(74, route.get(8).getY());
    }
}
