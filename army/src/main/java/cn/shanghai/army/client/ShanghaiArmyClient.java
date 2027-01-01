package cn.shanghai.army.client;

import cn.shanghai.army.unit.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

@Environment(EnvType.CLIENT)
public final class ShanghaiArmyClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.ARMY_SOLDIER, ArmyRenderer::new);
        EntityRendererRegistry.register(ModEntities.ARMY_VEHICLE, ArmyRenderer::new);
    }
}
