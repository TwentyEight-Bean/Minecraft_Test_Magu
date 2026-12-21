package com.magufruit.client.gui;

import com.magufruit.network.MaguNetwork;
import com.magufruit.network.OpenConfigGuiS2C;
import com.magufruit.network.UpdateMaguConfigC2S;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Bang Dieu Khien Magu Magu no Mi trong game (mo bang phim [K] hoac lenh /magu menu):
 *  - Chinh Sat thuong (Dame), Hoi chieu (Cooldown), Tich Nhiet Loi (Core Heat),
 *    Bat/Tat Pha Map, Do pha Block, Lua chay that & Hien thi So Dame.
 */
public class MaguConfigScreen extends Screen {
    private float damageMult;
    private float cooldownMult;
    private float heatGainMult;
    private boolean mapDestruction;
    private float destructionScale;
    private boolean realFire;
    private boolean showDamageNumbers;
    private final boolean canEdit;

    private Button mapDestBtn;
    private Button realFireBtn;
    private Button damageNumBtn;
    private Button destMinusBtn;
    private Button destPlusBtn;

    private int panelLeft;
    private int panelTop;
    private static final int PANEL_W = 314;
    private static final int PANEL_H = 252;

    public MaguConfigScreen(OpenConfigGuiS2C init) {
        super(Component.literal("Magu Magu no Mi — Control Panel"));
        this.damageMult = init.damageMultiplier;
        this.cooldownMult = init.cooldownMultiplier;
        this.heatGainMult = init.heatGainMultiplier;
        this.mapDestruction = init.mapDestruction;
        this.destructionScale = init.destructionScale;
        this.realFire = init.realFire;
        this.showDamageNumbers = init.showDamageNumbers;
        this.canEdit = init.canEdit;
    }

    @Override
    protected void init() {
        this.panelLeft = (this.width - PANEL_W) / 2;
        this.panelTop = (this.height - PANEL_H) / 2;

        int ctrlX = panelLeft + 182;
        int row0 = panelTop + 34;
        int gap = 25;

        // Row 0: Damage Multiplier (0.25x -> 5.00x)
        addStepper(ctrlX, row0, () -> damageMult = round2(Mth.clamp(damageMult - 0.25F, 0.25F, 5.0F)),
                () -> damageMult = round2(Mth.clamp(damageMult + 0.25F, 0.25F, 5.0F)));

        // Row 1: Cooldown Multiplier (0.10x -> 2.00x)
        addStepper(ctrlX, row0 + gap, () -> cooldownMult = round2(Mth.clamp(cooldownMult - 0.10F, 0.10F, 2.0F)),
                () -> cooldownMult = round2(Mth.clamp(cooldownMult + 0.10F, 0.10F, 2.0F)));

        // Row 2: Core Heat Gain Multiplier (0.50x -> 4.00x)
        addStepper(ctrlX, row0 + gap * 2, () -> heatGainMult = round2(Mth.clamp(heatGainMult - 0.25F, 0.50F, 4.0F)),
                () -> heatGainMult = round2(Mth.clamp(heatGainMult + 0.25F, 0.50F, 4.0F)));

        // Row 3: Map Destruction Toggle
        mapDestBtn = Button.builder(toggleText(mapDestruction), b -> {
            mapDestruction = !mapDestruction;
            refreshToggleLabels();
        }).bounds(ctrlX, row0 + gap * 3, 118, 18).build();
        mapDestBtn.active = canEdit;
        this.addRenderableWidget(mapDestBtn);

        // Row 4: Destruction Scale (0.25x -> 2.00x)
        destMinusBtn = Button.builder(Component.literal("-"), b ->
                destructionScale = round2(Mth.clamp(destructionScale - 0.25F, 0.25F, 2.0F)))
                .bounds(ctrlX, row0 + gap * 4, 22, 18).build();
        destPlusBtn = Button.builder(Component.literal("+"), b ->
                destructionScale = round2(Mth.clamp(destructionScale + 0.25F, 0.25F, 2.0F)))
                .bounds(ctrlX + 96, row0 + gap * 4, 22, 18).build();
        this.addRenderableWidget(destMinusBtn);
        this.addRenderableWidget(destPlusBtn);

        // Row 5: Real Fire Toggle
        realFireBtn = Button.builder(toggleText(realFire), b -> {
            realFire = !realFire;
            refreshToggleLabels();
        }).bounds(ctrlX, row0 + gap * 5, 118, 18).build();
        realFireBtn.active = canEdit;
        this.addRenderableWidget(realFireBtn);

        // Row 6: Show Damage Numbers Toggle
        damageNumBtn = Button.builder(toggleText(showDamageNumbers), b -> {
            showDamageNumbers = !showDamageNumbers;
            refreshToggleLabels();
        }).bounds(ctrlX, row0 + gap * 6, 118, 18).build();
        damageNumBtn.active = canEdit;
        this.addRenderableWidget(damageNumBtn);

        // Bottom Buttons: Reset | Save & Apply | Close
        int btnY = panelTop + PANEL_H - 30;
        Button resetBtn = Button.builder(Component.literal("Mac Dinh"), b -> {
            damageMult = 1.0F;
            cooldownMult = 1.0F;
            heatGainMult = 1.0F;
            mapDestruction = true;
            destructionScale = 1.0F;
            realFire = true;
            showDamageNumbers = true;
            refreshToggleLabels();
        }).bounds(panelLeft + 14, btnY, 84, 20).build();
        resetBtn.active = canEdit;
        this.addRenderableWidget(resetBtn);

        Button saveBtn = Button.builder(Component.literal("Luu & Ap Dung"), b -> {
            MaguNetwork.sendToServer(new UpdateMaguConfigC2S(
                    damageMult, cooldownMult, heatGainMult, mapDestruction, destructionScale, realFire, showDamageNumbers
            ));
            this.onClose();
        }).bounds(panelLeft + 106, btnY, 114, 20).build();
        saveBtn.active = canEdit;
        this.addRenderableWidget(saveBtn);

        Button closeBtn = Button.builder(Component.literal("Dong"), b -> this.onClose())
                .bounds(panelLeft + 228, btnY, 72, 20).build();
        this.addRenderableWidget(closeBtn);

        refreshToggleLabels();
    }

    private void addStepper(int x, int y, Runnable onDec, Runnable onInc) {
        Button dec = Button.builder(Component.literal("-"), b -> onDec.run()).bounds(x, y, 22, 18).build();
        Button inc = Button.builder(Component.literal("+"), b -> onInc.run()).bounds(x + 96, y, 22, 18).build();
        dec.active = canEdit;
        inc.active = canEdit;
        this.addRenderableWidget(dec);
        this.addRenderableWidget(inc);
    }

    private void refreshToggleLabels() {
        if (mapDestBtn != null) mapDestBtn.setMessage(toggleText(mapDestruction));
        if (realFireBtn != null) realFireBtn.setMessage(toggleText(realFire));
        if (damageNumBtn != null) damageNumBtn.setMessage(toggleText(showDamageNumbers));
        if (destMinusBtn != null) destMinusBtn.active = canEdit && mapDestruction;
        if (destPlusBtn != null) destPlusBtn.active = canEdit && mapDestruction;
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

        int l = panelLeft;
        int t = panelTop;
        int r = l + PANEL_W;
        int b = t + PANEL_H;

        gg.fill(l - 2, t - 2, r + 2, b + 2, 0xEEFF4500);
        gg.fill(l, t, r, b, 0xEE140A09);

        gg.fill(l, t, r, t + 24, 0xFF2A0D09);
        gg.fill(l, t + 23, r, t + 25, 0xFFFF6D00);
        gg.drawCenteredString(this.font, "BANG DIEU KHIEN — MAGU MAGU NO MI", l + PANEL_W / 2, t + 8, 0xFFFFE5A0);

        int labelX = l + 16;
        int barX = l + 207;
        int barW = 68;
        int row0 = t + 34;
        int gap = 25;

        drawMetricRow(gg, labelX, row0, barX, barW, "Sat thuong (Dame):",
                String.format("%.2fx", damageMult), (damageMult - 0.25F) / 4.75F, 0xFFFF4500);

        drawMetricRow(gg, labelX, row0 + gap, barX, barW, "Hoi chieu (Cooldown):",
                String.format("%.2fx", cooldownMult), (cooldownMult - 0.10F) / 1.90F, 0xFFFFAA00);

        drawMetricRow(gg, labelX, row0 + gap * 2, barX, barW, "Tich Nhiet Loi (Heat):",
                String.format("%.2fx", heatGainMult), (heatGainMult - 0.50F) / 3.50F, 0xFFFF7A22);

        gg.drawString(this.font, "Pha huy Map (Terrain):", labelX, row0 + gap * 3 + 5, 0xFFF2E8DF, true);

        drawMetricRow(gg, labelX, row0 + gap * 4, barX, barW, "Do pha Block (Scale):",
                mapDestruction ? String.format("%.2fx", destructionScale) : "OFF",
                mapDestruction ? (destructionScale - 0.25F) / 1.75F : 0.0F,
                mapDestruction ? 0xFFFF5E1A : 0xFF555555);

        gg.drawString(this.font, "Dat lua that (Real Fire):", labelX, row0 + gap * 5 + 5, 0xFFF2E8DF, true);
        gg.drawString(this.font, "Hien thi Dame (Pop-up):", labelX, row0 + gap * 6 + 5, 0xFFF2E8DF, true);

        if (!canEdit) {
            gg.drawCenteredString(this.font, "Chi Admin / OP moi co quyen luu tren Server!",
                    l + PANEL_W / 2, b - 44, 0xFFFF6666);
        } else {
            gg.drawCenteredString(this.font, "Phim tat: [K] hoac /magu menu | Luu tu dong vao Config",
                    l + PANEL_W / 2, b - 44, 0xFFB8A39A);
        }

        super.render(gg, mouseX, mouseY, partialTick);
    }

    private void drawMetricRow(GuiGraphics gg, int labelX, int y, int barX, int barW,
                               String label, String valueText, float ratio, int barColor) {
        gg.drawString(this.font, label, labelX, y + 5, 0xFFF2E8DF, true);
        gg.fill(barX, y + 1, barX + barW, y + 17, 0xCC241412);
        int fillW = (int) (barW * Mth.clamp(ratio, 0.0F, 1.0F));
        if (fillW > 0) {
            gg.fill(barX, y + 1, barX + fillW, y + 17, barColor);
        }
        gg.drawCenteredString(this.font, valueText, barX + barW / 2, y + 5, 0xFFFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
