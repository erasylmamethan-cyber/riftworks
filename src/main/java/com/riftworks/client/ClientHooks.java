package com.riftworks.client;

import com.riftworks.item.GunTier;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/** Точка входа с общей стороны в клиентский код. Вызывается только через DistExecutor. */
public class ClientHooks {

    public static void openRiftScreen(GunTier tier, BlockPos origin) {
        Minecraft.getInstance().setScreen(new RiftTargetScreen(tier, origin));
    }
}
