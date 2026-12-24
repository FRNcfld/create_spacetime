package com.frnc.spacetime.client;

import com.frnc.spacetime.CreateSpacetime;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;

/**
 * 收集箱的客户端局部模型。
 * <p>{@link PartialModel#of} 的内容必须在模型烘焙前注册，因此
 * {@link #init()} 由 {@code ClientEvents#onClientSetup} 在 FMLClientSetupEvent 中调用。</p>
 */
public final class CollectionBoxPartialModels {

    /** 底部应力输入面的 1/8 节短传动杆。 */
    public static final PartialModel SHAFT_EIGHTH =
            PartialModel.of(CreateSpacetime.id("block/collection_box/shaft_eighth"));

    /** 空方法：唯一作用是强制本类初始化。 */
    public static void init() {
    }

    private CollectionBoxPartialModels() {
    }
}
