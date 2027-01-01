package cn.shanghai.army.safety;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

/** The single entry point used by all custom unit and item attacks. */
public final class ArmyDamage {
    private ArmyDamage() {
    }

    public static boolean deal(LivingEntity attacker, LivingEntity target, float requestedDamage) {
        if (attacker == null || target == null || !target.isAlive() || ArmyRelations.isFriendly(attacker, target)) {
            return false;
        }
        float limitedDamage = DamageLimiter.limit(requestedDamage, target.getMaxHealth());
        if (attacker instanceof PlayerEntity player) {
            return target.damage(target.getDamageSources().playerAttack(player), limitedDamage);
        }
        return target.damage(target.getDamageSources().mobAttack(attacker), limitedDamage);
    }
}
