package cn.shanghai.army.unit;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

import static cn.shanghai.army.ShanghaiArmyMod.MOD_ID;

public final class ModEntities {
    public static final EntityType<ArmySoldierEntity> ARMY_SOLDIER = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(MOD_ID, "soldier"),
            FabricEntityTypeBuilder.create(SpawnGroup.CREATURE, ArmySoldierEntity::new)
                    .dimensions(EntityDimensions.fixed(0.6f, 1.95f))
                    .build()
    );

    public static final EntityType<ArmyVehicleEntity> ARMY_VEHICLE = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(MOD_ID, "unmanned_vehicle"),
            FabricEntityTypeBuilder.create(SpawnGroup.CREATURE, ArmyVehicleEntity::new)
                    .dimensions(EntityDimensions.fixed(1.4f, 2.7f))
                    .build()
    );

    private ModEntities() {
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(ARMY_SOLDIER, ArmySoldierEntity.createArmyAttributes());
        FabricDefaultAttributeRegistry.register(ARMY_VEHICLE, ArmyVehicleEntity.createArmyAttributes());
    }
}
