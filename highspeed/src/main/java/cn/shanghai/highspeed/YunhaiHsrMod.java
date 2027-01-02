package cn.shanghai.highspeed;

import cn.shanghai.highspeed.item.ModItems;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class YunhaiHsrMod implements ModInitializer {
    public static final String MOD_ID = "yunhai_hsr";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ModItems.register();
        LOGGER.info("[YunhaiHSR] Fabric railway module initialized");
    }
}
