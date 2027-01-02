package cn.shanghai.highspeed.train;

import cn.shanghai.highspeed.YunhaiHsrMod;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.util.Identifier;

public final class HsrNetworking {
    public static final Identifier DRIVER_CONTROL = new Identifier(YunhaiHsrMod.MOD_ID, "driver_control");

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(DRIVER_CONTROL, (server, player, handler, buf, sender) -> {
            boolean forward = buf.readBoolean();
            boolean brake = buf.readBoolean();
            boolean left = buf.readBoolean();
            boolean right = buf.readBoolean();
            server.execute(() -> {
                if (player.getVehicle() instanceof HsrCarEntity car) {
                    HsrCarEntity lead = car.isLead() ? car : null;
                    if (lead != null && !lead.isAutomatic()) lead.setControls(forward, brake, left, right);
                }
            });
        });
    }

    private HsrNetworking() {
    }
}
