package cn.shanghai.army.client;

import cn.shanghai.army.unit.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.entity.IronGolemEntityRenderer;
import net.minecraft.client.render.entity.ZombieEntityRenderer;

@Environment(EnvType.CLIENT)
public final class ShanghaiArmyClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.ARMY_SOLDIER, ZombieEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.ARMY_VEHICLE, IronGolemEntityRenderer::new);
    }
}
