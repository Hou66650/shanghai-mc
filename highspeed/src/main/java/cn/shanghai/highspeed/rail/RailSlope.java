package cn.shanghai.highspeed.rail;

import net.minecraft.util.StringIdentifiable;

public enum RailSlope implements StringIdentifiable {
    FLAT("flat"),
    ASCENDING("ascending"),
    DESCENDING("descending");

    private final String name;

    RailSlope(String name) {
        this.name = name;
    }

    @Override
    public String asString() {
        return name;
    }
}
