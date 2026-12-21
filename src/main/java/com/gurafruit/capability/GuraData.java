package com.gurafruit.capability;

import net.minecraft.nbt.CompoundTag;

public class GuraData implements IGuraData {
    private boolean hasFruit = false;
    private float seismicPressure = 0.0F;
    private int combatIdleTicks = 0;

    private int cdM1, cdZ, cdX, cdC, cdG, cdV, cdR, cdF;
    private int m1Combo, m1ResetTicks;
    private int chargingSkill, chargeTicks;

    private int gekishinTicks;
    private double gekishinX, gekishinY, gekishinZ;

    private int kabutoPhase, kabutoTicks;
    private int kabutoTargetId = -1;

    private int meidoPhase, meidoTicks;

    private int tsunamiTicks;
    private double tsunamiX, tsunamiY, tsunamiZ, tsunamiRightX, tsunamiRightZ;

    private int shimaCastTicks, shimaDomainTicks, shimaPullTicks, shimaSilenceTicks;
    private double shimaX, shimaY, shimaZ;

    private boolean surgeActive = false;
    private int surgeTicks, airHopsUsed, fallImmuneTicks;

    @Override public boolean hasFruit() { return hasFruit; }
    @Override public void setHasFruit(boolean v) { this.hasFruit = v; }

    @Override public float getSeismicPressure() { return seismicPressure; }
    @Override public void setSeismicPressure(float v) { this.seismicPressure = Math.max(0.0F, Math.min(100.0F, v)); }
    @Override public int getCombatIdleTicks() { return combatIdleTicks; }
    @Override public void setCombatIdleTicks(int t) { this.combatIdleTicks = Math.max(0, t); }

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

    @Override public int getM1Combo() { return m1Combo; }
    @Override public void setM1Combo(int step) { this.m1Combo = step; }
    @Override public int getM1ResetTicks() { return m1ResetTicks; }
    @Override public void setM1ResetTicks(int t) { this.m1ResetTicks = Math.max(0, t); }

    @Override public int getChargingSkill() { return chargingSkill; }
    @Override public void setChargingSkill(int skill) { this.chargingSkill = skill; }
    @Override public int getChargeTicks() { return chargeTicks; }
    @Override public void setChargeTicks(int t) { this.chargeTicks = Math.max(0, t); }

    @Override public int getGekishinTicks() { return gekishinTicks; }
    @Override public void setGekishinTicks(int t) { this.gekishinTicks = Math.max(0, t); }
    @Override public double getGekishinX() { return gekishinX; }
    @Override public double getGekishinY() { return gekishinY; }
    @Override public double getGekishinZ() { return gekishinZ; }
    @Override public void setGekishinCenter(double x, double y, double z) {
        this.gekishinX = x; this.gekishinY = y; this.gekishinZ = z;
    }

    @Override public int getKabutoPhase() { return kabutoPhase; }
    @Override public void setKabutoPhase(int p) { this.kabutoPhase = p; }
    @Override public int getKabutoTicks() { return kabutoTicks; }
    @Override public void setKabutoTicks(int t) { this.kabutoTicks = Math.max(0, t); }
    @Override public int getKabutoTargetId() { return kabutoTargetId; }
    @Override public void setKabutoTargetId(int id) { this.kabutoTargetId = id; }

    @Override public int getMeidoPhase() { return meidoPhase; }
    @Override public void setMeidoPhase(int p) { this.meidoPhase = p; }
    @Override public int getMeidoTicks() { return meidoTicks; }
    @Override public void setMeidoTicks(int t) { this.meidoTicks = Math.max(0, t); }

    @Override public int getTsunamiTicks() { return tsunamiTicks; }
    @Override public void setTsunamiTicks(int t) { this.tsunamiTicks = Math.max(0, t); }
    @Override public double getTsunamiX() { return tsunamiX; }
    @Override public double getTsunamiY() { return tsunamiY; }
    @Override public double getTsunamiZ() { return tsunamiZ; }
    @Override public double getTsunamiRightX() { return tsunamiRightX; }
    @Override public double getTsunamiRightZ() { return tsunamiRightZ; }
    @Override public void setTsunamiOrigin(double x, double y, double z, double rx, double rz) {
        this.tsunamiX = x; this.tsunamiY = y; this.tsunamiZ = z;
        this.tsunamiRightX = rx; this.tsunamiRightZ = rz;
    }

    @Override public int getShimaCastTicks() { return shimaCastTicks; }
    @Override public void setShimaCastTicks(int t) { this.shimaCastTicks = Math.max(0, t); }
    @Override public int getShimaDomainTicks() { return shimaDomainTicks; }
    @Override public void setShimaDomainTicks(int t) { this.shimaDomainTicks = Math.max(0, t); }
    @Override public int getShimaPullTicks() { return shimaPullTicks; }
    @Override public void setShimaPullTicks(int t) { this.shimaPullTicks = Math.max(0, t); }
    @Override public int getShimaSilenceTicks() { return shimaSilenceTicks; }
    @Override public void setShimaSilenceTicks(int t) { this.shimaSilenceTicks = Math.max(0, t); }
    @Override public double getShimaX() { return shimaX; }
    @Override public double getShimaY() { return shimaY; }
    @Override public double getShimaZ() { return shimaZ; }
    @Override public void setShimaCenter(double x, double y, double z) {
        this.shimaX = x; this.shimaY = y; this.shimaZ = z;
    }

    @Override public boolean isSurgeActive() { return surgeActive; }
    @Override public void setSurgeActive(boolean a) { this.surgeActive = a; }
    @Override public int getSurgeTicks() { return surgeTicks; }
    @Override public void setSurgeTicks(int t) { this.surgeTicks = Math.max(0, t); }
    @Override public int getAirHopsUsed() { return airHopsUsed; }
    @Override public void setAirHopsUsed(int n) { this.airHopsUsed = Math.max(0, n); }
    @Override public int getFallImmuneTicks() { return fallImmuneTicks; }
    @Override public void setFallImmuneTicks(int t) { this.fallImmuneTicks = Math.max(0, t); }

    @Override
    public void resetTransientStates() {
        chargingSkill = CHARGE_NONE;
        chargeTicks = 0;
        gekishinTicks = 0;
        kabutoPhase = 0; kabutoTicks = 0; kabutoTargetId = -1;
        meidoPhase = 0; meidoTicks = 0;
        tsunamiTicks = 0;
        shimaCastTicks = 0; shimaDomainTicks = 0; shimaPullTicks = 0; shimaSilenceTicks = 0;
        surgeActive = false; surgeTicks = 0; airHopsUsed = 0; fallImmuneTicks = 0;
    }

    @Override
    public void copyFrom(IGuraData o) {
        this.hasFruit = o.hasFruit();
        this.seismicPressure = o.getSeismicPressure();
        this.combatIdleTicks = o.getCombatIdleTicks();
        this.cdM1 = o.getCdM1(); this.cdZ = o.getCdZ(); this.cdX = o.getCdX();
        this.cdC = o.getCdC(); this.cdG = o.getCdG(); this.cdV = o.getCdV();
        this.cdR = o.getCdR(); this.cdF = o.getCdF();
        this.m1Combo = o.getM1Combo(); this.m1ResetTicks = o.getM1ResetTicks();
        this.chargingSkill = o.getChargingSkill(); this.chargeTicks = o.getChargeTicks();
        this.gekishinTicks = o.getGekishinTicks();
        this.gekishinX = o.getGekishinX(); this.gekishinY = o.getGekishinY(); this.gekishinZ = o.getGekishinZ();
        this.kabutoPhase = o.getKabutoPhase(); this.kabutoTicks = o.getKabutoTicks(); this.kabutoTargetId = o.getKabutoTargetId();
        this.meidoPhase = o.getMeidoPhase(); this.meidoTicks = o.getMeidoTicks();
        this.tsunamiTicks = o.getTsunamiTicks();
        this.tsunamiX = o.getTsunamiX(); this.tsunamiY = o.getTsunamiY(); this.tsunamiZ = o.getTsunamiZ();
        this.tsunamiRightX = o.getTsunamiRightX(); this.tsunamiRightZ = o.getTsunamiRightZ();
        this.shimaCastTicks = o.getShimaCastTicks(); this.shimaDomainTicks = o.getShimaDomainTicks();
        this.shimaPullTicks = o.getShimaPullTicks(); this.shimaSilenceTicks = o.getShimaSilenceTicks();
        this.shimaX = o.getShimaX(); this.shimaY = o.getShimaY(); this.shimaZ = o.getShimaZ();
        this.surgeActive = o.isSurgeActive(); this.surgeTicks = o.getSurgeTicks();
        this.airHopsUsed = o.getAirHopsUsed(); this.fallImmuneTicks = o.getFallImmuneTicks();
    }

    @Override
    public void saveNBT(CompoundTag tag) {
        tag.putBoolean("GuraHasFruit", hasFruit);
        tag.putFloat("GuraPressure", seismicPressure);
        tag.putInt("GuraCdZ", cdZ); tag.putInt("GuraCdX", cdX); tag.putInt("GuraCdC", cdC);
        tag.putInt("GuraCdG", cdG); tag.putInt("GuraCdV", cdV); tag.putInt("GuraCdR", cdR);
        tag.putInt("GuraCdF", cdF);
    }

    @Override
    public void loadNBT(CompoundTag tag) {
        hasFruit = tag.getBoolean("GuraHasFruit");
        seismicPressure = tag.getFloat("GuraPressure");
        cdZ = tag.getInt("GuraCdZ"); cdX = tag.getInt("GuraCdX"); cdC = tag.getInt("GuraCdC");
        cdG = tag.getInt("GuraCdG"); cdV = tag.getInt("GuraCdV"); cdR = tag.getInt("GuraCdR");
        cdF = tag.getInt("GuraCdF");
    }
}
