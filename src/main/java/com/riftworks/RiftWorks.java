package com.riftworks;

import com.riftworks.entity.RiftPrefect;
import com.riftworks.entity.ShardDrone;
import com.riftworks.net.ModNetwork;
import com.riftworks.registry.ModEntities;
import com.riftworks.registry.ModItems;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Rift Works — разломники, порталы по координатам, Префект Разлома и импульсный бластер.
 */
@Mod(RiftWorks.MODID)
public class RiftWorks {

    public static final String MODID = "riftworks";

    public static final CreativeModeTab TAB = new CreativeModeTab(MODID) {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(ModItems.VERDANT_RIFT_GUN.get());
        }
    };

    public RiftWorks() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModItems.ITEMS.register(modBus);
        ModEntities.ENTITIES.register(modBus);

        modBus.addListener(this::commonSetup);
        modBus.addListener(this::registerAttributes);

        MinecraftForge.EVENT_BUS.register(this);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
    }

    private void registerAttributes(final EntityAttributeCreationEvent event) {
        event.put(ModEntities.RIFT_PREFECT.get(), RiftPrefect.createAttributes().build());
        event.put(ModEntities.SHARD_DRONE.get(), ShardDrone.createAttributes().build());
    }
}
