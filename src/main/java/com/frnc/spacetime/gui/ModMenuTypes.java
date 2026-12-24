package com.frnc.spacetime.gui;

import com.frnc.spacetime.CreateSpacetime;
import com.frnc.spacetime.gui.menu.CrafterMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModMenuTypes {
    public static final DeferredRegister<MenuType<?>> MENU_TYPES =
            DeferredRegister.create(Registries.MENU, CreateSpacetime.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<CrafterMenu>> CRAFTER_3X3 =
            MENU_TYPES.register("crafter_3x3", () -> new MenuType<>(CrafterMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static void register(IEventBus eventBus) {
        MENU_TYPES.register(eventBus);
    }
}
