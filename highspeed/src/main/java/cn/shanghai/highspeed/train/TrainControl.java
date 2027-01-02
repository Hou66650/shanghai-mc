package cn.shanghai.highspeed.train;

public final class TrainControl {
    public static final double MAX_AUTOMATIC_SPEED = 1.5;
    public static final double SERVICE_BRAKE = 0.035;

    /** Speed in blocks/tick that still permits a comfortable stop before distance. */
    public static double brakingSpeed(double distance) {
        if (Double.isInfinite(distance) || distance > 1000) return MAX_AUTOMATIC_SPEED;
        double usable = Math.max(0, distance - 0.10);
        return Math.min(MAX_AUTOMATIC_SPEED, Math.sqrt(2 * SERVICE_BRAKE * usable));
    }

    private TrainControl() {
    }
}
