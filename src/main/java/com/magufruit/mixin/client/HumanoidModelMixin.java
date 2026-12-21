package com.magufruit.mixin.client;

import com.magufruit.capability.IMaguData;
import com.magufruit.capability.MaguDataProvider;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Client Mixin (tien to magu_):
 *  - An 2 chan khi bat [F] Magma Surge de thay bang dang Logia Dung Nham.
 *  - Hoat anh Gong Tu Luc & Dam 2 Tay Xuong Dat cuc manh cho Ultimate [R] Punk Hazard.
 *  - Tu the gio 2 tay len troi [V] Ryusei Kazan va gong tay phai [Z]/[G].
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin<T extends LivingEntity> {
    @Shadow @Final public ModelPart head;
    @Shadow @Final public ModelPart body;
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart rightLeg;
    @Shadow @Final public ModelPart leftLeg;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void magu_applyAnimations(T entity, float limbSwing, float limbSwingAmount,
                                      float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (!(entity instanceof Player player)) return;

        player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(data -> {
            if (!data.hasFruit()) {
                this.rightLeg.visible = true;
                this.leftLeg.visible = true;
                return;
            }

            // [F] Magma Surge: an 2 chan de render cot nham thach Logia
            boolean flying = data.isSurgeActive();
            this.rightLeg.visible = !flying;
            this.leftLeg.visible = !flying;

            // [R] Punk Hazard Ultimate Casting Animation (Ticks 1..20 Gong Tu Luc -> 21..32 Dam Manh 2 Tay Xuong Dat!)
            int castT = data.getDomainCastTicks();
            if (castT > 0) {
                float tremor = Mth.sin(ageInTicks * 2.2F) * 0.09F;
                if (castT <= 20) {
                    // Pha Gong Tu Luc: giang rong 2 tay nang cao, ngua dau gam vang, chan dung vung chai!
                    float p = Mth.clamp(castT / 20.0F, 0.0F, 1.0F);
                    this.rightArm.xRot = Mth.lerp(p, -1.6F, -2.55F) + tremor;
                    this.leftArm.xRot = Mth.lerp(p, -1.6F, -2.55F) - tremor;
                    this.rightArm.zRot = 0.58F + p * 0.25F + tremor * 0.5F;
                    this.leftArm.zRot = -0.58F - p * 0.25F - tremor * 0.5F;
                    this.head.xRot = -0.38F * p;
                    this.body.xRot = -0.14F * p;
                    this.rightLeg.xRot = 0.22F * p;
                    this.leftLeg.xRot = -0.18F * p;
                    this.rightLeg.zRot = 0.22F * p;
                    this.leftLeg.zRot = -0.22F * p;
                } else {
                    // Pha Nen Dat: vung manh ca 2 tay dung nham dap thang xuong dat, than chom toi!
                    float slamP = Mth.clamp((castT - 20) / 10.0F, 0.0F, 1.0F);
                    float ease = slamP * slamP;
                    this.rightArm.xRot = Mth.lerp(ease, -2.45F, -0.58F);
                    this.leftArm.xRot = Mth.lerp(ease, -2.45F, -0.58F);
                    this.rightArm.zRot = Mth.lerp(ease, 0.72F, -0.22F);
                    this.leftArm.zRot = Mth.lerp(ease, -0.72F, 0.22F);
                    this.body.xRot = Mth.lerp(ease, -0.10F, 0.48F);
                    this.head.xRot = Mth.lerp(ease, -0.30F, 0.36F);
                    this.rightLeg.xRot = -0.25F * ease;
                    this.leftLeg.xRot = 0.28F * ease;
                }
                return;
            }

            // [V] Ryusei Kazan Pha 1 (ticks 1..20): gio ca 2 tay dung nham len bau troi
            if (data.getStormTicks() > 0 && data.getStormTicks() <= 20) {
                this.rightArm.xRot = -2.85F;
                this.leftArm.xRot = -2.85F;
                this.rightArm.zRot = 0.22F;
                this.leftArm.zRot = -0.22F;
            } else if (data.getChargingSkill() == IMaguData.CHARGE_Z || data.getMeigoPhase() == 1) {
                // Gong tay phai phia truoc cho [Z] Dai Funka hoac [G] Meigo
                this.rightArm.xRot = -1.45F;
                this.rightArm.yRot = -0.15F;
            }
        });
    }
}
