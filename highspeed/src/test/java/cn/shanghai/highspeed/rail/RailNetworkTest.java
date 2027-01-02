package cn.shanghai.highspeed.rail;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RailNetworkTest {
    private static final BlockPos POS = new BlockPos(0, 64, 0);

    private static void assertVec(Vec3d expected, Vec3d actual) {
        assertEquals(expected.x, actual.x, 0.000001);
        assertEquals(expected.y, actual.y, 0.000001);
        assertEquals(expected.z, actual.z, 0.000001);
    }

    @Test
    void northEastCurveStartsAndEndsAtConnectedEdges() {
        assertVec(new Vec3d(.5, 64.5, 0), RailNetwork.curvePosition(POS, Direction.NORTH, Direction.EAST, 0));
        assertVec(new Vec3d(1, 64.5, .5), RailNetwork.curvePosition(POS, Direction.NORTH, Direction.EAST, 1));
    }

    @Test
    void curveMidpointStaysInsideTheBlock() {
        Vec3d midpoint = RailNetwork.curvePosition(POS, Direction.NORTH, Direction.EAST, .5);
        assertEquals(1 - Math.sqrt(2) / 4, midpoint.x, 0.000001);
        assertEquals(64.5, midpoint.y, 0.000001);
        assertEquals(Math.sqrt(2) / 4, midpoint.z, 0.000001);
    }

    @Test
    void reverseDirectionUsesTheSameArc() {
        Vec3d forward = RailNetwork.curvePosition(POS, Direction.NORTH, Direction.EAST, .25);
        Vec3d reverse = RailNetwork.curvePosition(POS, Direction.EAST, Direction.NORTH, .75);
        assertVec(forward, reverse);
    }
}
