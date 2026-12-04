package dev.autoanchor.mixin;

import dev.autoanchor.AutoAnchor;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {

    @Inject(method = "useItemOn", at = @At("HEAD"))
    private void autoanchor$before(LocalPlayer player, InteractionHand hand, BlockHitResult hit,
                                   CallbackInfoReturnable<InteractionResult> cir) {
        AutoAnchor.before(player, hand, hit);
    }

    @Inject(method = "useItemOn", at = @At("RETURN"))
    private void autoanchor$after(LocalPlayer player, InteractionHand hand, BlockHitResult hit,
                                  CallbackInfoReturnable<InteractionResult> cir) {
        AutoAnchor.after((MultiPlayerGameMode) (Object) this, player, hand, hit, cir.getReturnValue());
    }
}
