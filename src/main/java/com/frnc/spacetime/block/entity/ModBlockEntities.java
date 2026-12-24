package com.frnc.spacetime.block.entity;

import com.frnc.spacetime.CreateSpacetime;
import com.frnc.spacetime.block.ModBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateSpacetime.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CrafterBlockEntity>> CRAFTER =
            BLOCK_ENTITY_TYPES.register("crafter", () ->
                    BlockEntityType.Builder.of(CrafterBlockEntity::new, ModBlocks.CRAFTER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EntityMyriadBlockEntity>> ENTITY_MYRIAD =
            BLOCK_ENTITY_TYPES.register("entity_myriad", () ->
                    BlockEntityType.Builder.of(EntityMyriadBlockEntity::new,
                            ModBlocks.ENTITY_MYRIAD.get(),
                            ModBlocks.ENTITY_MYRIAD_SORTING.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CollectionBoxBlockEntity>> COLLECTION_BOX =
            BLOCK_ENTITY_TYPES.register("collection_box", () ->
                    BlockEntityType.Builder.of(CollectionBoxBlockEntity::new,
                            ModBlocks.COLLECTION_BOX.get()).build(null));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITY_TYPES.register(eventBus);
    }
}
