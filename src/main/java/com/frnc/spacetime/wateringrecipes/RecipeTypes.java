package com.frnc.spacetime.wateringrecipes;

import com.frnc.spacetime.CreateSpacetime;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Locale;
import java.util.function.Supplier;

/**
 * 浇水配方类型的注册中心。
 * 使用枚举 + 静态内部类持有 DeferredRegister，确保在 enum 常量构造前完成初始化。
 */
public enum RecipeTypes implements IRecipeTypeInfo {
    WATERING;

    private final ResourceLocation id;
    private final Supplier<RecipeSerializer<?>> serializerSupplier;
    private final Supplier<RecipeType<?>> typeSupplier;

    // 静态内部类：保证 DeferredRegister 在 enum 常量构造前被初始化
    private static class Registers {
        static final DeferredRegister<RecipeSerializer<?>> SERIALIZER_REGISTER =
                DeferredRegister.create(BuiltInRegistries.RECIPE_SERIALIZER, CreateSpacetime.MOD_ID);
        static final DeferredRegister<RecipeType<?>> TYPE_REGISTER =
                DeferredRegister.create(Registries.RECIPE_TYPE, CreateSpacetime.MOD_ID);
    }

    RecipeTypes() {
        String name = name().toLowerCase(Locale.ROOT);
        this.id = ResourceLocation.fromNamespaceAndPath(CreateSpacetime.MOD_ID, name);

        DeferredHolder<RecipeSerializer<?>, RecipeSerializer<?>> serializerObj =
                Registers.SERIALIZER_REGISTER.register(name, WateringRecipeSerializer::new);
        DeferredHolder<RecipeType<?>, RecipeType<?>> typeObj =
                Registers.TYPE_REGISTER.register(name, () -> RecipeType.simple(id));

        this.serializerSupplier = serializerObj;
        this.typeSupplier = typeObj;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends RecipeSerializer<?>> T getSerializer() {
        return (T) serializerSupplier.get();
    }

    @Override
    @SuppressWarnings("unchecked")
    public <I extends RecipeInput, R extends Recipe<I>> RecipeType<R> getType() {
        return (RecipeType<R>) typeSupplier.get();
    }

    @SuppressWarnings("unchecked")
    public RecipeType<WateringRecipe> getWateringType() {
        return (RecipeType<WateringRecipe>) typeSupplier.get();
    }

    public Supplier<RecipeType<?>> getTypeSupplier() {
        return typeSupplier;
    }

    public Supplier<RecipeSerializer<?>> getSerializerSupplier() {
        return serializerSupplier;
    }

    /**
     * 在模组初始化时调用，将序列化器和类型注册到 NeoForge 事件总线。
     */
    public static void register(IEventBus bus) {
        Registers.SERIALIZER_REGISTER.register(bus);
        Registers.TYPE_REGISTER.register(bus);
    }
}
