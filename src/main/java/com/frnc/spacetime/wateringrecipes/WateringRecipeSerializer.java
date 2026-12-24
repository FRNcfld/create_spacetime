package com.frnc.spacetime.wateringrecipes;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeSerializer;

/**
 * 浇水配方序列化器：基于 Create 1.21.1 的 codec 式配方序列化，
 * 支持可选字段 {@code "dropAsItem": true}（配方是否以"消耗方块 + 掉落物品"方式产出）。
 */
public class WateringRecipeSerializer implements RecipeSerializer<WateringRecipe> {

    private final MapCodec<WateringRecipe> codec;
    private final StreamCodec<RegistryFriendlyByteBuf, WateringRecipe> streamCodec;

    public WateringRecipeSerializer() {
        this.codec = ProcessingRecipe.<WateringRecipeParams, WateringRecipe>codec(
                WateringRecipe::new, WateringRecipeParams.CODEC);
        this.streamCodec = ProcessingRecipe.<WateringRecipeParams, WateringRecipe>streamCodec(
                WateringRecipe::new, WateringRecipeParams.STREAM_CODEC);
    }

    @Override
    public MapCodec<WateringRecipe> codec() {
        return codec;
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, WateringRecipe> streamCodec() {
        return streamCodec;
    }
}
