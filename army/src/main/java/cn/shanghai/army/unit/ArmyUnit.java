package cn.shanghai.army.unit;

import java.util.UUID;

public interface ArmyUnit {
    UUID armyOwnerId();

    void armyOwnerId(UUID ownerId);

    ArmyMode armyMode();

    void armyMode(ArmyMode mode);

    AmmoState ammo();

    boolean emptyMagazine();

    void resupply();
}
