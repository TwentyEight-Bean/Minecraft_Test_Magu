package com.gurafruit.registry;

import com.gurafruit.entity.GuraShockwaveEntity;
import com.gurafruit.entity.GuraVfxEntity;
import com.gurafruit.entity.SpatialFractureEntity;
import com.gurafruit.entity.TectonicSlabEntity;
import com.magufruit.MaguFruitMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class GuraEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MaguFruitMod.MOD_ID);

    public static final RegistryObject<EntityType<SpatialFractureEntity>> SPATIAL_FRACTURE = ENTITIES.register(
            "gura_fracture",
            () -> EntityType.Builder.<SpatialFractureEntity>of(SpatialFractureEntity::new, MobCategory.MISC)
                    .sized(2.5F, 2.5F)
                    .clientTrackingRange(160)
                    .updateInterval(1)
                    .build(new ResourceLocation(MaguFruitMod.MOD_ID, "gura_fracture").toString())
    );

    public static final RegistryObject<EntityType<TectonicSlabEntity>> TECTONIC_SLAB = ENTITIES.register(
            "gura_slab",
            () -> EntityType.Builder.<TectonicSlabEntity>of(TectonicSlabEntity::new, MobCategory.MISC)
                    .sized(1.8F, 4.5F)
                    .clientTrackingRange(112)
                    .updateInterval(2)
                    .build(new ResourceLocation(MaguFruitMod.MOD_ID, "gura_slab").toString())
    );

    public static final RegistryObject<EntityType<GuraVfxEntity>> GURA_VFX = ENTITIES.register(
            "gura_vfx",
            () -> EntityType.Builder.<GuraVfxEntity>of(GuraVfxEntity::new, MobCategory.MISC)
                    .sized(2.4F, 2.4F)
                    .clientTrackingRange(160)
                    .updateInterval(1)
                    .build(new ResourceLocation(MaguFruitMod.MOD_ID, "gura_vfx").toString())
    );

    public static final RegistryObject<EntityType<GuraShockwaveEntity>> GURA_SHOCKWAVE = ENTITIES.register(
            "gura_shockwave",
            () -> EntityType.Builder.<GuraShockwaveEntity>of(GuraShockwaveEntity::new, MobCategory.MISC)
                    .sized(3.0F, 2.5F)
                    .clientTrackingRange(128)
                    .updateInterval(1)
                    .build(new ResourceLocation(MaguFruitMod.MOD_ID, "gura_shockwave").toString())
    );

    private GuraEntities() {}
}
