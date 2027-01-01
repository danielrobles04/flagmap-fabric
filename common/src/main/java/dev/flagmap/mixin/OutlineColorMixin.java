package dev.flagmap.mixin;

import dev.flagmap.client.Inspector;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class OutlineColorMixin {
    @Inject(method = "getTeamColorValue", at = @At("HEAD"), cancellable = true)
    private void flagmap$softWhite(CallbackInfoReturnable<Integer> cir) {
        if ((Object) this == Inspector.target()) cir.setReturnValue(0xB8B8B8);
    }
}
