package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.blueprint;

import com.simibubi.create.content.equipment.blueprint.BlueprintEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(BlueprintEntity.class)
public abstract class BlueprintEntityMixin extends Entity {
	public BlueprintEntityMixin(final EntityType<?> entityType, final Level level) {
		super(entityType, level);
	}

	/**
	 * @author IThundxr
	 * @reason Measure the distance from the player as seen from the sub-level.
	 */
	@Overwrite
	public boolean canPlayerUse(final Player player) {
		final Vec3 eye = player.getEyePosition();
		final SubLevel subLevel = Sable.HELPER.getContaining(this);
		return this.getBoundingBox().distanceToSqr(subLevel == null ? eye : subLevel.logicalPose().transformPositionInverse(eye)) <= 64.0;
	}
}
