package com.magufruit.mixin;

import com.magufruit.capability.MaguDataProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Common Mixin (tien to magu_):
 *  1) Chan knockback khi Caster dang trong pha I-frame cua [C] Inugami Guren Hold hoac [G] Meigo.
 *  2) Noi tai Volcanic Immunity: boi nhanh ~1.8x trong dung nham (Lava).
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Inject(method = "knockback", at = @At("HEAD"), cancellable = true)
    private void magu_preventIFrameKnockback(double strength, double x, double z, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self instanceof Player player) {
            boolean locked = player.getCapability(MaguDataProvider.MAGU_DATA)
                    .map(d -> d.hasFruit() && d.isInvulnerableSkillState())
                    .orElse(false);
            if (locked) {
                ci.cancel();
            }
        }
    }

    @Inject(method = "travel", at = @At("TAIL"))
    private void magu_boostLavaSwim(Vec3 travelVector, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self instanceof Player player && player.isInLava()) {
            boolean hasMagu = player.getCapability(MaguDataProvider.MAGU_DATA)
                    .map(d -> d.hasFruit())
                    .orElse(false);
            if (hasMagu && travelVector.lengthSqr() > 1.0E-4) {
                Vec3 dm = player.getDeltaMovement();
                player.setDeltaMovement(dm.x * 1.35, Math.max(dm.y, 0.02), dm.z * 1.35);
            }
        }
    }
}
