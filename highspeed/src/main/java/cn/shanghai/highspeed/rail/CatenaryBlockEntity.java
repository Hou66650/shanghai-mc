package cn.shanghai.highspeed.rail;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

public final class CatenaryBlockEntity extends BlockEntity {
    public CatenaryBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CATENARY, pos, state);
    }
}
