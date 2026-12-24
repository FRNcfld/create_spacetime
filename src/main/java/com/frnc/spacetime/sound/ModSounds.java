package com.frnc.spacetime.sound;

import com.frnc.spacetime.CreateSpacetime;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, CreateSpacetime.MOD_ID);

    // 自动合成器
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAFTER_CRAFT = registerSoundEvent("block.crafter.craft");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAFTER_FAIL = registerSoundEvent("block.crafter.fail");

    private static DeferredHolder<SoundEvent, SoundEvent> registerSoundEvent(String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CreateSpacetime.MOD_ID, name);
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }

    public static void register(IEventBus eventBus) {
        SOUND_EVENTS.register(eventBus);
    }
}
