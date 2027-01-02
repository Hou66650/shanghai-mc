package cn.shanghai.highspeed.client;

import cn.shanghai.highspeed.train.HsrCarEntity;
import cn.shanghai.highspeed.train.HsrNetworking;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.PacketByteBuf;

@Environment(EnvType.CLIENT)
final class HsrDriverControls {
    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || !(client.player.getVehicle() instanceof HsrCarEntity car) || !car.isLead() || car.isAutomatic()) {
                return;
            }
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeBoolean(client.options.forwardKey.isPressed());
            buf.writeBoolean(client.options.backKey.isPressed());
            buf.writeBoolean(client.options.leftKey.isPressed());
            buf.writeBoolean(client.options.rightKey.isPressed());
            ClientPlayNetworking.send(HsrNetworking.DRIVER_CONTROL, buf);
        });
    }

    private HsrDriverControls() {
    }
}
