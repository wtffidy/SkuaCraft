package io.github.wtffidy.skuacraft.network;

import io.github.wtffidy.skuacraft.SkuaCraft;
import net.fabricmc.fabric.api.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.PacketByteBuf;

public final class FabricNetwork {
    private FabricNetwork() { }

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(SkuaCraft.id("rack_eject"), (server, player, handler, buffer, responseSender) -> {
            RackEjectPacket packet = RackEjectPacket.decode(buffer);
            server.execute(() -> packet.handle(player));
        });
        ServerPlayNetworking.registerGlobalReceiver(SkuaCraft.id("rack_select"), (server, player, handler, buffer, responseSender) -> {
            RackSelectPacket packet = RackSelectPacket.decode(buffer);
            server.execute(() -> packet.handle(player));
        });
        ServerPlayNetworking.registerGlobalReceiver(SkuaCraft.id("rename_console"), (server, player, handler, buffer, responseSender) -> {
            RenameConsolePacket packet = RenameConsolePacket.decode(buffer);
            server.execute(() -> packet.handle(player));
        });
    }

    public static void sendToServer(RackEjectPacket packet) {
        PacketByteBuf buffer = PacketByteBufs.create();
        packet.encode(buffer);
        ClientPlayNetworking.send(SkuaCraft.id("rack_eject"), buffer);
    }

    public static void sendToServer(RackSelectPacket packet) {
        PacketByteBuf buffer = PacketByteBufs.create();
        packet.encode(buffer);
        ClientPlayNetworking.send(SkuaCraft.id("rack_select"), buffer);
    }

    public static void sendToServer(RenameConsolePacket packet) {
        PacketByteBuf buffer = PacketByteBufs.create();
        packet.encode(buffer);
        ClientPlayNetworking.send(SkuaCraft.id("rename_console"), buffer);
    }
}
