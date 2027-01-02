package cn.shanghai.highspeed.train;

import cn.shanghai.highspeed.item.ModItems;
import cn.shanghai.highspeed.rail.RailNetwork;
import cn.shanghai.highspeed.rail.TrackBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class HsrCarEntity extends Entity {
    public static final int CAR_COUNT = 8;
    public static final double CAR_SPACING = 25.0;
    public static final double MAX_MANUAL_SPEED = 1.5;
    private static final double ACCELERATION = 0.018;
    private static final double BRAKE = 0.035;

    private static final TrackedData<Integer> CAR_INDEX = DataTracker.registerData(HsrCarEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> LEAD = DataTracker.registerData(HsrCarEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> AUTOMATIC = DataTracker.registerData(HsrCarEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    private UUID trainId = UUID.randomUUID();
    private UUID leadUuid;
    private BlockPos currentTrack;
    private BlockPos previousTrack;
    private double progress;
    private double speed;
    private int dwellTicks;
    private boolean controlForward;
    private boolean controlBrake;
    private boolean lastBrake;
    private boolean lastLeft;
    private boolean lastRight;
    private final Deque<PathSample> history = new ArrayDeque<>();

    public HsrCarEntity(EntityType<?> type, World world) {
        super(type, world);
        this.ignoreCameraFrustum = true;
        this.noClip = true;
    }

    @Override
    protected void initDataTracker() {
        dataTracker.startTracking(CAR_INDEX, 0);
        dataTracker.startTracking(LEAD, false);
        dataTracker.startTracking(AUTOMATIC, true);
    }

    public void configure(UUID trainId, int carIndex, UUID leadUuid, BlockPos track) {
        this.trainId = trainId;
        this.leadUuid = leadUuid;
        dataTracker.set(CAR_INDEX, carIndex);
        dataTracker.set(LEAD, carIndex == 0);
        currentTrack = track;
        previousTrack = null;
        progress = 0;
    }

    public void configureLead(UUID leadUuid) {
        this.leadUuid = leadUuid;
    }

    public int carIndex() {
        return dataTracker.get(CAR_INDEX);
    }

    public boolean isLead() {
        return dataTracker.get(LEAD);
    }

    public boolean isAutomatic() {
        return dataTracker.get(AUTOMATIC);
    }

    public UUID trainId() {
        return trainId;
    }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient || !isLead()) {
            if (!getWorld().isClient) tickFollower();
            return;
        }
        tickLead();
    }

    private void tickLead() {
        if (currentTrack == null) {
            currentTrack = BlockPos.ofFloored(getPos());
        }
        ServerWorld world = (ServerWorld) getWorld();
        Optional<BlockPos> next = RailNetwork.next(world, currentTrack, previousTrack);
        if (!isAutomatic()) {
            double target = controlForward ? MAX_MANUAL_SPEED : 0;
            speed = approach(speed, target, controlBrake ? BRAKE : ACCELERATION);
        }
        if (dwellTicks > 0) {
            dwellTicks--;
            speed = 0;
        }
        if (next.isEmpty()) {
            speed = approach(speed, 0, BRAKE);
        }
        if (next.isPresent() && speed > 0) {
            progress += speed;
            while (progress >= 1.0) {
                previousTrack = currentTrack;
                currentTrack = next.get();
                progress -= 1.0;
                next = RailNetwork.next(world, currentTrack, previousTrack);
                if (next.isEmpty()) {
                    progress = 0;
                    speed = 0;
                    break;
                }
            }
        }
        BlockPos target = next.orElse(currentTrack);
        Vec3d from = Vec3d.ofCenter(currentTrack);
        Vec3d to = Vec3d.ofCenter(target);
        setPosition(from.lerp(to, MathHelper.clamp(progress, 0, 1)));
        updateRotation(currentTrack, target);
        recordHistory();
    }

    private void tickFollower() {
        HsrCarEntity lead = resolveLead();
        if (lead == null) return;
        int leadIndex = lead.carIndex();
        double distance = (leadIndex == 0 ? carIndex() : CAR_COUNT - 1 - carIndex()) * CAR_SPACING;
        Optional<PathSample> sample = lead.sampleBehind(distance);
        if (sample.isEmpty()) return;
        PathSample value = sample.get();
        setPosition(value.position());
        boolean oppositeCab = (leadIndex == 0 && carIndex() == CAR_COUNT - 1) || (leadIndex == CAR_COUNT - 1 && carIndex() == 0);
        setYaw(value.yaw() + (oppositeCab ? 180 : 0));
        setPitch(value.pitch());
    }

    private void updateRotation(BlockPos from, BlockPos to) {
        double dx = to.getX() - from.getX();
        double dy = to.getY() - from.getY();
        double dz = to.getZ() - from.getZ();
        if (Math.abs(dx) + Math.abs(dz) > 0) {
            setYaw((float) (MathHelper.atan2(dz, dx) * 180.0 / Math.PI) - 90.0f);
        }
        setPitch((float) (-MathHelper.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 180.0 / Math.PI));
    }

    private void recordHistory() {
        Vec3d pos = getPos();
        if (history.isEmpty() || history.peekFirst().position().squaredDistanceTo(pos) > 0.0025) {
            history.addFirst(new PathSample(pos, getYaw(), getPitch()));
        }
        while (history.size() > 1200) history.removeLast();
    }

    private Optional<PathSample> sampleBehind(double distance) {
        if (distance <= 0) return Optional.of(new PathSample(getPos(), getYaw(), getPitch()));
        PathSample newer = history.peekFirst();
        if (newer == null) return Optional.empty();
        double traversed = 0;
        for (PathSample older : history) {
            double segment = newer.position().distanceTo(older.position());
            if (segment > 0.0001 && traversed + segment >= distance) {
                double amount = (distance - traversed) / segment;
                Vec3d pos = newer.position().lerp(older.position(), amount);
                float yaw = newer.yaw() + MathHelper.wrapDegrees(older.yaw() - newer.yaw()) * (float) amount;
                float pitch = MathHelper.lerp((float) amount, newer.pitch(), older.pitch());
                return Optional.of(new PathSample(pos, yaw, pitch));
            }
            traversed += segment;
            newer = older;
        }
        return Optional.empty();
    }

    private HsrCarEntity resolveLead() {
        if (leadUuid != null && getWorld() instanceof ServerWorld world && world.getEntity(leadUuid) instanceof HsrCarEntity lead) {
            return lead;
        }
        return null;
    }

    public void setControls(boolean forward, boolean brake, boolean left, boolean right) {
        controlForward = forward;
        controlBrake = brake;
        if (brake && !lastBrake && speed < 0.01 && !isAutomatic()) reverseEnds();
        if ((left && !lastLeft) || (right && !lastRight)) {
            if (currentTrack != null && getWorld() instanceof ServerWorld world) {
                RailNetwork.cycle(world, currentTrack).ifPresent(exit -> {
                    if (getFirstPassenger() instanceof PlayerEntity player) {
                        player.sendMessage(Text.literal("进路切换至 " + exit.toShortString()), true);
                    }
                });
            }
        }
        lastBrake = brake;
        lastLeft = left;
        lastRight = right;
    }

    public void toggleAutomatic(PlayerEntity player) {
        boolean automatic = !isAutomatic();
        dataTracker.set(AUTOMATIC, automatic);
        controlForward = false;
        controlBrake = false;
        player.sendMessage(Text.literal(automatic ? "列车已切换为自动运行" : "列车已切换为手动驾驶：W 加速，S 制动"), true);
    }

    public void reverseEnds() {
        if (!(getWorld() instanceof ServerWorld world)) return;
        List<HsrCarEntity> cars = consist(world);
        HsrCarEntity tail = cars.stream().filter(car -> car.carIndex() == CAR_COUNT - 1).findFirst().orElse(null);
        if (tail == null || tail == this) return;
        for (HsrCarEntity car : cars) {
            car.dataTracker.set(LEAD, car == tail);
            car.leadUuid = tail.getUuid();
            car.speed = 0;
        }
        tail.currentTrack = BlockPos.ofFloored(tail.getPos());
        tail.previousTrack = null;
        tail.progress = 0;
        tail.dwellTicks = 60;
        tail.history.clear();
        tail.recordHistory();
    }

    private List<HsrCarEntity> consist(ServerWorld world) {
        Box area = new Box(getX() - 220, getY() - 24, getZ() - 220, getX() + 220, getY() + 24, getZ() + 220);
        return world.getEntitiesByClass(HsrCarEntity.class, area, car -> car.trainId.equals(trainId));
    }

    private static double approach(double value, double target, double amount) {
        if (value < target) return Math.min(target, value + amount);
        return Math.max(target, value - amount);
    }

    @Override
    public ActionResult interact(PlayerEntity player, Hand hand) {
        if (player.getStackInHand(hand).isOf(ModItems.DISPATCH_TOOL)) {
            if (!getWorld().isClient) {
                HsrCarEntity lead = isLead() ? this : resolveLead();
                if (lead != null) lead.toggleAutomatic(player);
            }
            return ActionResult.success(getWorld().isClient);
        }
        if (!getWorld().isClient) player.startRiding(this);
        return ActionResult.success(getWorld().isClient);
    }

    @Override
    public double getMountedHeightOffset() {
        return 1.65;
    }

    @Override
    public boolean isCollidable() {
        return true;
    }

    @Override
    public boolean canHit() {
        return true;
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        trainId = UUID.fromString(nbt.getString("TrainId"));
        if (nbt.contains("LeadUuid")) leadUuid = UUID.fromString(nbt.getString("LeadUuid"));
        dataTracker.set(CAR_INDEX, nbt.getInt("CarIndex"));
        dataTracker.set(LEAD, nbt.getBoolean("Lead"));
        dataTracker.set(AUTOMATIC, nbt.getBoolean("Automatic"));
        if (nbt.contains("Track")) currentTrack = BlockPos.fromLong(nbt.getLong("Track"));
        if (nbt.contains("Previous")) previousTrack = BlockPos.fromLong(nbt.getLong("Previous"));
        progress = nbt.getDouble("Progress");
        speed = nbt.getDouble("Speed");
        dwellTicks = nbt.getInt("Dwell");
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putString("TrainId", trainId.toString());
        if (leadUuid != null) nbt.putString("LeadUuid", leadUuid.toString());
        nbt.putInt("CarIndex", carIndex());
        nbt.putBoolean("Lead", isLead());
        nbt.putBoolean("Automatic", isAutomatic());
        if (currentTrack != null) nbt.putLong("Track", currentTrack.asLong());
        if (previousTrack != null) nbt.putLong("Previous", previousTrack.asLong());
        nbt.putDouble("Progress", progress);
        nbt.putDouble("Speed", speed);
        nbt.putInt("Dwell", dwellTicks);
    }

    public record PathSample(Vec3d position, float yaw, float pitch) {
    }
}
