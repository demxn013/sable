package dev.ryanhcode.sable.mixin.plot;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalDoubleRef;
import dev.ryanhcode.sable.Sable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.Level;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Forces distance-based packet broadcasting to take into account sublevels
 */
@Mixin(PlayerList.class)
public class PlayerListMixin {

    /**
     * Not an overwrite, because Steam 'n' Rails wraps the position getters of this method.
     * The offsets on X and Y are already stored when the player's Z is read, so all three are replaced here.
     */
    @ModifyExpressionValue(method = "broadcast", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;getZ()D"))
    private double sable$offsetOutsideSubLevels(final double playerZ,
                                                @Local(argsOnly = true, ordinal = 0) final double x,
                                                @Local(argsOnly = true, ordinal = 1) final double y,
                                                @Local(argsOnly = true, ordinal = 2) final double z,
                                                @Local(ordinal = 4) final LocalDoubleRef offsetX,
                                                @Local(ordinal = 5) final LocalDoubleRef offsetY,
                                                @Local final ServerPlayer player) {
        final Level level = player.level();
        final Vector3dc source = Sable.HELPER.projectOutOfSubLevel(level, new Vector3d(x, y, z));
        final Vector3dc receiver = Sable.HELPER.projectOutOfSubLevel(level, new Vector3d(x - offsetX.get(), y - offsetY.get(), playerZ));

        offsetX.set(source.x() - receiver.x());
        offsetY.set(source.y() - receiver.y());
        return z - (source.z() - receiver.z());
    }
}
