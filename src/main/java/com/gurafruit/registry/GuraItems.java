package com.gurafruit.registry;

import com.gurafruit.item.GuraFruitItem;
import com.gurafruit.item.MurakumogiriItem;
import com.magufruit.MaguFruitMod;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class GuraItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MaguFruitMod.MOD_ID);

    public static final RegistryObject<Item> GURA_GURA_NO_MI = ITEMS.register(
            "gura_gura_no_mi",
            GuraFruitItem::new
    );

    public static final RegistryObject<Item> MURAKUMOGIRI = ITEMS.register(
            "murakumogiri",
            MurakumogiriItem::new
    );

    private GuraItems() {}
}
