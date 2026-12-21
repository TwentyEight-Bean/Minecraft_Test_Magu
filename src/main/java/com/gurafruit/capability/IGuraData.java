package com.gurafruit.capability;

import net.minecraft.nbt.CompoundTag;

/**
 * Capability Gura Gura no Mi (BIG Update v3.0):
 *  - Neo Vet Nut Khong Gian (Active Fractures 0..5)
 *  - [F] Tectonic Vault: 3 tich tru + sustained multi-tick vault propulsion (vaultDashTicks)
 *  - [R] Shima Yurashi 4 pha: Nhay cao +10.5 block len khong trung -> Tum bau troi -> Be nghieng the gioi -> Vo troi Haki
 *  - Smooth animation ticks cho [M1], [Z], [X], [C], [G], [V], [R], [F]
 */
public interface IGuraData {
    boolean hasFruit();
    void setHasFruit(boolean v);

    int getActiveFractureCount();
    void setActiveFractureCount(int count);

    // [F] Tectonic Vault: 3 tich tru + luc day ben vung 6 ticks + Earthsplitter Dive
    int getVaultCharges();
    void setVaultCharges(int charges);
    int getVaultRechargeTicks();
    void setVaultRechargeTicks(int ticks);
    int getVaultDashTicks();
    void setVaultDashTicks(int ticks);
    double getVaultDirX(); double getVaultDirY(); double getVaultDirZ();
    void setVaultDir(double x, double y, double z);
    boolean isDiving();
    void setDiving(boolean diving);

    // Cooldowns (ticks)
    int getCdM1(); void setCdM1(int t);
    int getCdZ();  void setCdZ(int t);
    int getCdX();  void setCdX(int t);
    int getCdC();  void setCdC(int t);
    int getCdG();  void setCdG(int t);
    int getCdV();  void setCdV(int t);
    int getCdR();  void setCdR(int t);
    int getCdCounter(); void setCdCounter(int t);

    // [M1] Combo 3 nhip nang tay + animation ticks
    int getM1Combo(); void setM1Combo(int step);
    int getM1ResetTicks(); void setM1ResetTicks(int t);
    int getM1AnimTicks(); void setM1AnimTicks(int t);

    // [Z] Kaishin: pha nen bong (1..7) -> dam follow-through (8..13)
    int getKaishinTicks(); void setKaishinTicks(int t);

    // [X] Resonance Rupture: hoat anh bop tay (1) hoac giam chan (2)
    int getRuptureAnimMode(); void setRuptureAnimMode(int mode);
    int getRuptureAnimTicks(); void setRuptureAnimTicks(int t);

    // [C] Spatial Clamp
    int getClampPhase(); void setClampPhase(int p);
    int getClampTicks(); void setClampTicks(int t);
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

    // [R] Shima Yurashi — 1=Sky Leap, 2=Mid-Air Grab, 3=World Tilt, 4=Sky Shatter Finisher
    int getShimaPhase(); void setShimaPhase(int p);
    int getShimaTicks(); void setShimaTicks(int t);
    double getShimaX(); double getShimaY(); double getShimaZ();
    double getShimaDirX(); double getShimaDirZ();
    void setShimaOrigin(double x, double y, double z, double dx, double dz);

    int getFallImmuneTicks(); void setFallImmuneTicks(int t);

    default boolean hasSuperArmor() {
        return getKaishinTicks() > 0
                || getClampPhase() > 0
                || getMeidoPhase() > 0
                || (getTsunamiTicks() > 0 && getTsunamiTicks() <= 20)
                || getShimaPhase() > 0
                || getVaultDashTicks() > 0
                || isDiving();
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
