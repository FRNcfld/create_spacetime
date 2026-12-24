package com.frnc.spacetime.wateringrecipes;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.foundation.codec.CreateCodecs;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

import java.util.List;

/**
 * 浇水配方参数：在 Create 的 {@link ProcessingRecipeParams} 之上增加可选字段
 * {@code dropAsItem}（是否以"消耗方块 + 掉落物品"方式产出）。
 */
public class WateringRecipeParams extends ProcessingRecipeParams {

    public boolean dropAsItem;

    public static final MapCodec<WateringRecipeParams> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.either(CreateCodecs.SIZED_FLUID_INGREDIENT, Ingredient.CODEC).listOf()
                    .fieldOf("ingredients").forGetter(WateringRecipeParams::ingredientList),
            Codec.either(FluidStack.CODEC, ProcessingOutput.CODEC).listOf()
                    .fieldOf("results").forGetter(WateringRecipeParams::resultList),
            Codec.INT.optionalFieldOf("processing_time", 0).forGetter(p -> p.processingDuration),
            HeatCondition.CODEC.optionalFieldOf("heat_requirement", HeatCondition.NONE).forGetter(p -> p.requiredHeat),
            Codec.BOOL.optionalFieldOf("dropAsItem", false).forGetter(p -> p.dropAsItem)
    ).apply(instance, (ingredients, results, processingDuration, requiredHeat, dropAsItem) -> {
        WateringRecipeParams params = new WateringRecipeParams();
        ingredients.forEach(either -> either
                .ifRight(params.ingredients::add)
                .ifLeft(params.fluidIngredients::add));
        results.forEach(either -> either
                .ifRight(params.results::add)
                .ifLeft(params.fluidResults::add));
        params.processingDuration = processingDuration;
        params.requiredHeat = requiredHeat;
        params.dropAsItem = dropAsItem;
        return params;
    }));

    public static final StreamCodec<RegistryFriendlyByteBuf, WateringRecipeParams> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public WateringRecipeParams decode(RegistryFriendlyByteBuf buffer) {
                    WateringRecipeParams params = new WateringRecipeParams();
                    params.decode(buffer);
                    params.dropAsItem = buffer.readBoolean();
                    return params;
                }

                @Override
                public void encode(RegistryFriendlyByteBuf buffer, WateringRecipeParams params) {
                    params.encode(buffer);
                    buffer.writeBoolean(params.dropAsItem);
                }
            };

    public WateringRecipeParams withIngredient(Ingredient ingredient) {
        ingredients.add(ingredient);
        return this;
    }

    public WateringRecipeParams withFluid(SizedFluidIngredient fluid) {
        fluidIngredients.add(fluid);
        return this;
    }

    public WateringRecipeParams withResult(ProcessingOutput output) {
        results.add(output);
        return this;
    }

    public WateringRecipeParams withDropAsItem(boolean dropAsItem) {
        this.dropAsItem = dropAsItem;
        return this;
    }

    private List<Either<SizedFluidIngredient, Ingredient>> ingredientList() {
        return ingredients();
    }

    private List<Either<FluidStack, ProcessingOutput>> resultList() {
        return results();
    }
}
