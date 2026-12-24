package com.frnc.spacetime.particle;

import com.frnc.spacetime.CreateSpacetime;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, CreateSpacetime.MOD_ID);

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> WHITE_SMOKE =
            PARTICLE_TYPES.register("white_smoke", () -> new SimpleParticleType(false));

    /**
     * 虚空传送门的粒子（蓝色，配色对齐天境）。
     * <p>精灵表见 {@code assets/create_spacetime/particles/void_portal.json}，
     * 客户端实现见 {@link VoidPortalParticle}。</p>
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> VOID_PORTAL =
            PARTICLE_TYPES.register("void_portal", () -> new SimpleParticleType(false));

    public static void register(IEventBus eventBus) {
        PARTICLE_TYPES.register(eventBus);
    }
}
