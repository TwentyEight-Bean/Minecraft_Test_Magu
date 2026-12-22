package com.gurafruit.capability;

import net.minecraft.nbt.CompoundTag;

/**
 * Capability Gura Gura no Mi (v4.0):
 *  - Neo Vet Nut Khong Gian (Active Fractures 0..5)
 *  - May trang thai 4 pha sach cho [F] Sovereign's Leap (KHONG DUNG setNoGravity!):
 *      F_IDLE (0) -> F_STOMP_WINDUP (1, 16t) -> F_RECAST_READY (2, 100t) -> F_HOVER_AIM (3, 56t) -> F_SLAM_DIVE (4, 35t)
 *  - Co the reset toan bo state ve IDLE sach se khi chet/thoat/doi chieu/uong sua.
 */
public interface IGuraData {
    int F_IDLE = 0;
    int F_STOMP_WINDUP = 1;
    int F_RECAST_READY = 2;
    int F_HOVER_AIM = 3;
    int F_SLAM_DIVE = 4;

    boolean hasFruit();
    void setHasFruit(boolean v);

    int getActiveFractureCount();
    void setActiveFractureCount(int count);

    // [F] Sovereign's Leap — Clean 4-State Machine
    int getFState(); void setFState(int state);
    int getFStateTicks(); void setFStateTicks(int ticks);
    double getFTargetX(); double getFTargetY(); double getFTargetZ();
    void setFTarget(double x, double y, double z);

    // Cooldowns (ticks)
    int getCdM1(); void setCdM1(int t);
    int getCdZ();  void setCdZ(int t);
    int getCdX();  void setCdX(int t);
    int getCdC();  void setCdC(int t);
    int getCdG();  void setCdG(int t);
    int getCdV();  void setCdV(int t);
    int getCdR();  void setCdR(int t);
    int getCdF();  void setCdF(int t);
    int getCdCounter(); void setCdCounter(int t);

    // [M1] Heavy Combo 3 nhip + animation
    int getM1Combo(); void setM1Combo(int step);
    int getM1ResetTicks(); void setM1ResetTicks(int t);
    int getM1AnimTicks(); void setM1AnimTicks(int t);

    // [Z] Kaishin Fan Cone (Tap / Hold)
    boolean isChargingZ(); void setChargingZ(boolean v);
    int getZChargeTicks(); void setZChargeTicks(int t);
    int getKaishinTicks(); void setKaishinTicks(int t);

    // [X] Resonance Rupture
    int getRuptureAnimMode(); void setRuptureAnimMode(int mode);
    int getRuptureAnimTicks(); void setRuptureAnimTicks(int t);

    // [C] Spatial Clamp (Luu dung 2 entity ID de di chuyen khong spawn trung!)
    int getClampPhase(); void setClampPhase(int p);
    int getClampTicks(); void setClampTicks(int t);
    int getClampLeftId(); void setClampLeftId(int id);
    int getClampRightId(); void setClampRightId(int id);
    double getClampX(); double getClampY(); double getClampZ();
    double getClampRightX(); double getClampRightZ();
    void setClampCenter(double x, double y, double z, double rx, double rz);

    // [G] Murakumogiri: Heaven-Splitting Clash
    int getMeidoPhase(); void setMeidoPhase(int p);
    int getMeidoTicks(); void setMeidoTicks(int t);

    // [V] Seaquake: Twin Abyssal Tsunamis
    int getTsunamiTicks(); void setTsunamiTicks(int t);
    double getTsunamiX(); double getTsunamiY(); double getTsunamiZ();
    double getTsunamiRightX(); double getTsunamiRightZ();
    void setTsunamiOrigin(double x, double y, double z, double rx, double rz);
    boolean isTsunamiHakiEmpowered(); void setTsunamiHakiEmpowered(boolean v);

    // [R] Shima Yurashi (Heavy Ultimate: 1=Crouch+Leap, 2=Apex Charge, 3=Meteor Slam, 4=Cataclysm)
    int getShimaPhase(); void setShimaPhase(int p);
    int getShimaTicks(); void setShimaTicks(int t);
    double getShimaX(); double getShimaY(); double getShimaZ();
    double getShimaDirX(); double getShimaDirZ();
    void setShimaOrigin(double x, double y, double z, double dx, double dz);

    int getFallImmuneTicks(); void setFallImmuneTicks(int t);

    default boolean hasSuperArmor() {
        return isChargingZ()
                || getKaishinTicks() > 0
                || getClampPhase() > 0
                || getMeidoPhase() > 0
                || (getTsunamiTicks() > 0 && getTsunamiTicks() <= 24)
                || getShimaPhase() > 0
                || getFState() == F_STOMP_WINDUP
                || getFState() == F_SLAM_DIVE;
    }

    default boolean isInvulnerableSkillState() {
        return getShimaPhase() == 1 || getShimaPhase() == 2;
    }

    void resetAllCooldowns();
    void resetTransientStates();
    void copyFrom(IGuraData o);
    void saveNBT(CompoundTag tag);
    void loadNBT(CompoundTag tag);
}
