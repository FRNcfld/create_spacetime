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
 * 收集箱顶部的过滤槽。
 * <p>
 * 位置参考 Create 的存量转信器（{@code StockpileSwitch} /
 * {@code FilteredDetectorFilterSlot}）：过滤器放在机器顶面，物品的朝向
 * 随方块水平朝向旋转。
 * </p>
 * <p>
 * 使用固定的 {@link ValueBoxTransform} 而不是 {@link ValueBoxTransform.Sided}：
 * {@code FilteringRenderer} 对普通 {@code FilteringBehaviour} 不会主动调用
 * {@code fromSide}，Sided 槽会在默认的 UP 面上判定失败，导致过滤虚影不渲染。
 * 这里直接复刻 UP 面的偏移与旋转，并叠加存量转信器同款的 Z 轴朝向修正。
 * </p>
 */
public class CollectionBoxFilterSlot extends ValueBoxTransform {

    /** 顶面中心、略微向内（与 Sided 的 UP 槽约定一致）。 */
    private static final Vec3 TOP_OFFSET = VecHelper.voxelSpace(8, 15.5f, 8);

    @Override
    public Vec3 getLocalOffset(LevelAccessor level, BlockPos pos, BlockState state) {
        return TOP_OFFSET;
    }

    @Override
    public void rotate(LevelAccessor level, BlockPos pos, BlockState state, PoseStack ms) {
        Direction facing = state.getValue(CollectionBoxBlock.HORIZONTAL_FACING);
        // 顶面：先按 Sided(UP) 放平，再按朝向旋转物品
        TransformStack.of(ms)
                .rotateYDegrees(180)
                .rotateXDegrees(90)
                .rotateZDegrees(-AngleHelper.horizontalAngle(facing) + 180);
    }
}
