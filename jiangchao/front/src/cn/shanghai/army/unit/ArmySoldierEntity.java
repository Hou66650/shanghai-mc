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
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

import java.util.EnumSet;
import java.util.UUID;
import java.util.Optional;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;

public class ArmySoldierEntity extends ZombieEntity implements ArmyUnit {
    private static final String OWNER_KEY = "ShanghaiArmyOwner";
    private static final String MODE_KEY = "ShanghaiArmyMode";
    private static final String AMMO_KEY = "ShanghaiArmyAmmo";

    private final AmmoState ammo = new AmmoState(ArmyLimits.SOLDIER_AMMO_CAPACITY);
    private static final TrackedData<Optional<UUID>> OWNER =
            DataTracker.registerData(ArmySoldierEntity.class, TrackedDataHandlerRegistry.OPTIONAL_UUID);
    private static final TrackedData<Boolean> EMPTY =
            DataTracker.registerData(ArmySoldierEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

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
    private int attackCooldown;

    public ArmySoldierEntity(EntityType<? extends ZombieEntity> entityType, World world) {
        super(entityType, world);
        updateAmmoName();
    }

    public static DefaultAttributeContainer.Builder createArmyAttributes() {
        return ZombieEntity.createZombieAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, ArmyLimits.SOLDIER_HEALTH)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.32)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 1.0)
                .add(EntityAttributes.GENERIC_ARMOR, 4.0);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new SoldierCombatGoal());
        this.goalSelector.add(2, new ArmyFollowOwnerGoal<>(this, 1.15));
        this.goalSelector.add(5, new LookAtEntityGoal(this, PlayerEntity.class, 8.0f));
        this.goalSelector.add(6, new LookAroundGoal(this));
        this.targetSelector.add(1, new ActiveTargetGoal<>(this, MobEntity.class, 10, true, false, this::isEnemy));
    }

    private boolean isEnemy(LivingEntity target) {
        return ArmyRelations.isEnemy(this, target);
    }

    @Override
    public boolean tryAttack(Entity target) {
        return target instanceof LivingEntity living && ArmyDamage.deal(this, living, 20.0f);
    }

    @Override
    protected boolean burnsInDaylight() {
        return false;
    }

    @Override
    public boolean isDisallowedInPeaceful() {
        return false;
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
        attackCooldown = 20;
        updateAmmoName();
    }

    private void updateAmmoName() {
        dataTracker.set(EMPTY, ammo.depleted());
        setCustomName(Text.literal("演习士兵 · 弹药 " + ammo.remaining() + "/" + ammo.capacity()));
        setCustomNameVisible(false);
    }

    private final class SoldierCombatGoal extends Goal {
        private SoldierCombatGoal() {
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
                if (armyMode.allowsMovement() && (distance > 18.0 || !visible)) {
                    getNavigation().startMovingTo(target, 1.15);
                } else {
                    getNavigation().stop();
                }
                if (distance <= 24.0 && visible && attackCooldown == 0 && ammo.consumeOne()) {
                    ArmyDamage.deal(ArmySoldierEntity.this, target, 30.0f);
                    if (!getWorld().isClient) {
                        ArmyWeapons.tracer((ServerWorld) getWorld(), ArmySoldierEntity.this, target.getEyePos());
                    }
                    swingHand(Hand.MAIN_HAND);
                    attackCooldown = 15;
                    updateAmmoName();
                }
            } else {
                if (armyMode.allowsMovement()) getNavigation().startMovingTo(target, 1.45);
                else getNavigation().stop();
                if (visible && distance <= 2.6 && attackCooldown == 0) {
                    tryAttack(target);
                    swingHand(Hand.MAIN_HAND);
                    attackCooldown = 12;
                }
            }
        }
    }
}
