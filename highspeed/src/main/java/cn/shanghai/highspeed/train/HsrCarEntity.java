package cn.shanghai.highspeed.train;

import cn.shanghai.highspeed.item.ModItems;
import cn.shanghai.highspeed.rail.RailNetwork;
import cn.shanghai.highspeed.rail.StationTrackBlock;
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
    private boolean freeStanding;
    private double progress;
    private double speed;
    private int dwellTicks;
    private BlockPos lastStation;
    private boolean awaitingReverse;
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
        freeStanding = track == null;
        previousTrack = null;
        progress = 0;
    }

    public void configureLead(UUID leadUuid) {
        this.leadUuid = leadUuid;
    }

    public void seedHistory(List<PathSample> samples) {
        history.clear();
        for (int i = samples.size() - 1; i >= 0; i--) history.addFirst(samples.get(i));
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
        if (freeStanding) {
            speed = 0;
            recordHistory();
            return;
        }
        if (currentTrack == null) currentTrack = BlockPos.ofFloored(getPos());
        ServerWorld world = (ServerWorld) getWorld();
        if (dwellTicks > 0) {
            dwellTicks--;
            speed = 0;
            if (dwellTicks == 0 && awaitingReverse) {
                awaitingReverse = false;
                reverseEnds();
                return;
            }
        }
        Optional<BlockPos> next = RailNetwork.next(world, currentTrack, previousTrack);
        if (next.isPresent()) awaitingReverse = false;
        if (dwellTicks == 0) {
            double target;
            if (isAutomatic()) {
                target = next.isEmpty() ? 0 : TrainControl.MAX_AUTOMATIC_SPEED;
                double stopDistance = RailNetwork.distanceToStop(world, currentTrack, previousTrack, progress, 48);
                target = Math.min(target, TrainControl.brakingSpeed(stopDistance));
                target = TrainDispatcher.applyHeadway(this, target);
            } else {
                target = controlForward ? MAX_MANUAL_SPEED : 0;
            }
            speed = approach(speed, target, target < speed ? BRAKE : ACCELERATION);
        }
        if (next.isEmpty() && isAutomatic() && speed < 0.01 && dwellTicks == 0 && !awaitingReverse) {
            awaitingReverse = true;
            dwellTicks = 100;
            notifyNearby("列车到达终点，准备换端折返");
        }
        if (next.isPresent() && speed > 0 && dwellTicks == 0) {
            progress += speed;
            while (progress >= 1.0) {
                previousTrack = currentTrack;
                currentTrack = next.get();
                progress -= 1.0;
                boolean station = world.getBlockState(currentTrack).getBlock() instanceof StationTrackBlock;
                if (lastStation != null && !lastStation.equals(currentTrack) && !station) lastStation = null;
                if (station && !currentTrack.equals(lastStation)) {
                    progress = 0;
                    speed = 0;
                    dwellTicks = 100;
                    lastStation = currentTrack;
                    next = Optional.empty();
                    notifyNearby("列车停靠 " + StationTrackBlock.stationName(currentTrack));
                    break;
                }
                next = RailNetwork.next(world, currentTrack, previousTrack);
                if (next.isEmpty()) {
                    progress = 0;
                    speed = 0;
                    break;
                }
            }
        }
        BlockPos target = next.orElse(currentTrack);
        setPosition(RailNetwork.position(world, currentTrack, previousTrack, target, progress));
        updateRotation(world, currentTrack, previousTrack, target);
        recordHistory();
    }

    private void notifyNearby(String message) {
        ((ServerWorld) getWorld()).getPlayers(player -> player.squaredDistanceTo(this) < 128 * 128)
                .forEach(player -> player.sendMessage(Text.literal("[云海高铁] " + message), true));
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

    private void updateRotation(ServerWorld world, BlockPos current, BlockPos previous, BlockPos next) {
        double amount = MathHelper.clamp(progress, 0, 1);
        Vec3d from = RailNetwork.position(world, current, previous, next, amount);
        Vec3d to = RailNetwork.position(world, current, previous, next, Math.min(1, amount + .01));
        if (from.squaredDistanceTo(to) < .000001 && amount > .01) {
            to = from;
            from = RailNetwork.position(world, current, previous, next, amount - .01);
        }
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double dz = to.z - from.z;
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
        if (getWorld() instanceof ServerWorld world) {
            consist(world).forEach(car -> car.dataTracker.set(AUTOMATIC, automatic));
        } else {
            dataTracker.set(AUTOMATIC, automatic);
        }
        controlForward = false;
        controlBrake = false;
        player.sendMessage(Text.literal(automatic ? "列车已切换为自动运行" : "列车已切换为手动驾驶：W 加速，S 制动"), true);
    }

    public void reverseEnds() {
        if (!(getWorld() instanceof ServerWorld world)) return;
        List<HsrCarEntity> cars = consist(world);
        int oppositeIndex = CAR_COUNT - 1 - carIndex();
        HsrCarEntity newLead = cars.stream().filter(car -> car.carIndex() == oppositeIndex).findFirst().orElse(null);
        if (newLead == null || newLead == this) return;
        for (HsrCarEntity car : cars) {
            car.dataTracker.set(LEAD, car == newLead);
            car.leadUuid = newLead.getUuid();
            car.speed = 0;
        }
        newLead.currentTrack = BlockPos.ofFloored(newLead.getPos());
        List<BlockPos> neighbors = RailNetwork.neighbors(world, newLead.currentTrack);
        newLead.previousTrack = neighbors.size() > 1
                ? neighbors.stream().min((a, b) -> Double.compare(
                        Vec3d.ofCenter(a).squaredDistanceTo(getPos()), Vec3d.ofCenter(b).squaredDistanceTo(getPos()))).orElse(null)
                : null;
        newLead.progress = 0;
        newLead.dwellTicks = 60;
        newLead.lastStation = null;
        newLead.awaitingReverse = false;
        newLead.controlForward = false;
        newLead.controlBrake = false;
        newLead.history.clear();
        newLead.recordHistory();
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
        if (player.getStackInHand(hand).isOf(ModItems.CRH380A_SPAWNER)) {
            if (!getWorld().isClient && getWorld() instanceof ServerWorld world) {
                List<HsrCarEntity> cars = consist(world);
                cars.forEach(car -> {
                    car.stopRiding();
                    car.getPassengerList().forEach(Entity::stopRiding);
                    car.discard();
                });
                player.sendMessage(Text.literal("已拆除整列 CRH380A，共 " + cars.size() + " 节车厢。"), true);
            }
            return ActionResult.success(getWorld().isClient);
        }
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
        freeStanding = nbt.contains("FreeStanding") ? nbt.getBoolean("FreeStanding") : currentTrack == null;
        progress = nbt.getDouble("Progress");
        speed = nbt.getDouble("Speed");
        dwellTicks = nbt.getInt("Dwell");
        if (nbt.contains("LastStation")) lastStation = BlockPos.fromLong(nbt.getLong("LastStation"));
        awaitingReverse = nbt.getBoolean("AwaitingReverse");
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
        nbt.putBoolean("FreeStanding", freeStanding);
        nbt.putDouble("Progress", progress);
        nbt.putDouble("Speed", speed);
        nbt.putInt("Dwell", dwellTicks);
        if (lastStation != null) nbt.putLong("LastStation", lastStation.asLong());
        nbt.putBoolean("AwaitingReverse", awaitingReverse);
    }

    public record PathSample(Vec3d position, float yaw, float pitch) {
    }
}
