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
            double bodyZ = cab ? -3.0 : 0;
            double bodyLength = cab ? 18.0 : 24.0;
            box(DARK, 0, .52, 0, 2.65, .55, 22.8);
            box(WHITE, 0, 2.25, bodyZ, 3.30, 2.85, bodyLength);
            box(PEARL, 0, 3.73, bodyZ, 3.08, .30, bodyLength - .5);
            box(ROOF, 0, 3.98, bodyZ, 2.75, .22, bodyLength - 1.2);
            box(BLUE, 0, 1.62, bodyZ, 3.34, .20, bodyLength);

            for (int side = -1; side <= 1; side += 2) {
                double x = side * 1.67;
                box(WINDOW, x, 2.86, bodyZ, .045, .74, bodyLength - 2.0);
                box(BLUE, x + side * .015, 1.88, bodyZ, .04, .26, bodyLength - .3);
                for (double z = -9.8; z <= (cab ? 3.8 : 9.8); z += 2.15) {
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
                // Six-block tapered nose: the upper roof and belt line both fall
                // toward the tip instead of ending in a short vertical wall.
                box(WHITE, 0, 2.20, 6.75, 3.18, 2.68, 1.50);
                box(PEARL, 0, 3.52, 6.75, 2.95, .20, 1.48);
                box(WHITE, 0, 2.08, 8.00, 2.94, 2.36, 1.10);
                box(PEARL, 0, 3.24, 8.00, 2.66, .18, 1.08);
                box(WHITE, 0, 1.94, 9.00, 2.55, 1.98, 1.00);
                box(PEARL, 0, 2.91, 9.00, 2.25, .16, .98);
                box(WHITE, 0, 1.79, 9.90, 2.08, 1.60, .90);
                box(PEARL, 0, 2.57, 9.90, 1.82, .14, .88);
                box(WHITE, 0, 1.65, 10.72, 1.62, 1.24, .82);
                box(WHITE, 0, 1.51, 11.43, 1.14, .90, .72);
                box(WHITE, 0, 1.40, 12.04, .70, .58, .54);
                box(PEARL, 0, 1.34, 12.40, .34, .30, .22);

                // Stepped dark glazing follows the sloping cab silhouette.
                box(WINDOW, 0, 3.08, 6.90, 2.82, .72, .86);
                box(WINDOW, 0, 2.90, 7.72, 2.55, .67, .79);
                box(WINDOW, 0, 2.68, 8.44, 2.18, .58, .68);
                box(WINDOW, 0, 2.46, 9.04, 1.82, .45, .48);
                box(BLUE, 0, 1.38, 8.45, 2.74, .18, 3.25);
                box(BLUE, 0, 1.22, 10.38, 1.76, .16, 1.12);
                box(BLUE, 0, 1.15, 11.48, .99, .13, 1.10);
                for (int side = -1; side <= 1; side += 2) {
                    box(LIGHT, side * .43, 1.62, 11.80, .29, .18, .08);
                    box(LIGHT, side * .25, 1.45, 12.32, .19, .13, .07);
                    box(BLUE, side * 1.48, 1.76, 6.92, .08, .22, 1.55);
                    box(BLUE, side * 1.27, 1.59, 8.26, .08, .20, 1.12);
                    box(BLUE, side * .98, 1.43, 9.58, .07, .18, 1.35);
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
