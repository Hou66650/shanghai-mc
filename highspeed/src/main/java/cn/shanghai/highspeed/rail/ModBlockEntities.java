package cn.shanghai.highspeed.rail;

import cn.shanghai.highspeed.YunhaiHsrMod;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class ModBlockEntities {
    public static final BlockEntityType<BridgeBlockEntity> BRIDGE = Registry.register(
            Registries.BLOCK_ENTITY_TYPE, new Identifier(YunhaiHsrMod.MOD_ID, "bridge"),
            FabricBlockEntityTypeBuilder.create(BridgeBlockEntity::new, ModBlocks.BRIDGE).build());
    public static final BlockEntityType<CatenaryBlockEntity> CATENARY = Registry.register(
            Registries.BLOCK_ENTITY_TYPE, new Identifier(YunhaiHsrMod.MOD_ID, "catenary"),
            FabricBlockEntityTypeBuilder.create(CatenaryBlockEntity::new, ModBlocks.CATENARY).build());

    public static void register() {
        // Class loading performs registry registration.
    }

    private ModBlockEntities() {
    }
}
