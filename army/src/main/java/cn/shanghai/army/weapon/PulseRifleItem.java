package cn.shanghai.army.weapon;

import cn.shanghai.army.safety.ArmyDamage;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.world.World;

import java.util.List;

public final class PulseRifleItem extends Item {
    public PulseRifleItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient) {
            return TypedActionResult.success(stack);
        }
        user.getItemCooldownManager().set(this, 10);
        HitResult hit = ArmyWeapons.raycast(user, 32.0);
        if (hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof LivingEntity target) {
            ArmyDamage.deal(user, target, 40.0f);
        }
        ArmyWeapons.tracer((ServerWorld) world, user, hit.getPos());
        user.swingHand(hand);
        return TypedActionResult.success(stack, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.literal("32 格命中扫描 · 单发伤害受 25% 上限约束").formatted(Formatting.GRAY));
    }
}
