package io.github.wtffidy.skuacraft.network;

import io.github.wtffidy.skuacraft.block.entity.SkuaRackBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public record RackEjectPacket(BlockPos position, int slot) {
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(position);
        buffer.writeVarInt(slot);
    }

    public static RackEjectPacket decode(FriendlyByteBuf buffer) {
        return new RackEjectPacket(buffer.readBlockPos(), buffer.readVarInt());
    }

    public void handle(ServerPlayer player) {
        if (slot < 0 || slot >= SkuaRackBlockEntity.SLOT_COUNT
                || !(player.level().getBlockEntity(position) instanceof SkuaRackBlockEntity rack)
                || !rack.isOwner(player) || !rack.stillValid(player)) {
            return;
        }

        ItemStack ejected = rack.ejectController(slot);
        if (!ejected.isEmpty() && !player.getInventory().add(ejected)) {
            player.drop(ejected, false);
        }
    }
}
