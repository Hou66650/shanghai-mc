package cn.shanghai.highspeed.item;

import cn.shanghai.highspeed.train.HsrCarEntity;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TrainSpawnerItemTest {
    @Test
    void groundSpawnDoesNotRequireTrackNodes() {
        Vec3d origin = new Vec3d(10.5, 65.05, 20.5);
        Vec3d lastCar = TrainSpawnLayout.carPosition(origin, Direction.EAST, HsrCarEntity.CAR_COUNT - 1);
        assertEquals(origin.x - 7 * HsrCarEntity.CAR_SPACING, lastCar.x);
        assertEquals(origin.y, lastCar.y);
        assertEquals(origin.z, lastCar.z);
    }

    @Test
    void consistExtendsOppositeToTravelDirection() {
        Vec3d origin = new Vec3d(0, 70, 0);
        Vec3d secondCar = TrainSpawnLayout.carPosition(origin, Direction.NORTH, 1);
        assertEquals(0, secondCar.x);
        assertEquals(70, secondCar.y);
        assertEquals(HsrCarEntity.CAR_SPACING, secondCar.z);
    }
}
