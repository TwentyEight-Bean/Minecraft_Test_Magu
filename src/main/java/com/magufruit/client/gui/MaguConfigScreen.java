package com.magufruit.client.gui;

import com.magufruit.config.MaguConfig;
import com.magufruit.network.MaguNetwork;
import com.magufruit.network.OpenConfigGuiS2C;
import com.magufruit.network.QuickFruitActionC2S;
import com.magufruit.network.UpdateMaguConfigC2S;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Bang Dieu Khien Thong Nhat cho ca Magu Magu no Mi & Gura Gura no Mi (mo bang [K], /magu menu, /gura gui, /fruit menu):
 *  - Tab 1 (Chien Dau & Map): Dame, Hoi chieu, Cap pha Map (OFF/LIGHT/NORMAL/BRUTAL), Scale pha Block, Bao ve Ruong, Camera Shake %.
 *  - Tab 2 (Hieu Ung & Test): Tich Nhiet/Ap Suat, Hien So Dame 3D, Lua That (Magu) + 6 nut Test Nhanh (Give Magu/Gura/Murakumogiri/100%/Clear).
 */
public class MaguConfigScreen extends Screen {
    private float damageMult;
    private float cooldownMult;
    private float heatGainMult;
    private int destructionLevel;
    private float destructionScale;
    private boolean protectTileEntities;
    private int cameraShakePercent;
    private boolean realFire;
    private boolean showDamageNumbers;
    private final boolean canEdit;

    private int activeTab = 0; // 0 = Chien Dau & Map, 1 = Hieu Ung & Test Nhanh

    private int panelLeft;
    private int panelTop;
    private static final int PANEL_W = 336;
    private static final int PANEL_H = 248;

    public MaguConfigScreen(OpenConfigGuiS2C init) {
        super(Component.literal("Yonko Fruits — Control Panel"));
        this.damageMult = init.damageMultiplier;
        this.cooldownMult = init.cooldownMultiplier;
        this.heatGainMult = init.heatGainMultiplier;
        this.destructionLevel = init.destructionLevel;
        this.destructionScale = init.destructionScale;
        this.protectTileEntities = init.protectTileEntities;
        this.cameraShakePercent = init.cameraShakePercent;
        this.realFire = init.realFire;
        this.showDamageNumbers = init.showDamageNumbers;
        this.canEdit = init.canEdit;
    }

    @Override
    protected void init() {
        this.clearWidgets();
        this.panelLeft = (this.width - PANEL_W) / 2;
        this.panelTop = (this.height - PANEL_H) / 2;

        // Tab Switcher Buttons
        int tabY = panelTop + 28;
        Button tab0 = Button.builder(Component.literal(activeTab == 0 ? "[1] Chien Dau & Map" : "1. Chien Dau & Map"), b -> {
            activeTab = 0;
            this.init();
        }).bounds(panelLeft + 12, tabY, 152, 18).build();
        Button tab1 = Button.builder(Component.literal(activeTab == 1 ? "[2] Hieu Ung & Test Nhanh" : "2. Hieu Ung & Test Nhanh"), b -> {
            activeTab = 1;
            this.init();
        }).bounds(panelLeft + 172, tabY, 152, 18).build();
        this.addRenderableWidget(tab0);
        this.addRenderableWidget(tab1);

        int ctrlX = panelLeft + 196;
        int row0 = panelTop + 54;
        int gap = 24;

        if (activeTab == 0) {
            // Row 0: Damage Multiplier (0.25x - 5.00x)
            addStepper(ctrlX, row0,
                    () -> damageMult = round2(Mth.clamp(damageMult - 0.25F, 0.25F, 5.0F)),
                    () -> damageMult = round2(Mth.clamp(damageMult + 0.25F, 0.25F, 5.0F)), true);

            // Row 1: Cooldown Multiplier (0.10x - 3.00x)
            addStepper(ctrlX, row0 + gap,
                    () -> cooldownMult = round2(Mth.clamp(cooldownMult - 0.10F, 0.10F, 3.0F)),
                    () -> cooldownMult = round2(Mth.clamp(cooldownMult + 0.10F, 0.10F, 3.0F)), true);

            // Row 2: Map Destruction 4 Levels (OFF / LIGHT / NORMAL / BRUTAL)
            Button destLvlBtn = Button.builder(Component.literal(MaguConfig.destructionLevelName(destructionLevel)), b -> {
                destructionLevel = (destructionLevel + 1) % 4;
                this.init();
            }).bounds(ctrlX, row0 + gap * 2, 126, 18).build();
            destLvlBtn.active = canEdit;
            this.addRenderableWidget(destLvlBtn);

            // Row 3: Destruction Scale (0.25x - 2.00x)
            addStepper(ctrlX, row0 + gap * 3,
                    () -> destructionScale = round2(Mth.clamp(destructionScale - 0.25F, 0.25F, 2.0F)),
                    () -> destructionScale = round2(Mth.clamp(destructionScale + 0.25F, 0.25F, 2.0F)),
                    destructionLevel > MaguConfig.DEST_OFF);

            // Row 4: Protect TileEntities (Chests / Furnaces / Bedrock)
            Button protBtn = Button.builder(toggleText(protectTileEntities), b -> {
                protectTileEntities = !protectTileEntities;
                this.init();
            }).bounds(ctrlX, row0 + gap * 4, 126, 18).build();
            protBtn.active = canEdit;
            this.addRenderableWidget(protBtn);

            // Row 5: Camera Shake & Tilt (0% - 100%)
            addStepper(ctrlX, row0 + gap * 5,
                    () -> cameraShakePercent = Mth.clamp(cameraShakePercent - 10, 0, 100),
                    () -> cameraShakePercent = Mth.clamp(cameraShakePercent + 10, 0, 100), true);
        } else {
            // Row 0: Heat & Seismic Pressure Gain (0.50x - 4.00x)
            addStepper(ctrlX, row0,
                    () -> heatGainMult = round2(Mth.clamp(heatGainMult - 0.25F, 0.50F, 4.0F)),
                    () -> heatGainMult = round2(Mth.clamp(heatGainMult + 0.25F, 0.50F, 4.0F)), true);

            // Row 1: Show 3D Damage Pop-ups
            Button dmgBtn = Button.builder(toggleText(showDamageNumbers), b -> {
                showDamageNumbers = !showDamageNumbers;
                this.init();
            }).bounds(ctrlX, row0 + gap, 126, 18).build();
            dmgBtn.active = canEdit;
            this.addRenderableWidget(dmgBtn);

            // Row 2: Real Fire (Magu)
            Button fireBtn = Button.builder(toggleText(realFire), b -> {
                realFire = !realFire;
                this.init();
            }).bounds(ctrlX, row0 + gap * 2, 126, 18).build();
            fireBtn.active = canEdit;
            this.addRenderableWidget(fireBtn);

            // Quick Test Actions (2 rows x 3 buttons)
            int qy1 = row0 + gap * 3 + 10;
            int qy2 = qy1 + 23;
            int bw = 100;
            addQuickBtn(panelLeft + 14, qy1, bw, "Lay Magu Magu", QuickFruitActionC2S.ACT_GIVE_MAGU);
            addQuickBtn(panelLeft + 118, qy1, bw, "100% Core Heat", QuickFruitActionC2S.ACT_FULL_HEAT);
            addQuickBtn(panelLeft + 222, qy1, bw, "Go Trai (Clear)", QuickFruitActionC2S.ACT_CLEAR_ALL);

            addQuickBtn(panelLeft + 14, qy2, bw, "Lay Gura + Dao", QuickFruitActionC2S.ACT_GIVE_GURA);
            addQuickBtn(panelLeft + 118, qy2, bw, "Reset CD Gura", QuickFruitActionC2S.ACT_RESET_GURA_CD);
            addQuickBtn(panelLeft + 222, qy2, bw, "Murakumogiri", QuickFruitActionC2S.ACT_GIVE_MURAKUMOGIRI);
        }

        // Bottom Bar: Reset | Save & Apply | Close
        int btnY = panelTop + PANEL_H - 28;
        Button resetBtn = Button.builder(Component.literal("Mac Dinh"), b -> {
            damageMult = 1.0F;
            cooldownMult = 1.0F;
            heatGainMult = 1.0F;
            destructionLevel = MaguConfig.DEST_NORMAL;
            destructionScale = 1.0F;
            protectTileEntities = true;
            cameraShakePercent = 100;
            realFire = true;
            showDamageNumbers = true;
            this.init();
        }).bounds(panelLeft + 14, btnY, 86, 20).build();
        resetBtn.active = canEdit;
        this.addRenderableWidget(resetBtn);

        Button saveBtn = Button.builder(Component.literal("Luu & Ap Dung"), b -> {
            MaguNetwork.sendToServer(new UpdateMaguConfigC2S(
                    damageMult, cooldownMult, heatGainMult,
                    destructionLevel, destructionScale, protectTileEntities,
                    cameraShakePercent, realFire, showDamageNumbers
            ));
            this.onClose();
        }).bounds(panelLeft + 110, btnY, 126, 20).build();
        saveBtn.active = canEdit;
        this.addRenderableWidget(saveBtn);

        Button closeBtn = Button.builder(Component.literal("Dong"), b -> this.onClose())
                .bounds(panelLeft + 246, btnY, 76, 20).build();
        this.addRenderableWidget(closeBtn);
    }

    private void addStepper(int x, int y, Runnable onDec, Runnable onInc, boolean enabled) {
        Button dec = Button.builder(Component.literal("-"), b -> onDec.run()).bounds(x, y, 22, 18).build();
        Button inc = Button.builder(Component.literal("+"), b -> onInc.run()).bounds(x + 104, y, 22, 18).build();
        dec.active = canEdit && enabled;
        inc.active = canEdit && enabled;
        this.addRenderableWidget(dec);
        this.addRenderableWidget(inc);
    }

    private void addQuickBtn(int x, int y, int w, String label, int actionId) {
        Button b = Button.builder(Component.literal(label), btn -> {
            MaguNetwork.sendToServer(new QuickFruitActionC2S(actionId));
            this.onClose();
        }).bounds(x, y, w, 19).build();
        b.active = canEdit;
        this.addRenderableWidget(b);
    }

    private static Component toggleText(boolean on) {
        return Component.literal(on ? "BAT (ON)" : "TAT (OFF)");
    }

    private static float round2(float v) {
        return Math.round(v * 100.0F) / 100.0F;
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(gg);

        int l = panelLeft, t = panelTop, r = l + PANEL_W, b = t + PANEL_H;

        // Dark Glass Yonko frame (dual gradient trim: Magu crimson-orange -> Gura ice-cyan!)
        gg.fillGradient(l - 2, t - 2, r + 2, b + 2, 0xEEFF4500, 0xEE56D8FF);
        gg.fill(l, t, r, b, 0xF0101218);

        // Header
        gg.fill(l, t, r, t + 23, 0xFF1A1E28);
        gg.fillGradient(l, t + 22, r, t + 24, 0xFFFF5500, 0xFF63E6FF);
        gg.drawCenteredString(this.font, "BANG DIEU KHIEN — MAGU MAGU & GURA GURA", l + PANEL_W / 2, t + 7, 0xFFFFFFFF);

        int labelX = l + 16;
        int barX = l + 221;
        int barW = 76;
        int row0 = t + 54;
        int gap = 24;

        if (activeTab == 0) {
            drawMetricRow(gg, labelX, row0, barX, barW, "Sat thuong (Dame):",
                    String.format("%.2fx", damageMult), (damageMult - 0.25F) / 4.75F, 0xFFFF4500);
            drawMetricRow(gg, labelX, row0 + gap, barX, barW, "Hoi chieu (Cooldown):",
                    String.format("%.2fx", cooldownMult), (cooldownMult - 0.10F) / 2.90F, 0xFFFFAA00);
            gg.drawString(this.font, "Muc Pha Map (Destruction):", labelX, row0 + gap * 2 + 5, 0xFFF0F4F8, true);
            drawMetricRow(gg, labelX, row0 + gap * 3, barX, barW, "Do Pha Block (Scale):",
                    destructionLevel > 0 ? String.format("%.2fx", destructionScale) : "OFF",
                    destructionLevel > 0 ? (destructionScale - 0.25F) / 1.75F : 0F,
                    destructionLevel > 0 ? 0xFF42C8FF : 0xFF444850);
            gg.drawString(this.font, "Bao ve Ruong (TileEntity):", labelX, row0 + gap * 4 + 5, 0xFFF0F4F8, true);
            drawMetricRow(gg, labelX, row0 + gap * 5, barX, barW, "Rung & Nghieng Camera:",
                    cameraShakePercent + "%", cameraShakePercent / 100.0F, 0xFF63E6FF);
        } else {
            drawMetricRow(gg, labelX, row0, barX, barW, "Tich Heat / Ap Suat:",
                    String.format("%.2fx", heatGainMult), (heatGainMult - 0.50F) / 3.50F, 0xFFFF7A22);
            gg.drawString(this.font, "Hien thi So Dame 3D:", labelX, row0 + gap + 5, 0xFFF0F4F8, true);
            gg.drawString(this.font, "Dat Lua That (Magu):", labelX, row0 + gap * 2 + 5, 0xFFF0F4F8, true);
            gg.drawString(this.font, "Chon Trai & Test Nhanh (OP / Singleplayer):", labelX, row0 + gap * 3 - 1, 0xFF8FD8FF, true);
        }

        if (!canEdit) {
            gg.drawCenteredString(this.font, "Chi Admin / OP moi co quyen chinh sua tren Server!",
                    l + PANEL_W / 2, b - 41, 0xFFFF6666);
        } else {
            gg.drawCenteredString(this.font, "Phim [K] | /magu menu | /gura gui | /fruit menu",
                    l + PANEL_W / 2, b - 41, 0xFF9EB0C0);
        }

        super.render(gg, mouseX, mouseY, partialTick);
    }

    private void drawMetricRow(GuiGraphics gg, int labelX, int y, int barX, int barW,
                               String label, String valueText, float ratio, int barColor) {
        gg.drawString(this.font, label, labelX, y + 5, 0xFFF0F4F8, true);
        gg.fill(barX, y + 1, barX + barW, y + 17, 0xCC1E222B);
        int fillW = (int) (barW * Mth.clamp(ratio, 0.0F, 1.0F));
        if (fillW > 0) gg.fill(barX, y + 1, barX + fillW, y + 17, barColor);
        gg.drawCenteredString(this.font, valueText, barX + barW / 2, y + 5, 0xFFFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
