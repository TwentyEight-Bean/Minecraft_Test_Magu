package com.magufruit.capability;

import net.minecraft.nbt.CompoundTag;

public class MaguData implements IMaguData {
    private boolean hasFruit = false;
    private float coreHeat = 0.0F;
    private int combatIdleTicks = 0;

    private int cdM1, cdZ, cdX, cdC, cdG, cdV, cdR, cdF, cdReflex;
    private int m1Combo, m1ResetTicks;
    private int chargingSkill, chargeTicks;

    private int eruptionTicks;
    private double eruptionStartX, eruptionStartY, eruptionStartZ, eruptionDirX, eruptionDirZ;

    private int houndPhase, houndTicks;
    private int houndTargetId = -1;

    private int meigoPhase, meigoTicks;
    private int meigoTargetId = -1;

    private int stormTicks, stormDrops;
    private double stormX, stormY, stormZ;

    private int domainCastTicks;
    private int domainPullTicks;
    private int domainTicks;
    private double domainX, domainY, domainZ;

    private boolean surgeActive = false;
    private int surgeTicks = 0;

    private int reflexFlashTicks = 0;

    @Override public boolean hasFruit() { return hasFruit; }
    @Override public void setHasFruit(boolean value) { this.hasFruit = value; }

    @Override public float getCoreHeat() { return coreHeat; }
    @Override public void setCoreHeat(float value) { this.coreHeat = Math.max(0.0F, Math.min(100.0F, value)); }
    @Override public int getCombatIdleTicks() { return combatIdleTicks; }
    @Override public void setCombatIdleTicks(int ticks) { this.combatIdleTicks = Math.max(0, ticks); }

    @Override public int getCdM1() { return cdM1; }
    @Override public void setCdM1(int t) { this.cdM1 = Math.max(0, t); }
    @Override public int getCdZ() { return cdZ; }
    @Override public void setCdZ(int t) { this.cdZ = Math.max(0, t); }
    @Override public int getCdX() { return cdX; }
    @Override public void setCdX(int t) { this.cdX = Math.max(0, t); }
    @Override public int getCdC() { return cdC; }
    @Override public void setCdC(int t) { this.cdC = Math.max(0, t); }
    @Override public int getCdG() { return cdG; }
    @Override public void setCdG(int t) { this.cdG = Math.max(0, t); }
    @Override public int getCdV() { return cdV; }
    @Override public void setCdV(int t) { this.cdV = Math.max(0, t); }
    @Override public int getCdR() { return cdR; }
    @Override public void setCdR(int t) { this.cdR = Math.max(0, t); }
    @Override public int getCdF() { return cdF; }
    @Override public void setCdF(int t) { this.cdF = Math.max(0, t); }
    @Override public int getCdReflex() { return cdReflex; }
    @Override public void setCdReflex(int t) { this.cdReflex = Math.max(0, t); }

    @Override public int getM1Combo() { return m1Combo; }
    @Override public void setM1Combo(int step) { this.m1Combo = step; }
    @Override public int getM1ResetTicks() { return m1ResetTicks; }
    @Override public void setM1ResetTicks(int t) { this.m1ResetTicks = Math.max(0, t); }

    @Override public int getChargingSkill() { return chargingSkill; }
    @Override public void setChargingSkill(int skill) { this.chargingSkill = skill; }
    @Override public int getChargeTicks() { return chargeTicks; }
    @Override public void setChargeTicks(int t) { this.chargeTicks = Math.max(0, t); }

    @Override public int getEruptionTicks() { return eruptionTicks; }
    @Override public void setEruptionTicks(int t) { this.eruptionTicks = Math.max(0, t); }
    @Override public double getEruptionStartX() { return eruptionStartX; }
    @Override public double getEruptionStartY() { return eruptionStartY; }
    @Override public double getEruptionStartZ() { return eruptionStartZ; }
    @Override public double getEruptionDirX() { return eruptionDirX; }
    @Override public double getEruptionDirZ() { return eruptionDirZ; }
    @Override public void setEruptionOrigin(double x, double y, double z, double dx, double dz) {
        this.eruptionStartX = x; this.eruptionStartY = y; this.eruptionStartZ = z;
        this.eruptionDirX = dx; this.eruptionDirZ = dz;
    }

    @Override public int getHoundPhase() { return houndPhase; }
    @Override public void setHoundPhase(int p) { this.houndPhase = p; }
    @Override public int getHoundTicks() { return houndTicks; }
    @Override public void setHoundTicks(int t) { this.houndTicks = Math.max(0, t); }
    @Override public int getHoundTargetId() { return houndTargetId; }
    @Override public void setHoundTargetId(int id) { this.houndTargetId = id; }

    @Override public int getMeigoPhase() { return meigoPhase; }
    @Override public void setMeigoPhase(int p) { this.meigoPhase = p; }
    @Override public int getMeigoTicks() { return meigoTicks; }
    @Override public void setMeigoTicks(int t) { this.meigoTicks = Math.max(0, t); }
    @Override public int getMeigoTargetId() { return meigoTargetId; }
    @Override public void setMeigoTargetId(int id) { this.meigoTargetId = id; }

    @Override public int getStormTicks() { return stormTicks; }
    @Override public void setStormTicks(int t) { this.stormTicks = Math.max(0, t); }
    @Override public int getStormDrops() { return stormDrops; }
    @Override public void setStormDrops(int count) { this.stormDrops = Math.max(0, count); }
    @Override public double getStormX() { return stormX; }
    @Override public double getStormY() { return stormY; }
    @Override public double getStormZ() { return stormZ; }
    @Override public void setStormCenter(double x, double y, double z) {
        this.stormX = x; this.stormY = y; this.stormZ = z;
    }

    @Override public int getDomainCastTicks() { return domainCastTicks; }
    @Override public void setDomainCastTicks(int t) { this.domainCastTicks = Math.max(0, t); }
    @Override public int getDomainPullTicks() { return domainPullTicks; }
    @Override public void setDomainPullTicks(int t) { this.domainPullTicks = Math.max(0, t); }
    @Override public int getDomainTicks() { return domainTicks; }
    @Override public void setDomainTicks(int t) { this.domainTicks = Math.max(0, t); }
    @Override public double getDomainX() { return domainX; }
    @Override public double getDomainY() { return domainY; }
    @Override public double getDomainZ() { return domainZ; }
    @Override public void setDomainCenter(double x, double y, double z) {
        this.domainX = x; this.domainY = y; this.domainZ = z;
    }

    @Override public boolean isSurgeActive() { return surgeActive; }
    @Override public void setSurgeActive(boolean active) { this.surgeActive = active; }
    @Override public int getSurgeTicks() { return surgeTicks; }
    @Override public void setSurgeTicks(int t) { this.surgeTicks = Math.max(0, t); }

    @Override public int getReflexFlashTicks() { return reflexFlashTicks; }
    @Override public void setReflexFlashTicks(int t) { this.reflexFlashTicks = Math.max(0, t); }

    @Override
    public void resetTransientStates() {
        chargingSkill = CHARGE_NONE;
        chargeTicks = 0;
        eruptionTicks = 0;
        houndPhase = 0;
        houndTicks = 0;
        houndTargetId = -1;
        meigoPhase = 0;
        meigoTicks = 0;
        meigoTargetId = -1;
        stormTicks = 0;
        stormDrops = 0;
        domainCastTicks = 0;
        domainPullTicks = 0;
        domainTicks = 0;
        surgeActive = false;
        surgeTicks = 0;
        reflexFlashTicks = 0;
    }

    @Override
    public void copyFrom(IMaguData o) {
        this.hasFruit = o.hasFruit();
        this.coreHeat = o.getCoreHeat();
        this.combatIdleTicks = o.getCombatIdleTicks();
        this.cdM1 = o.getCdM1(); this.cdZ = o.getCdZ(); this.cdX = o.getCdX();
        this.cdC = o.getCdC(); this.cdG = o.getCdG(); this.cdV = o.getCdV();
        this.cdR = o.getCdR(); this.cdF = o.getCdF(); this.cdReflex = o.getCdReflex();
        this.m1Combo = o.getM1Combo(); this.m1ResetTicks = o.getM1ResetTicks();
        this.chargingSkill = o.getChargingSkill(); this.chargeTicks = o.getChargeTicks();
        this.eruptionTicks = o.getEruptionTicks();
        this.eruptionStartX = o.getEruptionStartX(); this.eruptionStartY = o.getEruptionStartY();
        this.eruptionStartZ = o.getEruptionStartZ(); this.eruptionDirX = o.getEruptionDirX();
        this.eruptionDirZ = o.getEruptionDirZ();
        this.houndPhase = o.getHoundPhase(); this.houndTicks = o.getHoundTicks();
        this.houndTargetId = o.getHoundTargetId();
        this.meigoPhase = o.getMeigoPhase(); this.meigoTicks = o.getMeigoTicks();
        this.meigoTargetId = o.getMeigoTargetId();
        this.stormTicks = o.getStormTicks(); this.stormDrops = o.getStormDrops();
        this.stormX = o.getStormX(); this.stormY = o.getStormY(); this.stormZ = o.getStormZ();
        this.domainCastTicks = o.getDomainCastTicks();
        this.domainPullTicks = o.getDomainPullTicks();
        this.domainTicks = o.getDomainTicks();
        this.domainX = o.getDomainX(); this.domainY = o.getDomainY(); this.domainZ = o.getDomainZ();
        this.surgeActive = o.isSurgeActive(); this.surgeTicks = o.getSurgeTicks();
        this.reflexFlashTicks = o.getReflexFlashTicks();
    }

    @Override
    public void saveNBT(CompoundTag tag) {
        tag.putBoolean("MaguHasFruit", hasFruit);
        tag.putFloat("MaguCoreHeat", coreHeat);
        tag.putInt("MaguCdZ", cdZ);
        tag.putInt("MaguCdX", cdX);
        tag.putInt("MaguCdC", cdC);
        tag.putInt("MaguCdG", cdG);
        tag.putInt("MaguCdV", cdV);
        tag.putInt("MaguCdR", cdR);
        tag.putInt("MaguCdF", cdF);
        tag.putInt("MaguCdReflex", cdReflex);
    }

    @Override
    public void loadNBT(CompoundTag tag) {
        hasFruit = tag.getBoolean("MaguHasFruit");
        coreHeat = tag.getFloat("MaguCoreHeat");
        cdZ = tag.getInt("MaguCdZ");
        cdX = tag.getInt("MaguCdX");
        cdC = tag.getInt("MaguCdC");
        cdG = tag.getInt("MaguCdG");
        cdV = tag.getInt("MaguCdV");
        cdR = tag.getInt("MaguCdR");
        cdF = tag.getInt("MaguCdF");
        cdReflex = tag.getInt("MaguCdReflex");
    }
}
