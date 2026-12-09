package com.frnc.createvoid.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * 收集箱的可配置数值。
 * <p>
 * 使用 COMMON 配置：客户端与服务端都读取同一份值，护目镜提示里的收集范围
 * 不需要额外的网络同步；数值也不随存档变化。
 * </p>
 */
public final class CollectionBoxConfig {

    public static final ForgeConfigSpec SPEC;

    /** 最低收集正方体边长（格）。转速 &gt; 0 时至少是这个值。 */
    public static final ForgeConfigSpec.IntValue MIN_RANGE;
    /** 最高收集正方体边长（格）。转速达到 {@link #SPEED_FOR_MAX_RANGE} 后不再增加。 */
    public static final ForgeConfigSpec.IntValue MAX_RANGE;
    /** 达到最高收集边长所需的转速（RPM）。 */
    public static final ForgeConfigSpec.IntValue SPEED_FOR_MAX_RANGE;
    /** 应力影响（1 RPM 时的基础值，Create 会按实际转速缩放）。 */
    public static final ForgeConfigSpec.DoubleValue STRESS_IMPACT;
    /** 两次收集扫描之间的间隔（tick）。 */
    public static final ForgeConfigSpec.IntValue COLLECTION_INTERVAL;
    /** 两次向相邻容器转移之间的间隔（tick）。 */
    public static final ForgeConfigSpec.IntValue TRANSFER_INTERVAL;
    /** 单次收集 / 转移最多处理的物品数量，防止大范围扫描时卡顿。 */
    public static final ForgeConfigSpec.IntValue MAX_ITEMS_PER_CYCLE;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.comment("Collection Box settings").push("collection_box");

        MIN_RANGE = builder
                .comment("Minimum collection cube side length in blocks. Only used while the box is rotating.")
                .defineInRange("minRange", 2, 0, 64);
        MAX_RANGE = builder
                .comment("Maximum collection cube side length in blocks.")
                .defineInRange("maxRange", 8, 0, 64);
        SPEED_FOR_MAX_RANGE = builder
                .comment("RPM at which the collection cube side length reaches maxRange.")
                .defineInRange("speedForMaxRange", 256, 1, 4096);
        STRESS_IMPACT = builder
                .comment("Base stress impact at 1 RPM. Create scales this value with the actual speed.")
                .defineInRange("stressImpact", 32.0D, 0.0D, 1024.0D);
        COLLECTION_INTERVAL = builder
                .comment("Ticks between collection scans.")
                .defineInRange("collectionInterval", 10, 1, 200);
        TRANSFER_INTERVAL = builder
                .comment("Ticks between attempts to move buffered items into adjacent containers.")
                .defineInRange("transferInterval", 10, 1, 200);
        MAX_ITEMS_PER_CYCLE = builder
                .comment("Maximum number of items collected or transferred per cycle.")
                .defineInRange("maxItemsPerCycle", 1280, 1, 4096);

        builder.pop();
        SPEC = builder.build();
    }

    private CollectionBoxConfig() {
    }
}
