package com.gurafruit.capability;

import net.minecraft.nbt.CompoundTag;

public class GuraData implements IGuraData {
    private boolean hasFruit = false;
    private int activeFractureCount = 0;

    private int fState = F_IDLE;
    private int fStateTicks = 0;
    private double fTargetX, fTargetY, fTargetZ;

    private int cdM1, cdZ, cdX, cdC, cdG, cdV, cdR, cdF, cdCounter;
    private int m1Combo, m1ResetTicks, m1AnimTicks;

    private boolean chargingZ;
    private int zChargeTicks, kaishinTicks;
    private int zCrackTicks, zCrackMaxTicks;
    private float zCrackRatio;
    private boolean zCrackOvercharged;
    private double zCrackX, zCrackY, zCrackZ, zCrackDirX, zCrackDirY, zCrackDirZ;

    private int ruptureAnimMode, ruptureAnimTicks;

    private int clampPhase, clampTicks;
    private int clampLeftId = -1, clampRightId = -1;
    private double clampX, clampY, clampZ, clampRightX, clampRightZ;

    private int meidoPhase, meidoTicks;
    private double meidoX, meidoY, meidoZ, meidoDirX, meidoDirZ;

    private int tsunamiTicks;
    private double tsunamiX, tsunamiY, tsunamiZ, tsunamiRightX, tsunamiRightZ;
    private boolean tsunamiHakiEmpowered;

    private int shimaPhase, shimaTicks;
    private double shimaX, shimaY, shimaZ, shimaDirX, shimaDirZ;

    private int fallImmuneTicks;

    @Override public boolean hasFruit() { return hasFruit; }
    @Override public void setHasFruit(boolean v) { this.hasFruit = v; }

    @Override public int getActiveFractureCount() { return activeFractureCount; }
    @Override public void setActiveFractureCount(int count) { this.activeFractureCount = Math.max(0, Math.min(5, count)); }

    @Override public int getFState() { return fState; }
    @Override public void setFState(int state) { this.fState = state; }
    @Override public int getFStateTicks() { return fStateTicks; }
    @Override public void setFStateTicks(int ticks) { this.fStateTicks = Math.max(0, ticks); }
    @Override public double getFTargetX() { return fTargetX; }
    @Override public double getFTargetY() { return fTargetY; }
    @Override public double getFTargetZ() { return fTargetZ; }
    @Override public void setFTarget(double x, double y, double z) { this.fTargetX = x; this.fTargetY = y; this.fTargetZ = z; }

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
    @Override public int getCdCounter() { return cdCounter; }
    @Override public void setCdCounter(int t) { this.cdCounter = Math.max(0, t); }

    @Override public int getM1Combo() { return m1Combo; }
    @Override public void setM1Combo(int step) { this.m1Combo = step; }
    @Override public int getM1ResetTicks() { return m1ResetTicks; }
    @Override public void setM1ResetTicks(int t) { this.m1ResetTicks = Math.max(0, t); }
    @Override public int getM1AnimTicks() { return m1AnimTicks; }
    @Override public void setM1AnimTicks(int t) { this.m1AnimTicks = Math.max(0, t); }

    @Override public boolean isChargingZ() { return chargingZ; }
    @Override public void setChargingZ(boolean v) { this.chargingZ = v; }
    @Override public int getZChargeTicks() { return zChargeTicks; }
    @Override public void setZChargeTicks(int t) { this.zChargeTicks = Math.max(0, t); }
    @Override public int getKaishinTicks() { return kaishinTicks; }
    @Override public void setKaishinTicks(int t) { this.kaishinTicks = Math.max(0, t); }
    @Override public int getZCrackTicks() { return zCrackTicks; }
    @Override public void setZCrackTicks(int t) { this.zCrackTicks = Math.max(0, t); }
    @Override public int getZCrackMaxTicks() { return zCrackMaxTicks; }
    @Override public void setZCrackMaxTicks(int t) { this.zCrackMaxTicks = Math.max(1, t); }
    @Override public float getZCrackRatio() { return zCrackRatio; }
    @Override public void setZCrackRatio(float r) { this.zCrackRatio = r; }
    @Override public boolean isZCrackOvercharged() { return zCrackOvercharged; }
    @Override public void setZCrackOvercharged(boolean b) { this.zCrackOvercharged = b; }
    @Override public double getZCrackX() { return zCrackX; }
    @Override public double getZCrackY() { return zCrackY; }
    @Override public double getZCrackZ() { return zCrackZ; }
    @Override public double getZCrackDirX() { return zCrackDirX; }
    @Override public double getZCrackDirY() { return zCrackDirY; }
    @Override public double getZCrackDirZ() { return zCrackDirZ; }
    @Override public void setZCrackOrigin(double x, double y, double z, double dx, double dy, double dz) {
        this.zCrackX = x; this.zCrackY = y; this.zCrackZ = z;
        this.zCrackDirX = dx; this.zCrackDirY = dy; this.zCrackDirZ = dz;
    }

    @Override public int getRuptureAnimMode() { return ruptureAnimMode; }
    @Override public void setRuptureAnimMode(int mode) { this.ruptureAnimMode = mode; }
    @Override public int getRuptureAnimTicks() { return ruptureAnimTicks; }
    @Override public void setRuptureAnimTicks(int t) { this.ruptureAnimTicks = Math.max(0, t); }

    @Override public int getClampPhase() { return clampPhase; }
    @Override public void setClampPhase(int p) { this.clampPhase = p; }
    @Override public int getClampTicks() { return clampTicks; }
    @Override public void setClampTicks(int t) { this.clampTicks = Math.max(0, t); }
    @Override public int getClampLeftId() { return clampLeftId; }
    @Override public void setClampLeftId(int id) { this.clampLeftId = id; }
    @Override public int getClampRightId() { return clampRightId; }
    @Override public void setClampRightId(int id) { this.clampRightId = id; }
    @Override public double getClampX() { return clampX; }
    @Override public double getClampY() { return clampY; }
    @Override public double getClampZ() { return clampZ; }
    @Override public double getClampRightX() { return clampRightX; }
    @Override public double getClampRightZ() { return clampRightZ; }
    @Override public void setClampCenter(double x, double y, double z, double rx, double rz) {
        this.clampX = x; this.clampY = y; this.clampZ = z;
        this.clampRightX = rx; this.clampRightZ = rz;
    }

    @Override public int getMeidoPhase() { return meidoPhase; }
    @Override public void setMeidoPhase(int p) { this.meidoPhase = p; }
    @Override public int getMeidoTicks() { return meidoTicks; }
    @Override public void setMeidoTicks(int t) { this.meidoTicks = Math.max(0, t); }
    @Override public double getMeidoX() { return meidoX; }
    @Override public double getMeidoY() { return meidoY; }
    @Override public double getMeidoZ() { return meidoZ; }
    @Override public double getMeidoDirX() { return meidoDirX; }
    @Override public double getMeidoDirZ() { return meidoDirZ; }
    @Override public void setMeidoOrigin(double x, double y, double z, double dx, double dz) {
        this.meidoX = x; this.meidoY = y; this.meidoZ = z;
        this.meidoDirX = dx; this.meidoDirZ = dz;
    }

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
    @Override public boolean isTsunamiHakiEmpowered() { return tsunamiHakiEmpowered; }
    @Override public void setTsunamiHakiEmpowered(boolean v) { this.tsunamiHakiEmpowered = v; }

    @Override public int getShimaPhase() { return shimaPhase; }
    @Override public void setShimaPhase(int p) { this.shimaPhase = p; }
    @Override public int getShimaTicks() { return shimaTicks; }
    @Override public void setShimaTicks(int t) { this.shimaTicks = Math.max(0, t); }
    @Override public double getShimaX() { return shimaX; }
    @Override public double getShimaY() { return shimaY; }
    @Override public double getShimaZ() { return shimaZ; }
    @Override public double getShimaDirX() { return shimaDirX; }
    @Override public double getShimaDirZ() { return shimaDirZ; }
    @Override public void setShimaOrigin(double x, double y, double z, double dx, double dz) {
        this.shimaX = x; this.shimaY = y; this.shimaZ = z;
        this.shimaDirX = dx; this.shimaDirZ = dz;
    }

    @Override public int getFallImmuneTicks() { return fallImmuneTicks; }
    @Override public void setFallImmuneTicks(int t) { this.fallImmuneTicks = Math.max(0, t); }

    @Override
    public void resetAllCooldowns() {
        cdM1 = 0; cdZ = 0; cdX = 0; cdC = 0; cdG = 0; cdV = 0; cdR = 0; cdF = 0; cdCounter = 0;
    }

    @Override
    public void resetTransientStates() {
        activeFractureCount = 0;
        fState = F_IDLE;
        fStateTicks = 0;
        m1AnimTicks = 0;
        chargingZ = false; zChargeTicks = 0; kaishinTicks = 0;
        zCrackTicks = 0; zCrackMaxTicks = 28;
        ruptureAnimMode = 0; ruptureAnimTicks = 0;
        clampPhase = 0; clampTicks = 0; clampLeftId = -1; clampRightId = -1;
        meidoPhase = 0; meidoTicks = 0;
        tsunamiTicks = 0; tsunamiHakiEmpowered = false;
        shimaPhase = 0; shimaTicks = 0;
        fallImmuneTicks = 0;
    }

    @Override
    public void copyFrom(IGuraData o) {
        this.hasFruit = o.hasFruit();
        this.activeFractureCount = o.getActiveFractureCount();
        this.fState = o.getFState();
        this.fStateTicks = o.getFStateTicks();
        this.fTargetX = o.getFTargetX(); this.fTargetY = o.getFTargetY(); this.fTargetZ = o.getFTargetZ();
        this.cdM1 = o.getCdM1(); this.cdZ = o.getCdZ(); this.cdX = o.getCdX();
        this.cdC = o.getCdC(); this.cdG = o.getCdG(); this.cdV = o.getCdV();
        this.cdR = o.getCdR(); this.cdF = o.getCdF(); this.cdCounter = o.getCdCounter();
        this.m1Combo = o.getM1Combo(); this.m1ResetTicks = o.getM1ResetTicks(); this.m1AnimTicks = o.getM1AnimTicks();
        this.chargingZ = o.isChargingZ(); this.zChargeTicks = o.getZChargeTicks(); this.kaishinTicks = o.getKaishinTicks();
        this.zCrackTicks = o.getZCrackTicks(); this.zCrackMaxTicks = o.getZCrackMaxTicks();
        this.zCrackRatio = o.getZCrackRatio(); this.zCrackOvercharged = o.isZCrackOvercharged();
        this.zCrackX = o.getZCrackX(); this.zCrackY = o.getZCrackY(); this.zCrackZ = o.getZCrackZ();
        this.zCrackDirX = o.getZCrackDirX(); this.zCrackDirY = o.getZCrackDirY(); this.zCrackDirZ = o.getZCrackDirZ();
        this.ruptureAnimMode = o.getRuptureAnimMode(); this.ruptureAnimTicks = o.getRuptureAnimTicks();
        this.clampPhase = o.getClampPhase(); this.clampTicks = o.getClampTicks();
        this.clampLeftId = o.getClampLeftId(); this.clampRightId = o.getClampRightId();
        this.clampX = o.getClampX(); this.clampY = o.getClampY(); this.clampZ = o.getClampZ();
        this.clampRightX = o.getClampRightX(); this.clampRightZ = o.getClampRightZ();
        this.meidoPhase = o.getMeidoPhase(); this.meidoTicks = o.getMeidoTicks();
        this.meidoX = o.getMeidoX(); this.meidoY = o.getMeidoY(); this.meidoZ = o.getMeidoZ();
        this.meidoDirX = o.getMeidoDirX(); this.meidoDirZ = o.getMeidoDirZ();
        this.tsunamiTicks = o.getTsunamiTicks();
        this.tsunamiX = o.getTsunamiX(); this.tsunamiY = o.getTsunamiY(); this.tsunamiZ = o.getTsunamiZ();
        this.tsunamiRightX = o.getTsunamiRightX(); this.tsunamiRightZ = o.getTsunamiRightZ();
        this.tsunamiHakiEmpowered = o.isTsunamiHakiEmpowered();
        this.shimaPhase = o.getShimaPhase(); this.shimaTicks = o.getShimaTicks();
        this.shimaX = o.getShimaX(); this.shimaY = o.getShimaY(); this.shimaZ = o.getShimaZ();
        this.shimaDirX = o.getShimaDirX(); this.shimaDirZ = o.getShimaDirZ();
        this.fallImmuneTicks = o.getFallImmuneTicks();
    }

    @Override
    public void saveNBT(CompoundTag tag) {
        tag.putBoolean("GuraHasFruit", hasFruit);
        tag.putInt("GuraCdZ", cdZ); tag.putInt("GuraCdX", cdX); tag.putInt("GuraCdC", cdC);
        tag.putInt("GuraCdG", cdG); tag.putInt("GuraCdV", cdV); tag.putInt("GuraCdR", cdR);
        tag.putInt("GuraCdF", cdF);
    }

    @Override
    public void loadNBT(CompoundTag tag) {
        hasFruit = tag.getBoolean("GuraHasFruit");
        cdZ = tag.getInt("GuraCdZ"); cdX = tag.getInt("GuraCdX"); cdC = tag.getInt("GuraCdC");
        cdG = tag.getInt("GuraCdG"); cdV = tag.getInt("GuraCdV"); cdR = tag.getInt("GuraCdR");
        cdF = tag.getInt("GuraCdF");
    }
}
