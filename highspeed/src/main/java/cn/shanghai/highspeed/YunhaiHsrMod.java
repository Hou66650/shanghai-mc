package cn.shanghai.highspeed;

import cn.shanghai.highspeed.item.ModItems;
import cn.shanghai.highspeed.rail.ModBlockEntities;
import cn.shanghai.highspeed.rail.ModBlocks;
import cn.shanghai.highspeed.train.HsrNetworking;
import cn.shanghai.highspeed.train.ModEntities;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class YunhaiHsrMod implements ModInitializer {
    public static final String MOD_ID = "yunhai_hsr";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ModBlocks.register();
        ModBlockEntities.register();
        ModEntities.register();
        ModItems.register();
        HsrNetworking.register();
        LOGGER.info("[YunhaiHSR] Fabric railway module initialized");
    }
}
