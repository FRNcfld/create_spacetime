package com.frnc.spacetime.network;

import com.frnc.spacetime.CreateSpacetime;
import com.frnc.spacetime.gui.menu.CrafterMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** C2S：玩家在 Crafter GUI 里 shift+点击网格槽，切换该槽的“物品类型锁定”。 */
public class CrafterToggleSlotLockMessage implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<CrafterToggleSlotLockMessage> TYPE =
            new CustomPacketPayload.Type<>(CreateSpacetime.id("crafter_toggle_slot_lock"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CrafterToggleSlotLockMessage> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, CrafterToggleSlotLockMessage::containerId,
                    ByteBufCodecs.VAR_INT, CrafterToggleSlotLockMessage::slot,
                    CrafterToggleSlotLockMessage::new);

    private final int containerId;
    private final int slot;

    public CrafterToggleSlotLockMessage(int containerId, int slot) {
        this.containerId = containerId;
        this.slot = slot;
    }

    public int containerId() {
        return containerId;
    }

    public int slot() {
        return slot;
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CrafterToggleSlotLockMessage message, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer sender)
                    || message.slot < 0 || message.slot >= 9) {
                return;
            }
            if (sender.containerMenu instanceof CrafterMenu menu
                    && menu.containerId == message.containerId) {
                menu.toggleSlotLock(message.slot);
            }
        });
    }
}
