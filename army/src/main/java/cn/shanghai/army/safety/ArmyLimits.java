package cn.shanghai.army.safety;

/** Hard capacity limits. These values are deliberately not configurable upwards. */
public final class ArmyLimits {
    public static final int MAX_SOLDIERS_PER_OWNER = 200;
    public static final int MAX_VEHICLES_PER_OWNER = 500;
    public static final float SOLDIER_HEALTH = 1_000.0f;
    public static final float VEHICLE_HEALTH = 5_000.0f;
    public static final int SOLDIER_AMMO_CAPACITY = 120;
    public static final int VEHICLE_AMMO_CAPACITY = 80;

    private ArmyLimits() {
    }

    public static boolean canAdd(int currentCount, int limit) {
        if (currentCount < 0) {
            throw new IllegalArgumentException("currentCount must be non-negative");
        }
        return currentCount < limit;
    }
}
