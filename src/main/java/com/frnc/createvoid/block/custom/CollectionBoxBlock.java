package com.frnc.createvoid.block.custom;

import com.frnc.createvoid.block.entity.CollectionBoxBlockEntity;
import com.frnc.createvoid.block.entity.ModBlockEntities;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

/**
 * 收集箱：可像 Create 鼓风机一样在游戏内调整到六个方向。
 * <p>
 * {@code FACING} 表示<b>应力输入面</b>的方向；模型按输入面朝下制作，
 * blockstate 参考鼓风机的方式旋转模型。扳手可循环调整六个方向，
 * 旋转轴始终沿输入面法线。
 * </p>
 */
public class CollectionBoxBlock extends DirectionalKineticBlock implements IBE<CollectionBoxBlockEntity> {

    public CollectionBoxBlock(Properties properties) {
        super(properties);
    }

    /**
     * 放置时优先让输入面朝向相邻的传动轴；没有相邻动力时按玩家朝向决定。
     * <p>与鼓风机不同：鼓风机的 {@code FACING} 是出风口，输入在反向；
     * 这里的 {@code FACING} 本身就是输入面，因此取 {@code preferred}，
     * 而不是它的反向。</p>
     */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction preferred = getPreferredFacing(context);
        if (preferred != null) {
            return defaultBlockState().setValue(FACING, preferred);
        }
        Direction nearest = context.getNearestLookingDirection();
        return defaultBlockState().setValue(FACING,
                context.getPlayer() != null && context.getPlayer().isShiftKeyDown()
                        ? nearest : nearest.getOpposite());
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(FACING);
    }

    @Override
    public boolean skipRendering(BlockState state, BlockState adjacentState, Direction side) {
        return adjacentState.is(this) || super.skipRendering(state, adjacentState, side);
    }

    @Override
    public @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level,
                                        @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return VoxelShapes.COLLECTION_BOX;
    }

    @Override
    public Class<CollectionBoxBlockEntity> getBlockEntityClass() {
        return CollectionBoxBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends CollectionBoxBlockEntity> getBlockEntityType() {
        return ModBlockEntities.COLLECTION_BOX.get();
    }

    @Override
    public boolean isPathfindable(BlockState state, BlockGetter reader, BlockPos pos, PathComputationType type) {
        return false;
    }
}
