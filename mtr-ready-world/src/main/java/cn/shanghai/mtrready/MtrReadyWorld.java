package cn.shanghai.mtrready;

import net.fabricmc.api.ModInitializer;
import org.mtr.core.data.Data;
import org.mtr.core.data.Depot;
import org.mtr.core.data.Platform;
import org.mtr.core.data.Position;
import org.mtr.core.data.Rail;
import org.mtr.core.data.Route;
import org.mtr.core.data.RoutePlatformData;
import org.mtr.core.data.Siding;
import org.mtr.core.data.Station;
import org.mtr.core.data.TransportMode;
import org.mtr.core.data.VehicleCar;
import org.mtr.core.operation.DepotOperationByName;
import org.mtr.core.operation.UpdateDataRequest;
import org.mtr.core.operation.UpdateDataResponse;
import org.mtr.core.serializer.SerializedDataBase;
import org.mtr.core.servlet.OperationProcessor;
import org.mtr.core.tool.Angle;
import org.mtr.core.tool.Vector;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.mtr.mapping.holder.Block;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.GameMode;
import org.mtr.mapping.holder.MinecraftServer;
import org.mtr.mapping.holder.Property;
import org.mtr.mapping.holder.ServerWorld;
import org.mtr.mapping.holder.World;
import org.mtr.mod.Init;
import org.mtr.mod.block.BlockNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One-shot, server-only world generator. The output is an ordinary MTR save;
 * this mod is not needed when playing the copied save.
 */
public final class MtrReadyWorld implements ModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("MtrReadyWorld");
    private static final long Y = 70;
    private static final String DEPOT_NAME = "云海高铁车辆段";
    private static final Data DATA = new Data() { };

    private MinecraftServer server;
    private int ticks;
    private int stage;
    private int stageTicks;
    private boolean finished;

    @Override
    public void onInitialize() {
        Init.REGISTRY.eventRegistry.registerServerStarted(this::serverStarted);
        Init.REGISTRY.eventRegistry.registerEndServerTick(this::serverTick);
    }

    private void serverStarted(MinecraftServer minecraftServer) {
        server = minecraftServer;
        ticks = 0;
        stage = 0;
        stageTicks = 0;
        finished = false;
        LOGGER.info("云海高铁体验存档生成器已启动");
    }

    private void serverTick() {
        if (server == null || finished) {
            return;
        }
        ticks++;
        stageTicks++;
        try {
            Path marker = server.getRunDirectory().toPath().resolve("mtr-ready-world.generated");
            if (Files.exists(marker)) {
                if (ticks >= 40) {
                    LOGGER.info("检测到已完成标记，不重复生成；正在关闭生成服务器");
                    finish(false);
                }
                return;
            }
            if (stage == 0 && ticks >= 40) {
                buildWorld();
                stage = 1;
                stageTicks = 0;
            } else if (stage == 3 && stageTicks >= 400) {
                deployTrain();
                stage = 4;
                stageTicks = 0;
            } else if (stage == 4 && stageTicks >= 200) {
                Files.writeString(marker, "Yunhai HSR ready world generated successfully\n", StandardCharsets.UTF_8);
                LOGGER.info("生成流程完成，正在保存并关闭服务器");
                finish(false);
            } else if (stageTicks > 2400) {
                throw new IllegalStateException("MTR 操作超时，阶段：" + stage);
            }
        } catch (Throwable throwable) {
            LOGGER.error("云海高铁体验存档生成失败", throwable);
            finish(true);
        }
    }

    private void finish(boolean failed) {
        finished = true;
        if (server != null) {
            server.stop(false);
        }
        if (failed) {
            LOGGER.error("服务器已停止；未写入完成标记");
        }
    }

    private void buildWorld() {
        LOGGER.info("开始建造两座车站和高架闭环线路");
        ServerWorld world = server.getOverworld();
        server.setDefaultGameMode(GameMode.CREATIVE);
        server.getSaveProperties().setGameMode(GameMode.CREATIVE);
        world.setSpawnPos(new BlockPos(-120, 70, -5), 90.0F);
        world.setTimeOfDay(1000);
        world.setWeather(1000000, 0, false, false);

        List<RailSpec> specs = createRails();
        for (RailSpec spec : specs) {
            buildViaduct(world, spec.rail());
        }
        buildStation(world, -240, 0, -1, false);
        buildStation(world, -140, 100, 1, true);
        placeNodes(world, specs);

        UpdateDataRequest request = new UpdateDataRequest(DATA);
        specs.forEach(spec -> request.addRail(spec.rail()));
        LOGGER.info("正在写入 {} 段轨道（含 2 座站台和 1 条 220 米侧线）", specs.size());
        Init.sendMessageC2S(
                OperationProcessor.UPDATE_DATA,
                server,
                new World(world.data),
                request,
                this::railsUpdated,
                UpdateDataResponse.class
        );
    }

    private List<RailSpec> createRails() {
        ObjectArrayList<String> mainStyles = styles(
                "default_3d",
                "shinkansen_pole_catenary",
                "shinkansen_sound_barrier_low_l",
                "shinkansen_sound_barrier_low_r"
        );
        ObjectArrayList<String> stationStyles = styles("default_3d", "shinkansen_pole_catenary");
        List<RailSpec> rails = new ArrayList<>();
        rails.add(spec(-500, 0, Angle.W, -280, 0, Angle.E, RailKind.SIDING, stationStyles));
        rails.add(spec(-280, 0, Angle.W, -240, 0, Angle.W, RailKind.NORMAL, mainStyles));
        rails.add(spec(-240, 0, Angle.E, 0, 0, Angle.E, RailKind.PLATFORM, stationStyles));
        rails.add(spec(0, 0, Angle.W, 100, 0, Angle.W, RailKind.NORMAL, mainStyles));
        rails.add(spec(100, 0, Angle.E, 200, 100, Angle.S, RailKind.NORMAL, mainStyles));
        rails.add(spec(200, 100, Angle.N, 200, 200, Angle.S, RailKind.NORMAL, mainStyles));
        rails.add(spec(100, 300, Angle.E, 200, 200, Angle.N, RailKind.NORMAL, mainStyles, true));
        rails.add(spec(100, 300, Angle.W, -140, 300, Angle.W, RailKind.PLATFORM, stationStyles));
        rails.add(spec(-140, 300, Angle.E, -500, 300, Angle.W, RailKind.NORMAL, mainStyles));
        rails.add(spec(-600, 200, Angle.S, -500, 300, Angle.E, RailKind.NORMAL, mainStyles, true));
        rails.add(spec(-600, 200, Angle.N, -600, 100, Angle.S, RailKind.NORMAL, mainStyles));
        rails.add(spec(-600, 100, Angle.N, -500, 0, Angle.E, RailKind.NORMAL, mainStyles));
        return rails;
    }

    private RailSpec spec(int x1, int z1, Angle a1, int x2, int z2, Angle a2, RailKind kind, ObjectArrayList<String> styles) {
        return spec(x1, z1, a1, x2, z2, a2, kind, styles, false);
    }

    private RailSpec spec(int x1, int z1, Angle a1, int x2, int z2, Angle a2, RailKind kind,
                          ObjectArrayList<String> styles, boolean reverseDirection) {
        Position p1 = new Position(x1, Y, z1);
        Position p2 = new Position(x2, Y, z2);
        long speed = kind == RailKind.NORMAL ? 300 : (kind == RailKind.PLATFORM ? 80 : 40);
        long speed1 = reverseDirection ? 0 : speed;
        long speed2 = reverseDirection ? speed : 0;
        Rail rail = Rail.newRail(p1, a1, p2, a2, Rail.Shape.QUADRATIC, 0, styles,
                speed1, speed2, kind == RailKind.PLATFORM, kind == RailKind.SIDING,
                kind == RailKind.NORMAL, false, true, TransportMode.TRAIN);
        if (!rail.isValid()) {
            throw new IllegalStateException("无效轨道：" + p1 + " -> " + p2);
        }
        return new RailSpec(p1, a1, p2, a2, rail);
    }

    private ObjectArrayList<String> styles(String... values) {
        ObjectArrayList<String> styles = new ObjectArrayList<>();
        for (String value : values) {
            styles.add(value);
        }
        return styles;
    }

    private void buildViaduct(ServerWorld world, Rail rail) {
        double length = rail.railMath.getLength();
        int nextPier = 0;
        for (int distance = 0; distance <= Math.ceil(length); distance++) {
            Vector point = rail.railMath.getPosition(Math.min(distance, length), false);
            int x = (int) Math.floor(point.x);
            int z = (int) Math.floor(point.z);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    setBlock(world, x + dx, 69, z + dz, org.mtr.mapping.holder.Blocks.getSmoothQuartzMapped());
                    setBlock(world, x + dx, 68, z + dz, org.mtr.mapping.holder.Blocks.getLightGrayConcreteMapped());
                    for (int y = 70; y <= 75; y++) {
                        setBlock(world, x + dx, y, z + dz, org.mtr.mapping.holder.Blocks.getAirMapped());
                    }
                }
            }
            if (distance >= nextPier) {
                for (int y = 4; y <= 67; y++) {
                    setBlock(world, x, y, z, org.mtr.mapping.holder.Blocks.getLightGrayConcreteMapped());
                    setBlock(world, x + 1, y, z, org.mtr.mapping.holder.Blocks.getLightGrayConcreteMapped());
                }
                nextPier += 50;
            }
        }
    }

    private void buildStation(ServerWorld world, int x1, int x2, int direction, boolean reverse) {
        int platformZ = direction < 0 ? -1 : 301;
        int nearZ = direction < 0 ? -2 : 302;
        int farZ = direction < 0 ? -6 : 306;
        int minZ = Math.min(platformZ, farZ);
        int maxZ = Math.max(platformZ, farZ);
        for (int x = x1; x <= x2; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                Block material = z == platformZ
                        ? org.mtr.mod.Blocks.PLATFORM.get()
                        : (z == nearZ ? org.mtr.mapping.holder.Blocks.getLightGrayConcreteMapped()
                        : org.mtr.mapping.holder.Blocks.getSmoothQuartzMapped());
                setBlock(world, x, 69, z, material);
                for (int y = 70; y <= 75; y++) {
                    setBlock(world, x, y, z, org.mtr.mapping.holder.Blocks.getAirMapped());
                }
            }
            int roofNear = direction < 0 ? -5 : 305;
            int roofTrack = direction < 0 ? 2 : 298;
            for (int z = Math.min(roofNear, roofTrack); z <= Math.max(roofNear, roofTrack); z++) {
                Block roof = ((x - x1) % 8 == 0)
                        ? org.mtr.mapping.holder.Blocks.getWhiteConcreteMapped()
                        : org.mtr.mapping.holder.Blocks.getGlassMapped();
                setBlock(world, x, 77, z, roof);
            }
            if ((x - x1) % 20 == 0 || x == x2) {
                int columnZ = direction < 0 ? -5 : 305;
                for (int y = 70; y <= 76; y++) {
                    setBlock(world, x, y, columnZ, org.mtr.mapping.holder.Blocks.getWhiteConcreteMapped());
                }
                setBlock(world, x, 76, direction < 0 ? -2 : 302, org.mtr.mapping.holder.Blocks.getSeaLanternMapped());
            }
        }
        LOGGER.info("已建造{}站：{} 米站台", reverse ? "云海南" : "云海中央", x2 - x1);
    }

    private void placeNodes(ServerWorld world, List<RailSpec> specs) {
        Map<Position, Angle> nodes = new LinkedHashMap<>();
        for (RailSpec spec : specs) {
            nodes.putIfAbsent(spec.p1(), spec.a1());
            nodes.putIfAbsent(spec.p2(), spec.a2());
        }
        nodes.forEach((position, angle) -> {
            BlockPos pos = new BlockPos((int) position.getX(), (int) position.getY(), (int) position.getZ());
            BlockState state = BlockNode.getStateWithAngle(org.mtr.mod.Blocks.RAIL_NODE.get().getDefaultState(), angle.angleDegrees)
                    .with(new Property<>(BlockNode.IS_CONNECTED.data), true);
            world.setBlockState(pos, state);
        });
        LOGGER.info("已放置 {} 个连接轨道节点", nodes.size());
    }

    private void railsUpdated(UpdateDataResponse response) {
        if (stage != 1) {
            return;
        }
        try {
            ObjectArrayList<Platform> platforms = getResponseList(response, "getPlatforms");
            ObjectArrayList<Siding> sidings = getResponseList(response, "getSidings");
            Platform platformA = findClose(platforms, new Position(-120, Y, 0));
            Platform platformB = findClose(platforms, new Position(-20, Y, 300));
            Siding siding = findClose(sidings, new Position(-390, Y, 0));
            if (platformA == null || platformB == null || siding == null) {
                throw new IllegalStateException("MTR 未返回预期的两座站台和一条侧线");
            }
            platformA.setName("1");
            platformA.setDwellTime(15000);
            platformB.setName("1");
            platformB.setDwellTime(15000);

            Station stationA = new Station(DATA);
            stationA.setName("云海中央站");
            stationA.setColor(0x0077C8);
            stationA.setCorners(new Position(-250, 60, -12), new Position(10, 85, 12));
            Station stationB = new Station(DATA);
            stationB.setName("云海南站");
            stationB.setColor(0x00A878);
            stationB.setCorners(new Position(-150, 60, 288), new Position(110, 85, 312));

            Route route = new Route(TransportMode.TRAIN, DATA);
            route.setName("云海高铁环线");
            route.setRouteNumber("YH1");
            route.setColor(0x0077C8);
            route.setCircularState(Route.CircularState.CLOCKWISE);
            route.getRoutePlatforms().add(new RoutePlatformData(platformA.getId()));
            route.getRoutePlatforms().add(new RoutePlatformData(platformB.getId()));
            route.getRoutePlatforms().add(new RoutePlatformData(platformA.getId()));

            Depot depot = new Depot(TransportMode.TRAIN, DATA);
            depot.setName(DEPOT_NAME);
            depot.setColor(0x0077C8);
            depot.setCorners(new Position(-510, 60, -12), new Position(-270, 85, 12));
            depot.getRouteIds().add(route.getId());
            depot.setRepeatInfinitely(true);
            depot.setUseRealTime(false);
            for (int hour = 0; hour < 24; hour++) {
                depot.setFrequency(hour, 1);
            }

            siding.setName("CRH380A-01");
            siding.setMaxVehicles(1);
            siding.setIsManual(false);
            siding.setAcceleration(Siding.ACCELERATION_DEFAULT);
            siding.setDeceleration(Siding.ACCELERATION_DEFAULT);
            siding.setVehicleCars(trainCars());

            UpdateDataRequest request = new UpdateDataRequest(DATA)
                    .addStation(stationA)
                    .addStation(stationB)
                    .addPlatform(platformA)
                    .addPlatform(platformB)
                    .addSiding(siding)
                    .addRoute(route)
                    .addDepot(depot);
            stage = 2;
            stageTicks = 0;
            Init.sendMessageC2S(OperationProcessor.UPDATE_DATA, server, new World(server.getOverworld().data), request,
                    this::configurationUpdated, UpdateDataResponse.class);
            LOGGER.info("两站一线、车辆段和 8 辆编组 CRH380A 配置已提交");
        } catch (Throwable throwable) {
            LOGGER.error("配置 MTR 线路失败", throwable);
            finish(true);
        }
    }

    private ObjectArrayList<VehicleCar> trainCars() {
        String[] ids = {
                "crh380a_forwards1",
                "crh380a_normal1",
                "crh380a_green1",
                "crh380a_normal_panto_forwards1",
                "crh380a_normal1",
                "crh380a_normal_panto_backwards1",
                "crh380a_normal1",
                "crh380a_backwards1"
        };
        ObjectArrayList<VehicleCar> cars = new ObjectArrayList<>();
        for (String id : ids) {
            cars.add(new VehicleCar(id, 26, 2, 9.05, -9.05, 0, 0));
        }
        return cars;
    }

    private void configurationUpdated(UpdateDataResponse response) {
        if (stage != 2) {
            return;
        }
        DepotOperationByName operation = new DepotOperationByName();
        operation.setFilter(DEPOT_NAME);
        stage = 3;
        stageTicks = 0;
        Init.sendMessageC2S(OperationProcessor.GENERATE_BY_DEPOT_NAME, server,
                new World(server.getOverworld().data), operation,
                ignored -> LOGGER.info("MTR 已接受线路路径生成请求"), SerializedDataBase.class);
        LOGGER.info("正在生成闭环运行路径");
    }

    private void deployTrain() {
        DepotOperationByName operation = new DepotOperationByName();
        operation.setFilter(DEPOT_NAME);
        Init.sendMessageC2S(OperationProcessor.INSTANT_DEPLOY_BY_DEPOT_NAME, server,
                new World(server.getOverworld().data), operation,
                ignored -> LOGGER.info("MTR 已接受 CRH380A 立即发车请求"), SerializedDataBase.class);
        LOGGER.info("正在立即部署 8 辆编组 CRH380A");
    }

    private void setBlock(ServerWorld world, int x, int y, int z, Block block) {
        world.setBlockState(new BlockPos(x, y, z), block.getDefaultState());
    }

    private <T extends org.mtr.core.data.SavedRailBase<T, ?>> T findClose(Iterable<T> values, Position position) {
        for (T value : values) {
            if (value.closeTo(position, 2)) {
                return value;
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private <T> ObjectArrayList<T> getResponseList(UpdateDataResponse response, String methodName) throws Exception {
        Method method = UpdateDataResponse.class.getDeclaredMethod(methodName);
        method.setAccessible(true);
        return (ObjectArrayList<T>) method.invoke(response);
    }

    private enum RailKind {
        NORMAL,
        PLATFORM,
        SIDING
    }

    private record RailSpec(Position p1, Angle a1, Position p2, Angle a2, Rail rail) { }
}
