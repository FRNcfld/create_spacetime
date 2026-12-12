package com.frnc.createvoid.client;

import com.frnc.createvoid.CreateVoid;
import com.frnc.createvoid.block.custom.CollectionBoxBlock;
import com.frnc.createvoid.block.entity.CollectionBoxBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import org.slf4j.Logger;

import java.util.List;

/**
 * 收集箱的方块实体渲染：
 * <ul>
 *   <li>底部应力输入面的 1/8 节短传动杆；</li>
 *   <li>玻璃外壳内部随转速旋转的正三棱锥；</li>
 *   <li>工作时随机出现/消失的亮紫色光点；</li>
 *   <li>顶部的 Create 过滤槽虚影。</li>
 * </ul>
 */
public class CollectionBoxRenderer extends SafeBlockEntityRenderer<CollectionBoxBlockEntity> {

    private static final ResourceLocation PYRAMID_SPRITE =
            CreateVoid.id("block/collection_box/pyramid");

    private static final RenderType PYRAMID_RENDER_TYPE =
            RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS);

    private static final ResourceLocation GLOW_TEXTURE =
            new ResourceLocation(CreateVoid.MOD_ID, "textures/block/collection_box/glow.png");

    private static final RenderType GLOW_RENDER_TYPE =
            RenderType.entityTranslucentEmissive(GLOW_TEXTURE);

    private static final Logger LOGGER = LogUtils.getLogger();

    /**
     * 短杆模型缺失时只告警一次：
     * 资源重载窗口 / 世界刚载入或正在收尾的那几帧里 PartialModel 可能还没回填，
     * 这种属于偶发；若正常游玩里也一直告警，说明模型根本没进烘焙表。
     */
    private static boolean warnedMissingShaft;

    public CollectionBoxRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    protected void renderSafe(CollectionBoxBlockEntity be, float partialTicks, PoseStack ms,
                              MultiBufferSource buffer, int light, int overlay) {
        renderInputShaft(be, ms, buffer, light);
        renderPyramid(be, partialTicks, ms, buffer, light);
        renderGlowDots(be, ms, buffer);

        FilteringRenderer.renderOnBlockEntity(be, partialTicks, ms, buffer, light, overlay);
    }

    /**
     * 根据 {@code FACING} 把 1/8 节传动杆旋转到应力输入面。
     * <p>做法与 Create 鼓风机的输入轴一致：短杆模型按“朝南”制作，
     * 用 {@link CachedBuffers#partialFacing} 把它转到输入面，再用
     * {@link KineticBlockEntityRenderer#standardKineticRotationTransform}
     * 按方块自身的旋转轴和标准角度旋转。</p>
     * <p>这里必须保留 Create 的“位置旋转偏移”（半格位置额外 +22.5°）：
     * 相邻的 Create 传动杆也是按带偏移的角度渲染的。如果把它减掉，短杆的
     * 方形截面会和贴在一起的外部传动杆错开 22.5°，接缝处露出棱角，
     * 看起来“插不进去”。</p>
     */
    private static void renderInputShaft(CollectionBoxBlockEntity be, PoseStack ms,
                                         MultiBufferSource buffer, int light) {
        // PartialModel.bakedModel 由 Flywheel 在 ModelEvent.BakingCompleted 里统一回填。
        // 资源重载窗口、以及世界刚载入 / 正在收尾的那几帧里它可能仍是 null，
        // 直接把它交给 CachedBuffers 会在 catnip 的 BakedModelBufferer 里 NPE：
        //   Cannot invoke "BakedModel.getModelData(...)" because "model" is null
        // （2026-12-12 19:16 的实际崩溃）。这里判空跳过着色，等模型回填后下一帧自然恢复。
        if (CollectionBoxPartialModels.SHAFT_EIGHTH.get() == null) {
            if (!warnedMissingShaft) {
                warnedMissingShaft = true;
                LOGGER.warn("[CreateVoid] 收集箱输入轴模型尚未烘焙 (PartialModel=null)，本帧跳过渲染；"
                        + "若该告警在正常游玩中反复出现，说明 create_void:block/collection_box/shaft_eighth 没进烘焙表");
            }
            return;
        }

        Direction facing = be.getBlockState().getValue(CollectionBoxBlock.FACING);
        SuperByteBuffer shaft = CachedBuffers.partialFacing(
                CollectionBoxPartialModels.SHAFT_EIGHTH, be.getBlockState(), facing);

        KineticBlockEntityRenderer.standardKineticRotationTransform(shaft, be, light)
                .renderInto(ms, buffer.getBuffer(RenderType.solid()));
    }

    private static void renderPyramid(CollectionBoxBlockEntity be, float partialTicks,
                                      PoseStack ms, MultiBufferSource buffer, int light) {
        ms.pushPose();
        ms.translate(0.5D, 0.5D, 0.5D);
        ms.mulPose(Axis.YP.rotationDegrees(be.getPyramidYaw(partialTicks)));
        ms.mulPose(Axis.XP.rotationDegrees(be.getPyramidTilt(partialTicks)));
        ms.mulPose(Axis.ZP.rotationDegrees(be.getPyramidRoll(partialTicks)));

        TextureAtlasSprite sprite = Minecraft.getInstance()
                .getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(PYRAMID_SPRITE);
        float u0 = sprite.getU0();
        float v0 = sprite.getV0();
        float u1 = sprite.getU1();
        float v1 = sprite.getV1();
        float um = (u0 + u1) * 0.5F;

        VertexConsumer vc = buffer.getBuffer(PYRAMID_RENDER_TYPE);
        PoseStack.Pose pose = ms.last();

        float radius = 0.27F;
        // 质心位于原点：topY + 3 * baseY = 0，旋转时中心点保持不动
        float topY = 0.315F;
        float baseY = -0.105F;
        float b0x = radius;
        float b0z = 0.0F;
        float b1x = -radius * 0.5F;
        float b1z = radius * 0.8660254F;
        float b2x = -radius * 0.5F;
        float b2z = -radius * 0.8660254F;

        quad(vc, pose, light, u0, v0, u1, um, v1,
                0.0F, topY, 0.0F, b0x, baseY, b0z, b1x, baseY, b1z);
        quad(vc, pose, light, u0, v0, u1, um, v1,
                0.0F, topY, 0.0F, b1x, baseY, b1z, b2x, baseY, b2z);
        quad(vc, pose, light, u0, v0, u1, um, v1,
                0.0F, topY, 0.0F, b2x, baseY, b2z, b0x, baseY, b0z);
        quad(vc, pose, light, u0, v0, u1, um, v1,
                b0x, baseY, b0z, b1x, baseY, b1z, b2x, baseY, b2z);

        ms.popPose();

        if (buffer instanceof MultiBufferSource.BufferSource bufferSource) {
            bufferSource.endBatch(PYRAMID_RENDER_TYPE);
        }
    }

    private static void renderGlowDots(CollectionBoxBlockEntity be,
                                       PoseStack ms, MultiBufferSource buffer) {
        List<CollectionBoxBlockEntity.GlowDot> dots = be.getGlowDots();
        if (dots.isEmpty()) {
            return;
        }

        VertexConsumer vc = buffer.getBuffer(GLOW_RENDER_TYPE);
        for (CollectionBoxBlockEntity.GlowDot dot : dots) {
            float alpha = dot.getAlpha();
            if (alpha <= 0.01F) {
                continue;
            }
            int colorAlpha = (int) (200.0F * alpha);
            if (colorAlpha <= 0) {
                continue;
            }

            float size = dot.size;
            ms.pushPose();
            ms.translate(dot.x, dot.y, dot.z);
            PoseStack.Pose pose = ms.last();

            glowVertex(vc, pose, -size, -size, 0.0F, 0.0F, 0.0F, colorAlpha);
            glowVertex(vc, pose, size, -size, 0.0F, 1.0F, 0.0F, colorAlpha);
            glowVertex(vc, pose, size, size, 0.0F, 1.0F, 1.0F, colorAlpha);
            glowVertex(vc, pose, -size, size, 0.0F, 0.0F, 1.0F, colorAlpha);

            glowVertex(vc, pose, -size, 0.0F, -size, 0.0F, 0.0F, colorAlpha);
            glowVertex(vc, pose, size, 0.0F, -size, 1.0F, 0.0F, colorAlpha);
            glowVertex(vc, pose, size, 0.0F, size, 1.0F, 1.0F, colorAlpha);
            glowVertex(vc, pose, -size, 0.0F, size, 0.0F, 1.0F, colorAlpha);

            glowVertex(vc, pose, 0.0F, -size, -size, 0.0F, 0.0F, colorAlpha);
            glowVertex(vc, pose, 0.0F, size, -size, 1.0F, 0.0F, colorAlpha);
            glowVertex(vc, pose, 0.0F, size, size, 1.0F, 1.0F, colorAlpha);
            glowVertex(vc, pose, 0.0F, -size, size, 0.0F, 1.0F, colorAlpha);

            ms.popPose();
        }

        if (buffer instanceof MultiBufferSource.BufferSource bufferSource) {
            bufferSource.endBatch(GLOW_RENDER_TYPE);
        }
    }

    private static void glowVertex(VertexConsumer vc, PoseStack.Pose pose,
                                   float x, float y, float z,
                                   float u, float v, int alpha) {
        vc.vertex(pose.pose(), x, y, z)
                .color(235, 140, 255, alpha)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.normal(), 0.0F, 1.0F, 0.0F)
                .endVertex();
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose pose, int light,
                             float u0, float v0, float u1, float um, float v1,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3) {
        vertex(vc, pose, light, x1, y1, z1, u0, v0);
        vertex(vc, pose, light, x2, y2, z2, u1, v0);
        vertex(vc, pose, light, x3, y3, z3, um, v1);
        vertex(vc, pose, light, x3, y3, z3, um, v1);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, int light,
                               float x, float y, float z, float u, float v) {
        vc.vertex(pose.pose(), x, y, z)
                .color(255, 255, 255, 255)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(pose.normal(), 0.0F, 1.0F, 0.0F)
                .endVertex();
    }
}
