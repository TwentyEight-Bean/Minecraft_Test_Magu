package com.magufruit.mixin.client;

import com.gurafruit.capability.GuraDataProvider;
import com.gurafruit.capability.IGuraData;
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
 * Client Mixin thong nhat (tien to yonko_):
 *  - Magu Magu: An 2 chan khi bay [F], gong & nen 2 tay [R] Punk Hazard, gio tay [V]/[Z]/[G].
 *  - Gura Gura: Keo tay phai ra sau khi tu luc [Z], cheo tay -> dam bung 2 ben [V] Dual Tsunami,
 *               vung dai dao [G] Tenchi Meido, dung tan nam keo nghieng khong gian [R] Shima Yurashi!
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

        // 2) GURA GURA ANIMATIONS
        player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(g -> {
            if (!g.hasFruit()) return;
            this.rightLeg.visible = true;
            this.leftLeg.visible = true;

            // [R] Shima Yurashi Pha 1 (1..34t): Dung tan rong -> vuon 2 tay nam khong gian -> giat nghieng!
            int sc = g.getShimaCastTicks();
            if (sc > 0) {
                float tremor = Mth.sin(ageInTicks * 2.6F) * 0.08F;
                this.rightLeg.zRot = 0.28F;
                this.leftLeg.zRot = -0.28F;
                if (sc <= 18) {
                    // Vuon 2 tay sang ngang nam chat lay khong gian
                    float p = Mth.clamp(sc / 18.0F, 0.0F, 1.0F);
                    this.rightArm.xRot = -1.45F + tremor;
                    this.leftArm.xRot = -1.45F - tremor;
                    this.rightArm.zRot = 0.95F * p;
                    this.leftArm.zRot = -0.95F * p;
                    this.head.xRot = -0.22F * p;
                } else {
                    // Giat manh nghieng sang mot ben (tu the Rau Trang be nghieng Marineford!)
                    float p = Mth.clamp((sc - 18) / 14.0F, 0.0F, 1.0F);
                    this.rightArm.xRot = Mth.lerp(p, -1.45F, -0.35F);
                    this.leftArm.xRot = Mth.lerp(p, -1.45F, -2.35F);
                    this.rightArm.zRot = Mth.lerp(p, 0.95F, 0.45F);
                    this.leftArm.zRot = Mth.lerp(p, -0.95F, -0.55F);
                    this.body.zRot = 0.34F * p;
                    this.head.zRot = 0.26F * p;
                }
                return;
            }

            // [V] Dual Tsunami Pha 1 (1..18t): Bat cheo 2 tay truoc nguc -> dam bung sang 2 ben Trai & Phai!
            int ts = g.getTsunamiTicks();
            if (ts > 0 && ts <= 18) {
                if (ts < 9) {
                    this.rightArm.xRot = -1.15F;
                    this.leftArm.xRot = -1.15F;
                    this.rightArm.yRot = 0.65F;
                    this.leftArm.yRot = -0.65F;
                } else {
                    this.rightArm.xRot = -1.55F;
                    this.leftArm.xRot = -1.55F;
                    this.rightArm.zRot = 1.45F;
                    this.leftArm.zRot = -1.45F;
                }
                return;
            }

            // [G] Tenchi Meido: Vung cao Murakumogiri -> Bo doc manh xuong!
            if (g.getMeidoPhase() == 1) {
                this.rightArm.xRot = -2.85F;
                this.rightArm.zRot = 0.25F;
                this.leftArm.xRot = -1.65F;
                return;
            } else if (g.getMeidoPhase() == 2) {
                this.rightArm.xRot = -0.45F;
                this.body.xRot = 0.28F;
                return;
            }

            // [Z] Hold Kaishin: Keo canh tay phai ve phia sau nen cau chan dong!
            if (g.getChargingSkill() == IGuraData.CHARGE_Z) {
                float p = Mth.clamp(g.getChargeTicks() / 20.0F, 0.0F, 1.0F);
                this.rightArm.xRot = Mth.lerp(p, -0.6F, 0.72F);
                this.rightArm.zRot = 0.32F * p;
                this.leftArm.xRot = -1.25F * p;
            } else if (g.getKabutoPhase() >= 1) {
                // [C] Kabutowari: Vuon thang tay phai boc Qua Cau Chan Dong lon phia truoc
                this.rightArm.xRot = -1.65F;
                this.rightArm.yRot = -0.15F;
            }
        });
    }
}
