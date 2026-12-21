package com.magufruit.capability;

import net.minecraft.nbt.CompoundTag;

/**
 * Capability luu tru toan bo trang thai Magu Magu no Mi cho tung Player (dong bo Server <-> Client).
 */
public interface IMaguData {
    int CHARGE_NONE = 0;
    int CHARGE_Z = 1;
    int CHARGE_C = 2;

    boolean hasFruit();
    void setHasFruit(boolean value);

    // Tai nguyen Core Heat (0.0 -> 100.0) & bo dem nguoi ngoai giao tranh
    float getCoreHeat();
    void setCoreHeat(float value);
    int getCombatIdleTicks();
    void setCombatIdleTicks(int ticks);

    // Cooldown (ticks)
    int getCdM1(); void setCdM1(int t);
    int getCdZ();  void setCdZ(int t);
    int getCdX();  void setCdX(int t);
    int getCdC();  void setCdC(int t);
    int getCdG();  void setCdG(int t);
    int getCdV();  void setCdV(int t);
    int getCdR();  void setCdR(int t);
    int getCdF();  void setCdF(int t);
    int getCdReflex(); void setCdReflex(int t);

    // Combo M1 (0..3)
    int getM1Combo(); void setM1Combo(int step);
    int getM1ResetTicks(); void setM1ResetTicks(int t);

    // Tu luc Z / C
    int getChargingSkill(); void setChargingSkill(int skill);
    int getChargeTicks(); void setChargeTicks(int t);

    // [X] Volcanic Eruption: duong nut & 4 tru phun trao
    int getEruptionTicks(); void setEruptionTicks(int t);
    double getEruptionStartX(); double getEruptionStartY(); double getEruptionStartZ();
    double getEruptionDirX(); double getEruptionDirZ();
    void setEruptionOrigin(double x, double y, double z, double dx, double dz);

    // [C] Inugami Guren Hold (Lao & Ngoam keo le)
    int getHoundPhase(); void setHoundPhase(int p);
    int getHoundTicks(); void setHoundTicks(int t);
    int getHoundTargetId(); void setHoundTargetId(int id);

    // [G] Meigo: Hell Hound (Conqueror's Haki)
    int getMeigoPhase(); void setMeigoPhase(int p);
    int getMeigoTicks(); void setMeigoTicks(int t);
    int getMeigoTargetId(); void setMeigoTargetId(int id);

    // [V] Ryusei Kazan (Mua 20 nam dam dung nham)
    int getStormTicks(); void setStormTicks(int t);
    int getStormDrops(); void setStormDrops(int count);
    double getStormX(); double getStormY(); double getStormZ();
    void setStormCenter(double x, double y, double z);

    // [R] Punk Hazard: Molten Awakening (Pha Gong 1.6s -> Lanh dia 12s)
    int getDomainCastTicks(); void setDomainCastTicks(int t);
    int getDomainPullTicks(); void setDomainPullTicks(int t);
    int getDomainTicks(); void setDomainTicks(int t);
    double getDomainX(); double getDomainY(); double getDomainZ();
    void setDomainCenter(double x, double y, double z);

    // [F] Magma Surge (Bay phan luc)
    boolean isSurgeActive(); void setSurgeActive(boolean active);
    int getSurgeTicks(); void setSurgeTicks(int t);

    // Flash khi ne don Logia Reflex
    int getReflexFlashTicks(); void setReflexFlashTicks(int t);

    default boolean isInvulnerableSkillState() {
        return getHoundPhase() == 2 || getHoundPhase() == 3 || getMeigoPhase() == 3 || getDomainCastTicks() > 0;
    }

    void resetTransientStates();
    void copyFrom(IMaguData o);
    void saveNBT(CompoundTag tag);
    void loadNBT(CompoundTag tag);
}
