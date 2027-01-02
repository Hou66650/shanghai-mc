package cn.shanghai.highspeed.item;

import cn.shanghai.highspeed.rail.RailNetwork;
import cn.shanghai.highspeed.rail.TrackBlock;
import cn.shanghai.highspeed.train.HsrCarEntity;
import cn.shanghai.highspeed.train.ModEntities;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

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
        if (!(context.getWorld().getBlockState(context.getBlockPos()).getBlock() instanceof TrackBlock)) return ActionResult.PASS;
        if (context.getWorld().isClient) return ActionResult.SUCCESS;
        ServerWorld world = (ServerWorld) context.getWorld();
        BlockPos start = context.getBlockPos();
        Optional<BlockPos> forward = RailNetwork.next(world, start, null);
        if (forward.isEmpty()) {
            if (context.getPlayer() != null) context.getPlayer().sendMessage(Text.literal("列车需要放置在连续轨道上。"), true);
            return ActionResult.FAIL;
        }
        RailNetwork.TrackPoint[] points = new RailNetwork.TrackPoint[HsrCarEntity.CAR_COUNT];
        for (int i = 0; i < HsrCarEntity.CAR_COUNT; i++) {
            Optional<RailNetwork.TrackPoint> point = RailNetwork.pointBehind(world, start, forward.get(), i * HsrCarEntity.CAR_SPACING);
            if (point.isEmpty()) {
                if (context.getPlayer() != null) context.getPlayer().sendMessage(Text.literal("生成点后方需要至少 175 格连续轨道，且不能有断点。"), false);
                return ActionResult.FAIL;
            }
            points[i] = point.get();
        }
        UUID trainId = UUID.randomUUID();
        UUID leadId = UUID.randomUUID();
        for (int i = HsrCarEntity.CAR_COUNT - 1; i >= 0; i--) {
            HsrCarEntity car = new HsrCarEntity(ModEntities.CRH380A_CAR, world);
            Vec3d pos = points[i].position();
            car.refreshPositionAndAngles(pos.x, pos.y, pos.z, 0, 0);
            car.configure(trainId, i, leadId, points[i].node());
            if (i == 0) leadId = car.getUuid();
            world.spawnEntity(car);
        }
        UUID actualLead = leadId;
        world.getEntitiesByClass(HsrCarEntity.class,
                new net.minecraft.util.math.Box(start.getX() - 220, start.getY() - 20, start.getZ() - 220,
                        start.getX() + 220, start.getY() + 20, start.getZ() + 220),
                car -> car.trainId().equals(trainId)).forEach(car -> car.configureLead(actualLead));
        if (world.getEntity(actualLead) instanceof HsrCarEntity lead) {
            Vec3d direction = Vec3d.ofCenter(forward.get()).subtract(Vec3d.ofCenter(start));
            float yaw = (float) (Math.atan2(direction.z, direction.x) * 180.0 / Math.PI) - 90.0f;
            List<HsrCarEntity.PathSample> history = new ArrayList<>();
            for (RailNetwork.TrackPoint point : points) {
                history.add(new HsrCarEntity.PathSample(point.position(), yaw, 0));
            }
            lead.seedHistory(history);
        }
        if (context.getPlayer() != null) {
            context.getPlayer().sendMessage(Text.literal("CRH380A 八编组列车已生成；空手右键乘坐，调度器右键切换自动／手动。"), false);
        }
        return ActionResult.CONSUME;
    }
}
