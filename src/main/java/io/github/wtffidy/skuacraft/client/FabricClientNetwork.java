package io.github.wtffidy.skuacraft.client;

import io.github.wtffidy.skuacraft.SkuaCraft;
import io.github.wtffidy.skuacraft.network.RackEjectPacket;
import io.github.wtffidy.skuacraft.network.RackSelectPacket;
import io.github.wtffidy.skuacraft.network.RenameConsolePacket;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.FriendlyByteBuf;

public final class FabricClientNetwork {
    private FabricClientNetwork() { }

    public static void sendToServer(RackEjectPacket packet) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        packet.encode(buffer);
        ClientPlayNetworking.send(SkuaCraft.id("rack_eject"), buffer);
    }

    public static void sendToServer(RackSelectPacket packet) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        packet.encode(buffer);
        ClientPlayNetworking.send(SkuaCraft.id("rack_select"), buffer);
    }

    public static void sendToServer(RenameConsolePacket packet) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        packet.encode(buffer);
        ClientPlayNetworking.send(SkuaCraft.id("rename_console"), buffer);
    }
}
