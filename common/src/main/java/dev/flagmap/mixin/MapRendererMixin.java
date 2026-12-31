package dev.flagmap.mixin;

import dev.flagmap.client.MapPins;
import net.minecraft.client.render.MapRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.type.MapIdComponent;
import net.minecraft.item.map.MapState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MapRenderer.class)
public class MapRendererMixin {
    @Inject(method = "draw", at = @At("TAIL"))
    private void flagmap$pins(MatrixStack matrices, VertexConsumerProvider consumers, MapIdComponent id,
                              MapState state, boolean hidePlayerIcons, int light, CallbackInfo ci) {
        MapPins.draw(matrices, consumers, id.id(), light);
    }
}
