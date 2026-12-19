package com.riftworks.registry;

import com.riftworks.RiftWorks;
import com.riftworks.item.GunTier;
import com.riftworks.item.PulseBlasterItem;
import com.riftworks.item.RiftGunItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, RiftWorks.MODID);

    public static final RegistryObject<Item> AMBER_RIFT_GUN = ITEMS.register("amber_rift_gun",
            () -> new RiftGunItem(GunTier.AMBER, new Item.Properties()
                    .tab(RiftWorks.TAB).stacksTo(1).durability(192).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> VERDANT_RIFT_GUN = ITEMS.register("verdant_rift_gun",
            () -> new RiftGunItem(GunTier.VERDANT, new Item.Properties()
                    .tab(RiftWorks.TAB).stacksTo(1).durability(384).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> PRIME_RIFT_GUN = ITEMS.register("prime_rift_gun",
            () -> new RiftGunItem(GunTier.PRIME, new Item.Properties()
                    .tab(RiftWorks.TAB).stacksTo(1).fireResistant().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> PULSE_BLASTER = ITEMS.register("pulse_blaster",
            () -> new PulseBlasterItem(new Item.Properties()
                    .tab(RiftWorks.TAB).stacksTo(1).durability(512).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> RIFT_PREFECT_SPAWN_EGG = ITEMS.register("rift_prefect_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.RIFT_PREFECT, 0x1B2B3A, 0x6CFF8A,
                    new Item.Properties().tab(RiftWorks.TAB)));

    public static final RegistryObject<Item> SHARD_DRONE_SPAWN_EGG = ITEMS.register("shard_drone_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.SHARD_DRONE, 0x2A3340, 0xFFC83A,
                    new Item.Properties().tab(RiftWorks.TAB)));
}
