package com.magufruit.mixin.client;

import com.gurafruit.capability.GuraDataProvider;
import com.gurafruit.registry.GuraItems;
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
 * BIG UPDATE v3.0 — He thong Hoat Anh Nhan Vat Muot Ma cho ca Magu Magu & Gura Gura:
 *  - Tu the cam Dai Dao Murakumogiri uy dung khi di chuyen/dung yen.
 *  - [M1] 3 nhip danh nang tay & chem dai dao muot ma.
 *  - [Z] Kaishin: keo tay phai -> dam bung ve truoc follow-through.
 *  - [R] Shima Yurashi 4 pha: Nhay cao len troi -> Lo lung tum bau troi -> Be nghieng -> Vo troi!
 *  - [F] Tectonic Vault: Tu the bay luot phong khong trung + Lao cam sao bang Earthsplitter Dive!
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

        // 2) GURA GURA BIG UPDATE ANIMATIONS
        player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(g -> {
            if (!g.hasFruit()) return;
            this.rightLeg.visible = true;
            this.leftLeg.visible = true;

            // [R] Shima Yurashi 4 Pha: Nhay +16b -> Gong 2 tay dinh troi -> Lao cam thien thach -> Dam dat!
            int sp = g.getShimaPhase();
            if (sp > 0) {
                float tremor = Mth.sin(ageInTicks * 2.8F) * 0.08F;
                if (sp == 1) {
                    int st = g.getShimaTicks();
                    if (st <= 8) {
                        // 0.4s ha trong tam rung dat lay da nhay Ultimate
                        float p = st / 8.0F;
                        this.body.xRot = 0.32F * p;
                        this.rightArm.xRot = 0.55F * p;
                        this.leftArm.xRot = 0.55F * p;
                        this.rightLeg.zRot = 0.26F * p;
                        this.leftLeg.zRot = -0.26F * p;
                    } else {
                        float p = Mth.clamp((st - 8) / 16.0F, 0.0F, 1.0F);
                        this.rightArm.xRot = Mth.lerp(p, 0.5F, -2.55F);
                        this.leftArm.xRot = Mth.lerp(p, 0.5F, -2.55F);
                        this.rightArm.zRot = 0.55F * p;
                        this.leftArm.zRot = -0.55F * p;
                        this.rightLeg.xRot = -0.58F * p;
                        this.leftLeg.xRot = 0.36F * p;
                        this.head.xRot = -0.28F * p;
                    }
                } else if (sp == 2) {
                    // Pha 2: Lo lung tren dinh +16b, gong 2 nam dam chan dong + Haki Ba Vuong!
                    float p = Mth.clamp((g.getShimaTicks() - 16) / 14.0F, 0.0F, 1.0F);
                    this.rightArm.xRot = -2.65F + tremor;
                    this.leftArm.xRot = -2.65F - tremor;
                    this.rightArm.zRot = Mth.lerp(p, 0.55F, 0.92F);
                    this.leftArm.zRot = Mth.lerp(p, -0.55F, -0.92F);
                    this.head.xRot = 0.35F * p; // Nhin thang xuong vung no ben duoi!
                    this.rightLeg.zRot = 0.25F;
                    this.leftLeg.zRot = -0.25F;
                } else if (sp == 3) {
                    // Pha 3: Meteor Slam — Gop 2 nam dam lao cam thang dung xuong dat!
                    this.rightArm.xRot = -2.95F;
                    this.leftArm.xRot = -2.95F;
                    this.rightArm.zRot = -0.20F;
                    this.leftArm.zRot = 0.20F;
                    this.body.xRot = 0.42F;
                    this.head.xRot = 0.45F;
                } else {
                    // Pha 4: Tu the dap 2 tay xuong day ho thien thach!
                    this.body.xRot = 0.52F;
                    this.rightArm.xRot = -0.65F;
                    this.leftArm.xRot = -0.65F;
                    this.rightArm.zRot = 0.35F;
                    this.leftArm.zRot = -0.35F;
                    this.rightLeg.xRot = -0.35F;
                    this.leftLeg.xRot = 0.35F;
                }
                return;
            }

            // [F] Sovereign's Leap — Nhip 1 Stomp Windup / Nhip 2 Hover Aim / Nhip 3 Slam Dive!
            int fState = g.getFState();
            if (fState == com.gurafruit.capability.IGuraData.F_STOMP_WINDUP) {
                // Nhac cao chan phai (hoac nhac duoi dai dao Murakumogiri) chuan bi giam no!
                float p = Mth.clamp(g.getFStateTicks() / 14.0F, 0.0F, 1.0F);
                float tremor = Mth.sin(ageInTicks * 2.8F) * 0.06F;
                this.rightLeg.xRot = Mth.lerp(p, 0.0F, -1.25F) + tremor;
                this.leftLeg.xRot = 0.15F * p;
                this.rightArm.xRot = Mth.lerp(p, -0.4F, -2.35F);
                this.leftArm.xRot = -0.85F * p;
                this.body.xRot = -0.14F * p;
                return;
            } else if (fState == com.gurafruit.capability.IGuraData.F_HOVER_AIM) {
                // Lo lung roi nhe nhu cong long: giang nhe 2 tay & chan giu thang bang ngam 30 block!
                float sway = Mth.sin(ageInTicks * 0.25F) * 0.05F;
                this.rightArm.xRot = -1.10F + sway;
                this.rightArm.zRot = 0.65F;
                this.leftArm.xRot = -0.95F - sway;
                this.leftArm.zRot = -0.65F;
                this.rightLeg.xRot = -0.35F;
                this.leftLeg.xRot = 0.22F;
                return;
            } else if (fState == com.gurafruit.capability.IGuraData.F_SLAM_DIVE) {
                // Lao dap vo khong gian: gio nam dam / dai dao bo thang xuong muc tieu!
                this.rightArm.xRot = -2.95F;
                this.leftArm.xRot = -2.75F;
                this.rightArm.zRot = -0.18F;
                this.leftArm.zRot = 0.18F;
                this.body.xRot = 0.42F;
                this.rightLeg.xRot = 0.28F;
                this.leftLeg.xRot = -0.22F;
                return;
            }

            // [C] Spatial Clamp: Giang rong 2 tay -> Vo manh truoc nguc
            if (g.getClampPhase() == 1) {
                float p = Mth.clamp(g.getClampTicks() / 8.0F, 0.0F, 1.0F);
                this.rightArm.xRot = -1.42F;
                this.leftArm.xRot = -1.42F;
                this.rightArm.zRot = 1.18F * p;
                this.leftArm.zRot = -1.18F * p;
                this.rightLeg.zRot = 0.20F;
                this.leftLeg.zRot = -0.20F;
                return;
            } else if (g.getClampPhase() == 2) {
                float p = Mth.clamp((g.getClampTicks() - 13) / 6.0F, 0.0F, 1.0F);
                this.rightArm.xRot = -1.52F;
                this.leftArm.xRot = -1.52F;
                this.rightArm.yRot = 0.76F * p;
                this.leftArm.yRot = -0.76F * p;
                return;
            }

            // [V] Twin Tsunamis — 4-Stage Keyframe Dual-Arm Side-Strike Animation (Ticks 1..22):
            //   Stage 1 (1..6)  : Wind-up — Bat cheo 2 tay truoc nguc, gom vai, co goi tu luc
            //   Stage 2 (7..11) : Dual Side-Strike — Dam bung cuc manh 2 canh tay sang ngang +-90° (T-Strike!)
            //   Stage 3 (12..17): Impact Hold & Recoil — Giu the dang rong rung chan, ngua nhe nguc
            //   Stage 4 (18..22): Recovery — Thu tay muot ve tu the chien dau
            int ts = g.getTsunamiTicks();
            if (ts > 0 && ts <= 38) {
                float tremor = Mth.sin(ageInTicks * 3.0F) * 0.07F;
                if (ts < 18) {
                    float p = Math.min(1.0F, ts / 16.0F);
                    float e = p * p * (3.0F - 2.0F * p); // smoothstep
                    this.rightArm.xRot = Mth.lerp(e, -0.30F, -1.28F);
                    this.leftArm.xRot  = Mth.lerp(e, -0.30F, -1.28F);
                    this.rightArm.yRot = Mth.lerp(e, 0.0F, 0.78F);   // Cheo vao nguc trai
                    this.leftArm.yRot  = Mth.lerp(e, 0.0F, -0.78F);  // Cheo vao nguc phai
                    this.rightArm.zRot = Mth.lerp(e, 0.0F, -0.22F);
                    this.leftArm.zRot  = Mth.lerp(e, 0.0F, 0.22F);
                    this.body.xRot     = 0.18F * e;
                    this.rightLeg.zRot = 0.20F * e;
                    this.leftLeg.zRot  = -0.20F * e;
                } else if (ts <= 23) {
                    float p = (ts - 17) / 6.0F;
                    float snap = 1.0F - (1.0F - p) * (1.0F - p) * (1.0F - p); // ease-out cubic cuc nhanh!
                    this.rightArm.xRot = Mth.lerp(snap, -1.28F, -1.52F);
                    this.leftArm.xRot  = Mth.lerp(snap, -1.28F, -1.52F);
                    this.rightArm.yRot = Mth.lerp(snap, 0.78F, -0.18F);
                    this.leftArm.yRot  = Mth.lerp(snap, -0.78F, 0.18F);
                    this.rightArm.zRot = Mth.lerp(snap, -0.22F, 1.56F);  // Bung thang sang ben phai!
                    this.leftArm.zRot  = Mth.lerp(snap, 0.22F, -1.56F);  // Bung thang sang ben trai!
                    this.body.xRot     = Mth.lerp(snap, 0.18F, -0.12F);  // Uon nguc khi bung luc!
                    this.head.xRot     = -0.18F * snap;
                    this.rightLeg.zRot = 0.24F;
                    this.leftLeg.zRot  = -0.24F;
                } else if (ts <= 33) {
                    this.rightArm.xRot = -1.52F + tremor;
                    this.leftArm.xRot  = -1.52F - tremor;
                    this.rightArm.zRot = 1.56F + tremor * 0.5F;
                    this.leftArm.zRot  = -1.56F - tremor * 0.5F;
                    this.body.xRot     = -0.10F;
                    this.head.xRot     = -0.14F;
                    this.rightLeg.zRot = 0.24F;
                    this.leftLeg.zRot  = -0.24F;
                } else {
                    float p = (ts - 33) / 5.0F;
                    this.rightArm.xRot = Mth.lerp(p, -1.52F, -0.35F);
                    this.leftArm.xRot  = Mth.lerp(p, -1.52F, -0.35F);
                    this.rightArm.zRot = Mth.lerp(p, 1.56F, 0.12F);
                    this.leftArm.zRot  = Mth.lerp(p, -1.56F, -0.12F);
                    this.body.xRot     = Mth.lerp(p, -0.10F, 0.0F);
                }
                return;
            }

            // [G] Heaven-Splitting Clash: Gio cao Dai Dao sau vai -> Quet 180 do!
            if (g.getMeidoPhase() == 1) {
                float p = Mth.clamp(g.getMeidoTicks() / 10.0F, 0.0F, 1.0F);
                this.rightArm.xRot = Mth.lerp(p, -1.2F, -2.90F);
                this.rightArm.zRot = 0.35F * p;
                this.leftArm.xRot = -1.55F * p;
                return;
            } else if (g.getMeidoPhase() == 2) {
                this.rightArm.xRot = -0.62F;
                this.rightArm.yRot = 1.05F;
                this.body.yRot = -0.40F;
                return;
            }

            // [Z] Kaishin Tap / Hold: Gong keo tay phai ra sau (rung tang dan) -> Dam thoc xoay than bung luc!
            if (g.isChargingZ()) {
                float p = Mth.clamp(g.getZChargeTicks() / 16.0F, 0.0F, 1.0F);
                float vib = Mth.sin(ageInTicks * 3.2F) * 0.05F * p;
                this.rightArm.xRot = Mth.lerp(p, -0.35F, 0.88F) + vib;
                this.rightArm.zRot = 0.36F * p;
                this.leftArm.xRot = -1.38F * p;
                this.body.yRot = 0.34F * p;
                return;
            }
            int kt = g.getKaishinTicks();
            if (kt > 0) {
                float p = Mth.clamp((kt - 7) / 5.0F, 0.0F, 1.0F);
                this.rightArm.xRot = Mth.lerp(p, -1.78F, -1.48F);
                this.rightArm.yRot = -0.18F;
                this.leftArm.xRot = 0.55F;
                this.body.yRot = -0.36F;
                return;
            }

            // [X] Resonance Rupture: Mode 1 bop tay | Mode 2 giam chan
            if (g.getRuptureAnimTicks() > 0) {
                if (g.getRuptureAnimMode() == 1) {
                    this.rightArm.xRot = -2.25F;
                    this.rightArm.yRot = 0.25F;
                } else {
                    this.rightLeg.xRot = -0.88F;
                }
                return;
            }

            // [M1] Heavy Quake Strikes / Murakumogiri Swings (smooth swing arc!)
            int m1t = g.getM1AnimTicks();
            if (m1t > 0) {
                float p = 1.0F - (m1t / 9.0F);
                float swing = Mth.sin(p * (float) Math.PI);
                int prevStep = (g.getM1Combo() + 2) % 3; // nhip vua danh
                if (prevStep == 0) {
                    this.rightArm.xRot = -1.55F * swing;
                    this.rightArm.yRot = 0.72F * swing;
                    this.body.yRot = -0.26F * swing;
                } else if (prevStep == 1) {
                    this.leftArm.xRot = -1.55F * swing;
                    this.leftArm.yRot = -0.72F * swing;
                    this.body.yRot = 0.26F * swing;
                } else {
                    // Nhip 3 Finisher: Dam thang uy luc
                    this.rightArm.xRot = -1.72F * swing;
                    this.leftArm.xRot = 0.45F * swing;
                    this.body.xRot = 0.16F * swing;
                }
                return;
            }

            // Tu the cam Dai Dao Murakumogiri uy dung (Idle / Walk ready stance)
            if (player.getMainHandItem().is(GuraItems.MURAKUMOGIRI.get())) {
                float breathe = Mth.sin(ageInTicks * 0.08F) * 0.03F;
                this.rightArm.xRot = -0.52F + breathe;
                this.rightArm.zRot = 0.14F;
                this.leftArm.xRot = -0.22F - breathe;
                this.leftArm.zRot = -0.10F;
            }
        });
    }
}
