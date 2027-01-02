package cn.shanghai.highspeed.item;

import cn.shanghai.highspeed.rail.RailNetwork;
import cn.shanghai.highspeed.rail.StationTrackBlock;
import cn.shanghai.highspeed.rail.TrackBlock;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;

public final class DispatchToolItem extends Item {
    public DispatchToolItem(Settings settings) {
        super(settings.maxCount(1));
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        if (context.getWorld().isClient) return ActionResult.SUCCESS;
        BlockPos pos = context.getBlockPos();
        if (!(context.getWorld().getBlockState(pos).getBlock() instanceof TrackBlock)) return ActionResult.PASS;
        if (context.getWorld().getBlockState(pos).getBlock() instanceof StationTrackBlock && context.getPlayer() != null) {
            context.getPlayer().sendMessage(Text.literal("车站：" + StationTrackBlock.stationName(pos) + "；停站 100 tick。"), false);
        }
        var selected = RailNetwork.cycle((ServerWorld) context.getWorld(), pos);
        if (context.getPlayer() != null) {
            context.getPlayer().sendMessage(selected
                    .map(exit -> Text.literal("道岔进路已切换至 " + exit.toShortString()))
                    .orElse(Text.literal("此处不是道岔；需要连接至少三条轨道。")), true);
        }
        return ActionResult.CONSUME;
    }
}
