package dev.flagmap.mod;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

public final class FlagMapMod {
    public static final String ID = "flagmap";
    public static Block FLAG_BLOCK;

    public static Identifier id(String path) { return Identifier.of(ID, path); }

    public static void registerContent() {
        FLAG_BLOCK = Registry.register(Registries.BLOCK, id("flag"), new FlagBlock(AbstractBlock.Settings.create()
            .strength(0.5f, 3600000f).noCollision().solid().nonOpaque().dropsNothing()
            .sounds(BlockSoundGroup.WOOD).pistonBehavior(PistonBehavior.BLOCK)));
    }
}
