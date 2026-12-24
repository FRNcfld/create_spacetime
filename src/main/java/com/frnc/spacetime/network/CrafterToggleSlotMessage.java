package com.frnc.spacetime.network;

import com.frnc.spacetime.CreateSpacetime;
import com.frnc.spacetime.gui.menu.CrafterMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** C2S：玩家在 Crafter GUI 里切换某个槽位的禁用状态。 */
public class CrafterToggleSlotMessage implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<CrafterToggleSlotMessage> TYPE =
            new CustomPacketPayload.Type<>(CreateSpacetime.id("crafter_toggle_slot"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CrafterToggleSlotMessage> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, CrafterToggleSlotMessage::containerId,
                    ByteBufCodecs.VAR_INT, CrafterToggleSlotMessage::slot,
                    ByteBufCodecs.BOOL, CrafterToggleSlotMessage::disabled,
                    CrafterToggleSlotMessage::new);

    private final int containerId;
    private final int slot;
    private final boolean disabled;

    public CrafterToggleSlotMessage(int containerId, int slot, boolean disabled) {
        this.containerId = containerId;
        this.slot = slot;
        this.disabled = disabled;
    }

    public int containerId() {
        return containerId;
    }

    public int slot() {
        return slot;
    }

    public boolean disabled() {
        return disabled;
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CrafterToggleSlotMessage message, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer sender)
                    || message.slot < 0 || message.slot >= 9) {
                return;
            }
            if (sender.containerMenu instanceof CrafterMenu menu
                    && menu.containerId == message.containerId) {
                menu.setSlotState(message.slot, message.disabled);
            }
        });
    }
}
