package com.riftworks.client;

import com.riftworks.RiftWorks;
import com.riftworks.registry.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = RiftWorks.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ClientSetup {

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.RIFT_PORTAL.get(), RiftPortalRenderer::new);
        event.registerEntityRenderer(ModEntities.ENERGY_BOLT.get(), EnergyBoltRenderer::new);
        event.registerEntityRenderer(ModEntities.RIFT_PREFECT.get(), RiftPrefectRenderer::new);
        event.registerEntityRenderer(ModEntities.SHARD_DRONE.get(), ShardDroneRenderer::new);
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(RiftPrefectModel.LAYER, RiftPrefectModel::createBodyLayer);
        event.registerLayerDefinition(ShardDroneModel.LAYER, ShardDroneModel::createBodyLayer);
    }
}
