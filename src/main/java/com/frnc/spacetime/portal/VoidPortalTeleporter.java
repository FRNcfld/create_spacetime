package com.frnc.spacetime.portal;

import net.minecraft.BlockUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.level.portal.PortalShape;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.Optional;

/**
 * 虚空传送门的跨维度传送器：负责在目标维度「找门 / 建门」，并给出落点
 * {@link DimensionTransition}（1.21.1 起原版 {@code ITeleporter} 已由 {@code Portal} 取代）。
 *
 * <h3>坐标换算</h3>
 * <p>
 * 用 {@code DimensionType.getTeleportationScale(src, dst)}，即原版同款
 * {@code v * dst / src}。主世界与虚空两边都是 1.0 → <b>1 : 1</b>。
 * </p>
 */
public class VoidPortalTeleporter {

    /** 目标维度是虚空（"小"的一侧）时的搜索半径。 */
    private static final int SEARCH_RADIUS_SMALL = 16;

    /** 目标维度是主世界时的搜索半径。 */
    private static final int SEARCH_RADIUS_LARGE = 128;

    /** 自动生成的传送门内部尺寸（框架外框 4×5，与原版最小尺寸一致）。 */
    private static final int CREATE_WIDTH = 2;
    private static final int CREATE_HEIGHT = 3;

    private final ServerLevel targetLevel;
    private final double targetScale;

    public VoidPortalTeleporter(ServerLevel targetLevel) {
        this.targetLevel = targetLevel;
        this.targetScale = targetLevel.dimensionType().coordinateScale();
    }

    // ==================== 入口 ====================

    /**
     * 计算实体在目标维度的落点；返回 {@code null} 会中止本次传送。
     *
     * @param sourceLevel 源维度
     * @param entity      被传送的实体
     * @param entryPos    实体进入的门方块位置（来自 {@code PortalProcessor}）
     */
    @Nullable
    public DimensionTransition getPortalDestination(ServerLevel sourceLevel, Entity entity, @Nullable BlockPos entryPos) {
        BlockPos entry = entryPos != null ? entryPos : VoidPortal.findPortalBlockAt(sourceLevel, entity);

        // 只有玩家会建门 —— 原版把"找"和"建"拆开：
        //   Entity#getExitPortal        → 只 findPortalAround，从不新建
        //   ServerPlayer#getExitPortal  → 找不到才 createPortal
        // Create 的列车用的是探测实体（SuperGlueEntity），所以它走的是"只找不建"那条：
        // 半径内没有已存在的门就干脆不连通，绝不会凭空在对面建一座。
        boolean mayCreate = entity instanceof ServerPlayer;
        BlockPos center = entry != null ? entry : entity.blockPosition();
        double fromScale = sourceLevel.dimensionType().coordinateScale();
        BlockPos scaled = scalePos(center, fromScale, this.targetScale);

        Optional<BlockUtil.FoundRectangle> found = findClosestPortal(scaled);
        BlockUtil.FoundRectangle destination;
        DimensionTransition.PostDimensionTransition post;
        if (found.isPresent()) {
            destination = found.get();
            BlockPos ticketPos = destination.minCorner;
            post = DimensionTransition.PLAY_PORTAL_SOUND
                    .then(e -> e.placePortalTicket(ticketPos));
        } else {
            if (!mayCreate) {
                return null;
            }
            destination = createPortal(scaled);
            if (destination == null) {
                return null;
            }
            post = DimensionTransition.PLAY_PORTAL_SOUND
                    .then(DimensionTransition.PLACE_PORTAL_TICKET);
        }

        // 量出源侧整座门的矩形，算出实体在其中的相对位置，再映射到目标矩形上
        Direction.Axis axis = Direction.Axis.X;
        Vec3 relative = new Vec3(0.5D, 0.0D, 0.0D);
        if (entry != null) {
            BlockState sourceState = sourceLevel.getBlockState(entry);
            if (sourceState.hasProperty(VoidPortal.AXIS)) {
                axis = sourceState.getValue(VoidPortal.AXIS);
                BlockUtil.FoundRectangle sourceRect = BlockUtil.getLargestRectangleAround(
                        entry, axis, VoidPortalShape.MAX_WIDTH,
                        Direction.Axis.Y, VoidPortalShape.MAX_HEIGHT,
                        pos -> sourceLevel.getBlockState(pos).getBlock() instanceof VoidPortal);
                relative = entity.getRelativePortalPosition(axis, sourceRect);
            }
        }

        return createDimensionTransition(targetLevel, destination, axis, relative, entity,
                Vec3.ZERO, entity.getYRot(), entity.getXRot(), post);
    }

    /** 照搬原版 {@code NetherPortalBlock#createDimensionTransition}。 */
    private static DimensionTransition createDimensionTransition(
            ServerLevel level,
            BlockUtil.FoundRectangle rectangle,
            Direction.Axis axis,
            Vec3 offset,
            Entity entity,
            Vec3 speed,
            float yRot,
            float xRot,
            DimensionTransition.PostDimensionTransition postDimensionTransition) {
        BlockPos blockpos = rectangle.minCorner;
        BlockState blockstate = level.getBlockState(blockpos);
        Direction.Axis targetAxis = blockstate.getOptionalValue(BlockStateProperties.HORIZONTAL_AXIS).orElse(Direction.Axis.X);
        double d0 = rectangle.axis1Size;
        double d1 = rectangle.axis2Size;
        EntityDimensions entitydimensions = entity.getDimensions(entity.getPose());
        int i = axis == targetAxis ? 0 : 90;
        Vec3 vec3 = axis == targetAxis ? speed : new Vec3(speed.z, speed.y, -speed.x);
        double d2 = entitydimensions.width() / 2.0 + (d0 - entitydimensions.width()) * offset.x();
        double d3 = (d1 - entitydimensions.height()) * offset.y();
        double d4 = 0.5 + offset.z();
        boolean flag = targetAxis == Direction.Axis.X;
        Vec3 vec31 = new Vec3(blockpos.getX() + (flag ? d2 : d4), blockpos.getY() + d3, blockpos.getZ() + (flag ? d4 : d2));
        Vec3 vec32 = PortalShape.findCollisionFreePosition(vec31, level, entity, entitydimensions);
        return new DimensionTransition(level, vec32, vec3, yRot + i, xRot, postDimensionTransition);
    }

    // ==================== 找门 / 建门 ====================

    /** 按坐标比例把位置换算到目标维度（原版对 x/z 取 floor，y 不缩放）。 */
    public static BlockPos scalePos(BlockPos pos, double fromScale, double toScale) {
        double factor = toScale / fromScale;
        return new BlockPos(
                (int) Math.floor(pos.getX() * factor),
                pos.getY(),
                (int) Math.floor(pos.getZ() * factor));
    }

    /**
     * 找门时用的水平半径。
     * <p>照搬原版 {@code PortalForcer#findPortalAround} 的 {@code pIsNether ? 16 : 128}。</p>
     */
    private int searchRadius() {
        return this.targetLevel.dimension().equals(Level.OVERWORLD)
                ? SEARCH_RADIUS_LARGE
                : SEARCH_RADIUS_SMALL;
    }

    /**
     * 以 {@code center} 为中心在 POI 索引里找最近的一座传送门。
     * <p>只按 XZ 过滤，刻意不限制 Y；坐标 1:1，对面那座门可能高度差几十格。</p>
     */
    private Optional<BlockUtil.FoundRectangle> findClosestPortal(BlockPos center) {
        int radius = searchRadius();
        PoiManager poiManager = this.targetLevel.getPoiManager();
        poiManager.ensureLoadedAndValid(this.targetLevel, center, radius);

        return poiManager.getInSquare(
                        holder -> holder.is(VoidPortalPoi.VOID_PORTAL_KEY),
                        center, radius, PoiManager.Occupancy.ANY)
                .map(PoiRecord::getPos)
                // POI 记录可能滞后一 tick，核对一次实际方块
                .filter(pos -> this.targetLevel.getBlockState(pos).getBlock() instanceof VoidPortal)
                .min(Comparator.comparingDouble((BlockPos pos) -> pos.distSqr(center)))
                .map(this::rectangleOf);
    }

    /** 由门内的任意一格推出整座门的矩形。 */
    private BlockUtil.FoundRectangle rectangleOf(BlockPos portalBlockPos) {
        Direction.Axis axis = this.targetLevel.getBlockState(portalBlockPos).getValue(VoidPortal.AXIS);
        return BlockUtil.getLargestRectangleAround(
                portalBlockPos, axis, VoidPortalShape.MAX_WIDTH,
                Direction.Axis.Y, VoidPortalShape.MAX_HEIGHT,
                pos -> this.targetLevel.getBlockState(pos).getBlock() instanceof VoidPortal);
    }

    /**
     * 在 {@code pos} 附近新建一座传送门，返回整座门的矩形。
     */
    @Nullable
    private BlockUtil.FoundRectangle createPortal(BlockPos pos) {
        int x = pos.getX();
        int z = pos.getZ();

        int surfaceY = this.targetLevel.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        int y = findClearY(x, surfaceY, z);

        clearArea(x, y, z);

        // 外框比内部各大 1 格
        BlockState frame = VoidPortalFrame.railwayCasingState();
        if (frame == null) {
            return null;
        }
        for (int u = -1; u <= CREATE_WIDTH; u++) {
            for (int v = -1; v <= CREATE_HEIGHT; v++) {
                boolean border = u == -1 || u == CREATE_WIDTH || v == -1 || v == CREATE_HEIGHT;
                if (border) {
                    this.targetLevel.setBlock(new BlockPos(x + u, y + v, z), frame, Block.UPDATE_ALL);
                }
            }
        }
        // 门底垫一层，避免悬空
        for (int u = -1; u <= CREATE_WIDTH; u++) {
            BlockPos floor = new BlockPos(x + u, y - 1, z);
            if (this.targetLevel.getBlockState(floor).isAir()) {
                this.targetLevel.setBlock(floor, frame, Block.UPDATE_ALL);
            }
        }

        Optional<VoidPortalShape> shape = VoidPortalShape.findEmptyPortalShape(
                this.targetLevel, new BlockPos(x, y, z), Direction.Axis.X, VoidPortalFrame.predicate());
        if (shape.isEmpty() || shape.get().createPortalBlocks() == 0) {
            return null;
        }
        return rectangleOf(shape.get().getCenter());
    }

    /** 从 {@code startY} 向上找连续两格空气的位置。 */
    private int findClearY(int x, int startY, int z) {
        int y = Math.max(this.targetLevel.getMinBuildHeight() + 1, startY);
        int maxY = this.targetLevel.getMaxBuildHeight() - CREATE_HEIGHT - 2;
        for (; y < maxY; y++) {
            if (this.targetLevel.getBlockState(new BlockPos(x, y, z)).isAir()
                    && this.targetLevel.getBlockState(new BlockPos(x, y + 1, z)).isAir()) {
                return y;
            }
        }
        return y;
    }

    /** 把框架与内部空间范围内的空气与残留门方块清掉。 */
    private void clearArea(int x, int y, int z) {
        for (int dx = -1; dx <= CREATE_WIDTH; dx++) {
            for (int dy = -1; dy <= CREATE_HEIGHT + 1; dy++) {
                BlockPos p = new BlockPos(x + dx, y + dy, z);
                BlockState state = this.targetLevel.getBlockState(p);
                if (state.isAir() || state.getBlock() instanceof VoidPortal) {
                    this.targetLevel.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
    }
}
