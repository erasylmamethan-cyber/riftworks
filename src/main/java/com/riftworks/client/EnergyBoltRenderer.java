package com.riftworks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Matrix3f;
import com.mojang.math.Matrix4f;
import com.mojang.math.Vector3f;
import com.riftworks.RiftWorks;
import com.riftworks.entity.EnergyBolt;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class EnergyBoltRenderer extends EntityRenderer<EnergyBolt> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(RiftWorks.MODID, "textures/entity/energy_bolt.png");
    private static final int FULL_BRIGHT = 15728880;

    public EnergyBoltRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(EnergyBolt entity, float yaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffer, int light) {
        pose.pushPose();

        float scale = Math.max(0.25F, entity.getScale());
        pose.scale(scale, scale, scale);
        pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
        pose.mulPose(Vector3f.YP.rotationDegrees(180.0F));

        int color = entity.getColor();
        float r = ((color >> 16) & 0xFF) / 255.0F;
        float g = ((color >> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(TEXTURE));
        Matrix4f matrix = pose.last().pose();
        Matrix3f normal = pose.last().normal();

        vertex(consumer, matrix, normal, -0.35F, -0.35F, 0.0F, 1.0F, r, g, b);
        vertex(consumer, matrix, normal, 0.35F, -0.35F, 1.0F, 1.0F, r, g, b);
        vertex(consumer, matrix, normal, 0.35F, 0.35F, 1.0F, 0.0F, r, g, b);
        vertex(consumer, matrix, normal, -0.35F, 0.35F, 0.0F, 0.0F, r, g, b);

        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffer, light);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal,
                               float x, float y, float u, float v, float r, float g, float b) {
        consumer.vertex(matrix, x, y, 0.0F)
                .color(r, g, b, 1.0F)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(FULL_BRIGHT)
                .normal(normal, 0.0F, 1.0F, 0.0F)
                .endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(EnergyBolt entity) {
        return TEXTURE;
    }
}
