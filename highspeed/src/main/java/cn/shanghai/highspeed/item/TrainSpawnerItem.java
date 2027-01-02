package cn.shanghai.highspeed.item;

import cn.shanghai.highspeed.rail.RailNetwork;
import cn.shanghai.highspeed.rail.TrackBlock;
import cn.shanghai.highspeed.train.HsrCarEntity;
import cn.shanghai.highspeed.train.ModEntities;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class TrainSpawnerItem extends Item {
    public TrainSpawnerItem(Settings settings) {
        super(settings.maxCount(1));
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        if (context.getWorld().isClient) return ActionResult.SUCCESS;
        ServerWorld world = (ServerWorld) context.getWorld();
        BlockPos clicked = context.getBlockPos();
        boolean onTrack = TrackBlock.isTrack(world.getBlockState(clicked));
        BlockPos spawnBlock = onTrack ? clicked : clicked.offset(context.getSide());
        Vec3d origin = new Vec3d(spawnBlock.getX() + .5, spawnBlock.getY() + (onTrack ? .5 : .05), spawnBlock.getZ() + .5);

        Direction facing = context.getHorizontalPlayerFacing();
        if (onTrack) {
            Optional<BlockPos> next = RailNetwork.next(world, clicked, null);
            if (next.isPresent()) {
                BlockPos delta = next.get().subtract(clicked);
                if (Math.abs(delta.getX()) > Math.abs(delta.getZ())) {
                    facing = delta.getX() > 0 ? Direction.EAST : Direction.WEST;
                } else if (delta.getZ() != 0) {
                    facing = delta.getZ() > 0 ? Direction.SOUTH : Direction.NORTH;
                }
            }
        }
        float yaw = (float) (Math.atan2(facing.getOffsetZ(), facing.getOffsetX()) * 180.0 / Math.PI) - 90.0f;
        UUID trainId = UUID.randomUUID();
        UUID leadId = null;
        List<HsrCarEntity.PathSample> history = new ArrayList<>();
        for (int i = HsrCarEntity.CAR_COUNT - 1; i >= 0; i--) {
            Vec3d pos = TrainSpawnLayout.carPosition(origin, facing, i);
            BlockPos nodePos = BlockPos.ofFloored(pos);
            BlockPos track = TrackBlock.isTrack(world.getBlockState(nodePos)) ? nodePos : null;
            HsrCarEntity car = new HsrCarEntity(ModEntities.CRH380A_CAR, world);
            car.refreshPositionAndAngles(pos.x, pos.y, pos.z, yaw, 0);
            car.configure(trainId, i, leadId, track);
            if (i == 0) leadId = car.getUuid();
            world.spawnEntity(car);
            history.add(0, new HsrCarEntity.PathSample(pos, yaw, 0));
        }
        UUID actualLead = leadId;
        world.getEntitiesByClass(HsrCarEntity.class,
                new net.minecraft.util.math.Box(origin.x - 220, origin.y - 20, origin.z - 220,
                        origin.x + 220, origin.y + 20, origin.z + 220),
                car -> car.trainId().equals(trainId)).forEach(car -> car.configureLead(actualLead));
        if (world.getEntity(actualLead) instanceof HsrCarEntity lead) lead.seedHistory(history);
        if (context.getPlayer() != null) {
            context.getPlayer().sendMessage(Text.literal("CRH380A 八编组已生成。空手右键乘坐；持本物品右键车厢拆除整列。"), false);
        }
        return ActionResult.CONSUME;
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.translatable("tooltip.yunhai_hsr.crh380a_spawner"));
    }
}
