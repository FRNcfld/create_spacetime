package com.frnc.spacetime.item;

import com.frnc.spacetime.CreateSpacetime;
import com.frnc.spacetime.block.ModBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModCreativeModeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CreateSpacetime.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CREATE_VOID_TAB =
            CREATIVE_MODE_TABS.register("create_spacetime_tab", () -> CreativeModeTab.builder()
                    .icon(() -> new ItemStack(ModItems.IRON_MECHANISM.get()))
                    .title(Component.translatable("itemGroup.create_spacetime_tab"))
                    .displayItems((itemDisplayParameters, output) -> {
                        output.accept(ModItems.IRON_MECHANISM.get());
                        output.accept(ModItems.INCOMPLETE_BRASS_MACHINE.get());
                        output.accept(ModItems.INCOMPLETE_ENTITY_MYRIAD_SORTING.get());
                        output.accept(ModBlocks.ANDESITE_MACHINE.get());
                        output.accept(ModBlocks.COPPER_MACHINE.get());
                        output.accept(ModBlocks.BRASS_MACHINE.get());
                        output.accept(ModBlocks.REDSTONE_MACHINE.get());
                        output.accept(ModBlocks.COLLECTION_BOX.get());
                        output.accept(ModBlocks.CRAFTER.get());
                        output.accept(ModBlocks.ENTITY_MYRIAD.get());
                        output.accept(ModBlocks.ENTITY_MYRIAD_SORTING.get());
                        output.accept(ModItems.KELP_GEL_BUCKET.get());
                    }).build());

    public static void register(IEventBus modEventBus) {
        CREATIVE_MODE_TABS.register(modEventBus);
    }
}
