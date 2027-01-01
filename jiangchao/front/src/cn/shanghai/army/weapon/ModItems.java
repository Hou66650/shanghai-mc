package cn.shanghai.army.weapon;

import cn.shanghai.army.ShanghaiArmyMod;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.util.Rarity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class ModItems {
    public static final Item PULSE_RIFLE = Registry.register(
            Registries.ITEM,
            new Identifier(ShanghaiArmyMod.MOD_ID, "pulse_rifle"),
            new PulseRifleItem(new Item.Settings().maxCount(1).rarity(Rarity.UNCOMMON))
    );
    public static final Item ARC_CANNON = Registry.register(
            Registries.ITEM,
            new Identifier(ShanghaiArmyMod.MOD_ID, "arc_cannon"),
            new ArcCannonItem(new Item.Settings().maxCount(1).rarity(Rarity.RARE))
    );

    private ModItems() {
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(net.minecraft.registry.RegistryKey.of(net.minecraft.registry.RegistryKeys.ITEM_GROUP,new Identifier("minecraft","combat"))).register(entries -> {
            entries.add(PULSE_RIFLE);
            entries.add(ARC_CANNON);
        });
    }
}
