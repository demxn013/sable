package dev.ryanhcode.sable.mixin.interaction_distance;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Makes the server's reach checks for using blocks and entities take into account sub-levels
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {

    @Shadow
    public ServerPlayer player;

    @WrapOperation(method = "handleUseItemOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D"))
    private double sable$useItemDistance(final Vec3 eye, final Vec3 blockCenter, final Operation<Double> original) {
        return Sable.HELPER.distanceSquaredWithSubLevels(this.player.level(), eye, blockCenter);
    }

    @WrapOperation(method = "handleInteract", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D"))
    private double sable$interactDistance(final AABB bounds, final Vec3 eye, final Operation<Double> original) {
        final SubLevel subLevel = Sable.HELPER.getContaining(this.player.level(), bounds.getCenter());
        return original.call(bounds, subLevel == null ? eye : subLevel.logicalPose().transformPositionInverse(eye));
    }
}
