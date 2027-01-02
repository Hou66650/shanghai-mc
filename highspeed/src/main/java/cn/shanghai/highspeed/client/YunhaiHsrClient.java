package cn.shanghai.highspeed.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import cn.shanghai.highspeed.rail.ModBlockEntities;
import cn.shanghai.highspeed.train.ModEntities;

@Environment(EnvType.CLIENT)
public final class YunhaiHsrClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.CRH380A_CAR, HsrTrainRenderer::new);
        BlockEntityRendererRegistry.register(ModBlockEntities.BRIDGE, BridgeRenderer::new);
        BlockEntityRendererRegistry.register(ModBlockEntities.CATENARY, CatenaryRenderer::new);
        HsrDriverControls.register();
    }
}
