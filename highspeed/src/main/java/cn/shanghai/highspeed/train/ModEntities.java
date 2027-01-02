package cn.shanghai.highspeed.train;

import cn.shanghai.highspeed.YunhaiHsrMod;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class ModEntities {
    public static final EntityType<HsrCarEntity> CRH380A_CAR = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(YunhaiHsrMod.MOD_ID, "crh380a_car"),
            FabricEntityTypeBuilder.create(SpawnGroup.MISC, HsrCarEntity::new)
                    .dimensions(EntityDimensions.fixed(3.35f, 4.4f))
                    .trackRangeBlocks(256)
                    .trackedUpdateRate(1)
                    .build()
    );

    public static void register() {
        // Class loading performs registry registration.
    }

    private ModEntities() {
    }
}
