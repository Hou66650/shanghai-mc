package cn.shanghai.army.config;

/** Server-authoritative safety settings. Terrain destruction is opt-in. */
public final class ArmyConfig {
    public static final int MAX_BLOCK_BREAKS_PER_SHOT = 64;
    public static final double MAX_TERRAIN_RADIUS = 3.0;

    private boolean terrainDestruction = false;
    private int blockBreaksPerShot = MAX_BLOCK_BREAKS_PER_SHOT;
    private double terrainRadius = MAX_TERRAIN_RADIUS;

    public boolean terrainDestruction() {
        return terrainDestruction;
    }

    public void terrainDestruction(boolean enabled) {
        this.terrainDestruction = enabled;
    }

    public int blockBreaksPerShot() {
        return blockBreaksPerShot;
    }

    public double terrainRadius() {
        return terrainRadius;
    }

    /** Keeps edited or corrupted config files within the non-WMD safety envelope. */
    public void sanitize() {
        blockBreaksPerShot = Math.max(0, Math.min(MAX_BLOCK_BREAKS_PER_SHOT, blockBreaksPerShot));
        if (!Double.isFinite(terrainRadius)) {
            terrainRadius = MAX_TERRAIN_RADIUS;
        }
        terrainRadius = Math.max(0.0, Math.min(MAX_TERRAIN_RADIUS, terrainRadius));
    }
}
