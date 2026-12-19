package com.riftworks.net;

import com.riftworks.item.RiftGunItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Клиент прислал координаты и измерение для второго конца портала. */
public class C2SSetRiftTarget {

    private static final int WORLD_LIMIT = 30_000_000;

    private final BlockPos target;
    private final String dimension;

    public C2SSetRiftTarget(BlockPos target, String dimension) {
        this.target = target;
        this.dimension = dimension;
    }

    public C2SSetRiftTarget(FriendlyByteBuf buf) {
        this.target = buf.readBlockPos();
        this.dimension = buf.readUtf(128);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(this.target);
        buf.writeUtf(this.dimension, 128);
    }

    public static void handle(C2SSetRiftTarget msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        ServerPlayer player = context.getSender();

        if (player != null) {
            if (Math.abs(msg.target.getX()) > WORLD_LIMIT || Math.abs(msg.target.getZ()) > WORLD_LIMIT) {
                player.displayClientMessage(
                        Component.translatable("riftworks.msg.bad_coords").withStyle(ChatFormatting.RED), true);
            } else {
                Component error = RiftGunItem.completeLink(player, msg.target,
                        RiftGunItem.dimensionKey(msg.dimension));

                if (error != null) {
                    player.displayClientMessage(error.copy().withStyle(ChatFormatting.RED), true);
                } else {
                    player.displayClientMessage(Component.translatable("riftworks.msg.linked",
                                    msg.target.getX(), msg.target.getY(), msg.target.getZ())
                            .withStyle(ChatFormatting.GREEN), true);
                }
            }
        }

        context.setPacketHandled(true);
    }
}
