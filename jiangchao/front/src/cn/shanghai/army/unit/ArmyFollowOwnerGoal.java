package cn.shanghai.army.unit;

import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.EnumSet;

public final class ArmyFollowOwnerGoal<T extends MobEntity & ArmyUnit> extends Goal {
    private final T unit;
    private final double speed;
    private PlayerEntity owner;

    public ArmyFollowOwnerGoal(T unit, double speed) {
        this.unit = unit;
        this.speed = speed;
        this.setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    @Override
    public boolean canStart() {
        if (!unit.armyMode().allowsMovement() || unit.armyOwnerId() == null) {
            return false;
        }
        owner = unit.getWorld().getPlayerByUuid(unit.armyOwnerId());
        return owner != null && owner.isAlive() && !owner.isSpectator() && unit.squaredDistanceTo(owner) > 64.0;
    }

    @Override
    public boolean shouldContinue() {
        return owner != null && owner.isAlive() && !owner.isSpectator() && owner.getWorld() == unit.getWorld()
                && unit.armyMode().allowsMovement() && unit.squaredDistanceTo(owner) > 16.0;
    }

    @Override
    public void start() {
        unit.getNavigation().startMovingTo(owner, speed);
    }

    @Override
    public void stop() {
        unit.getNavigation().stop();
        owner = null;
    }

    @Override
    public void tick() {
        if (owner == null || !unit.armyMode().allowsMovement() || owner.isSpectator() || owner.getWorld() != unit.getWorld()) {
            return;
        }
        unit.getLookControl().lookAt(owner, 10.0f, unit.getMaxLookPitchChange());
        if (unit.squaredDistanceTo(owner) > 2_304.0) {
            unit.teleport(owner.getX(), owner.getY(), owner.getZ());
            unit.getNavigation().stop();
        } else if (unit.age % 10 == 0) {
            unit.getNavigation().startMovingTo(owner, speed);
        }
    }
}
