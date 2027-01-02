package cn.shanghai.highspeed.client;

import cn.shanghai.highspeed.train.HsrCarEntity;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

import java.util.EnumSet;

/** Detailed CRH380A-inspired car. Local +Z is the driving end. */
public final class HsrTrainRenderer extends EntityRenderer<HsrCarEntity> {
    private static final Identifier TEXTURE = new Identifier("yunhai_hsr", "textures/entity/crh380a.png");
    private static final int WHITE = 0xE7ECEE;
    private static final int PEARL = 0xF5F6F3;
    private static final int BLUE = 0x18558F;
    private static final int WINDOW = 0x102B3D;
    private static final int ROOF = 0x89969E;
    private static final int DARK = 0x20272C;
    private static final int STEEL = 0x63727A;
    private static final int LIGHT = 0xE9F5FF;
    private static final ModelPart.Cuboid CUBE = new ModelPart.Cuboid(0, 0, -8, -8, -8,
            16, 16, 16, 0, 0, 0, false, 64, 64, EnumSet.allOf(Direction.class));

    public HsrTrainRenderer(EntityRendererFactory.Context context) {
        super(context);
        shadowRadius = 1.2f;
    }

    @Override
    public Identifier getTexture(HsrCarEntity entity) {
        return TEXTURE;
    }

    @Override
    public void render(HsrCarEntity car, float yaw, float tickDelta, MatrixStack stack, VertexConsumerProvider buffers, int light) {
        stack.push();
        float bodyYaw = MathHelper.lerpAngleDegrees(tickDelta, car.prevYaw, car.getYaw());
        stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-bodyYaw));
        Draw draw = new Draw(stack, buffers.getBuffer(RenderLayer.getEntityCutoutNoCull(TEXTURE)), light);
        draw.car(car.carIndex());
        stack.pop();
        super.render(car, yaw, tickDelta, stack, buffers, light);
    }

    private record Draw(MatrixStack stack, VertexConsumer vertices, int light) {
        void box(int color, double x, double y, double z, double width, double height, double length) {
            stack.push();
            stack.translate(x, y, z);
            stack.scale((float) width, (float) height, (float) length);
            CUBE.renderCuboid(stack.peek(), vertices, light, OverlayTexture.DEFAULT_UV,
                    ((color >> 16) & 255) / 255f, ((color >> 8) & 255) / 255f, (color & 255) / 255f, 1);
            stack.pop();
        }

        void car(int index) {
            boolean cab = index == 0 || index == 7;
            double bodyZ = cab ? -1.0 : 0;
            double bodyLength = cab ? 22.0 : 24.0;
            box(DARK, 0, .52, 0, 2.65, .55, 22.8);
            box(WHITE, 0, 2.25, bodyZ, 3.30, 2.85, bodyLength);
            box(PEARL, 0, 3.73, bodyZ, 3.08, .30, bodyLength - .5);
            box(ROOF, 0, 3.98, bodyZ, 2.75, .22, bodyLength - 1.2);
            box(BLUE, 0, 1.62, bodyZ, 3.34, .20, bodyLength);

            for (int side = -1; side <= 1; side += 2) {
                double x = side * 1.67;
                box(WINDOW, x, 2.86, bodyZ, .045, .74, bodyLength - 2.0);
                box(BLUE, x + side * .015, 1.88, bodyZ, .04, .26, bodyLength - .3);
                for (double z = -9.8; z <= (cab ? 7.4 : 9.8); z += 2.15) {
                    box(PEARL, x + side * .025, 2.86, z, .055, .82, .14);
                }
                for (double z : new double[]{-6.4, 5.2}) {
                    box(ROOF, x + side * .035, 2.25, z, .045, 2.10, .88);
                    box(WINDOW, x + side * .06, 2.88, z, .025, .55, .55);
                }
                box(BLUE, x + side * .07, 2.16, -8.7, .025, .30, 1.15);
            }

            for (double z : new double[]{-7.4, 7.1}) {
                box(DARK, 0, .32, z, 2.70, .50, 2.75);
                box(STEEL, 0, .20, z, 2.82, .22, 1.70);
            }
            box(DARK, 0, .75, -12.15, .40, .38, .75);
            if (!cab) box(DARK, 0, 2.1, 12.05, 2.75, 2.7, .18);

            if (cab) {
                box(WHITE, 0, 2.22, 10.15, 3.02, 2.68, 2.15);
                box(PEARL, 0, 2.03, 11.35, 2.52, 2.20, 1.25);
                box(PEARL, 0, 1.82, 12.15, 1.72, 1.52, .62);
                box(WINDOW, 0, 3.03, 10.52, 2.56, .73, 1.15);
                box(WINDOW, 0, 2.82, 11.37, 2.12, .56, .70);
                box(BLUE, 0, 1.50, 11.34, 2.46, .20, 1.55);
                box(BLUE, 0, 1.34, 12.18, 1.55, .16, .55);
                for (int side = -1; side <= 1; side += 2) {
                    box(LIGHT, side * .61, 2.02, 12.49, .34, .24, .07);
                    box(BLUE, side * 1.40, 1.88, 9.92, .08, .23, 2.0);
                }
            }

            if (index == 2 || index == 5) {
                box(DARK, 0, 4.17, -1.8, 1.45, .18, 1.55);
                box(STEEL, 0, 4.65, -1.8, .15, .90, .15);
                box(STEEL, 0, 5.08, -1.8, 2.15, .10, .18);
                box(DARK, 0, 5.17, -1.8, 2.40, .08, .25);
            }
        }
    }
}
