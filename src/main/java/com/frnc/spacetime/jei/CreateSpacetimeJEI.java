package com.frnc.spacetime.jei;

import com.frnc.spacetime.CreateSpacetime;
import com.frnc.spacetime.block.ModBlocks;
import com.frnc.spacetime.wateringrecipes.RecipeTypes;
import com.frnc.spacetime.wateringrecipes.WateringRecipe;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * JEI 插件入口，注册两个分类：
 * <ul>
 *   <li>浇水 —— 本 mod 数据包里的 {@code create_spacetime:watering} 配方；</li>
 *   <li>注液器隐藏配方 —— Create 内置、但没有配方 JSON 的注液行为
 *       （泥土→泥巴、耕地湿润、炼药锅注液）。</li>
 * </ul>
 */
@JeiPlugin
public class CreateSpacetimeJEI implements IModPlugin {

    public static final RecipeType<RecipeHolder<WateringRecipe>> WATERING_TYPE =
            RecipeType.createRecipeHolderType(CreateSpacetime.id("watering"));

    /** Create 内置注液行为的 JEI 分类类型（复用 WateringRecipe 的渲染形状）。 */
    public static final RecipeType<RecipeHolder<WateringRecipe>> SPOUT_HIDDEN_TYPE =
            RecipeType.createRecipeHolderType(CreateSpacetime.id("spout_hidden"));

    /** 保存分类实例，供 registerRecipes/registerCatalysts 使用 */
    private WateringCategory wateringCategory;
    private WateringCategory spoutHiddenCategory;

    @Override
    public ResourceLocation getPluginUid() {
        return CreateSpacetime.id("jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        CreateRecipeCategory.Info<WateringRecipe> info = new CreateRecipeCategory.Info<>(
                WATERING_TYPE,
                Component.translatable("jei.create_spacetime.watering"),
                registration.getJeiHelpers().getGuiHelper().createBlankDrawable(177, 70),
                // 分类图标：Spout 方块物品
                registration.getJeiHelpers().getGuiHelper().createDrawableItemStack(
                        new ItemStack(AllBlocks.SPOUT.get())),
                () -> {
                    if (Minecraft.getInstance().level == null)
                        return Collections.emptyList();
                    return Minecraft.getInstance().level.getRecipeManager()
                            .getAllRecipesFor(RecipeTypes.WATERING.getWateringType());
                },
                // 催化剂：Spout 方块
                List.of(() -> new ItemStack(AllBlocks.SPOUT.get()))
        );
        wateringCategory = new WateringCategory(info);
        registration.addRecipeCategories(wateringCategory);

        CreateRecipeCategory.Info<WateringRecipe> hiddenInfo = new CreateRecipeCategory.Info<>(
                SPOUT_HIDDEN_TYPE,
                Component.translatable("jei.create_spacetime.spout_hidden"),
                registration.getJeiHelpers().getGuiHelper().createBlankDrawable(177, 70),
                registration.getJeiHelpers().getGuiHelper().createDrawableItemStack(
                        new ItemStack(AllBlocks.SPOUT.get())),
                () -> {
                    List<WateringRecipe> list = hiddenSpoutRecipes();
                    List<RecipeHolder<WateringRecipe>> holders = new ArrayList<>(list.size());
                    for (int i = 0; i < list.size(); i++) {
                        holders.add(new RecipeHolder<>(CreateSpacetime.id("jei_spout_hidden/recipe_" + i), list.get(i)));
                    }
                    return holders;
                },
                List.of(() -> new ItemStack(AllBlocks.SPOUT.get()))
        );
        spoutHiddenCategory = new WateringCategory(hiddenInfo);
        registration.addRecipeCategories(spoutHiddenCategory);
    }

    /**
     * Create 内置注液行为对应的展示条目，数值与
     * {@code AllBlockSpoutingBehaviours} / {@code CauldronSpoutingBehavior} 保持一致。
     */
    private static List<WateringRecipe> hiddenSpoutRecipes() {
        List<WateringRecipe> recipes = new ArrayList<>();
        SizedFluidIngredient water250 = SizedFluidIngredient.of(Fluids.WATER, 250);

        recipes.add(hidden("dirt_to_mud", Items.DIRT, water250, Items.MUD, null));
        recipes.add(hidden("coarse_dirt_to_mud", Items.COARSE_DIRT, water250, Items.MUD, null));
        recipes.add(hidden("rooted_dirt_to_mud", Items.ROOTED_DIRT, water250, Items.MUD, null));

        recipes.add(hidden("farmland_moisture", Items.FARMLAND,
                SizedFluidIngredient.of(Fluids.WATER, 100), Items.FARMLAND,
                Component.translatable("jei.create_spacetime.spout_hidden.farmland")));

        // 水/熔岩炼药锅没有物品形态，JEI 物品槽只能显示炼药锅本体，用提示说明状态变化
        recipes.add(hidden("cauldron_water", Items.CAULDRON, water250, Items.CAULDRON,
                Component.translatable("jei.create_spacetime.spout_hidden.cauldron_water")));
        recipes.add(hidden("cauldron_lava", Items.CAULDRON,
                SizedFluidIngredient.of(Fluids.LAVA, 1000), Items.CAULDRON,
                Component.translatable("jei.create_spacetime.spout_hidden.cauldron_lava")));
        recipes.add(hidden("water_cauldron_level", Items.CAULDRON, water250, Items.CAULDRON,
                Component.translatable("jei.create_spacetime.spout_hidden.water_cauldron")));

        return recipes;
    }

    private static WateringRecipe hidden(String path, Item input, SizedFluidIngredient fluid,
                                         Item output, Component note) {
        return HiddenSpoutRecipe.create(path, new ItemStack(input), fluid, new ItemStack(output), note);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        // 必须显式调用分类的 registerRecipes，否则配方不会注册到 JEI。
        if (wateringCategory != null) {
            wateringCategory.registerRecipes(registration);
        }
        if (spoutHiddenCategory != null) {
            spoutHiddenCategory.registerRecipes(registration);
        }

        registration.addIngredientInfo(ModBlocks.ENTITY_MYRIAD.get(), info(
                "jei.create_spacetime.entity_myriad.info.1",
                "jei.create_spacetime.entity_myriad.info.2",
                "jei.create_spacetime.entity_myriad.info.3",
                "jei.create_spacetime.entity_myriad.info.4",
                "jei.create_spacetime.entity_myriad.info.5",
                "jei.create_spacetime.entity_myriad.info.6"));
        registration.addIngredientInfo(ModBlocks.ENTITY_MYRIAD_SORTING.get(), info(
                "jei.create_spacetime.entity_myriad_sorting.info.1",
                "jei.create_spacetime.entity_myriad_sorting.info.2",
                "jei.create_spacetime.entity_myriad_sorting.info.3",
                "jei.create_spacetime.entity_myriad_sorting.info.4"));
    }

    private static Component[] info(String... keys) {
        Component[] lines = new Component[keys.length];
        for (int i = 0; i < keys.length; i++) {
            lines[i] = Component.translatable(keys[i]);
        }
        return lines;
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (wateringCategory != null) {
            wateringCategory.registerCatalysts(registration);
        }
        if (spoutHiddenCategory != null) {
            spoutHiddenCategory.registerCatalysts(registration);
        }
    }
}
