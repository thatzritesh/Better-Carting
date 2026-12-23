package com.thatzritesh.bettercarting.mixin;

import com.thatzritesh.bettercarting.BetterCarting;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseMixin {
    @Shadow
    private double accumulatedDX;
    @Shadow
    private double accumulatedDY;

    @Inject(method = "handleAccumulatedMovement", at = @At("HEAD"))
    private void bettercarting$aim(CallbackInfo ci) {
        BetterCarting.smoothAim();
    }

    /** No looking around mid-cart. Movement keys are not touched. */
    @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
    private void bettercarting$lockLook(CallbackInfo ci) {
        if (BetterCarting.busy() && BetterCarting.lockLook(accumulatedDX, accumulatedDY)) ci.cancel();
    }
}
