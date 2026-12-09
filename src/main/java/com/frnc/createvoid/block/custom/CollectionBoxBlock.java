package com.frnc.createvoid.block.custom;

import com.frnc.createvoid.block.entity.CollectionBoxBlockEntity;
import com.frnc.createvoid.block.entity.ModBlockEntities;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

/**
 * 收集箱：竖直旋转轴、水平朝向的动力机器。
 * <p>
 * 竖直旋转轴（{@link Direction.Axis#Y}）负责传递应力；水平朝向决定顶部
 * 过滤物品的朝向。动力从底部接入，与磨石等 Create 机器一致。
 * </p>
 */
public class CollectionBoxBlock extends HorizontalKineticBlock implements IBE<CollectionBoxBlockEntity> {

    public CollectionBoxBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return Direction.Axis.Y;
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face == Direction.DOWN;
    }

    /**
     * 任意面用扳手都能旋转水平朝向。
     * <p>
     * Create 的默认实现只在上下两面旋转水平朝向；收集箱的朝向不影响机械
     * 功能，从侧面扳动也应当能转向。这里始终绕 Y 轴顺时针旋转，不会把
     * 水平朝向设成竖直方向。
     * </p>
     */
    @Override
    public BlockState getRotatedBlockState(BlockState state, Direction targetedFace) {
        return state.setValue(HORIZONTAL_FACING,
                state.getValue(HORIZONTAL_FACING).getClockWise(Direction.Axis.Y));
    }

    /**
     * 相邻的两个收集箱之间跳过接缝面，避免黄铜边框在方块边界处出现
     * z-fighting / 暗缝；与实体万象的处理方式一致。
     */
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
