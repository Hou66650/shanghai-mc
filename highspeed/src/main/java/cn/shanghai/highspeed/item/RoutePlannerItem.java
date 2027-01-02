package cn.shanghai.highspeed.item;

import cn.shanghai.highspeed.rail.RailConstruction;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;

public final class RoutePlannerItem extends Item {
    public RoutePlannerItem(Settings settings) {
        super(settings.maxCount(1));
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        if (context.getPlayer() == null) return ActionResult.PASS;
        if (context.getWorld().isClient) return ActionResult.SUCCESS;
        ItemStack stack = context.getStack();
        var nbt = stack.getOrCreateNbt();
        String dimension = context.getWorld().getRegistryKey().getValue().toString();
        if (!nbt.contains("Start") || !dimension.equals(nbt.getString("Dimension"))) {
            nbt.putLong("Start", context.getBlockPos().up().asLong());
            nbt.putString("Dimension", dimension);
            context.getPlayer().sendMessage(Text.literal("已记录线路起点；请右键终点。右键空气可切换高架模式。"), true);
            return ActionResult.CONSUME;
        }
        BlockPos start = BlockPos.fromLong(nbt.getLong("Start"));
        BlockPos end = context.getBlockPos().up();
        boolean elevated = nbt.getBoolean("Elevated");
        RailConstruction.Result result = RailConstruction.build((ServerWorld) context.getWorld(), start, end, elevated);
        if (result.placed() == 0) {
            context.getPlayer().sendMessage(Text.literal("线路未生成：距离超过 2048 格或目标位置被占用。"), false);
        } else {
            context.getPlayer().sendMessage(Text.literal("线路完成：" + result.placed() + " 格，跳过 " + result.skipped() + " 格，" + (elevated ? "高架模式" : "地面模式") + "。"), false);
        }
        nbt.remove("Start");
        nbt.remove("Dimension");
        return ActionResult.CONSUME;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, net.minecraft.entity.player.PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (!world.isClient) {
            var nbt = stack.getOrCreateNbt();
            nbt.putBoolean("Elevated", !nbt.getBoolean("Elevated"));
            player.sendMessage(Text.literal(nbt.getBoolean("Elevated") ? "已切换：高架线路" : "已切换：地面线路"), true);
        }
        return TypedActionResult.success(stack, world.isClient);
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.translatable("tooltip.yunhai_hsr.route_planner"));
        tooltip.add(Text.literal(stack.getOrCreateNbt().getBoolean("Elevated") ? "模式：高架" : "模式：地面"));
    }
}
