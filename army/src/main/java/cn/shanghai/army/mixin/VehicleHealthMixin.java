package cn.shanghai.army.mixin;

import cn.shanghai.army.safety.ArmyLimits;
import cn.shanghai.army.unit.ArmyVehicleEntity;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Only this mod's vehicles use the extended health pool. Vanilla attributes stay unchanged. */
@Mixin(LivingEntity.class)
public abstract class VehicleHealthMixin {
    @Inject(method = "getMaxHealth", at = @At("HEAD"), cancellable = true)
    private void shanghaiArmy$vehicleHealth(CallbackInfoReturnable<Float> cir) {
        if ((Object) this instanceof ArmyVehicleEntity) {
            cir.setReturnValue(ArmyLimits.VEHICLE_HEALTH);
        }
    }
}
