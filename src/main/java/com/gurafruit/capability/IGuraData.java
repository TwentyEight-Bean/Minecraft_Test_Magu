package com.gurafruit.capability;

import net.minecraft.nbt.CompoundTag;

/**
 * Capability Gura Gura no Mi (v4.1 — Fracture-First Causality & Instant-Leap Sovereign's Leap):
 *  - [F] Sovereign's Leap 3 trang thai gon sach (KHONG setNoGravity, bam 1 lan la dam + nhay cao lien!):
 *      F_IDLE (0) -> F_STOMP_WINDUP (1, 9t) -> F_HOVER_AIM (2, 56t) -> F_SLAM_DIVE (3, 35t)
 *  - [Z] Kaishin: Dap kinh truoc -> kinh lan rong & vo (1.4s..1.7s) -> moi phong song hinh canh quat!
 *  - [C] Spatial Clamp: 3 nac (5b -> 1.0s -> giat 3b to hon -> 0.5s -> va cham no vo outro!)
 */
public interface IGuraData {
    int F_IDLE = 0;
    int F_STOMP_WINDUP = 1;
    int F_HOVER_AIM = 2;
    int F_SLAM_DIVE = 3;

    boolean hasFruit();
    void setHasFruit(boolean v);

    int getActiveFractureCount();
    void setActiveFractureCount(int count);

    // [F] Sovereign's Leap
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

    // [Z] Kaishin: Charge -> Dam kinh (Xung kich 1) -> Cho kinh lan rong & vo (1.4-1.7s) -> Phong song Canh Quat!
    boolean isChargingZ(); void setChargingZ(boolean v);
    int getZChargeTicks(); void setZChargeTicks(int t);
    int getKaishinTicks(); void setKaishinTicks(int t);
    int getZCrackTicks(); void setZCrackTicks(int t);
    int getZCrackMaxTicks(); void setZCrackMaxTicks(int t);
    float getZCrackRatio(); void setZCrackRatio(float r);
    boolean isZCrackOvercharged(); void setZCrackOvercharged(boolean b);
    double getZCrackX(); double getZCrackY(); double getZCrackZ();
    double getZCrackDirX(); double getZCrackDirY(); double getZCrackDirZ();
    void setZCrackOrigin(double x, double y, double z, double dx, double dy, double dz);

    // [X] Resonance Rupture
    int getRuptureAnimMode(); void setRuptureAnimMode(int mode);
    int getRuptureAnimTicks(); void setRuptureAnimTicks(int t);

    // [C] Spatial Clamp (3 nac: 5b -> 3b -> 0b)
    int getClampPhase(); void setClampPhase(int p);
    int getClampTicks(); void setClampTicks(int t);
    int getClampLeftId(); void setClampLeftId(int id);
    int getClampRightId(); void setClampRightId(int id);
    double getClampX(); double getClampY(); double getClampZ();
    double getClampRightX(); double getClampRightZ();
    void setClampCenter(double x, double y, double z, double rx, double rz);

    // [G] Heaven Splitter (1=gong, 2=kinh nut lan rong 0.85s -> vo kinh moi bung chieu!)
    int getMeidoPhase(); void setMeidoPhase(int p);
    int getMeidoTicks(); void setMeidoTicks(int t);
    double getMeidoX(); double getMeidoY(); double getMeidoZ();
    double getMeidoDirX(); double getMeidoDirZ();
    void setMeidoOrigin(double x, double y, double z, double dx, double dz);

    // [V] Twin Tsunamis (1.0s gong -> 0.75s kinh 2 ben lan rong & vo -> Song Than tran -> Va cham no!)
    int getTsunamiTicks(); void setTsunamiTicks(int t);
    double getTsunamiX(); double getTsunamiY(); double getTsunamiZ();
    double getTsunamiRightX(); double getTsunamiRightZ();
    void setTsunamiOrigin(double x, double y, double z, double rx, double rz);
    boolean isTsunamiHakiEmpowered(); void setTsunamiHakiEmpowered(boolean v);

    // [R] Shima Yurashi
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
                || (getTsunamiTicks() > 0 && getTsunamiTicks() <= 36)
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
