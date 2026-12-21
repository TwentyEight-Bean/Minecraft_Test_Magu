package com.gurafruit.skill;

import com.magufruit.config.MaguConfig;
import com.magufruit.skill.VolcanicTerrainDestroyer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * He thong pha huy dia chat rieng cho Gura Gura no Mi:
 *  - Luon don sach 100% co, hoa, bui ram, tuyet mong de VFX mat dat phang muot.
 *  - Khi destruction != OFF: duc ho/ranh dut gay lom chom tu nhien bang da vo dia chat
 *    (Cobblestone, Cobbled Deepslate, Cracked Stone/Deepslate Bricks, Gravel, Coarse Dirt, Basalt).
 *  - San phang dau truong [R] Shima Yurashi thanh mat phang da vo dut gay rong lon.
 *  - Quet sach co/la/hang rao cho [V] Dual Tsunami ma TUYET DOI KHONG do nuoc vinh vien gay lag map.
 */
public final class TectonicTerrainDestroyer {
    private TectonicTerrainDestroyer() {}

    public static void carveSeismicCrater(ServerLevel sl, Vec3 center, double radius, double maxDepth) {
        VolcanicTerrainDestroyer.clearFoliageInRadius(sl, center, radius + 2.2);
        if (!MaguConfig.isMapDestructionEnabled()) return;

        double mult = Mth.clamp(MaguConfig.getEffectiveDestructionMultiplier(), 0.25, 2.2);
        radius = Mth.clamp(radius * mult, 1.5, 24.0);
        maxDepth = Mth.clamp(maxDepth * mult, 0.6, 6.0);

        RandomSource rand = sl.random;
        int rInt = Mth.ceil(radius + 1.5);
        int cx = Mth.floor(center.x);
        int cy = Mth.floor(center.y);
        int cz = Mth.floor(center.z);

        for (int dx = -rInt; dx <= rInt; dx++) {
            for (int dz = -rInt; dz <= rInt; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                double ang = Math.atan2(dz, dx);
                // Ria dut gay lom chom kieu chan dong dia chat (khong tron vo cam)
                double jagged = 1.0 + 0.18 * Math.sin(ang * 6.0 + cx * 0.2) + 0.10 * Math.cos(ang * 11.0);
                double norm = dist / (radius * jagged);
                if (norm > 1.05) continue;

                BlockPos topSolid = findSolidSurfaceNear(sl, cx + dx, cy, cz + dz);
                if (topSolid == null) continue;

                for (int up = 1; up <= 4; up++) {
                    BlockPos ab = topSolid.above(up);
                    BlockState ast = sl.getBlockState(ab);
                    if (VolcanicTerrainDestroyer.isSoftFoliage(ast) || ast.is(BlockTags.LEAVES)) {
                        sl.setBlock(ab, Blocks.AIR.defaultBlockState(), 3);
                    }
                }

                // Do sau lom chom + them khe nut tut sau 1-2 block ngau nhien
                double noise = hashNoise(cx + dx, cz + dz);
                double rawDepth = (1.0 - norm * norm) * maxDepth + (noise - 0.45) * 1.5;
                int carveSteps = norm < 0.88 ? Math.max(0, (int) Math.round(rawDepth)) : 0;
                // Khe nut hep tut sau them 1 block doc theo duong dut gay
                if (norm < 0.78 && Math.abs(Math.sin(ang * 4.0 + noise * 1.4)) < 0.14) {
                    carveSteps += 1;
                }

                BlockPos floorPos = topSolid;
                for (int d = 0; d < carveSteps; d++) {
                    BlockPos p = topSolid.below(d);
                    BlockState st = sl.getBlockState(p);
                    if (VolcanicTerrainDestroyer.isProtectedBlock(sl, p, st)) break;
                    sl.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                    floorPos = p.below();
                }

                BlockState floorSt = sl.getBlockState(floorPos);
                if (!VolcanicTerrainDestroyer.isProtectedBlock(sl, floorPos, floorSt) && floorSt.getFluidState().isEmpty()) {
                    sl.setBlock(floorPos, pickSeismicRemnantBlock(floorPos.getX(), floorPos.getZ(), norm, rand), 3);
                }
            }
        }
    }

    /**
     * Xe ranh dut gay dai doc theo huong tan cong ([Z] Hold Kaishin, [G] Tenchi Meido, [M1] Bisento Finisher).
     */
    public static void carveSeismicTrench(ServerLevel sl, Vec3 start, Vec3 horizDir, double length, double halfWidth, double depth) {
        Vec3 dir = new Vec3(horizDir.x, 0, horizDir.z);
        if (dir.lengthSqr() < 1e-5) dir = new Vec3(0, 0, 1);
        dir = dir.normalize();

        int steps = Math.max(2, (int) Math.ceil(length / 2.2));
        for (int i = 1; i <= steps; i++) {
            double frac = i / (double) steps;
            Vec3 p = start.add(dir.scale(frac * length));
            carveSeismicCrater(sl, p, halfWidth * (0.85 + 0.30 * Math.sin(frac * Math.PI)), depth);
        }
    }

    /**
     * SAN BANG TOAN BO DAU TRUONG [R] SHIMA YURASHI (Pha 2):
     * Don sach cay coi, go dat, co, hoa, block nho cao tren mat san chan Caster thanh 1 mat phang
     * da vo dut gay hung vi (Cobbled Deepslate, Cracked Deepslate Bricks, Cobblestone, Basalt, Gravel).
     */
    public static void flattenTectonicArena(ServerLevel sl, Vec3 center, double radius) {
        VolcanicTerrainDestroyer.clearFoliageInRadius(sl, center, radius + 3.0);
        if (!MaguConfig.isMapDestructionEnabled()) return;

        double mult = Mth.clamp(MaguConfig.getEffectiveDestructionMultiplier(), 0.4, 1.5);
        radius = Mth.clamp(radius * mult, 10.0, 28.0);

        RandomSource rand = sl.random;
        int rInt = Mth.ceil(radius + 1.0);
        int cx = Mth.floor(center.x);
        int baseY = Mth.floor(center.y) - 1;
        int cz = Mth.floor(center.z);
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();

        for (int dx = -rInt; dx <= rInt; dx++) {
            for (int dz = -rInt; dz <= rInt; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                double ang = Math.atan2(dz, dx);
                double norm = dist / (radius * (1.0 + 0.06 * Math.sin(ang * 8.0)));
                if (norm > 1.02) continue;

                int wx = cx + dx;
                int wz = cz + dz;

                // 1) Don sach moi block phia tren mat san (baseY + 1 -> baseY + 20)
                for (int y = baseY + 1; y <= baseY + 20; y++) {
                    mp.set(wx, y, wz);
                    BlockState st = sl.getBlockState(mp);
                    if (!st.isAir() && !VolcanicTerrainDestroyer.isProtectedBlock(sl, mp, st)) {
                        sl.setBlock(mp, Blocks.AIR.defaultBlockState(), 3);
                    }
                }

                // 2) Lap day ho trung / nuoc ben duoi (baseY - 4 -> baseY - 1)
                for (int y = baseY - 4; y < baseY; y++) {
                    mp.set(wx, y, wz);
                    BlockState st = sl.getBlockState(mp);
                    if ((!st.blocksMotion() || !st.getFluidState().isEmpty()) && !VolcanicTerrainDestroyer.isProtectedBlock(sl, mp, st)) {
                        sl.setBlock(mp, Blocks.COBBLED_DEEPSLATE.defaultBlockState(), 3);
                    }
                }

                // 3) Bien 100% mat san thanh nen da dut gay rung dong
                mp.set(wx, baseY, wz);
                BlockState floorSt = sl.getBlockState(mp);
                if (!VolcanicTerrainDestroyer.isProtectedBlock(sl, mp, floorSt)) {
                    sl.setBlock(mp, pickArenaTectonicBlock(wx, wz, norm, rand), 3);
                }
            }
        }
    }


    /**
     * BIEN DANG DIA TANG THAT CHO ULTIMATE [R] SHIMA YURASHI — TILTING THE WORLD (Chuan Marineford!):
     *  - Khong san bang phang! Chia doi vung ban kinh ~24 block doc theo truc nhin cua Caster:
     *     + NUA BEN TRAI: DAY TROI CAO LEN 3-6 BLOCK thanh cac bac vach da vo go ghe + ban manh da!
     *     + NUA BEN PHAI: DANH SUP SAU XUONG 3-5 BLOCK thanh khe vuc dut gay lom chom!
     *  - Don sach 100% co/hoa, bao ve tuyet doi Bedrock/Portal va ruong/TileEntity theo Config.
     */
    public static void tiltTectonicWorld(ServerLevel sl, Vec3 center, Vec3 lookHoriz, double radius) {
        VolcanicTerrainDestroyer.clearFoliageInRadius(sl, center, radius + 3.0);
        if (!MaguConfig.isMapDestructionEnabled()) return;

        double mult = Mth.clamp(MaguConfig.getEffectiveDestructionMultiplier(), 0.45, 1.45);
        radius = Mth.clamp(radius * mult, 10.0, 26.0);

        Vec3 fwd = new Vec3(lookHoriz.x, 0, lookHoriz.z);
        if (fwd.lengthSqr() < 1e-5) fwd = new Vec3(0, 0, 1);
        fwd = fwd.normalize();
        // right = fwd x up -> sideDot < 0 la BEN TRAI (nang cao), sideDot > 0 la BEN PHAI (sup sau)!
        Vec3 right = new Vec3(-fwd.z, 0, fwd.x);

        RandomSource rand = sl.random;
        int rInt = Mth.ceil(radius + 1.0);
        int cx = Mth.floor(center.x);
        int cy = Mth.floor(center.y);
        int cz = Mth.floor(center.z);

        for (int dx = -rInt; dx <= rInt; dx++) {
            for (int dz = -rInt; dz <= rInt; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                double norm = dist / radius;
                if (norm > 1.02) continue;

                // Khoang cach co dau theo truc phai: am = Ben Trai (nang), duong = Ben Phai (sup)
                double sideCoord = dx * right.x + dz * right.z;
                double falloff = Math.max(0.0, 1.0 - norm * norm);
                double jagged = (hashNoise(cx + dx, cz + dz) - 0.5) * 1.6;

                BlockPos topSolid = findSolidSurfaceNear(sl, cx + dx, cy, cz + dz);
                if (topSolid == null) continue;

                // Don co/hoa/la tren dinh
                for (int up = 1; up <= 5; up++) {
                    BlockPos ab = topSolid.above(up);
                    BlockState ast = sl.getBlockState(ab);
                    if (VolcanicTerrainDestroyer.isSoftFoliage(ast) || ast.is(BlockTags.LEAVES)) {
                        sl.setBlock(ab, Blocks.AIR.defaultBlockState(), 3);
                    }
                }

                // Khong thay doi truc 1.2 block ngay giua chan Caster de khong ket chan
                if (Math.abs(sideCoord) < 1.35) {
                    if (!VolcanicTerrainDestroyer.isProtectedBlock(sl, topSolid, sl.getBlockState(topSolid))) {
                        sl.setBlock(topSolid, Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState(), 3);
                    }
                    continue;
                }

                if (sideCoord < 0) {
                    // --- NUA BEN TRAI: DAY TROI CAO LEN 3..6 BLOCK thanh bac vach da vo go ghe! ---
                    double leftFrac = Math.min(1.0, Math.abs(sideCoord) / (radius * 0.65));
                    int raise = Math.max(1, (int) Math.round((2.6 + leftFrac * 3.4) * falloff + jagged));
                    raise = Math.min(6, raise);
                    for (int h = 1; h <= raise; h++) {
                        BlockPos upPos = topSolid.above(h);
                        BlockState cur = sl.getBlockState(upPos);
                        if (!VolcanicTerrainDestroyer.isProtectedBlock(sl, upPos, cur)) {
                            BlockState st = (h == raise)
                                    ? pickArenaTectonicBlock(upPos.getX(), upPos.getZ(), norm, rand)
                                    : (rand.nextBoolean() ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : Blocks.BASALT.defaultBlockState());
                            sl.setBlock(upPos, st, 3);
                        }
                    }
                } else {
                    // --- NUA BEN PHAI: DANH SUP SAU XUONG 3..5 BLOCK thanh khe vuc dut gay! ---
                    double rightFrac = Math.min(1.0, sideCoord / (radius * 0.65));
                    int drop = Math.max(1, (int) Math.round((2.4 + rightFrac * 2.8) * falloff + jagged));
                    drop = Math.min(5, drop);
                    BlockPos floorPos = topSolid;
                    for (int d = 0; d < drop; d++) {
                        BlockPos dp = topSolid.below(d);
                        BlockState st = sl.getBlockState(dp);
                        if (VolcanicTerrainDestroyer.isProtectedBlock(sl, dp, st)) break;
                        sl.setBlock(dp, Blocks.AIR.defaultBlockState(), 3);
                        floorPos = dp.below();
                    }
                    BlockState fs = sl.getBlockState(floorPos);
                    if (!VolcanicTerrainDestroyer.isProtectedBlock(sl, floorPos, fs) && fs.getFluidState().isEmpty()) {
                        sl.setBlock(floorPos, pickSeismicRemnantBlock(floorPos.getX(), floorPos.getZ(), norm, rand), 3);
                    }
                }
            }
        }
    }

    /**
     * Quet sach co, hoa, la cay, hang rao va bao mon lop dat mong cho [V] Dual Tsunami
     * (tuyet doi KHONG dat block nuoc nguon vinh vien gay ngap map!).
     */
    public static void sweepTsunamiPath(ServerLevel sl, Vec3 center, double halfWidth) {
        VolcanicTerrainDestroyer.clearFoliageInRadius(sl, center, halfWidth + 1.5);
        if (!MaguConfig.isMapDestructionEnabled()) return;

        int r = Mth.ceil(halfWidth);
        int cx = Mth.floor(center.x);
        int cy = Mth.floor(center.y);
        int cz = Mth.floor(center.z);
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > halfWidth * halfWidth) continue;
                for (int dy = 0; dy <= 8; dy++) {
                    mp.set(cx + dx, cy + dy, cz + dz);
                    BlockState st = sl.getBlockState(mp);
                    if (st.isAir() || VolcanicTerrainDestroyer.isProtectedBlock(sl, mp, st)) continue;
                    if (VolcanicTerrainDestroyer.isSoftFoliage(st)
                            || st.is(BlockTags.LEAVES)
                            || st.is(BlockTags.FENCES)
                            || st.is(BlockTags.WALLS)) {
                        sl.setBlock(mp, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
                // Bao mon nhe 1 lop co/cat thanh gravel/coarse_dirt uot
                BlockPos ground = findSolidSurfaceNear(sl, cx + dx, cy, cz + dz);
                if (ground != null && sl.random.nextFloat() < 0.25F) {
                    BlockState gs = sl.getBlockState(ground);
                    if (!VolcanicTerrainDestroyer.isProtectedBlock(sl, ground, gs)
                            && (gs.is(Blocks.GRASS_BLOCK) || gs.is(Blocks.DIRT) || gs.is(Blocks.SAND))) {
                        sl.setBlock(ground, sl.random.nextBoolean() ? Blocks.GRAVEL.defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState(), 3);
                    }
                }
            }
        }
    }

    private static BlockState pickSeismicRemnantBlock(int x, int z, double normDist, RandomSource rand) {
        float r = rand.nextFloat();
        if (r < 0.24F) return Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        if (r < 0.44F) return Blocks.COBBLESTONE.defaultBlockState();
        if (r < 0.60F) return Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
        if (r < 0.74F) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        if (r < 0.87F) return Blocks.GRAVEL.defaultBlockState();
        return normDist > 0.7 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.BASALT.defaultBlockState();
    }

    private static BlockState pickArenaTectonicBlock(int x, int z, double normDist, RandomSource rand) {
        double vein = Math.sin(x * 0.32 + z * 0.25) * Math.cos(x * 0.22 - z * 0.36);
        float r = rand.nextFloat();
        if (vein > 0.42 && r < 0.75F) return Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
        if (r < 0.32F) return Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        if (r < 0.56F) return Blocks.COBBLESTONE.defaultBlockState();
        if (r < 0.74F) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        if (r < 0.88F) return Blocks.BASALT.defaultBlockState();
        return normDist > 0.8 ? Blocks.GRAVEL.defaultBlockState() : Blocks.DEEPSLATE.defaultBlockState();
    }

    private static BlockPos findSolidSurfaceNear(ServerLevel sl, int x, int approxY, int z) {
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        for (int y = approxY + 5; y >= approxY - 6; y--) {
            mp.set(x, y, z);
            BlockState st = sl.getBlockState(mp);
            if (st.blocksMotion() && !st.is(BlockTags.LEAVES)) {
                BlockState ab = sl.getBlockState(mp.above());
                if (!ab.blocksMotion() || ab.is(BlockTags.LEAVES)) {
                    return mp.immutable();
                }
            }
        }
        return null;
    }

    private static double hashNoise(int x, int z) {
        int n = x * 374761393 + z * 668265263;
        n = (n ^ (n >> 13)) * 1274126177;
        return ((n ^ (n >> 16)) & 0x7FFFFFFF) / (double) 0x7FFFFFFF;
    }
}
