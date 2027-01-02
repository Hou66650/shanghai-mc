package cn.shanghai.highspeed.item;

import cn.shanghai.highspeed.train.HsrCarEntity;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** Pure consist layout, shared by ground and track placement. */
public final class TrainSpawnLayout {
    public static Vec3d carPosition(Vec3d origin, Direction forward, int carIndex) {
        return origin.subtract(new Vec3d(forward.getOffsetX(), 0, forward.getOffsetZ())
                .multiply(carIndex * HsrCarEntity.CAR_SPACING));
    }

    private TrainSpawnLayout() {
    }
}
