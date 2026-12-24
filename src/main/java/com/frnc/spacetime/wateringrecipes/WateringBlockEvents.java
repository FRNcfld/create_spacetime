package com.frnc.spacetime.wateringrecipes;

import com.frnc.spacetime.CreateSpacetime;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

/**
 * 事件处理器：
 * <ul>
 *   <li>数据包同步/重载时：从配方动态注册浇水行为（新增配方无需改代码）</li>
 *   <li>方块破坏/放置时：清除 {@link WateringBlockTracker} 转换标记，
 *       使方块被破坏并重新放置后可以再次被浇灌</li>
 * </ul>
 */
@EventBusSubscriber(modid = CreateSpacetime.MOD_ID)
public class WateringBlockEvents {

    /**
     * 数据包同步/重载后，配方已加载，动态注册所有浇水配方的输入方块。
     * 该事件在服务器启动（玩家加入）和 {@code /reload} 时都会触发。
     */
    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        MinecraftServer server = event.getPlayerList().getServer();
        WateringBehaviour.registerBlockBehavioursFromRecipes(server.getRecipeManager());
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof Level level) {
            WateringBlockTracker.clear(level, event.getPos());
        }
    }

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof Level level) {
            WateringBlockTracker.clear(level, event.getPos());
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof Level level) {
            WateringBlockTracker.clearLevel(level.dimension());
        }
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (!(event.getLevel() instanceof Level level)) {
            return;
        }
        ChunkPos chunkPos = event.getChunk().getPos();
        WateringBlockTracker.clearChunk(level.dimension(), chunkPos.x, chunkPos.z);
    }
}
