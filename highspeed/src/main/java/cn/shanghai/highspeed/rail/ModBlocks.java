package cn.shanghai.highspeed.rail;

import cn.shanghai.highspeed.YunhaiHsrMod;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class ModBlocks {
    public static final TrackBlock TRACK = register("track", new TrackBlock(FabricBlockSettings.create().mapColor(MapColor.GRAY).strength(2.0f)));
    public static final TrackBlock CURVE_TRACK = register("curve_track", new TrackBlock(FabricBlockSettings.create().mapColor(MapColor.GRAY).strength(2.0f)));
    public static final BridgeBlock BRIDGE = register("bridge", new BridgeBlock(FabricBlockSettings.create().mapColor(MapColor.LIGHT_GRAY).strength(3.0f)));
    public static final CatenaryBlock CATENARY = register("catenary", new CatenaryBlock(FabricBlockSettings.create().mapColor(MapColor.IRON_GRAY).strength(1.5f)));
    public static final StationTrackBlock STATION_TRACK = register("station_track", new StationTrackBlock(FabricBlockSettings.create().mapColor(MapColor.GRAY).strength(2.0f)));

    private static <T extends Block> T register(String name, T block) {
        return Registry.register(Registries.BLOCK, new Identifier(YunhaiHsrMod.MOD_ID, name), block);
    }

    public static void register() {
        // Class loading performs registry registration.
    }

    private ModBlocks() {
    }
}
