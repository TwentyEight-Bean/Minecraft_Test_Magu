package com.magufruit.mixin.client;

import com.magufruit.capability.IMaguData;
import com.magufruit.capability.MaguDataProvider;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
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
 *  - An 2 chan nguoi choi khi bat [F] Magma Surge de thay bang Cot Xoay Phan Luc Dung Nham 3D.
 *  - Chinh tu the gio 2 tay len troi trong Pha 1 [V] Ryusei Kazan va gong tay phai khi tu luc [Z]/[G].
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin<T extends LivingEntity> {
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

            // [F] Magma Surge: an 2 chan de render cot xoai phan luc dung nham
            boolean flying = data.isSurgeActive();
            this.rightLeg.visible = !flying;
            this.leftLeg.visible = !flying;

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
