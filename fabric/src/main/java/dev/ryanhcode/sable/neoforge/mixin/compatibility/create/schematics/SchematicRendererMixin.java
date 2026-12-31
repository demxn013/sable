package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.schematics;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.schematics.client.SchematicRenderer;
import com.simibubi.create.foundation.utility.fabric.SingleRenderTypeSbbBuilder;
import dev.ryanhcode.sable.neoforge.mixinterface.compatibility.create.schematics.SchematicLevelExtension;
import net.createmod.catnip.client.render.model.BakedModelBufferer;
import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SchematicRenderer.class)
public class SchematicRendererMixin {

    @Final
    @Shadow
    protected SchematicLevel schematic;

    @Inject(method = "drawLayer", at = @At(value = "INVOKE", target = "Lnet/createmod/catnip/client/render/model/BakedModelBufferer;bufferBlocks(Ljava/util/Iterator;Lnet/minecraft/world/level/BlockAndTintGetter;Lcom/mojang/blaze3d/vertex/PoseStack;ZLnet/createmod/catnip/client/render/model/ShadeSeparatedResultConsumer;)V", shift = At.Shift.AFTER))
    private void sable$drawSubLevels(final RenderType layer,
                                     final CallbackInfoReturnable<SuperByteBuffer> cir,
                                     @Local final PoseStack poseStack,
                                     @Local final SingleRenderTypeSbbBuilder sbbBuilder) {
        for (final SchematicLevelExtension.SchematicSubLevel subLevel : ((SchematicLevelExtension) this.schematic).sable$getSubLevels()) {
            final SchematicLevel level = subLevel.level();
            level.renderMode = true;

            poseStack.pushPose();
            poseStack.translate(subLevel.position().x, subLevel.position().y, subLevel.position().z);
            poseStack.mulPose(new Quaternionf(subLevel.orientation()));
            BakedModelBufferer.bufferBlocks(BlockPos.betweenClosedStream(level.getBounds()).iterator(), level, poseStack, true, sbbBuilder);
            poseStack.popPose();

            level.renderMode = false;
        }
    }
}
