package cn.shanghai.highspeed.train;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Enforces a conservative headway between loaded consists on the same track corridor. */
public final class TrainDispatcher {
    private static final double HEADWAY = 190.0;
    private static final double SCAN_RANGE = 230.0;

    public static double applyHeadway(HsrCarEntity train, double desiredSpeed) {
        if (!(train.getWorld() instanceof ServerWorld world) || desiredSpeed <= 0) return desiredSpeed;
        Vec3d pos = train.getPos();
        Box area = new Box(pos.x - SCAN_RANGE, pos.y - 32, pos.z - SCAN_RANGE,
                pos.x + SCAN_RANGE, pos.y + 32, pos.z + SCAN_RANGE);
        double limited = desiredSpeed;
        double yaw = Math.toRadians(train.getYaw());
        double forwardX = -Math.sin(yaw);
        double forwardZ = Math.cos(yaw);
        for (HsrCarEntity other : world.getEntitiesByClass(HsrCarEntity.class, area,
                car -> car.isLead() && car != train && !car.trainId().equals(train.trainId()))) {
            Vec3d delta = other.getPos().subtract(pos);
            double ahead = delta.x * forwardX + delta.z * forwardZ;
            double lateral = Math.abs(delta.x * forwardZ - delta.z * forwardX);
            if (ahead > 0 && ahead < SCAN_RANGE && lateral < 6 && Math.abs(delta.y) < 8) {
                double factor = Math.max(0, Math.min(1, (ahead - HEADWAY) / 30.0));
                limited = Math.min(limited, desiredSpeed * factor);
            }
        }
        return limited;
    }

    private TrainDispatcher() {
    }
}
