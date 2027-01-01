package cn.shanghai.army.unit;

import cn.shanghai.army.safety.ArmyDamage;
import cn.shanghai.army.safety.ArmyLimits;
import cn.shanghai.army.safety.ArmyRelations;
import cn.shanghai.army.weapon.ArmyWeapons;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

import java.util.EnumSet;
import java.util.UUID;
import java.util.Optional;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;

public class ArmyVehicleEntity extends IronGolemEntity implements ArmyUnit {
    private static final String OWNER_KEY = "ShanghaiArmyOwner";
    private static final String MODE_KEY = "ShanghaiArmyMode";
    private static final String AMMO_KEY = "ShanghaiArmyAmmo";
    private static final String TRANSFORMED_KEY = "ShanghaiArmyMech";

    private final AmmoState ammo = new AmmoState(ArmyLimits.VEHICLE_AMMO_CAPACITY);
    private static final TrackedData<Optional<UUID>> OWNER =
            DataTracker.registerData(ArmyVehicleEntity.class, TrackedDataHandlerRegistry.OPTIONAL_UUID);
    private static final TrackedData<Boolean> EMPTY =
            DataTracker.registerData(ArmyVehicleEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    @Override
    protected void initDataTracker() {
        super.initDataTracker();
        dataTracker.startTracking(OWNER, Optional.empty());
        dataTracker.startTracking(EMPTY, false);
    }

    @Override
    public boolean emptyMagazine() {
        return dataTracker.get(EMPTY);
    }

    private ArmyMode armyMode = ArmyMode.FOLLOW;
    private boolean meleeTransformed;
    private int attackCooldown;

    public ArmyVehicleEntity(EntityType<? extends IronGolemEntity> entityType, World world) {
        super(entityType, world);
        updateAmmoName();
    }

    public static DefaultAttributeContainer.Builder createArmyAttributes() {
        return IronGolemEntity.createIronGolemAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, ArmyLimits.VEHICLE_HEALTH)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.30)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 1.0)
                .add(EntityAttributes.GENERIC_ARMOR, 8.0);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new VehicleCombatGoal());
        this.goalSelector.add(2, new ArmyFollowOwnerGoal<>(this, 1.05));
        this.goalSelector.add(5, new LookAroundGoal(this));
        this.targetSelector.add(1, new ActiveTargetGoal<>(this, MobEntity.class, 10, true, false, this::isEnemy));
    }

    private boolean isEnemy(LivingEntity target) {
        return ArmyRelations.isEnemy(this, target);
    }

    @Override
    public boolean tryAttack(Entity target) {
        return target instanceof LivingEntity living && ArmyDamage.deal(this, living, 180.0f);
    }

    @Override
    public boolean cannotDespawn() {
        return true;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        UUID ownerId = armyOwnerId();
        if (ownerId != null) {
            nbt.putString(OWNER_KEY, ownerId.toString());
        }
        nbt.putString(MODE_KEY, armyMode.name());
        nbt.putInt(AMMO_KEY, ammo.remaining());
        nbt.putBoolean(TRANSFORMED_KEY, meleeTransformed);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains(OWNER_KEY)) {
            try {
                armyOwnerId(UUID.fromString(nbt.getString(OWNER_KEY)));
            } catch (IllegalArgumentException ignored) {
                armyOwnerId(null);
            }
        }
        if (nbt.contains(MODE_KEY)) {
            try {
                armyMode = ArmyMode.valueOf(nbt.getString(MODE_KEY));
            } catch (IllegalArgumentException ignored) {
                armyMode = ArmyMode.FOLLOW;
            }
        }
        if (nbt.contains(AMMO_KEY)) {
            ammo.remaining(nbt.getInt(AMMO_KEY));
        }
        meleeTransformed = nbt.getBoolean(TRANSFORMED_KEY);
        updateAmmoName();
    }

    @Override
    public UUID armyOwnerId() {
        return dataTracker.get(OWNER).orElse(null);
    }

    @Override
    public void armyOwnerId(UUID ownerId) {
        dataTracker.set(OWNER, Optional.ofNullable(ownerId));
    }

    @Override
    public ArmyMode armyMode() {
        return armyMode;
    }

    @Override
    public void armyMode(ArmyMode mode) {
        this.armyMode = mode;
        this.getNavigation().stop();
    }

    @Override
    public AmmoState ammo() {
        return ammo;
    }

    @Override
    public void resupply() {
        ammo.resupply();
        meleeTransformed = false;
        attackCooldown = 40;
        updateAmmoName();
    }

    private void transformToMeleeMech() {
        if (meleeTransformed) {
            return;
        }
        meleeTransformed = true;
        setCustomName(Text.literal("近战高达机甲 · 弹药耗尽"));
        if (!getWorld().isClient) {
            ServerWorld world = (ServerWorld) getWorld();
            world.spawnParticles(ParticleTypes.CLOUD, getX(), getY() + 1.2, getZ(), 30, 0.8, 0.8, 0.8, 0.03);
            world.playSound(null, getX(), getY(), getZ(), SoundEvents.ENTITY_IRON_GOLEM_REPAIR, SoundCategory.NEUTRAL, 0.8f, 0.65f);
        }
    }

    private void updateAmmoName() {
        dataTracker.set(EMPTY, ammo.depleted());
        if (ammo.depleted()) {
            setCustomName(Text.literal("近战高达机甲 · 弹药耗尽"));
        } else {
            setCustomName(Text.literal("无人战车 · 炮弹 " + ammo.remaining() + "/" + ammo.capacity()));
        }
        setCustomNameVisible(false);
    }

    private final class VehicleCombatGoal extends Goal {
        private VehicleCombatGoal() {
            setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            return isEnemy(getTarget());
        }

        @Override
        public boolean shouldContinue() {
            return canStart();
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (!isEnemy(target)) {
                return;
            }
            attackCooldown = Math.max(0, attackCooldown - 1);
            getLookControl().lookAt(target, 30.0f, 30.0f);
            double distance = distanceTo(target);
            boolean visible = canSee(target);

            if (!ammo.depleted()) {
                if (armyMode.allowsMovement() && (distance > 20.0 || !visible)) {
                    getNavigation().startMovingTo(target, 1.05);
                } else {
                    getNavigation().stop();
                }
                if (distance <= 28.0 && visible && attackCooldown == 0 && ammo.consumeOne()) {
                    ArmyWeapons.fireArea((ServerWorld) getWorld(), ArmyVehicleEntity.this, target.getPos(), 3.5, 120.0f);
                    attackCooldown = 40;
                    updateAmmoName();
                }
            } else {
                transformToMeleeMech();
                if (armyMode.allowsMovement()) getNavigation().startMovingTo(target, 1.30);
                else getNavigation().stop();
                if (visible && distance <= 3.4 && attackCooldown == 0) {
                    tryAttack(target);
                    swingHand(Hand.MAIN_HAND);
                    attackCooldown = 20;
                }
            }
        }
    }
}
