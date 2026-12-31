package dev.flagmap.mod;

import net.minecraft.block.Block;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DyedColorComponent;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;

public class FlagItem extends BlockItem {
    public FlagItem(Block block, Settings settings) { super(block, settings); }

    public static int colorOf(ItemStack stack) {
        DyedColorComponent dyed = stack.get(DataComponentTypes.DYED_COLOR);
        return dyed == null ? 0xF9FFFE : dyed.rgb() & 0xFFFFFF;
    }
}
