package cn.shanghai.highspeed.rail;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

public class TrackBlock extends HorizontalFacingBlock {
    public static final EnumProperty<RailSlope> SLOPE = EnumProperty.of("slope", RailSlope.class);
    private static final VoxelShape OUTLINE = Block.createCuboidShape(0, 0, 0, 16, 4, 16);

    public TrackBlock(Settings settings) {
        super(settings.nonOpaque().noCollision());
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(SLOPE, RailSlope.FLAT));
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(FACING, context.getHorizontalPlayerFacing());
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, SLOPE);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return OUTLINE;
    }

    public static boolean isTrack(BlockState state) {
        return state.getBlock() instanceof TrackBlock;
    }
}
