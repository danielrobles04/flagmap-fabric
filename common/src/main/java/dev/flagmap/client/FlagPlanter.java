package dev.flagmap.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.Hand;

/** Hold the key to plant a flag: Steve swings his arm while the bar fills. */
public final class FlagPlanter {
    private FlagPlanter() {}
    private static final int HOLD_TICKS = 16;
    private static int held;

    public static void tick(MinecraftClient mc, boolean pressed) {
        if (!pressed || mc.player == null || mc.currentScreen != null || mc.player.isSpectator()) {
            held = 0;
            return;
        }
        if (held > HOLD_TICKS) return; // release the key before planting another
        if (held % 6 == 0) mc.player.swingHand(Hand.MAIN_HAND);
        if (++held == HOLD_TICKS) {
            NbtCompound msg = new NbtCompound();
            msg.putString("type", "plant");
            ClientState.send(msg);
            held++;
        }
    }

    public static void draw(DrawContext context) {
        if (held <= 0 || held > HOLD_TICKS) return;
        int x = context.getScaledWindowWidth() / 2 - 20, y = context.getScaledWindowHeight() / 2 + 12;
        context.fill(x - 1, y - 1, x + 41, y + 4, 0xAA000000);
        context.fill(x, y, x + 40 * held / HOLD_TICKS, y + 3, 0xFFE8D28A);
    }
}
