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

    /** This listener applies to owner/unit interactions only, including vanilla melee. */
    public static boolean blocksFriendlyDamage(Entity attacker, Entity target) {
        return attacker != null && attacker != target
                && (attacker instanceof ArmyUnit || target instanceof ArmyUnit)
                && isFriendly(attacker, target);
    }

    public static boolean isFriendly(Entity attacker, Entity target) {
        if (attacker == null || target == null) return false;
        if (attacker == target) return true;
        UUID first = controller(attacker);
        UUID second = controller(target);
        if (first == null || second == null) return false;
        if (first.equals(second)) return true;
        // Online controllers use their actual scoreboard teams, including jcR and jcB.
        var server = attacker.getServer();
        if (server == null) return false;
        var players = server.getPlayerManager();
        var left = players.getPlayer(first);
        var right = players.getPlayer(second);
        return left != null && right != null && left.isTeammate(right);
    }

    public static boolean isEnemy(ArmyUnit unit, LivingEntity target) {
        if (target == null || !target.isAlive() || isFriendly((Entity) unit, target)) return false;
        return target instanceof ArmyUnit || target instanceof HostileEntity;
    }

    /** Autonomous splash damage must obey the same target rules as direct fire. */
    public static boolean mayHit(LivingEntity attacker, LivingEntity target) {
        if (attacker == null || target == null || !target.isAlive() || target.isSpectator()) return false;
        if (attacker instanceof ArmyUnit unit) return isEnemy(unit, target);
        return !isFriendly(attacker, target) && (target instanceof PlayerEntity
                || target instanceof ArmyUnit || target instanceof HostileEntity);
    }

    private static UUID controller(Entity entity) {
        if (entity instanceof ArmyUnit unit) return unit.armyOwnerId();
        return entity instanceof PlayerEntity player ? player.getUuid() : null;
    }
}
