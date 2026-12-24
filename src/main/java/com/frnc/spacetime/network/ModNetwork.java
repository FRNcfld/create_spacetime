package com.frnc.spacetime.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** 轻量 NeoForge 报文注册：仅两个 C2S 报文（槽位禁用 / 槽位锁定）。 */
public final class ModNetwork {

    private static final String VERSION = "1";

    private ModNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(VERSION);
        registrar.playToServer(CrafterToggleSlotMessage.TYPE, CrafterToggleSlotMessage.STREAM_CODEC,
                CrafterToggleSlotMessage::handle);
        registrar.playToServer(CrafterToggleSlotLockMessage.TYPE, CrafterToggleSlotLockMessage.STREAM_CODEC,
                CrafterToggleSlotLockMessage::handle);
    }

    public static void sendToServer(CustomPacketPayload message) {
        PacketDistributor.sendToServer(message);
    }
}
