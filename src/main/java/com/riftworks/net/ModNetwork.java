package com.riftworks.net;

import com.riftworks.RiftWorks;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModNetwork {

    private static final String VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(RiftWorks.MODID, "main"),
            () -> VERSION,
            VERSION::equals,
            VERSION::equals);

    private static int packetId = 0;

    public static void register() {
        CHANNEL.messageBuilder(C2SSetRiftTarget.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(C2SSetRiftTarget::encode)
                .decoder(C2SSetRiftTarget::new)
                .consumerMainThread(C2SSetRiftTarget::handle)
                .add();

        CHANNEL.messageBuilder(C2SBlasterPower.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(C2SBlasterPower::encode)
                .decoder(C2SBlasterPower::new)
                .consumerMainThread(C2SBlasterPower::handle)
                .add();
    }
}
