package com.riftworks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.riftworks.RiftWorks;
import com.riftworks.entity.RiftPrefect;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public class RiftPrefectRenderer extends HumanoidMobRenderer<RiftPrefect, RiftPrefectModel> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(RiftWorks.MODID, "textures/entity/rift_prefect.png");

    public RiftPrefectRenderer(EntityRendererProvider.Context context) {
        super(context, new RiftPrefectModel(context.bakeLayer(RiftPrefectModel.LAYER)), 0.6F);
    }

    @Override
    protected void scale(RiftPrefect entity, PoseStack pose, float partialTick) {
        pose.scale(1.25F, 1.25F, 1.25F);
    }

    @Override
    public ResourceLocation getTextureLocation(RiftPrefect entity) {
        return TEXTURE;
    }
}
