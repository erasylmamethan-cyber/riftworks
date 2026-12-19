package com.riftworks.net;

import com.riftworks.item.PulseBlasterItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Колесо мыши крутит мощность бластера. Решение принимает сервер. */
public class C2SBlasterPower {

    private final int delta;

    public C2SBlasterPower(int delta) {
        this.delta = delta;
    }

    public C2SBlasterPower(FriendlyByteBuf buf) {
        this.delta = buf.readInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(this.delta);
    }

    public static void handle(C2SBlasterPower msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        ServerPlayer player = context.getSender();

        if (player != null) {
            for (InteractionHand hand : InteractionHand.values()) {
                ItemStack stack = player.getItemInHand(hand);
                if (!(stack.getItem() instanceof PulseBlasterItem)) {
                    continue;
                }

                int power = PulseBlasterItem.cyclePower(stack, Integer.signum(msg.delta));

                player.displayClientMessage(Component.translatable("riftworks.msg.power",
                                power, PulseBlasterItem.MAX_POWER,
                                String.format("%.1f", PulseBlasterItem.damageFor(power) / 2.0F))
                        .withStyle(ChatFormatting.GOLD), true);

                player.level.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.get(),
                        SoundSource.PLAYERS, 0.4F, 0.8F + power * 0.12F);
                break;
            }
        }

        context.setPacketHandled(true);
    }
}
