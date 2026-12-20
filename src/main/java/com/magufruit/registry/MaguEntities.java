package com.magufruit.registry;

import com.magufruit.MaguFruitMod;
import com.magufruit.entity.MaguFakeDebrisEntity;
import com.magufruit.entity.MaguProjectileEntity;
import com.magufruit.entity.MaguPuddleEntity;
import com.magufruit.entity.MaguVfxEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class MaguEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MaguFruitMod.MOD_ID);

    public static final RegistryObject<EntityType<MaguFakeDebrisEntity>> FAKE_DEBRIS = ENTITIES.register(
            "magu_fake_debris",
            () -> EntityType.Builder.<MaguFakeDebrisEntity>of(MaguFakeDebrisEntity::new, MobCategory.MISC)
                    .sized(0.85F, 0.85F)
                    .clientTrackingRange(64)
                    .updateInterval(2)
                    .build(new ResourceLocation(MaguFruitMod.MOD_ID, "magu_fake_debris").toString())
    );

    public static final RegistryObject<EntityType<MaguProjectileEntity>> PROJECTILE = ENTITIES.register(
            "magu_projectile",
            () -> EntityType.Builder.<MaguProjectileEntity>of(MaguProjectileEntity::new, MobCategory.MISC)
                    .sized(1.6F, 1.6F)
                    .clientTrackingRange(112)
                    .updateInterval(1)
                    .build(new ResourceLocation(MaguFruitMod.MOD_ID, "magu_projectile").toString())
    );

    public static final RegistryObject<EntityType<MaguPuddleEntity>> PUDDLE = ENTITIES.register(
            "magu_puddle",
            () -> EntityType.Builder.<MaguPuddleEntity>of(MaguPuddleEntity::new, MobCategory.MISC)
                    .sized(2.0F, 0.25F)
                    .clientTrackingRange(96)
                    .updateInterval(4)
                    .build(new ResourceLocation(MaguFruitMod.MOD_ID, "magu_puddle").toString())
    );

    public static final RegistryObject<EntityType<MaguVfxEntity>> VFX = ENTITIES.register(
            "magu_vfx",
            () -> EntityType.Builder.<MaguVfxEntity>of(MaguVfxEntity::new, MobCategory.MISC)
                    .sized(2.0F, 2.0F)
                    .clientTrackingRange(144)
                    .updateInterval(1)
                    .build(new ResourceLocation(MaguFruitMod.MOD_ID, "magu_vfx").toString())
    );

    private MaguEntities() {}
}
