package com.riftworks.client;

import com.riftworks.RiftWorks;
import com.riftworks.entity.ShardDrone;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class ShardDroneRenderer extends MobRenderer<ShardDrone, ShardDroneModel> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(RiftWorks.MODID, "textures/entity/shard_drone.png");

    public ShardDroneRenderer(EntityRendererProvider.Context context) {
        super(context, new ShardDroneModel(context.bakeLayer(ShardDroneModel.LAYER)), 0.4F);
    }

    @Override
    public ResourceLocation getTextureLocation(ShardDrone entity) {
        return TEXTURE;
    }
}
