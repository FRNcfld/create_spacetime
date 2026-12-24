package com.frnc.spacetime.wateringrecipes;

import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/**
 * 浇水配方：流体 + 方块 → 替换方块。
 * <p>
 * 直接继承 Create 的 ProcessingRecipe，复用其 JSON 解析、结果滚动、流体匹配等逻辑。
 * </p>
 *
 * <h3>JSON 格式示例</h3>
 * <pre>{@code
 * {
 *   "type": "create_spacetime:watering",
 *   "ingredients": [
 *     { "item": "minecraft:copper_block" },
 *     { "type": "neoforge:single", "fluid": "minecraft:water", "amount": 250 }
 *   ],
 *   "results": [
 *     { "id": "minecraft:exposed_copper" }
 *   ]
 * }
 * }</pre>
 */
public class WateringRecipe extends ProcessingRecipe<RecipeInput, WateringRecipeParams> {

    public WateringRecipe(WateringRecipeParams params) {
        super(RecipeTypes.WATERING, params);
        this.dropAsItem = params.dropAsItem;
    }

    /**
     * 是否以"消耗原方块 + 掉落物品"的方式产出结果（而非原地替换方块）。
     * <p>
     * 由配方 JSON 的可选字段 {@code "dropAsItem": true} 控制（默认 false）：
     * </p>
     * <ul>
     *   <li>false（默认）：输出是方块（BlockItem）时原地替换；输出是普通物品时掉落。</li>
     *   <li>true：即使输出是方块（BlockItem），也消耗原方块并把结果以掉落物形式产出。</li>
     * </ul>
     */
    private boolean dropAsItem = false;

    public boolean isDropAsItem() {
        return dropAsItem;
    }

    public void setDropAsItem(boolean dropAsItem) {
        this.dropAsItem = dropAsItem;
    }

    // ==================== 边界定义 ====================

    @Override
    protected int getMaxInputCount() {
        return 1;   // 最多 1 个物品输入（目标方块）
    }

    @Override
    protected int getMaxOutputCount() {
        return 1;   // 最多 1 个物品输出（替换结果）
    }

    @Override
    protected int getMaxFluidInputCount() {
        return 1;   // 最多 1 个流体输入
    }

    // ==================== Recipe 接口实现 ====================

    /**
     * 配方匹配始终返回 true。
     * <p>
     * 实际的方块+流体匹配在 {@link WateringBehaviour#fillBlock} 中完成，
     * 此处的 matches() 仅用于配方查看器（JEI/REI）的容器模式展示。
     * </p>
     */
    @Override
    public boolean matches(RecipeInput input, Level level) {
        return true;
    }

    /**
     * 检查目标方块是否匹配本配方。
     * 将 BlockState 转为对应物品的 ItemStack，然后交给 Ingredient 做匹配。
     *
     * @param state 目标位置的方块状态
     * @return true 如果该方块是此配方的合法输入
     */
    public boolean testTargetBlock(BlockState state) {
        if (getIngredients().isEmpty()) return false;
        Ingredient ingredient = getIngredients().get(0);
        return ingredient.test(state.getBlock().asItem().getDefaultInstance());
    }

    // ==================== 辅助方法 ====================

    /**
     * 获取配方所需的流体原料（第一个，也是唯一的一个）。
     *
     * @return 流体原料
     * @throws IllegalStateException 如果配方没有定义流体原料
     */
    public SizedFluidIngredient getRequiredFluid() {
        if (getFluidIngredients().isEmpty())
            throw new IllegalStateException("Watering Recipe: has no fluid ingredient!");
        return getFluidIngredients().get(0);
    }

    // ==================== 序列化 ====================

    @Override
    public RecipeSerializer<?> getSerializer() {
        return RecipeTypes.WATERING.getSerializer();
    }
}
