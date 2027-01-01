package cn.shanghai.army.mixin;

import cn.shanghai.army.safety.ArmyLimits;
import net.minecraft.entity.attribute.ClampedEntityAttribute;
import net.minecraft.entity.attribute.EntityAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Raises only the vanilla max-health attribute ceiling; all other attributes are untouched. */
@Mixin(ClampedEntityAttribute.class)
public abstract class MaxHealthAttributeMixin {
    @Inject(method = "clamp", at = @At("HEAD"), cancellable = true)
    private void shanghaiArmy$allowVehicleHealth(double value, CallbackInfoReturnable<Double> cir) {
        if ((Object) this == EntityAttributes.GENERIC_MAX_HEALTH) {
            cir.setReturnValue(Math.max(1.0, Math.min(ArmyLimits.VEHICLE_HEALTH, value)));
        }
    }
}
