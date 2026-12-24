package com.frnc.spacetime;

import com.frnc.spacetime.block.ModBlocks;
import com.frnc.spacetime.block.entity.ModBlockEntities;
import com.frnc.spacetime.config.CollectionBoxConfig;
import com.frnc.spacetime.fluid.ModFluids;
import com.frnc.spacetime.gui.ModMenuTypes;
import com.frnc.spacetime.item.ModCreativeModeTabs;
import com.frnc.spacetime.item.ModItems;
import com.frnc.spacetime.network.ModNetwork;
import com.frnc.spacetime.particle.ModParticles;
import com.frnc.spacetime.portal.VoidPortalPoi;
import com.frnc.spacetime.portal.VoidPortalTrainTracks;
import com.frnc.spacetime.sound.ModSounds;
import com.frnc.spacetime.wateringrecipes.RecipeTypes;
import com.frnc.spacetime.wateringrecipes.WateringBehaviour;
import com.mojang.logging.LogUtils;
import com.simibubi.create.api.stress.BlockStressValues;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import org.slf4j.Logger;

/**
 * 机械动力：时空学（Create: Spacetime）主入口。
 * <p>
 * 本 mod 是 Create（机械动力）的体验优化附属，主要提供：
 * </p>
 * <ul>
 *   <li><b>浇水系统</b>：让 Create 的 Spout 能把方块"浇"成另一种方块（铜氧化链、
 *       海带胶 → 铜机械、岩浆 → 下界残骸碎片）。</li>
 *   <li><b>自动合成器</b>：红石上升沿触发的 3×3 自动合成台，支持禁用槽 / 锁定槽。</li>
 *   <li><b>实体万象</b>：透明、无碰撞的 1×1 方块，面相邻连成一张存储网络；
 *       按物品 ID 分格保存并以掉落物形态渲染，主动吸取穿过它的掉落物。</li>
 *   <li><b>虚空维度与传送门</b>：与主世界 1:1 坐标的虚空维度；传送门按原版下界门实现，
 *       框架为 Create 的列车机壳，手持精密构件右键点燃，Create 的列车也能穿过往返。</li>
 *   <li><b>收集箱</b>：旋转动力驱动的掉落物收集器，转速决定收集范围；27 格只出不进的
 *       缓存，支持 Create 过滤器，并自动把物品转移至相邻容器。</li>
 *   <li><b>海带胶</b>：自定义流体，粘稠、不可被其他流体替换。</li>
 * </ul>
 */
@Mod(CreateSpacetime.MOD_ID)
public class CreateSpacetime {

    /** 本 mod 的命名空间，需与 META-INF/neoforge.mods.toml 中的 modId 一致。 */
    public static final String MOD_ID = "create_spacetime";

    private static final Logger LOGGER = LogUtils.getLogger();

    /** 快捷创建本 mod 的 ResourceLocation。 */
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public CreateSpacetime(IEventBus modEventBus, ModContainer modContainer) {
        // 收集箱的可配置数值（COMMON：客户端/服务端与护目镜提示共用同一份）
        modContainer.registerConfig(ModConfig.Type.COMMON, CollectionBoxConfig.SPEC);

        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(CreateSpacetime::registerCapabilities);
        modEventBus.addListener(ModNetwork::register);

        ModItems.ITEMS.register(modEventBus);
        ModCreativeModeTabs.register(modEventBus);
        ModBlocks.register(modEventBus);
        // 传送门方块要登记为 POI，跨维度找门才能像原版那样无视 Y 高度（见 VoidPortalPoi）
        VoidPortalPoi.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModMenuTypes.register(modEventBus);
        ModParticles.register(modEventBus);
        ModFluids.FLUIDS.register(modEventBus);
        ModFluids.FLUID_TYPES.register(modEventBus);
        ModSounds.SOUND_EVENTS.register(modEventBus);
        RecipeTypes.register(modEventBus);

        NeoForge.EVENT_BUS.register(this);
    }

    /**
     * 注册方块能力：收集箱只出不进、实体万象暴露整张网络、自动合成器可被管道存取。
     */
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.COLLECTION_BOX.get(),
                (be, side) -> be.getExtractionHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.ENTITY_MYRIAD.get(),
                (be, side) -> be.getItemHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.CRAFTER.get(),
                (be, side) -> be.getItemHandler());
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        // 静态白名单：把内置的浇水配方输入方块注册进 Create 的 BY_BLOCK 注册表。
        // 数据包同步后还会有一段动态注册（见 WateringBlockEvents），
        // 因此新增配方 JSON 时无需改动代码。
        WateringBehaviour.registerBlockBehaviours();

        // Create 联动：把门方块注册进 PortalTrackProvider，让 Create 的列车能穿过传送门
        VoidPortalTrainTracks.register(event);

        // 收集箱的应力影响。Create 以「1 RPM 的基础值」登记，实际消耗随转速缩放。
        event.enqueueWork(() -> BlockStressValues.IMPACTS.register(
                ModBlocks.COLLECTION_BOX.get(),
                () -> CollectionBoxConfig.STRESS_IMPACT.get()));

        LOGGER.info("[CreateSpacetime] common setup done");
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("[CreateSpacetime] server starting");
    }
}
