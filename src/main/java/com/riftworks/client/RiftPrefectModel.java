package com.riftworks.client;

import com.riftworks.RiftWorks;
import com.riftworks.entity.RiftPrefect;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.resources.ResourceLocation;

/**
 * Силуэт Префекта строится на гуманоидном скелете — так бесплатно работает
 * вся анимация ходьбы и замаха, а характер задаёт текстура.
 */
public class RiftPrefectModel extends HumanoidModel<RiftPrefect> {

    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(RiftWorks.MODID, "rift_prefect"), "main");

    public RiftPrefectModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(new CubeDeformation(0.35F), 0.0F);
        return LayerDefinition.create(mesh, 64, 64);
    }
}
