package com.magufruit.registry;

import com.magufruit.MaguFruitMod;
import com.magufruit.item.MaguFruitItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class MaguItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MaguFruitMod.MOD_ID);

    public static final RegistryObject<Item> MAGU_MAGU_NO_MI = ITEMS.register(
            "magu_magu_no_mi",
            MaguFruitItem::new
    );

    private MaguItems() {}
}
