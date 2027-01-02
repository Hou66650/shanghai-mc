package cn.shanghai.highspeed.client;

import cn.shanghai.highspeed.rail.BridgeBlock;
import cn.shanghai.highspeed.rail.BridgeBlockEntity;
import cn.shanghai.highspeed.rail.CatenaryBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;

import java.util.EnumSet;

abstract class RailStructureRenderer<T extends BlockEntity> implements BlockEntityRenderer<T> {
    private static final Identifier WHITE_TEXTURE = new Identifier("yunhai_hsr", "textures/entity/structures.png");
    private static final ModelPart.Cuboid CUBE = new ModelPart.Cuboid(0, 0, -8, -8, -8,
            16, 16, 16, 0, 0, 0, false, 64, 64, EnumSet.allOf(Direction.class));
    private static final int CONCRETE = 0xBCC4C6;
    private static final int STEEL = 0x7D8E96;
    private static final int DARK = 0x27353D;
    private static final int GLASS = 0x568DA5;
    private static final int INSULATOR = 0x704A37;
    private static final int CONTACT = 0xB7C4C8;

    @Override
    public void render(T entity, float tickDelta, MatrixStack stack, VertexConsumerProvider buffers, int light, int overlay) {
        stack.push();
        stack.translate(.5, 0, .5);
        Direction facing = entity.getCachedState().get(BridgeBlock.FACING);
        stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-facing.asRotation()));
        stack.translate(-.5, 0, -.5);
        Draw draw = new Draw(stack, buffers.getBuffer(RenderLayer.getEntityCutoutNoCull(WHITE_TEXTURE)), light, overlay);
        if (entity instanceof BridgeBlockEntity) draw.bridge();
        if (entity instanceof CatenaryBlockEntity) draw.catenary();
        stack.pop();
    }

    @Override
    public boolean rendersOutsideBoundingBox(T blockEntity) {
        return true;
    }

    private record Draw(MatrixStack stack, VertexConsumer vertices, int light, int overlay) {
        void box(int color, double x, double y, double z, double width, double height, double length) {
            stack.push();
            stack.translate(x, y, z);
            stack.scale((float) width, (float) height, (float) length);
            CUBE.renderCuboid(stack.peek(), vertices, light, overlay,
                    ((color >> 16) & 255) / 255f, ((color >> 8) & 255) / 255f, (color & 255) / 255f, 1);
            stack.pop();
        }

        void bridge() {
            box(CONCRETE, .5, .90, .5, 1.90, .20, 1.02);
            box(CONCRETE, .5, .53, .5, 1.34, .55, 1.0);
            box(STEEL, .5, .22, .5, 1.06, .10, 1.0);
            box(CONCRETE, .5, .10, .5, 1.18, .15, .92);
            box(CONCRETE, .5, -11.8, .5, .34, 23.6, .38);
            box(CONCRETE, .5, -.05, .5, .72, .30, .78);
            box(CONCRETE, .5, -23.7, .5, .70, .28, .72);
            for (int side = -1; side <= 1; side += 2) {
                double x = side < 0 ? -.40 : 1.40;
                box(GLASS, x, 1.55, .5, .055, 1.10, 1.0);
                box(STEEL, x, 2.12, .5, .07, .07, 1.0);
                for (double z = .05; z < 1; z += .25) box(STEEL, x, 1.55, z, .075, 1.16, .035);
            }
        }

        void catenary() {
            box(CONCRETE, .10, .10, .5, .28, .20, .32);
            box(STEEL, .10, 3.45, .5, .12, 6.70, .15);
            box(STEEL, .50, 6.45, .5, 1.10, .10, .13);
            box(STEEL, .46, 5.78, .5, .98, .065, .09);
            for (double x = .24; x < .86; x += .13) box(STEEL, x, 6.11, .5, .055, .62, .055);
            box(INSULATOR, .82, 6.13, .5, .10, .46, .18);
            for (double y = 5.94; y <= 6.32; y += .075) box(CONTACT, .82, y, .5, .18, .025, .23);
            box(STEEL, .50, 5.62, .5, .055, .78, .07);
            box(CONTACT, .50, 5.24, .5, .035, .055, 1.05);
            box(DARK, .50, 5.30, .5, .08, .055, 1.03);
            box(STEEL, .10, 6.88, .5, .15, .12, .18);
        }
    }
}
