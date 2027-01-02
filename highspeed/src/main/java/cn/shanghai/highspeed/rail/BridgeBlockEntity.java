package cn.shanghai.highspeed.rail;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

public final class BridgeBlockEntity extends BlockEntity {
    public BridgeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BRIDGE, pos, state);
    }
}
