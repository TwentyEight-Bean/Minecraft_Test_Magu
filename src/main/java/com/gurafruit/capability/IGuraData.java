package com.gurafruit.capability;

import net.minecraft.nbt.CompoundTag;

/**
 * Capability luu tru toan bo trang thai Gura Gura no Mi cho tung Player (dong bo Server <-> Client).
 */
public interface IGuraData {
    int CHARGE_NONE = 0;
    int CHARGE_Z = 1;

    boolean hasFruit();
    void setHasFruit(boolean v);

    // Tai nguyen Seismic Pressure (0.0 -> 100.0)
    float getSeismicPressure();
    void setSeismicPressure(float v);
    int getCombatIdleTicks();
    void setCombatIdleTicks(int t);

    // Cooldowns (ticks)
    int getCdM1(); void setCdM1(int t);
    int getCdZ();  void setCdZ(int t);
    int getCdX();  void setCdX(int t);
    int getCdC();  void setCdC(int t);
    int getCdG();  void setCdG(int t);
    int getCdV();  void setCdV(int t);
    int getCdR();  void setCdR(int t);
    int getCdF();  void setCdF(int t);

    // Combo M1 (0..3)
    int getM1Combo(); void setM1Combo(int step);
    int getM1ResetTicks(); void setM1ResetTicks(int t);

    // Tu luc Z
    int getChargingSkill(); void setChargingSkill(int skill);
    int getChargeTicks(); void setChargeTicks(int t);

    // [X] Gekishin — Spatial Shatter
    int getGekishinTicks(); void setGekishinTicks(int t);
    double getGekishinX(); double getGekishinY(); double getGekishinZ();
    void setGekishinCenter(double x, double y, double z);

    // [C] Kabutowari — Skull Crushing Quake (1=lunge, 2=grab+drag+swell, 3=detonate)
    int getKabutoPhase(); void setKabutoPhase(int p);
    int getKabutoTicks(); void setKabutoTicks(int t);
    int getKabutoTargetId(); void setKabutoTargetId(int id);

    // [G] Tenchi Meido — Heaven & Earth Conqueror's Split
    int getMeidoPhase(); void setMeidoPhase(int p);
    int getMeidoTicks(); void setMeidoTicks(int t);

    // [V] Dual Tsunami — Marineford Sea Quake
    int getTsunamiTicks(); void setTsunamiTicks(int t);
    double getTsunamiX(); double getTsunamiY(); double getTsunamiZ();
    double getTsunamiRightX(); double getTsunamiRightZ();
    void setTsunamiOrigin(double x, double y, double z, double rx, double rz);

    // [R] Shima Yurashi — World Shatter Awakening
    int getShimaCastTicks(); void setShimaCastTicks(int t);
    int getShimaDomainTicks(); void setShimaDomainTicks(int t);
    int getShimaPullTicks(); void setShimaPullTicks(int t);
    int getShimaSilenceTicks(); void setShimaSilenceTicks(int t);
    double getShimaX(); double getShimaY(); double getShimaZ();
    void setShimaCenter(double x, double y, double z);

    // [F] Tremor Surge — Quake Aura & Air Shatter
    boolean isSurgeActive(); void setSurgeActive(boolean a);
    int getSurgeTicks(); void setSurgeTicks(int t);
    int getAirHopsUsed(); void setAirHopsUsed(int n);
    int getFallImmuneTicks(); void setFallImmuneTicks(int t);

    /** Noi tai Yonko's Tenacity (Super Armor: mien knockback + giam 35% sat thuong khi gong/danh don nang). */
    default boolean hasSuperArmor() {
        return getChargingSkill() == CHARGE_Z
                || getGekishinTicks() > 0
                || getKabutoPhase() > 0
                || getMeidoPhase() > 0
                || (getTsunamiTicks() > 0 && getTsunamiTicks() <= 20)
                || getShimaCastTicks() > 0
                || getShimaDomainTicks() > 0
                || getShimaPullTicks() > 0;
    }

    /** Mien sat thuong tuyet doi 100% khi dang grab [C] Kabutowari hoac gong [R] Shima Yurashi. */
    default boolean isInvulnerableSkillState() {
        return getKabutoPhase() == 2 || getShimaCastTicks() > 0;
    }

    void resetTransientStates();
    void copyFrom(IGuraData o);
    void saveNBT(CompoundTag tag);
    void loadNBT(CompoundTag tag);
}
