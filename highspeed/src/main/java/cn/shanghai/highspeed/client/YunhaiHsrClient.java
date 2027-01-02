package cn.shanghai.highspeed.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class YunhaiHsrClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Entity rendering and driver controls are registered by their respective modules.
    }
}
