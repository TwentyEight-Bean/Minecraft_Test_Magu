package com.gurafruit.capability;

import net.minecraft.nbt.CompoundTag;

/**
 * Capability cho Gura Gura no Mi (TOTAL REWORK — True Emperor of the Sea Edition):
 *  - Khong dung thanh tich diem cu; thay bang he thong Neo Vet Nut Khong Gian (Active Fractures 0..5)
 *    va 3 diem tich tru Tectonic Vault ([F]).
 */
public interface IGuraData {
    boolean hasFruit();
    void setHasFruit(boolean v);

    // So luong Neo Vet Nut Khong Gian dang hoat dong tren san (0..5, dong bo HUD)
    int getActiveFractureCount();
    void setActiveFractureCount(int count);

    // [F] Tectonic Vault: 3 tich tru phan luc + bo dem hoi tung diem (70 ticks = 3.5s)
    int getVaultCharges();
    void setVaultCharges(int charges);
    int getVaultRechargeTicks();
    void setVaultRechargeTicks(int ticks);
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

    // [M1] Combo 3 nhip nang tay (0, 1, 2)
    int getM1Combo(); void setM1Combo(int step);
    int getM1ResetTicks(); void setM1ResetTicks(int t);

    // [Z] Kaishin: pha nen bong & dam khong khi (7 ticks)
    int getKaishinTicks(); void setKaishinTicks(int t);

    // [X] Resonance Rupture: hoat anh bop tay (1) hoac giam chan (2)
    int getRuptureAnimMode(); void setRuptureAnimMode(int mode);
    int getRuptureAnimTicks(); void setRuptureAnimTicks(int t);

    // [C] Spatial Clamp: Pha 1 mo 2 tuong 8x8 -> Pha 2 vo tay ep nat
    int getClampPhase(); void setClampPhase(int p);
    int getClampTicks(); void setClampTicks(int t);
    double getClampX(); double getClampY(); double getClampZ();
    double getClampRightX(); double getClampRightZ();
    void setClampCenter(double x, double y, double z, double rx, double rz);

    // [G] Murakumogiri: Heaven-Splitting Clash (1=tu luc, 2=bo 180 do + Haki)
    int getMeidoPhase(); void setMeidoPhase(int p);
    int getMeidoTicks(); void setMeidoTicks(int t);

    // [V] Seaquake: Twin Abyssal Tsunamis
    int getTsunamiTicks(); void setTsunamiTicks(int t);
    double getTsunamiX(); double getTsunamiY(); double getTsunamiZ();
    double getTsunamiRightX(); double getTsunamiRightZ();
    void setTsunamiOrigin(double x, double y, double z, double rx, double rz);

    // [R] Shima Yurashi — Tilting the World (1=tum khong gian 36t, 2=be nghieng 52t, 3=tra khop & dai no)
    int getShimaPhase(); void setShimaPhase(int p);
    int getShimaTicks(); void setShimaTicks(int t);
    double getShimaX(); double getShimaY(); double getShimaZ();
    double getShimaDirX(); double getShimaDirZ();
    void setShimaOrigin(double x, double y, double z, double dx, double dz);

    // Mien sat thuong roi sau [F] Tectonic Vault
    int getFallImmuneTicks(); void setFallImmuneTicks(int t);

    /** Noi tai 1: Unshakable Emperor (Super Armor: mien knockback + giam 35% sat thuong khi ra don nang). */
    default boolean hasSuperArmor() {
        return getKaishinTicks() > 0
                || getClampPhase() > 0
                || getMeidoPhase() > 0
                || (getTsunamiTicks() > 0 && getTsunamiTicks() <= 20)
                || getShimaPhase() > 0
                || isDiving();
    }

    /** Mien sat thuong 100% (I-frame) trong pha gong tum khong gian (Pha 1) cua [R] Shima Yurashi. */
    default boolean isInvulnerableSkillState() {
        return getShimaPhase() == 1;
    }

    void resetAllCooldowns();
    void resetTransientStates();
    void copyFrom(IGuraData o);
    void saveNBT(CompoundTag tag);
    void loadNBT(CompoundTag tag);
}
