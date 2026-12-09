package com.frnc.createvoid.block.entity;

import com.frnc.createvoid.block.custom.CollectionBoxBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import dev.engine_room.flywheel.lib.transform.TransformStack;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * 收集箱的过滤槽。
 * <p>
 * 输入面可以朝六个方向，但过滤槽始终放在一个与输入轴垂直、且方便点击的面上：
 * 输入面不是朝上时放在顶面；输入面朝上时放在北面。位置和物品朝向参考
 * Create 的存量转信器（{@code FilteredDetectorFilterSlot}）。
 * </p>
 * <p>
 * 使用固定的 {@link ValueBoxTransform} 而不是 {@link ValueBoxTransform.Sided}：
 * {@code FilteringRenderer} 对普通 {@code FilteringBehaviour} 不会主动调用
 * {@code fromSide}，Sided 槽会在默认的 UP 面上判定失败，导致过滤虚影不渲染。
 * </p>
 */
public class CollectionBoxFilterSlot extends ValueBoxTransform {

    @Override
    public Vec3 getLocalOffset(LevelAccessor level, BlockPos pos, BlockState state) {
        Direction face = filterFace(state);
        Vec3 location = VecHelper.voxelSpace(8, 8, 15.5);
        location = VecHelper.rotateCentered(location, AngleHelper.horizontalAngle(face), Direction.Axis.Y);
        location = VecHelper.rotateCentered(location, AngleHelper.verticalAngle(face), Direction.Axis.X);
        return location;
    }

    @Override
    public void rotate(LevelAccessor level, BlockPos pos, BlockState state, PoseStack ms) {
        Direction face = filterFace(state);
        float yRot = AngleHelper.horizontalAngle(face) + 180;
        float xRot = face == Direction.UP ? 90 : face == Direction.DOWN ? 270 : 0;
        TransformStack.of(ms)
                .rotateYDegrees(yRot)
                .rotateXDegrees(xRot);

        // 顶面过滤槽：像存量转信器一样按输入面的水平朝向对齐物品
        if (face == Direction.UP) {
            Direction input = state.getValue(CollectionBoxBlock.FACING);
            if (input.getAxis().isHorizontal()) {
                TransformStack.of(ms)
                        .rotateZDegrees(-AngleHelper.horizontalAngle(input) + 180);
            }
        }
    }

    private static Direction filterFace(BlockState state) {
        Direction input = state.getValue(CollectionBoxBlock.FACING);
        return input == Direction.UP ? Direction.NORTH : Direction.UP;
    }
}
