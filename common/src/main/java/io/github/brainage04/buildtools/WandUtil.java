package io.github.brainage04.buildtools;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

/** Recognises and creates the BuildTools wand item. */
public final class WandUtil {
    private static final CompoundTag WAND_DATA = new CompoundTag();

    static {
        WAND_DATA.putBoolean("buildtools_wand", true);
    }

    private WandUtil() {}

    /**
     * Whether the stack acts as the wand: a stack made by {@link #createWand()}, or an empty hand
     * or a breeze rod while wand mode is on.
     */
    public static boolean isWand(final ItemStack stack, final boolean wandMode) {
        if (wandMode && (stack.isEmpty() || stack.is(Items.BREEZE_ROD))) {
            return true;
        }
        final CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.matchedBy(WAND_DATA);
    }

    public static ItemStack createWand() {
        final ItemStack stack = new ItemStack(Items.BREEZE_ROD);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(WAND_DATA));
        stack.set(DataComponents.ITEM_NAME, Component.literal("BuildTools Wand"));
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return stack;
    }
}
