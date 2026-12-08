package io.github.wtffidy.skuacraft.network;

import io.github.wtffidy.skuacraft.SkuaCraft;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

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
}
