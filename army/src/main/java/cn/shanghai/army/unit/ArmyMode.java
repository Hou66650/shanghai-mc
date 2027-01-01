package cn.shanghai.army.unit;

public enum ArmyMode {
    FOLLOW,
    HOLD;

    public boolean allowsMovement() {
        return this == FOLLOW;
    }
}
