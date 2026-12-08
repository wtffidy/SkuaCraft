package io.github.wtffidy.skuacraft.network;

import io.github.wtffidy.skuacraft.block.entity.SkuaRackBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public record RackSelectPacket(BlockPos position, int slot) {
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(position);
        buffer.writeVarInt(slot);
    }

    public static RackSelectPacket decode(FriendlyByteBuf buffer) {
        return new RackSelectPacket(buffer.readBlockPos(), buffer.readVarInt());
    }

    public void handle(ServerPlayer player) {
        if (slot < 0 || slot >= SkuaRackBlockEntity.SLOT_COUNT
                || !(player.level().getBlockEntity(position) instanceof SkuaRackBlockEntity rack)
                || !rack.isOwner(player) || !rack.stillValid(player)) {
            return;
        }

        rack.setSelectedSlot(slot);
    }
}
