package com.magufruit;

import com.magufruit.capability.MaguCapabilityEvents;
import com.magufruit.command.MaguCommand;
import com.magufruit.config.MaguConfig;
import com.magufruit.network.MaguNetwork;
import com.magufruit.registry.MaguEntities;
import com.magufruit.registry.MaguItems;
import com.magufruit.skill.MaguCombatEvents;
import com.magufruit.skill.MaguSkillManager;
import com.magufruit.skill.TemporaryBlockManager;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Entry point chinh cua Mod Magu Magu no Mi (Awakened Fleet Admiral Edition) cho Forge 1.20.1.
 * Co lap tuyet doi Client/Server de tuong thich da mod Devil Fruit va dedicated server.
 */
@Mod(MaguFruitMod.MOD_ID)
public class MaguFruitMod {
    public static final String MOD_ID = "magufruit";

    public MaguFruitMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, MaguConfig.COMMON_SPEC);

        MaguItems.ITEMS.register(modBus);
        MaguEntities.ENTITIES.register(modBus);

        modBus.addListener(this::commonSetup);
        modBus.addListener(this::addCreative);
        modBus.addListener(MaguCapabilityEvents::onRegisterCapabilities);

        MinecraftForge.EVENT_BUS.register(MaguCapabilityEvents.class);
        MinecraftForge.EVENT_BUS.register(MaguSkillManager.class);
        MinecraftForge.EVENT_BUS.register(MaguCombatEvents.class);
        MinecraftForge.EVENT_BUS.register(TemporaryBlockManager.class);
        MinecraftForge.EVENT_BUS.register(MaguCommand.class);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(MaguNetwork::register);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT || event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(MaguItems.MAGU_MAGU_NO_MI);
        }
    }
}
