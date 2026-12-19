package com.riftworks.registry;

import com.riftworks.RiftWorks;
import com.riftworks.entity.EnergyBolt;
import com.riftworks.entity.RiftPortal;
import com.riftworks.entity.RiftPrefect;
import com.riftworks.entity.ShardDrone;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, RiftWorks.MODID);

    public static final RegistryObject<EntityType<RiftPortal>> RIFT_PORTAL =
            ENTITIES.register("rift_portal", () -> EntityType.Builder
                    .<RiftPortal>of(RiftPortal::new, MobCategory.MISC)
                    .sized(2.0F, 3.0F)
                    .fireImmune()
                    .clientTrackingRange(12)
                    .updateInterval(20)
                    .build("rift_portal"));

    public static final RegistryObject<EntityType<EnergyBolt>> ENERGY_BOLT =
            ENTITIES.register("energy_bolt", () -> EntityType.Builder
                    .<EnergyBolt>of(EnergyBolt::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F)
                    .fireImmune()
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .build("energy_bolt"));

    public static final RegistryObject<EntityType<RiftPrefect>> RIFT_PREFECT =
            ENTITIES.register("rift_prefect", () -> EntityType.Builder
                    .of(RiftPrefect::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.4F)
                    .clientTrackingRange(16)
                    .build("rift_prefect"));

    public static final RegistryObject<EntityType<ShardDrone>> SHARD_DRONE =
            ENTITIES.register("shard_drone", () -> EntityType.Builder
                    .of(ShardDrone::new, MobCategory.MONSTER)
                    .sized(0.7F, 0.7F)
                    .fireImmune()
                    .clientTrackingRange(12)
                    .build("shard_drone"));
}
