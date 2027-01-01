package cn.shanghai.army.safety;

/** Shared damage limiter for every player weapon and autonomous army unit. */
public final class DamageLimiter {
    public static final float MAX_HEALTH_FRACTION_PER_HIT = 0.25f;

    private DamageLimiter() {
    }

    /**
     * Limits one hit to at most 25% of the target's maximum health.
     * A full-health target therefore needs at least four successful hits.
     */
    public static float limit(float requestedDamage, float targetMaxHealth) {
        if (!Float.isFinite(requestedDamage) || requestedDamage < 0.0f) {
            throw new IllegalArgumentException("requestedDamage must be finite and non-negative");
        }
        if (!Float.isFinite(targetMaxHealth) || targetMaxHealth <= 0.0f) {
            throw new IllegalArgumentException("targetMaxHealth must be finite and positive");
        }
        return Math.min(requestedDamage, targetMaxHealth * MAX_HEALTH_FRACTION_PER_HIT);
    }
}
