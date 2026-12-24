package com.frnc.spacetime.fluid;

import com.frnc.spacetime.CreateSpacetime;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public class ModFluids {
    public static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(Registries.FLUID, CreateSpacetime.MOD_ID);

    // 注册流体类型
    public static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, CreateSpacetime.MOD_ID);

    // 定义流体类型
    public static final DeferredHolder<FluidType, FluidType> KELP_GEL_TYPE =
            FLUID_TYPES.register("kelp_gel", () -> new KelpGelFluidType(
                    FluidType.Properties.create()
                            .density(3000)
                            .viscosity(6000)
                            .temperature(300)
                            .lightLevel(0)
                            .canExtinguish(true) // 像水一样能熄灭火焰
                            .descriptionId("block.create_spacetime.kelp_gel")
            ));

    // 静态流体
    public static final DeferredHolder<Fluid, Fluid> KELP_GEL =
            FLUIDS.register("kelp_gel", () -> new KelpGelFluid.Source());

    // 流动流体
    public static final DeferredHolder<Fluid, Fluid> FLOWING_KELP_GEL =
            FLUIDS.register("flowing_kelp_gel", () -> new KelpGelFluid.Flowing());
}
