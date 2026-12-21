package com.gurafruit.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Dai Dao Thanh Long Yen Nguyet — Murakumogiri (1 trong 12 Cuc Pham Dai Bao Kiem).
 * Vat pham 3D cam tay that dai ~2.6 block; khi nguoi so huu Gura Gura cam tren tay,
 * luoi dao boc mang chan dong trang-xanh va chuyen M1 & [G] sang bo chieu Dai Dao Chan Dong!
 */
public class MurakumogiriItem extends SwordItem {
    public MurakumogiriItem() {
        super(Tiers.NETHERITE, 5, -2.5F, new Item.Properties()
                .stacksTo(1)
                .rarity(Rarity.EPIC)
                .fireResistant());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("1 trong 12 Cuc Pham Dai Bao Kiem — Vu khi cua Tu Hoang Rau Trang")
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Khi so huu Gura Gura no Mi: boc mang chan dong & cuong hoa [M1], [G]")
                .withStyle(ChatFormatting.AQUA));
    }
}
