package com.riftworks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Matrix3f;
import com.mojang.math.Matrix4f;
import com.mojang.math.Vector3f;
import com.riftworks.RiftWorks;
import com.riftworks.entity.RiftPortal;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class RiftPortalRenderer extends EntityRenderer<RiftPortal> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(RiftWorks.MODID, "textures/entity/rift_portal.png");

    private static final float HALF_WIDTH = 1.0F;
    private static final float HALF_HEIGHT = 1.5F;
    private static final int FULL_BRIGHT = 15728880;

    public RiftPortalRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(RiftPortal entity, float yaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffer, int light) {
        pose.pushPose();
        pose.translate(0.0D, HALF_HEIGHT, 0.0D);
        pose.mulPose(Vector3f.YP.rotationDegrees(-entity.getYRot()));

        int color = entity.getColor();
        float r = ((color >> 16) & 0xFF) / 255.0F;
        float g = ((color >> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        float alpha = 0.72F + 0.22F * Mth.sin((entity.tickCount + partialTick) * 0.18F);

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(TEXTURE));
        Matrix4f matrix = pose.last().pose();
        Matrix3f normal = pose.last().normal();

        face(consumer, matrix, normal, r, g, b, alpha, true);
        face(consumer, matrix, normal, r, g, b, alpha, false);

        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffer, light);
    }

    private static void face(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal,
                             float r, float g, float b, float a, boolean front) {
        float nz = front ? 1.0F : -1.0F;
        if (front) {
            vertex(consumer, matrix, normal, -HALF_WIDTH, -HALF_HEIGHT, 0.0F, 1.0F, r, g, b, a, nz);
            vertex(consumer, matrix, normal, HALF_WIDTH, -HALF_HEIGHT, 1.0F, 1.0F, r, g, b, a, nz);
            vertex(consumer, matrix, normal, HALF_WIDTH, HALF_HEIGHT, 1.0F, 0.0F, r, g, b, a, nz);
            vertex(consumer, matrix, normal, -HALF_WIDTH, HALF_HEIGHT, 0.0F, 0.0F, r, g, b, a, nz);
        } else {
            vertex(consumer, matrix, normal, -HALF_WIDTH, -HALF_HEIGHT, 0.0F, 1.0F, r, g, b, a, nz);
            vertex(consumer, matrix, normal, -HALF_WIDTH, HALF_HEIGHT, 0.0F, 0.0F, r, g, b, a, nz);
            vertex(consumer, matrix, normal, HALF_WIDTH, HALF_HEIGHT, 1.0F, 0.0F, r, g, b, a, nz);
            vertex(consumer, matrix, normal, HALF_WIDTH, -HALF_HEIGHT, 1.0F, 1.0F, r, g, b, a, nz);
        }
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal,
                               float x, float y, float u, float v,
                               float r, float g, float b, float a, float nz) {
        consumer.vertex(matrix, x, y, 0.0F)
                .color(r, g, b, a)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(FULL_BRIGHT)
                .normal(normal, 0.0F, 0.0F, nz)
                .endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(RiftPortal entity) {
        return TEXTURE;
    }
}
