package com.frnc.spacetime.block;

import com.frnc.spacetime.CreateSpacetime;
import com.frnc.spacetime.block.custom.*;
import com.frnc.spacetime.fluid.ModFluids;
import com.frnc.spacetime.item.ModItems;
import com.frnc.spacetime.portal.VoidPortal;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(Registries.BLOCK, CreateSpacetime.MOD_ID);

    /**
     * 收集箱的暗紫绿色地图色。
     * <p>原版 MapColor 构造函数是私有的；通过 accesstransformer.cfg 放开后，
     * 使用当前版本未占用的 62 号 id 注册自定义颜色。</p>
     */
    private static final MapColor DARK_PURPLE_GREEN = new MapColor(62, 0x3A2F4A);

    public static final DeferredHolder<Block, Block> ANDESITE_MACHINE =
            registerBlock("andesite_machine", () -> new AndesiteMachineBlock(BlockBehaviour.Properties.of()
                    .sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .strength(0.5f, 3.0f)));

    public static final DeferredHolder<Block, Block> COPPER_MACHINE =
            registerBlock("copper_machine", () -> new CopperMachineBlock(BlockBehaviour.Properties.of()
                    .sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .strength(0.5f, 3.0f)));

    public static final DeferredHolder<Block, Block> BRASS_MACHINE =
            registerBlock("brass_machine", () -> new BrassMachineBlock(BlockBehaviour.Properties.of()
                    .sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .strength(0.5f, 3.0f)));

    public static final DeferredHolder<Block, Block> REDSTONE_MACHINE =
            registerBlock("redstone_machine", () -> new RedstoneMachineBlock(BlockBehaviour.Properties.of()
                    .sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .strength(0.5f, 3.0f)));

    /**
     * 收集箱：竖直旋转轴、水平朝向的动力机器。
     * <p>
     * 基础属性沿用 Create 的黄铜机壳（安山岩强度等），音效使用 Create 机械元件的
     * 石头音效，地图色为暗紫绿色；但只能用镐采集，斧头无法获得掉落物。
     * 额外加 {@code noOcclusion} 以正确渲染玻璃外壳。
     * </p>
     */
    public static final DeferredHolder<Block, Block> COLLECTION_BOX =
            registerBlock("collection_box", () -> new CollectionBoxBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ANDESITE)
                    .sound(SoundType.STONE)
                    .mapColor(DARK_PURPLE_GREEN)
                    .noOcclusion()));

    /**
     * 虚空传送门方块。
     * <p>
     * 方块属性逐项对齐原版 {@code NETHER_PORTAL}：不可破坏、无碰撞、自发光 11、
     * 玻璃音效、活塞推不动、{@code randomTicks}（{@link VoidPortal#randomTick}
     * 需要它才会被调用）。
     * </p>
     * <p>
     * <b>不注册 BlockItem</b>（用 {@link #registerBlockOnly}）：它只能由框架围成、
     * 用精密构件点燃生成，不该出现在创造模式物品栏里，也不该能被手动放置——否则会
     * 留下悬空的门。与原版下界门一样，它没有物品形态。
     * </p>
     */
    public static final DeferredHolder<Block, Block> VOID_BLOCK =
            registerBlockOnly("void_block", () -> new VoidPortal(BlockBehaviour.Properties.of()
                    .noCollission()
                    .randomTicks()
                    .strength(-1.0F)
                    .sound(SoundType.GLASS)
                    .lightLevel(state -> 11)
                    .pushReaction(PushReaction.BLOCK)
                    .noLootTable()));

    //自动合成器
    public static final DeferredHolder<Block, Block> CRAFTER =
            registerBlock("crafter", () -> new CrafterBlock(BlockBehaviour.Properties.of()
                    .sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .strength(0.5f, 3.0f)));

    /**
     * 实体万象：透明、无碰撞箱的 1×1 方块，可穿过、可主动吸取掉落物。
     * <p>
     * 属性对齐原版玻璃（{@code Blocks.GLASS}）的附加判定，
     * 额外加了 {@code noCollission} 让玩家/实体直接穿过（参考精致玻璃的缥缈玻璃）。
     * </p>
     * <p>
     * {@code forceSolidOn} 与原版告示牌同理：碰撞箱为空，但流体判定把它当作固体，
     * 因此水/岩浆不会流进方块并把方块替换掉。
     * </p>
     */
    public static final DeferredHolder<Block, Block> ENTITY_MYRIAD =
            registerBlock("entity_myriad", ModBlocks::newEntityMyriad);

    /**
     * 实体万象-分选：与 {@link #ENTITY_MYRIAD} 完全一致（同属性、同方块实体类型、同存储网络），
     * 预留后续分选逻辑。
     */
    public static final DeferredHolder<Block, Block> ENTITY_MYRIAD_SORTING =
            registerBlock("entity_myriad_sorting", ModBlocks::newEntityMyriadSorting);

    // 流体方块（不需要 BlockItem，通过水桶放置）
    public static final DeferredHolder<Block, LiquidBlock> KELP_GEL_BLOCK =
            BLOCKS.register("kelp_gel", () -> new LiquidBlock(
                    (FlowingFluid) ModFluids.KELP_GEL.get(),
                    BlockBehaviour.Properties.of()
                            .noCollission()
                            .noLootTable()
                            .strength(100.0F, 3.0F)
                            .replaceable()
                            .sound(SoundType.EMPTY)
            ));

    private static Block newEntityMyriad() {
        return new EntityMyriadBlock(entityMyriadProperties());
    }

    private static Block newEntityMyriadSorting() {
        return new EntityMyriadSortingBlock(entityMyriadProperties());
    }

    private static BlockBehaviour.Properties entityMyriadProperties() {
        return BlockBehaviour.Properties.of()
                .sound(SoundType.GLASS)
                .noCollission()
                .forceSolidOn()
                .noOcclusion()
                .strength(0.3f)
                .isValidSpawn((state, level, pos, entityType) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos) -> false);
    }

    private static <T extends Block> void registerBlockItems(String name, DeferredHolder<Block, T> block) {
        ModItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    private static <T extends Block> DeferredHolder<Block, T> registerBlock(String name, Supplier<T> block) {
        DeferredHolder<Block, T> blocks = BLOCKS.register(name, block);
        registerBlockItems(name, blocks);
        return blocks;
    }

    /**
     * 只注册方块，不生成对应的 BlockItem。
     * <p>用于不该被玩家直接持有的方块（如虚空传送门）。</p>
     */
    private static <T extends Block> DeferredHolder<Block, T> registerBlockOnly(String name, Supplier<T> block) {
        return BLOCKS.register(name, block);
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }

}
