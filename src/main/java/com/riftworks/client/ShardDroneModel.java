package com.riftworks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.riftworks.RiftWorks;
import com.riftworks.entity.ShardDrone;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/** Корпус-коробка, крестовина винтов сверху и ствол снизу. */
public class ShardDroneModel extends EntityModel<ShardDrone> {

    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(RiftWorks.MODID, "shard_drone"), "main");

    private final ModelPart root;
    private final ModelPart rotors;

    public ShardDroneModel(ModelPart root) {
        this.root = root;
        this.rotors = root.getChild("body").getChild("rotors");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();

        PartDefinition body = parts.addOrReplaceChild("body",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 6.0F, 8.0F),
                PartPose.offset(0.0F, 18.0F, 0.0F));

        body.addOrReplaceChild("rotors",
                CubeListBuilder.create()
                        .texOffs(0, 14).addBox(-7.0F, -1.0F, -1.0F, 14.0F, 1.0F, 2.0F)
                        .texOffs(0, 18).addBox(-1.0F, -1.0F, -7.0F, 2.0F, 1.0F, 14.0F),
                PartPose.offset(0.0F, -4.5F, 0.0F));

        body.addOrReplaceChild("barrel",
                CubeListBuilder.create()
                        .texOffs(34, 14).addBox(-1.5F, 2.0F, -5.0F, 3.0F, 3.0F, 5.0F),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(ShardDrone entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        this.rotors.yRot = ageInTicks * 1.6F;
        this.root.getChild("body").y = 18.0F + (float) Math.sin(ageInTicks * 0.15F) * 0.6F;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer consumer, int light, int overlay,
                               float red, float green, float blue, float alpha) {
        this.root.render(pose, consumer, light, overlay, red, green, blue, alpha);
    }
}
