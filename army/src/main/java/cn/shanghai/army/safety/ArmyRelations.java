package cn.shanghai.army.safety;

import cn.shanghai.army.unit.ArmyUnit;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.UUID;

public final class ArmyRelations {
    private ArmyRelations() {
    }

    public static boolean isFriendly(Entity attacker, Entity target) {
        if (attacker == null || attacker == target) {
            return true;
        }
        UUID attackerOwner = ownerOf(attacker);
        UUID targetOwner = ownerOf(target);
        if (attackerOwner != null && attackerOwner.equals(targetOwner)) {
            return true;
        }
        if (attackerOwner != null && target instanceof PlayerEntity player) {
            return attackerOwner.equals(player.getUuid());
        }
        if (targetOwner != null && attacker instanceof PlayerEntity player) {
            return targetOwner.equals(player.getUuid());
        }
        return false;
    }

    public static boolean isEnemy(ArmyUnit unit, LivingEntity target) {
        if (!target.isAlive() || isFriendly((Entity) unit, target)) {
            return false;
        }
        if (target instanceof ArmyUnit) {
            return true;
        }
        return target instanceof HostileEntity;
    }

    public static UUID ownerOf(Entity entity) {
        return entity instanceof ArmyUnit unit ? unit.armyOwnerId() : null;
    }
}
