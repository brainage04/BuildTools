package com.brainage04.buildtools.client.wand;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.jetbrains.annotations.NotNull;

/** Recognises and creates the BuildTools wand item. */
public enum WandUtil {
    ;

    private static final String WAND_TAG = "buildtools_wand";
    private static final CompoundTag WAND_DATA = new CompoundTag();

    static {
        WAND_DATA.putBoolean(WAND_TAG, true);
    }

    /** Items that act as the wand while wand mode is on. */
    private static boolean isModeItem(final @NotNull Item item) {
        return item == Items.BREEZE_ROD;
    }

    /**
     * Whether the stack acts as the wand: a stack made by {@link #createWand()}, or an empty hand
     * or a breeze rod while wand mode is on.
     */
    public static boolean isWand(final @NotNull ItemStack stack, final boolean wandMode) {
        if (wandMode && (stack.isEmpty() || isModeItem(stack.getItem()))) {
            return true;
        }
        if (stack.isEmpty()) {
            return false;
        }
        final CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.matchedBy(WAND_DATA);
    }

    public static @NotNull ItemStack createWand() {
        final ItemStack stack = new ItemStack(Items.BREEZE_ROD);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(WAND_DATA.copy()));
        stack.set(DataComponents.ITEM_NAME, Component.literal("BuildTools Wand"));
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return stack;
    }
}
