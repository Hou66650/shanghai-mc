package cn.shanghai.army.weapon;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.World;

import java.util.List;

public final class ArcCannonItem extends Item {
    public ArcCannonItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient) {
            return TypedActionResult.success(stack);
        }
        user.getItemCooldownManager().set(this, 40);
        HitResult hit = ArmyWeapons.raycast(user, 24.0);
        ArmyWeapons.fireArea((ServerWorld) world, user, hit.getPos(), 3.5, 120.0f);
        user.swingHand(hand);
        return TypedActionResult.success(stack, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.literal("小范围脉冲炮 · 最多命中 24 个目标").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("地形破坏由房主端开关控制").formatted(Formatting.DARK_GRAY));
    }
}
