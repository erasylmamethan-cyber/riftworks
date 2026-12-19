package com.riftworks.client;

import com.riftworks.RiftWorks;
import com.riftworks.item.PulseBlasterItem;
import com.riftworks.net.C2SBlasterPower;
import com.riftworks.net.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Shift + колесо мыши меняет мощность бластера вместо переключения слотов. */
@Mod.EventBusSubscriber(modid = RiftWorks.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ClientEvents {

    @SubscribeEvent
    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.player == null || minecraft.screen != null) {
            return;
        }
        if (!minecraft.player.isShiftKeyDown()) {
            return;
        }

        ItemStack held = minecraft.player.getMainHandItem();
        if (!(held.getItem() instanceof PulseBlasterItem)) {
            return;
        }

        double delta = event.getScrollDelta();
        if (delta == 0.0D) {
            return;
        }

        ModNetwork.CHANNEL.sendToServer(new C2SBlasterPower(delta > 0.0D ? 1 : -1));
        event.setCanceled(true);
    }
}
