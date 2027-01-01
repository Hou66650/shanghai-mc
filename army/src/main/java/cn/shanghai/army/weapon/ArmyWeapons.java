package cn.shanghai.army.weapon;

import cn.shanghai.army.ShanghaiArmyMod;
import cn.shanghai.army.config.ArmyConfig;
import cn.shanghai.army.safety.ArmyDamage;
import cn.shanghai.army.safety.ArmyRelations;
import cn.shanghai.army.unit.ArmyUnit;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public final class ArmyWeapons {
    public static final int MAX_AREA_TARGETS = 24;
    public static final double MAX_ENTITY_BLAST_RADIUS = 3.5;

    private ArmyWeapons() {
    }

    public static HitResult raycast(LivingEntity shooter, double range) {
        Vec3d start = shooter.getCameraPosVec(1.0f);
        Vec3d direction = shooter.getRotationVec(1.0f);
        Vec3d end = start.add(direction.multiply(range));
        BlockHitResult blockHit = shooter.getWorld().raycast(new RaycastContext(
                start, end, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, shooter));
        double maxDistanceSq = start.squaredDistanceTo(blockHit.getPos());
        Box searchBox = shooter.getBoundingBox().stretch(direction.multiply(range)).expand(1.0);
        EntityHitResult entityHit = ProjectileUtil.raycast(
                shooter,
                start,
                end,
                searchBox,
                entity -> entity instanceof LivingEntity living && living.isAlive() && !ArmyRelations.isFriendly(shooter, entity),
                maxDistanceSq
        );
        return entityHit == null ? blockHit : entityHit;
    }

    public static void tracer(ServerWorld world, LivingEntity shooter, Vec3d end) {
        Vec3d start = shooter.getEyePos();
        double distance = start.distanceTo(end);
        int steps = Math.min(24, Math.max(2, (int) Math.ceil(distance)));
        for (int i = 1; i <= steps; i++) {
            Vec3d point = start.lerp(end, (double) i / steps);
            world.spawnParticles(ParticleTypes.END_ROD, point.x, point.y, point.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        world.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(),
                SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, SoundCategory.NEUTRAL, 0.35f, 1.8f);
    }

    public static void fireArea(ServerWorld world, LivingEntity attacker, Vec3d center, double requestedRadius, float requestedDamage) {
        double radius = Math.max(0.5, Math.min(MAX_ENTITY_BLAST_RADIUS, requestedRadius));
        Box area = new Box(center, center).expand(radius);
        List<Entity> targets = world.getOtherEntities(attacker, area,
                entity -> entity instanceof LivingEntity living && living.isAlive()
                        && entity.getPos().distanceTo(center) <= radius
                        && !ArmyRelations.isFriendly(attacker, entity));
        targets.stream()
                .sorted(Comparator.comparingDouble(entity -> entity.squaredDistanceTo(center)))
                .limit(MAX_AREA_TARGETS)
                .forEach(entity -> {
                    double distance = entity.getPos().distanceTo(center);
                    float falloff = (float) Math.max(0.5, 1.0 - distance / (radius * 2.0));
                    ArmyDamage.deal(attacker, (LivingEntity) entity, requestedDamage * falloff);
                });

        if (ShanghaiArmyMod.config().terrainDestruction()) {
            destroyTerrain(world, attacker, center);
        }
        world.spawnParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 1, 0.0, 0.0, 0.0, 0.0);
        world.spawnParticles(ParticleTypes.CLOUD, center.x, center.y, center.z, 12, 0.5, 0.5, 0.5, 0.02);
        world.playSound(null, center.x, center.y, center.z,
                SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.NEUTRAL, 0.6f, 1.25f);
    }

    private static void destroyTerrain(ServerWorld world, LivingEntity attacker, Vec3d center) {
        PlayerEntity actor = terrainActor(world, attacker);
        if (actor == null) {
            return;
        }
        ArmyConfig config = ShanghaiArmyMod.config();
        int radius = (int) Math.floor(config.terrainRadius());
        BlockPos origin = BlockPos.ofFloored(center);
        int broken = 0;
        for (BlockPos pos : BlockPos.iterate(origin.add(-radius, -radius, -radius), origin.add(radius, radius, radius))) {
            if (broken >= config.blockBreaksPerShot() || pos.getSquaredDistance(origin) > config.terrainRadius() * config.terrainRadius()) {
                continue;
            }
            BlockState state = world.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty() || state.getHardness(world, pos) < 0.0f
                    || !world.canPlayerModifyAt(actor, pos)) {
                continue;
            }
            if (world.breakBlock(pos, false, attacker)) {
                broken++;
            }
        }
    }

    private static PlayerEntity terrainActor(ServerWorld world, LivingEntity attacker) {
        if (attacker instanceof PlayerEntity player) {
            return player;
        }
        if (attacker instanceof ArmyUnit unit) {
            UUID ownerId = unit.armyOwnerId();
            if (ownerId != null) {
                return world.getServer().getPlayerManager().getPlayer(ownerId);
            }
        }
        return null;
    }
}
