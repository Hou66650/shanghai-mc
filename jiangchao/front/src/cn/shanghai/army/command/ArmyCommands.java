package cn.shanghai.army.command;

import cn.shanghai.army.ShanghaiArmyMod;
import cn.shanghai.army.safety.ArmyLimits;
import cn.shanghai.army.unit.ArmyMode;
import cn.shanghai.army.unit.ArmyRosterState;
import cn.shanghai.army.unit.ArmySoldierEntity;
import cn.shanghai.army.unit.ArmyUnit;
import cn.shanghai.army.unit.ArmyVehicleEntity;
import cn.shanghai.army.unit.ModEntities;
import cn.shanghai.army.weapon.ModItems;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

import static net.minecraft.server.command.CommandManager.literal;

public final class ArmyCommands {
    private static final double RESUPPLY_RANGE = 32.0;

    private ArmyCommands() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(literal("sh_army").requires(src->!(src.getEntity() instanceof ServerPlayerEntity player) || !player.getCommandTags().contains("jc3"))
                        .then(literal("spawn")
                                .then(literal("soldier").executes(ArmyCommands::spawnSoldier))
                                .then(literal("vehicle").executes(ArmyCommands::spawnVehicle)))
                        .then(literal("weapon")
                                .then(literal("rifle").executes(context -> giveWeapon(context, true)))
                                .then(literal("cannon").executes(context -> giveWeapon(context, false))))
                        .then(literal("status").executes(ArmyCommands::status))
                        .then(literal("resupply").executes(ArmyCommands::resupply))
                        .then(literal("mode")
                                .then(literal("follow").executes(context -> setMode(context, ArmyMode.FOLLOW)))
                                .then(literal("hold").executes(context -> setMode(context, ArmyMode.HOLD))))
                        .then(literal("dismiss")
                                .then(literal("soldiers").executes(context -> dismiss(context, ArmySoldierEntity.class)))
                                .then(literal("vehicles").executes(context -> dismiss(context, ArmyVehicleEntity.class))))
                        .then(literal("terrain").requires(source -> source.hasPermissionLevel(2))
                                .then(literal("on").executes(context -> setTerrain(context, true)))
                                .then(literal("off").executes(context -> setTerrain(context, false)))
                                .then(literal("status").executes(ArmyCommands::terrainStatus))))
        );
    }

    private static int spawnSoldier(CommandContext<ServerCommandSource> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        ServerWorld world = player.getServerWorld();
        ArmySoldierEntity soldier = new ArmySoldierEntity(ModEntities.ARMY_SOLDIER, world);
        ArmyRosterState roster = ArmyRosterState.get(player.getServer());
        if (!roster.register(soldier.getUuid(), player.getUuid(), ArmyRosterState.UnitType.SOLDIER)) {
            return denied(player, "士兵数量已达到 200 名上限");
        }
        prepareUnit(soldier, player, ArmyLimits.SOLDIER_HEALTH);
        soldier.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        soldier.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        if (!world.spawnEntity(soldier)) {
            roster.unregister(soldier.getUuid());
            return denied(player, "士兵部署失败，请换一个开阔位置重试");
        }
        player.sendMessage(Text.literal("已部署你的士兵 · 弹药 120/120").formatted(Formatting.GREEN), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int spawnVehicle(CommandContext<ServerCommandSource> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        ServerWorld world = player.getServerWorld();
        ArmyVehicleEntity vehicle = new ArmyVehicleEntity(ModEntities.ARMY_VEHICLE, world);
        ArmyRosterState roster = ArmyRosterState.get(player.getServer());
        if (!roster.register(vehicle.getUuid(), player.getUuid(), ArmyRosterState.UnitType.VEHICLE)) {
            return denied(player, "无人战车数量已达到 500 辆上限");
        }
        prepareUnit(vehicle, player, ArmyLimits.VEHICLE_HEALTH);
        if (!world.spawnEntity(vehicle)) {
            roster.unregister(vehicle.getUuid());
            return denied(player, "战车部署失败，请换一个开阔位置重试");
        }
        player.sendMessage(Text.literal("已部署你的无人战车 · 炮弹 80/80").formatted(Formatting.GREEN), true);
        return Command.SINGLE_SUCCESS;
    }

    private static void prepareUnit(MobEntity entity, ServerPlayerEntity player, float health) {
        ArmyUnit unit = (ArmyUnit) entity;
        unit.armyOwnerId(player.getUuid());
        unit.armyMode(ArmyMode.FOLLOW);
        Vec3d direction = player.getRotationVec(1.0f);
        Vec3d horizontal = new Vec3d(direction.x, 0.0, direction.z).normalize();
        Vec3d position = player.getPos().add(horizontal.multiply(2.0));
        entity.refreshPositionAndAngles(position.x, player.getY(), position.z, player.getYaw(), 0.0f);
        entity.setHealth(health);
        entity.setPersistent();
    }

    private static int giveWeapon(CommandContext<ServerCommandSource> context, boolean rifle) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        player.giveItemStack(new ItemStack(rifle ? ModItems.PULSE_RIFLE : ModItems.ARC_CANNON));
        player.sendMessage(Text.literal(rifle ? "已获得脉冲步枪" : "已获得小范围脉冲炮").formatted(Formatting.GREEN), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int status(CommandContext<ServerCommandSource> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        ArmyRosterState roster = ArmyRosterState.get(player.getServer());
        int soldiers = roster.count(player.getUuid(), ArmyRosterState.UnitType.SOLDIER);
        int vehicles = roster.count(player.getUuid(), ArmyRosterState.UnitType.VEHICLE);
        boolean terrain = ShanghaiArmyMod.config().terrainDestruction();
        player.sendMessage(Text.literal("你的军队：士兵 " + soldiers + "/200 · 战车 " + vehicles + "/500 · 地形破坏 " + (terrain ? "开启" : "关闭")), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int resupply(CommandContext<ServerCommandSource> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        int supplied = 0;
        for (Entity entity : player.getServerWorld().iterateEntities()) {
            if (entity instanceof MobEntity mob && entity instanceof ArmyUnit unit && isOwnedBy(unit, player.getUuid())
                    && entity.squaredDistanceTo(player) <= RESUPPLY_RANGE * RESUPPLY_RANGE) {
                unit.resupply();
                supplied++;
            }
        }
        player.sendMessage(Text.literal(supplied > 0 ? "已为附近 " + supplied + " 个单位补满弹药" : "32 格内没有你的士兵或战车").formatted(Formatting.GREEN), true);
        return supplied > 0 ? supplied : 0;
    }

    private static int setMode(CommandContext<ServerCommandSource> context, ArmyMode mode) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        int changed = 0;
        for (MobEntity entity : ownedUnits(player.getServer(), player.getUuid(), type -> true)) {
            ((ArmyUnit) entity).armyMode(mode);
            changed++;
        }
        player.sendMessage(Text.literal((mode == ArmyMode.FOLLOW ? "全军跟随" : "全军驻守") + " · 已更新 " + changed + " 个单位").formatted(Formatting.GREEN), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int dismiss(CommandContext<ServerCommandSource> context, Class<?> type) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        List<MobEntity> units = ownedUnits(player.getServer(), player.getUuid(), type::isInstance);
        ArmyRosterState roster = ArmyRosterState.get(player.getServer());
        units.forEach(entity -> {
            roster.unregister(entity.getUuid());
            entity.discard();
        });
        player.sendMessage(Text.literal("已撤编 " + units.size() + " 个单位").formatted(Formatting.YELLOW), true);
        return units.isEmpty() ? 0 : units.size();
    }

    private static int setTerrain(CommandContext<ServerCommandSource> context, boolean enabled) {
        boolean saved = ShanghaiArmyMod.setTerrainDestruction(enabled);
        context.getSource().sendFeedback(() -> Text.literal(saved
                ? "军队武器地形破坏已" + (enabled ? "开启" : "关闭")
                : "配置保存失败，请检查服务端日志"), true);
        return saved ? Command.SINGLE_SUCCESS : 0;
    }

    private static int terrainStatus(CommandContext<ServerCommandSource> context) {
        boolean enabled = ShanghaiArmyMod.config().terrainDestruction();
        context.getSource().sendFeedback(() -> Text.literal("军队武器地形破坏：" + (enabled ? "开启" : "关闭")), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int denied(PlayerEntity player, String message) {
        player.sendMessage(Text.literal(message).formatted(Formatting.RED), true);
        return 0;
    }

    private static List<MobEntity> ownedUnits(MinecraftServer server, UUID owner, Predicate<Entity> filter) {
        List<MobEntity> result = new ArrayList<>();
        for (ServerWorld world : server.getWorlds()) {
            for (Entity entity : world.iterateEntities()) {
                if (entity instanceof MobEntity mob && entity instanceof ArmyUnit unit && isOwnedBy(unit, owner) && !entity.getCommandTags().contains("jc3unit") && filter.test(entity)) {
                    result.add(mob);
                }
            }
        }
        return result;
    }

    private static boolean isOwnedBy(ArmyUnit unit, UUID owner) {
        return owner.equals(unit.armyOwnerId());
    }
}
