package cn.shanghai.army;

import cn.shanghai.army.command.ArmyCommands;
import cn.shanghai.army.config.ArmyConfig;
import cn.shanghai.army.config.ArmyConfigStore;
import cn.shanghai.army.safety.ArmyRelations;
import cn.shanghai.army.unit.ArmyRosterState;
import cn.shanghai.army.unit.ArmyUnit;
import cn.shanghai.army.unit.ModEntities;
import cn.shanghai.army.weapon.ModItems;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public final class ShanghaiArmyMod implements ModInitializer {
    public static final String MOD_ID = "shanghai_army";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static ArmyConfigStore configStore;
    private static ArmyConfig config = new ArmyConfig();

    @Override
    public void onInitialize() {
        configStore = new ArmyConfigStore(FabricLoader.getInstance().getConfigDir().resolve("shanghai-army.json"));
        config = configStore.load();
        ModEntities.register();
        ModItems.register();
        ArmyCommands.register();
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !ArmyRelations.blocksFriendlyDamage(source.getAttacker(), entity));
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ArmyUnit) {
                ArmyRosterState.get(entity.getServer()).unregister(entity.getUuid());
            }
        });
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof ArmyUnit unit && !entity.getCommandTags().contains("jc3unit") && unit.armyOwnerId() != null) {
                ArmyRosterState.UnitType type = ArmyRosterState.typeOf(entity);
                if (type != null && !ArmyRosterState.get(world.getServer()).register(entity.getUuid(), unit.armyOwnerId(), type)) {
                    entity.discard();
                    LOGGER.warn("[ShanghaiArmy] rejected unit {} because its owner is at the persistent cap", entity.getUuid());
                }
            }
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (entity instanceof ArmyUnit && ArmyRosterState.releasesSlot(entity.getRemovalReason())) {
                ArmyRosterState.get(world.getServer()).unregister(entity.getUuid());
            }
        });
        LOGGER.info("[ShanghaiArmy] ready soldiers=200 vehicles=500 terrainDestruction={}", config.terrainDestruction());
    }

    public static ArmyConfig config() {
        return config;
    }

    public static boolean setTerrainDestruction(boolean enabled) {
        boolean previous = config.terrainDestruction();
        config.terrainDestruction(enabled);
        try {
            configStore.save(config);
            return true;
        } catch (IOException exception) {
            config.terrainDestruction(previous);
            LOGGER.error("[ShanghaiArmy] failed to save config", exception);
            return false;
        }
    }
}
