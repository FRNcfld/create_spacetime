package com.frnc.spacetime.Events;

import com.frnc.spacetime.CreateSpacetime;
import com.frnc.spacetime.block.ModBlocks;
import com.frnc.spacetime.block.entity.ModBlockEntities;
import com.frnc.spacetime.client.CollectionBoxPartialModels;
import com.frnc.spacetime.client.CollectionBoxRenderer;
import com.frnc.spacetime.client.EntityMyriadRenderer;
import com.frnc.spacetime.fluid.ModFluids;
import com.frnc.spacetime.gui.ModMenuTypes;
import com.frnc.spacetime.gui.screen.CrafterScreen;
import com.frnc.spacetime.particle.ModParticles;
import com.frnc.spacetime.particle.VoidPortalParticle;
import com.frnc.spacetime.particle.WhiteSmokeParticle;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTModel;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.block.connected.SimpleCTBehaviour;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.TooltipModifier;
import com.simibubi.create.foundation.model.ModelSwapper;
import net.createmod.catnip.lang.FontHelper;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

@EventBusSubscriber(modid = CreateSpacetime.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class ClientEvents {

    /**
     * 实体万象自己的连接纹理：基础贴图与 8×8 连接图集都放在 {@code create_spacetime} 命名空间下，
     * 替换这两个 PNG 即可换材质，不再依赖 Create 的 framed_glass 资源。
     */
    private static final CTSpriteShiftEntry ENTITY_MYRIAD_CT =
            CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL,
                    ResourceLocation.fromNamespaceAndPath(CreateSpacetime.MOD_ID, "block/entity_myriad/entity_myriad"),
                    ResourceLocation.fromNamespaceAndPath(CreateSpacetime.MOD_ID, "block/entity_myriad/entity_myriad_connected"));

    /** 分选变体使用独立的一套贴图与连接图集，后续调整外观不会影响普通实体万象。 */
    private static final CTSpriteShiftEntry ENTITY_MYRIAD_SORTING_CT =
            CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL,
                    ResourceLocation.fromNamespaceAndPath(CreateSpacetime.MOD_ID, "block/entity_myriad_sorting/entity_myriad_sorting"),
                    ResourceLocation.fromNamespaceAndPath(CreateSpacetime.MOD_ID, "block/entity_myriad_sorting/entity_myriad_sorting_connected"));

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        // 必须在模型烘焙前触碰这个类，否则 PartialModel 会解析成缺失模型
        CollectionBoxPartialModels.init();

        event.enqueueWork(() -> {
            // 设置流体渲染为不透明（粘稠质感）
            ItemBlockRenderTypes.setRenderLayer(ModFluids.KELP_GEL.get(), RenderType.solid());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.FLOWING_KELP_GEL.get(), RenderType.solid());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.KELP_GEL_BLOCK.get(), RenderType.solid());
            // 传送门用 translucent：纹理是半透明的（靠逐像素 alpha 抖动形成织理），
            // 与参考的天境/原版下界门一致，能透出背后的地形。
            // 模型几何直接继承原版 nether_portal_ns / _ew，所以不会出现薄片侧边。
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.VOID_BLOCK.get(), RenderType.translucent());
            // 实体万象（含分选变体）使用自己的 cutout 连接玻璃
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.ENTITY_MYRIAD.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.ENTITY_MYRIAD_SORTING.get(), RenderType.cutout());
            // 收集箱的黄铜框架 + 玻璃外壳需要 translucent
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.COLLECTION_BOX.get(), RenderType.translucent());

            // 实体万象与分选方块使用 Create 的“按住 Shift 查看说明”物品描述。
            // 具体文本在 lang 的 <block id>.tooltip.summary 中，格式与 Create 元件一致。
            registerDescription(ModBlocks.ENTITY_MYRIAD.get().asItem());
            registerDescription(ModBlocks.ENTITY_MYRIAD_SORTING.get().asItem());
            registerDescription(ModBlocks.COLLECTION_BOX.get().asItem());
        });
    }

    private static void registerDescription(Item item) {
        TooltipModifier.REGISTRY.register(item,
                new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE));
    }

    @SubscribeEvent
    public static void onRegisterMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenuTypes.CRAFTER_3X3.get(), CrafterScreen::new);
    }

    @SubscribeEvent
    public static void onRegisterParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.WHITE_SMOKE.get(), WhiteSmokeParticle.Provider::new);
        event.registerSpriteSet(ModParticles.VOID_PORTAL.get(), VoidPortalParticle.Provider::new);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.ENTITY_MYRIAD.get(), EntityMyriadRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.COLLECTION_BOX.get(), CollectionBoxRenderer::new);
    }

    /**
     * 兜底：把收集箱输入轴的短杆模型显式登记为 additional model。
     *
     * <p>Flywheel 的 {@code PartialModelEventHandler} 会把 {@code PartialModel.ALL} 里的模型
     * 登记进 {@code ModelEvent.RegisterAdditional}，这里再登记一次是幂等的（Set 去重）；
     * 作用是万一那一拍没登记上，模型仍然会被烘焙，
     * {@code CollectionBoxPartialModels.SHAFT_EIGHTH.get()} 才不会一直返回 null。</p>
     */
    @SubscribeEvent
    public static void onRegisterAdditional(ModelEvent.RegisterAdditional event) {
        event.register(ModelResourceLocation.standalone(CreateSpacetime.id("block/collection_box/shaft_eighth")));
    }

    /**
     * 让实体万象使用 Create 的连接纹理系统，但贴图取自本模组自己的资源：
     * 模型贴图是 entity_myriad，CTModel 按邻居自动切换到 entity_myriad_connected 图集。
     */
    @SubscribeEvent
    public static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        ModelSwapper.swapModels(event.getModels(),
                ModelSwapper.getAllBlockStateModelLocations(ModBlocks.ENTITY_MYRIAD.get()),
                model -> new CTModel(model, new SimpleCTBehaviour(ENTITY_MYRIAD_CT)));
        ModelSwapper.swapModels(event.getModels(),
                ModelSwapper.getAllBlockStateModelLocations(ModBlocks.ENTITY_MYRIAD_SORTING.get()),
                model -> new CTModel(model, new SimpleCTBehaviour(ENTITY_MYRIAD_SORTING_CT)));
    }
}
