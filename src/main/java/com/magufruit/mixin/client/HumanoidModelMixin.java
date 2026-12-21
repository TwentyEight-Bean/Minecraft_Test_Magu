package com.magufruit.mixin.client;

import com.gurafruit.capability.GuraDataProvider;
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

@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin<T extends LivingEntity> {
    @Shadow @Final public ModelPart head;
    @Shadow @Final public ModelPart body;
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart rightLeg;
    @Shadow @Final public ModelPart leftLeg;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void yonko_applyFruitAnimations(T entity, float limbSwing, float limbSwingAmount,
                                            float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (!(entity instanceof Player player)) return;

        // 1) MAGU MAGU ANIMATIONS
        player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(data -> {
            if (!data.hasFruit()) {
                this.rightLeg.visible = true;
                this.leftLeg.visible = true;
                return;
            }
            boolean flying = data.isSurgeActive();
            this.rightLeg.visible = !flying;
            this.leftLeg.visible = !flying;

            int castT = data.getDomainCastTicks();
            if (castT > 0) {
                float tremor = Mth.sin(ageInTicks * 2.2F) * 0.09F;
                if (castT <= 20) {
                    float p = Mth.clamp(castT / 20.0F, 0.0F, 1.0F);
                    this.rightArm.xRot = Mth.lerp(p, -1.6F, -2.55F) + tremor;
                    this.leftArm.xRot = Mth.lerp(p, -1.6F, -2.55F) - tremor;
                    this.rightArm.zRot = 0.58F + p * 0.25F + tremor * 0.5F;
                    this.leftArm.zRot = -0.58F - p * 0.25F - tremor * 0.5F;
                    this.head.xRot = -0.38F * p;
                    this.body.xRot = -0.14F * p;
                    this.rightLeg.zRot = 0.22F * p;
                    this.leftLeg.zRot = -0.22F * p;
                } else {
                    float slamP = Mth.clamp((castT - 20) / 10.0F, 0.0F, 1.0F);
                    float ease = slamP * slamP;
                    this.rightArm.xRot = Mth.lerp(ease, -2.45F, -0.58F);
                    this.leftArm.xRot = Mth.lerp(ease, -2.45F, -0.58F);
                    this.rightArm.zRot = Mth.lerp(ease, 0.72F, -0.22F);
                    this.leftArm.zRot = Mth.lerp(ease, -0.72F, 0.22F);
                    this.body.xRot = Mth.lerp(ease, -0.10F, 0.48F);
                    this.head.xRot = Mth.lerp(ease, -0.30F, 0.36F);
                }
                return;
            }
            if (data.getStormTicks() > 0 && data.getStormTicks() <= 20) {
                this.rightArm.xRot = -2.85F;
                this.leftArm.xRot = -2.85F;
                this.rightArm.zRot = 0.22F;
                this.leftArm.zRot = -0.22F;
            } else if (data.getChargingSkill() == IMaguData.CHARGE_Z || data.getMeigoPhase() == 1) {
                this.rightArm.xRot = -1.45F;
                this.rightArm.yRot = -0.15F;
            }
        });

        // 2) GURA GURA REWORK ANIMATIONS
        player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(g -> {
            if (!g.hasFruit()) return;
            this.rightLeg.visible = true;
            this.leftLeg.visible = true;

            // [R] Shima Yurashi: Pha 1 tum khong gian 2 ben -> Pha 2 keo TAY TRAI LEN CAO, an TAY PHAI XUONG THAP!
            int sp = g.getShimaPhase();
            if (sp > 0) {
                float tremor = Mth.sin(ageInTicks * 2.8F) * 0.08F;
                this.rightLeg.zRot = 0.28F;
                this.leftLeg.zRot = -0.28F;
                if (sp == 1) {
                    float p = Mth.clamp(g.getShimaTicks() / 24.0F, 0.0F, 1.0F);
                    this.rightArm.xRot = -1.48F + tremor;
                    this.leftArm.xRot = -1.48F - tremor;
                    this.rightArm.zRot = 1.05F * p;
                    this.leftArm.zRot = -1.05F * p;
                    this.head.xRot = -0.24F * p;
                } else if (sp == 2) {
                    // Tu the Rau Trang be nghieng dao Marineford: Tay Trai keo len troi, Tay Phai giat xuong dat!
                    this.leftArm.xRot = -2.65F + tremor;
                    this.leftArm.zRot = -0.52F;
                    this.rightArm.xRot = -0.25F - tremor;
                    this.rightArm.zRot = 0.55F;
                    this.body.zRot = 0.36F;
                    this.head.zRot = 0.25F;
                } else {
                    // Pha 3: Tra khop dap gay truc nghieng
                    this.rightArm.xRot = -1.55F;
                    this.leftArm.xRot = -1.55F;
                    this.rightArm.yRot = 0.45F;
                    this.leftArm.yRot = -0.45F;
                }
                return;
            }

            // [C] Spatial Clamp: Pha 1 giang rong 2 tay -> Pha 2 VO MANH 2 BAN TAY TRUOC NGUC!
            if (g.getClampPhase() == 1) {
                this.rightArm.xRot = -1.42F;
                this.leftArm.xRot = -1.42F;
                this.rightArm.zRot = 1.15F;
                this.leftArm.zRot = -1.15F;
                this.rightLeg.zRot = 0.20F;
                this.leftLeg.zRot = -0.20F;
                return;
            } else if (g.getClampPhase() == 2) {
                this.rightArm.xRot = -1.52F;
                this.leftArm.xRot = -1.52F;
                this.rightArm.yRot = 0.72F;
                this.leftArm.yRot = -0.72F;
                return;
            }

            // [V] Twin Tsunamis Pha 1: Bat cheo 2 tay -> Dam bung 2 ben Trai & Phai
            int ts = g.getTsunamiTicks();
            if (ts > 0 && ts <= 18) {
                if (ts < 10) {
                    this.rightArm.xRot = -1.15F;
                    this.leftArm.xRot = -1.15F;
                    this.rightArm.yRot = 0.68F;
                    this.leftArm.yRot = -0.68F;
                } else {
                    this.rightArm.xRot = -1.55F;
                    this.leftArm.xRot = -1.55F;
                    this.rightArm.zRot = 1.48F;
                    this.leftArm.zRot = -1.48F;
                }
                return;
            }

            // [G] Heaven-Splitting Clash: Gio cao Murakumogiri sau vai -> Bo ngang 180 do!
            if (g.getMeidoPhase() == 1) {
                this.rightArm.xRot = -2.85F;
                this.rightArm.zRot = 0.32F;
                this.leftArm.xRot = -1.55F;
                return;
            } else if (g.getMeidoPhase() == 2) {
                this.rightArm.xRot = -0.65F;
                this.rightArm.yRot = 0.95F;
                this.body.yRot = -0.35F;
                return;
            }

            // [Z] Kaishin: Keo canh tay phai ve sau nen bong chan dong!
            if (g.getKaishinTicks() > 0) {
                this.rightArm.xRot = 0.78F;
                this.rightArm.zRot = 0.32F;
                this.leftArm.xRot = -1.35F;
                return;
            }

            // [X] Resonance Rupture: Mode 1 bop tay rut manh | Mode 2 giam chan xuong dat
            if (g.getRuptureAnimTicks() > 0) {
                if (g.getRuptureAnimMode() == 1) {
                    this.rightArm.xRot = -2.25F;
                    this.rightArm.yRot = 0.25F;
                } else {
                    this.rightLeg.xRot = -0.85F;
                }
                return;
            }

            // [F] Earthsplitter Dive: Tu the lao cam dau sao bang
            if (g.isDiving()) {
                this.rightArm.xRot = -2.95F;
                this.leftArm.xRot = -2.95F;
                this.body.xRot = 0.35F;
            }
        });
    }
}
