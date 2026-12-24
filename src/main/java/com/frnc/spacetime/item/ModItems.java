package com.frnc.spacetime.item;

import com.frnc.spacetime.CreateSpacetime;
import com.frnc.spacetime.fluid.ModFluids;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, CreateSpacetime.MOD_ID);

    public static final DeferredHolder<Item, Item> IRON_MECHANISM =
            ITEMS.register("iron_mechanism", () -> new Item(new Item.Properties()));

    public static final DeferredHolder<Item, Item> INCOMPLETE_BRASS_MACHINE =
            ITEMS.register("incomplete_brass_machine", () -> new Item(new Item.Properties()));

    public static final DeferredHolder<Item, Item> INCOMPLETE_ENTITY_MYRIAD_SORTING =
            ITEMS.register("incomplete_entity_myriad_sorting", () -> new Item(new Item.Properties()));

    public static final DeferredHolder<Item, Item> KELP_GEL_BUCKET =
            ITEMS.register("kelp_gel_bucket", () -> new BucketItem(
                    ModFluids.KELP_GEL.get(),
                    new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
