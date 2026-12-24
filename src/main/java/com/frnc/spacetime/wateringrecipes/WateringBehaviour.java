package com.frnc.spacetime.wateringrecipes;

import com.frnc.spacetime.CreateSpacetime;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.behaviour.spouting.BlockSpoutingBehaviour;
import com.simibubi.create.content.fluids.spout.SpoutBlockEntity;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import org.slf4j.Logger;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 浇水喷淋行为：当 Create Spout 向方块输出流体时触发。
 * <p>
 * 无状态枚举单例，通过 Create 官方注册表接入 Spout：
 * </p>
 * <ol>
 *   <li><b>静态白名单</b>：{@link #registerBlockBehaviours()} 把内置配方的输入方块
 *       注册进 {@link BlockSpoutingBehaviour#BY_BLOCK}，与 Create 内置行为（泥土→泥巴、
 *       耕地湿润等）走完全相同的代码路径。</li>
 *   <li><b>数据包动态注册</b>：{@link #registerBlockBehavioursFromRecipes(RecipeManager)}
 *       在数据包同步/重载后遍历全部 watering 配方，自动注册其输入方块，
 *       因此新增配方 JSON 无需改动任何代码。</li>
 * </ol>
 */
public enum WateringBehaviour implements BlockSpoutingBehaviour {
    INSTANCE;

    private static final Logger LOGGER = LogUtils.getLogger();

    /** 已注册到 BY_BLOCK 的方块集合，防止重复注册。 */
    private static final Set<Block> REGISTERED_BLOCKS = ConcurrentHashMap.newKeySet();

    // ==================== 官方注册表注册 ====================

    public static void registerBlockBehaviours() {
        registerBehaviour(Blocks.COPPER_BLOCK);
        registerBehaviour(Blocks.EXPOSED_COPPER);
        registerBehaviour(Blocks.WEATHERED_COPPER);
        registerBehaviour(AllBlocks.COPPER_CASING.get());
        LOGGER.info("[CreateSpacetime] Registered watering block behaviours into BY_BLOCK registry");
    }

    private static void registerBehaviour(Block block) {
        if (!REGISTERED_BLOCKS.add(block)) {
            return;
        }
        BlockSpoutingBehaviour existing = BlockSpoutingBehaviour.BY_BLOCK.get(block);
        if (existing != null) {
            LOGGER.warn("[CreateSpacetime] Skip watering behaviour for {}: already registered by {}",
                    block.getDescriptionId(), existing);
            return;
        }
        try {
            BlockSpoutingBehaviour.BY_BLOCK.register(block, INSTANCE);
        } catch (IllegalArgumentException e) {
            LOGGER.warn("[CreateSpacetime] Skip watering behaviour for {}: {}",
                    block.getDescriptionId(), e.getMessage());
            return;
        }
        LOGGER.info("[CreateSpacetime]   - {} -> WateringBehaviour.INSTANCE", block.getDescriptionId());
    }

    /**
     * 动态注册：遍历当前所有 watering 配方，将每个配方的输入方块注册进
     * {@link BlockSpoutingBehaviour#BY_BLOCK}。
     */
    public static void registerBlockBehavioursFromRecipes(RecipeManager recipeManager) {
        for (RecipeHolder<WateringRecipe> holder : recipeManager.getAllRecipesFor(RecipeTypes.WATERING.getWateringType())) {
            WateringRecipe recipe = holder.value();
            if (recipe.getIngredients().isEmpty()) continue;

            Ingredient ingredient = recipe.getIngredients().get(0);
            for (ItemStack stack : ingredient.getItems()) {
                if (stack.getItem() instanceof BlockItem bi) {
                    registerBehaviour(bi.getBlock());
                }
            }
        }
        LOGGER.info("[CreateSpacetime] Dynamic watering behaviour registration done");
    }

    // ==================== 配方查找 ====================

    /**
     * 快速检查：仅匹配方块（不检查流体）。
     */
    public static boolean getRecipe(Level level, BlockState state) {
        var recipes = level.getRecipeManager()
                .getAllRecipesFor(RecipeTypes.WATERING.getWateringType());
        String blockName = state.getBlock().getDescriptionId();
        LOGGER.debug("[CreateSpacetime] WateringBehaviour.getRecipe: checking {} recipes for block {}",
                recipes.size(), blockName);

        for (RecipeHolder<WateringRecipe> holder : recipes) {
            WateringRecipe recipe = holder.value();
            if (recipe.testTargetBlock(state)) {
                LOGGER.debug("[CreateSpacetime] WateringBehaviour: block {} matched recipe {}",
                        blockName, holder.id());
                return true;
            }
        }
        LOGGER.debug("[CreateSpacetime] WateringBehaviour: no recipe matched block {}",
                blockName);
        return false;
    }

    /**
     * 精确匹配：方块 + 流体 都匹配才返回配方。
     */
    private static RecipeHolder<WateringRecipe> getRecipe(Level level, FluidStack fluid, BlockState state) {
        for (RecipeHolder<WateringRecipe> holder : level.getRecipeManager()
                .getAllRecipesFor(RecipeTypes.WATERING.getWateringType())) {
            WateringRecipe recipe = holder.value();
            if (!recipe.testTargetBlock(state)) continue;

            SizedFluidIngredient required = recipe.getRequiredFluid();
            if (required.test(fluid)) {
                return holder;
            }
        }
        return null;
    }

    // ==================== BlockSpoutingBehaviour 接口实现 ====================

    @Override
    public int fillBlock(Level level, BlockPos pos, SpoutBlockEntity spout,
                         FluidStack fluid, boolean simulate) {

        // 1. 空流体检查
        if (fluid.isEmpty()) return 0;

        // 1.5 已被转换过的方块：模拟阶段直接拒绝，防止 Spout 连续转换同一方块
        if (simulate && WateringBlockTracker.isConverted(level, pos)) {
            return 0;
        }

        // 2. 获取当前方块状态
        BlockState currentState = level.getBlockState(pos);

        // 3. 精确匹配配方（方块 + 流体）
        RecipeHolder<WateringRecipe> holder = getRecipe(level, fluid, currentState);
        if (holder == null) return 0;
        WateringRecipe recipe = holder.value();

        // 4. 二次验证流体（防御性编程）
        SizedFluidIngredient required = recipe.getRequiredFluid();
        if (!required.test(fluid)) return 0;

        // 5. 非模拟模式下执行方块替换
        if (!simulate) {
            List<ItemStack> results = recipe.rollResults(level.random);
            if (results.isEmpty()) {
                LOGGER.warn("[CreateSpacetime] Watering recipe {} returned empty results, aborting", holder.id());
                return 0;
            }

            ItemStack result = results.get(0);
            // 配方显式要求掉落物品，或输出本就不是方块：走"消耗 + 掉落"分支
            if (!recipe.isDropAsItem() && result.getItem() instanceof BlockItem blockItem) {
                // 方块 → 方块：原地替换为目标方块
                level.setBlockAndUpdate(pos, blockItem.getBlock().defaultBlockState());
                // 记录本次转换，同一位置的方块在破坏/重新放置前不再重复转换
                WateringBlockTracker.markConverted(level, pos, blockItem.getBlock());
                LOGGER.info("[CreateSpacetime] Watering recipe {}: replaced {} with {} (one step)",
                        holder.id(), currentState.getBlock().getDescriptionId(),
                        blockItem.getBlock().getDescriptionId());
            } else {
                // 方块 → 物品：消耗原方块，将结果以掉落物形式产出
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                Block.popResource(level, pos, result);
                // 记录本次转换，防止同一位置被重复浇灌（方块已消失，标记为空气）
                WateringBlockTracker.markConverted(level, pos, Blocks.AIR);
                LOGGER.info("[CreateSpacetime] Watering recipe {}: consumed {} and dropped {} x{}",
                        holder.id(), currentState.getBlock().getDescriptionId(),
                        result.getDisplayName().getString(), result.getCount());
            }
        }

        // 6. 返回消耗的流体量（mB）
        return required.amount();
    }
}
