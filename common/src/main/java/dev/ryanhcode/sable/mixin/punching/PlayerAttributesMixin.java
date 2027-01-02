package dev.ryanhcode.sable.mixin.punching;

import dev.ryanhcode.sable.index.SableAttributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Other mods may replace the player's default attributes with a fresh copy, so the punch attributes have to be part of every copy.
 */
@Mixin(Player.class)
public class PlayerAttributesMixin {

    @Inject(method = "createAttributes", at = @At("RETURN"))
    private static void sable$addPunchAttributes(final CallbackInfoReturnable<AttributeSupplier.Builder> cir) {
        cir.getReturnValue()
                .add(SableAttributes.PUNCH_STRENGTH_ATTRIBUTE)
                .add(SableAttributes.PUNCH_COOLDOWN_ATTRIBUTE);
    }
}
