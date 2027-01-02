package cn.shanghai.highspeed.item;

import cn.shanghai.highspeed.YunhaiHsrMod;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class ModItems {
    public static final Item TRACK_COMPONENT = register("track_component");
    public static final Item BRIDGE_COMPONENT = register("bridge_component");
    public static final Item CATENARY_COMPONENT = register("catenary_component");
    public static final Item STATION_COMPONENT = register("station_component");
    public static final Item ROUTE_PLANNER = register("route_planner");
    public static final Item DISPATCH_TOOL = register("dispatch_tool");
    public static final Item CRH380A_SPAWNER = register("crh380a_spawner");

    public static final ItemGroup ITEM_GROUP = Registry.register(
            Registries.ITEM_GROUP,
            new Identifier(YunhaiHsrMod.MOD_ID, "main"),
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.yunhai_hsr.main"))
                    .icon(() -> new ItemStack(CRH380A_SPAWNER))
                    .entries((context, entries) -> {
                        entries.add(TRACK_COMPONENT);
                        entries.add(BRIDGE_COMPONENT);
                        entries.add(CATENARY_COMPONENT);
                        entries.add(STATION_COMPONENT);
                        entries.add(ROUTE_PLANNER);
                        entries.add(DISPATCH_TOOL);
                        entries.add(CRH380A_SPAWNER);
                    })
                    .build()
    );

    private static Item register(String name) {
        return Registry.register(Registries.ITEM, new Identifier(YunhaiHsrMod.MOD_ID, name),
                new Item(new FabricItemSettings().maxCount(64)));
    }

    public static void register() {
        // Class loading performs registry registration.
    }

    private ModItems() {
    }
}
