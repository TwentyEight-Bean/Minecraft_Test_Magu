package com.magufruit.skill;

import com.magufruit.config.MaguConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * He thong pha huy dia hinh kieu tan du nui lua (Blackstone, Basalt, Magma Block, Cobblestone,
 * Coarse Dirt, Stone, tui Lava nho & Lua chay rai rac) + tu dong thieu rui co/hoa de VFX luon phang dep.
 */
public final class VolcanicTerrainDestroyer {
    private VolcanicTerrainDestroyer() {}

    /**
     * Kiem tra block co phai co/hoa/tuyet/bui ram khong dac can thieu rui de VFX phang dep khong bi de len.
     */
    public static boolean isSoftFoliage(BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty()) return false;
        if (state.is(BlockTags.FLOWERS) || state.is(BlockTags.SMALL_FLOWERS)
                || state.is(BlockTags.TALL_FLOWERS) || state.is(BlockTags.REPLACEABLE_BY_TREES)
                || state.is(BlockTags.CROPS) || state.is(BlockTags.SAPLINGS)
                || state.is(Blocks.GRASS) || state.is(Blocks.TALL_GRASS)
                || state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN)
                || state.is(Blocks.DEAD_BUSH) || state.is(Blocks.SNOW)
                || state.is(Blocks.VINE) || state.is(Blocks.GLOW_LICHEN)) {
            return true;
        }
        return !state.blocksMotion() && state.canBeReplaced();
    }

    /**
     * Bao ve cac block khong the pha (Bedrock, Portal, Command Block, ruong/BlockEntity).
     */
    public static boolean isProtectedBlock(ServerLevel sl, BlockPos pos, BlockState state) {
        if (state.isAir()) return true;
        if (state.is(Blocks.BEDROCK) || state.is(Blocks.BARRIER)
                || state.is(Blocks.END_PORTAL_FRAME) || state.is(Blocks.END_PORTAL)
                || state.is(Blocks.NETHER_PORTAL) || state.is(Blocks.COMMAND_BLOCK)
                || state.is(Blocks.CHAIN_COMMAND_BLOCK) || state.is(Blocks.REPEATING_COMMAND_BLOCK)
                || state.is(Blocks.REINFORCED_DEEPSLATE)) {
            return true;
        }
        if (state.getDestroySpeed(sl, pos) < 0.0F) return true;
        return MaguConfig.PROTECT_TILE_ENTITIES.get() && sl.getBlockEntity(pos) != null;
    }

    /**
     * Thieu rui sach se co, hoa, bui ram, tuyet mong trong ban kinh radius de vung dung nham & VFX
     * nam phang muot tren mat dat that (luon chay du mapDestruction bat hay tat).
     */
    public static void clearFoliageInRadius(ServerLevel sl, Vec3 center, double radius) {
        int r = Mth.ceil(radius);
        int cx = Mth.floor(center.x);
        int cy = Mth.floor(center.y);
        int cz = Mth.floor(center.z);
        double rSq = radius * radius;
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > rSq) continue;
                for (int dy = -2; dy <= 3; dy++) {
                    mp.set(cx + dx, cy + dy, cz + dz);
                    BlockState st = sl.getBlockState(mp);
                    if (isSoftFoliage(st)) {
                        sl.setBlock(mp, Blocks.AIR.defaultBlockState(), 3);
                        if (sl.random.nextFloat() < 0.18F) {
                            sl.sendParticles(ParticleTypes.SMOKE, mp.getX() + 0.5, mp.getY() + 0.3, mp.getZ() + 0.5, 1, 0.1, 0.1, 0.1, 0.01);
                        }
                    }
                }
            }
        }
    }

    /**
     * Pha dia hinh thanh ho no nui lua gho ghe tan khoc (lo cho, chay xem, ven Magma Block,
     * Blackstone, Basalt, Cobblestone, Coarse Dirt, tui Lava nho & Lua chay rai rac).
     */
    public static void carveVolcanicCrater(ServerLevel sl, Vec3 center, double radius, double maxDepth,
                                           float fireChance, float lavaPocketChance) {
        clearFoliageInRadius(sl, center, radius + 2.0);
        if (!MaguConfig.isMapDestructionEnabled()) return;
        double scale = Mth.clamp(MaguConfig.getEffectiveDestructionMultiplier(), 0.25, 2.2);
        radius = Mth.clamp(radius * scale, 1.5, 24.0);
        maxDepth = Mth.clamp(maxDepth * scale, 0.5, 6.0);

        RandomSource rand = sl.random;
        int rInt = Mth.ceil(radius + 1.5);
        int cx = Mth.floor(center.x);
        int cy = Mth.floor(center.y);
        int cz = Mth.floor(center.z);
        boolean allowFire = MaguConfig.REAL_FIRE.get();

        for (int dx = -rInt; dx <= rInt; dx++) {
            for (int dz = -rInt; dz <= rInt; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                // Ria meo tu nhien de khong bi tron vo cam
                double rimJitter = 1.0 + 0.16 * Math.sin(Math.atan2(dz, dx) * 5.0 + cx * 0.2)
                        + 0.10 * Math.cos((cx + dx) * 0.55 + (cz + dz) * 0.45);
                double norm = dist / (radius * rimJitter);
                if (norm > 1.05) continue;

                // Tim mat dat solid cao nhat o cot (cx+dx, cz+dz) gan cy
                BlockPos topSolid = findSolidSurfaceNear(sl, cx + dx, cy, cz + dz);
                if (topSolid == null) continue;

                // Don la cay & go o phia tren mat dat neu bi nuot trong vu no
                for (int up = 1; up <= 4; up++) {
                    BlockPos above = topSolid.above(up);
                    BlockState ast = sl.getBlockState(above);
                    if (isSoftFoliage(ast) || ast.is(BlockTags.LEAVES)) {
                        sl.setBlock(above, Blocks.AIR.defaultBlockState(), 3);
                    }
                }

                // Do sau khoet go ghe lo cho (1 -> maxDepth block) tao cam giac tan pha ghe ron
                double roughness = (hashNoise(cx + dx, cz + dz) - 0.5) * 1.45;
                double rawDepth = (1.0 - norm * norm) * maxDepth + roughness;
                int carveSteps = norm < 0.88 ? Math.max(0, (int) Math.round(rawDepth)) : 0;

                BlockPos floorPos = topSolid;
                for (int d = 0; d < carveSteps; d++) {
                    BlockPos p = topSolid.below(d);
                    BlockState st = sl.getBlockState(p);
                    if (isProtectedBlock(sl, p, st)) break;
                    sl.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                    floorPos = p.below();
                }

                // Chuyen hoa lop mat dat lo thien thanh hon hop tan du nui lua giong anh tham khao
                BlockState floorState = sl.getBlockState(floorPos);
                if (!isProtectedBlock(sl, floorPos, floorState) && floorState.getFluidState().isEmpty()) {
                    BlockState scorched = pickVolcanicScorchedBlock(floorPos.getX(), floorPos.getZ(), norm, rand);
                    sl.setBlock(floorPos, scorched, 3);

                    // Doi khi bien 1 so lo sau ben trong thanh tui dung nham that (bao quanh boi block dac de khong tran loan)
                    if (norm < 0.65 && carveSteps >= 1 && lavaPocketChance > 0 && rand.nextFloat() < lavaPocketChance) {
                        if (hasSolidSides(sl, floorPos)) {
                            sl.setBlock(floorPos, Blocks.LAVA.defaultBlockState(), 3);
                        }
                    } else if (allowFire && rand.nextFloat() < fireChance * (1.15F - (float) norm * 0.55F)) {
                        BlockPos firePos = floorPos.above();
                        if (sl.getBlockState(firePos).isAir()) {
                            sl.setBlock(firePos, Blocks.FIRE.defaultBlockState(), 3);
                        }
                    }
                }

                // Doi khi chay xem them 1 lop nua ngay duoi de vach ho nhin tu nhien
                if (carveSteps >= 1) {
                    BlockPos wallCheck = floorPos.below();
                    BlockState wst = sl.getBlockState(wallCheck);
                    if (!isProtectedBlock(sl, wallCheck, wst) && rand.nextFloat() < 0.45F) {
                        sl.setBlock(wallCheck, rand.nextBoolean() ? Blocks.BLACKSTONE.defaultBlockState() : Blocks.BASALT.defaultBlockState(), 3);
                    }
                }
            }
        }
    }


    /**
     * SAN BANG TOAN BO DIA HINH THANH 1 MAT PHANG NUI LUA CHO ULTIMATE [R] PUNK HAZARD:
     *  - Don sach moi block phia tren mat phang baseY (doi nui, cay coi, go, la, co, hoa, da nho) len den +20 block.
     *  - Lap day cac lo trũng duoi baseY (xuong -4 block) bang da bazan/blackstone de tao dau truong phang tuyet doi.
     *  - Chuyen hoa 100% mat san baseY thanh hon hop block nhung nham (Magma Block, Blackstone, Basalt,
     *    Deepslate, Cobblestone, Obsidian, tui Lava nho & lua chay rai rac) — khong con mot o co/dat thuong nao!
     */
    public static void flattenVolcanicArena(ServerLevel sl, Vec3 center, double radius) {
        clearFoliageInRadius(sl, center, radius + 2.5);
        if (!MaguConfig.isMapDestructionEnabled()) return;
        double scale = Mth.clamp(MaguConfig.getEffectiveDestructionMultiplier(), 0.35, 1.6);
        radius = Mth.clamp(radius * scale, 10.0, 30.0);

        RandomSource rand = sl.random;
        int rInt = Mth.ceil(radius + 1.0);
        int cx = Mth.floor(center.x);
        int baseY = Mth.floor(center.y) - 1; // Mat san dung ngay duoi chan Caster
        int cz = Mth.floor(center.z);
        boolean allowFire = MaguConfig.REAL_FIRE.get();
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();

        for (int dx = -rInt; dx <= rInt; dx++) {
            for (int dz = -rInt; dz <= rInt; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                double rimJitter = 1.0 + 0.06 * Math.sin(Math.atan2(dz, dx) * 7.0 + cx * 0.15);
                double norm = dist / (radius * rimJitter);
                if (norm > 1.02) continue;

                int wx = cx + dx;
                int wz = cz + dz;

                // 1) Don sach toan bo block phia tren mat san (baseY + 1 -> baseY + 20) thanh AIR
                for (int y = baseY + 1; y <= baseY + 20; y++) {
                    mp.set(wx, y, wz);
                    BlockState st = sl.getBlockState(mp);
                    if (!st.isAir() && !isProtectedBlock(sl, mp, st)) {
                        sl.setBlock(mp, Blocks.AIR.defaultBlockState(), 3);
                    }
                }

                // 2) Lap day cac cho trung/nuoc ben duoi baseY (baseY - 4 -> baseY - 1) thanh nen da nui lua vung chac
                for (int y = baseY - 4; y < baseY; y++) {
                    mp.set(wx, y, wz);
                    BlockState st = sl.getBlockState(mp);
                    if ((!st.blocksMotion() || !st.getFluidState().isEmpty()) && !isProtectedBlock(sl, mp, st)) {
                        sl.setBlock(mp, (y == baseY - 1) ? Blocks.BLACKSTONE.defaultBlockState() : Blocks.BASALT.defaultBlockState(), 3);
                    }
                }

                // 3) Bien 100% mat san baseY thanh block nhung nham + da nui lua chay xem (tuyet doi khong con co/dat)
                mp.set(wx, baseY, wz);
                BlockState floorSt = sl.getBlockState(mp);
                if (!isProtectedBlock(sl, mp, floorSt)) {
                    BlockState arenaBlock = pickFlatArenaVolcanicBlock(wx, wz, norm, rand);
                    sl.setBlock(mp, arenaBlock, 3);

                    // Mot so tui dung nham nho o vung ben trong (an toan nho nen ben duoi da duoc lap dac)
                    if (norm < 0.80 && rand.nextFloat() < 0.045F && hasSolidSides(sl, mp)) {
                        sl.setBlock(mp, Blocks.LAVA.defaultBlockState(), 3);
                    } else if (allowFire && rand.nextFloat() < 0.16F) {
                        BlockPos firePos = mp.above();
                        if (sl.getBlockState(firePos).isAir()) {
                            sl.setBlock(firePos, Blocks.FIRE.defaultBlockState(), 3);
                        }
                    }
                }
            }
        }
    }

    /**
     * Chon block cho mat san phang Punk Hazard: 100% nhung nham & da nui lua uy luc (khong co dat/co).
     */
    private static BlockState pickFlatArenaVolcanicBlock(int x, int z, double normDist, RandomSource rand) {
        double vein = Math.sin(x * 0.34 + z * 0.28) * Math.cos(x * 0.24 - z * 0.38);
        float roll = rand.nextFloat();

        // Duong mach dung nham chay noi bat khap dau truong
        if (vein > 0.32 && roll < 0.80F) {
            return Blocks.MAGMA_BLOCK.defaultBlockState();
        }
        if (roll < 0.28F) return Blocks.MAGMA_BLOCK.defaultBlockState();
        if (roll < 0.54F) return Blocks.BLACKSTONE.defaultBlockState();
        if (roll < 0.72F) return Blocks.BASALT.defaultBlockState();
        if (roll < 0.84F) return Blocks.DEEPSLATE.defaultBlockState();
        if (roll < 0.94F) return Blocks.COBBLESTONE.defaultBlockState();
        return normDist > 0.85 ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.STONE.defaultBlockState();
    }

    /**
     * Phien ban nhe hon cho vet chay doc duong (duong nut [X], ranh keo [C], luot sat dat [F], Finisher [M1]).
     */
    public static void scorchVolcanicPatch(ServerLevel sl, Vec3 center, double radius, double maxDepth, float fireChance) {
        carveVolcanicCrater(sl, center, radius, maxDepth, fireChance, 0.025F);
    }

    /**
     * Chon block tan du nui lua theo bang mau tham khao:
     *  - Ven Magma Block phat sang noi thanh cum
     *  - Blackstone & Basalt & Deepslate toi tham
     *  - Cobblestone / Stone / Gravel vo vun
     *  - Coarse Dirt / Dirt chay nau sam
     */
    private static BlockState pickVolcanicScorchedBlock(int x, int z, double normDist, RandomSource rand) {
        double vein = Math.sin(x * 0.42 + z * 0.31) * Math.cos(x * 0.27 - z * 0.48);
        float roll = rand.nextFloat();

        // Cum mach Magma Block ruc sang tap trung theo duong nut
        if (vein > 0.36 && roll < 0.72F) {
            return Blocks.MAGMA_BLOCK.defaultBlockState();
        }
        if (roll < 0.20F) return Blocks.MAGMA_BLOCK.defaultBlockState();
        if (roll < 0.42F) return Blocks.BLACKSTONE.defaultBlockState();
        if (roll < 0.56F) return Blocks.BASALT.defaultBlockState();
        if (roll < 0.68F) return Blocks.COBBLESTONE.defaultBlockState();
        if (roll < 0.77F) return Blocks.STONE.defaultBlockState();
        if (roll < 0.85F) return Blocks.GRAVEL.defaultBlockState();
        if (roll < 0.94F) return Blocks.COARSE_DIRT.defaultBlockState();
        return normDist > 0.75 ? Blocks.DIRT.defaultBlockState() : Blocks.DEEPSLATE.defaultBlockState();
    }

    private static BlockPos findSolidSurfaceNear(ServerLevel sl, int x, int approxY, int z) {
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        // Quet tu tren xuong duoi quanh approxY
        for (int y = approxY + 5; y >= approxY - 6; y--) {
            mp.set(x, y, z);
            BlockState st = sl.getBlockState(mp);
            if (st.blocksMotion() && !st.is(BlockTags.LEAVES)) {
                BlockState above = sl.getBlockState(mp.above());
                if (!above.blocksMotion() || above.is(BlockTags.LEAVES)) {
                    return mp.immutable();
                }
            }
        }
        return null;
    }

    private static boolean hasSolidSides(ServerLevel sl, BlockPos pos) {
        return sl.getBlockState(pos.north()).blocksMotion()
                && sl.getBlockState(pos.south()).blocksMotion()
                && sl.getBlockState(pos.east()).blocksMotion()
                && sl.getBlockState(pos.west()).blocksMotion()
                && sl.getBlockState(pos.below()).blocksMotion();
    }

    private static double hashNoise(int x, int z) {
        int n = x * 374761393 + z * 668265263;
        n = (n ^ (n >> 13)) * 1274126177;
        return ((n ^ (n >> 16)) & 0x7FFFFFFF) / (double) 0x7FFFFFFF;
    }
}
