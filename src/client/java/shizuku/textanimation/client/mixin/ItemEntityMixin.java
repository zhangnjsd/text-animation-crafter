package shizuku.textanimation.client.mixin;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import shizuku.textanimation.animation.GlyphSupport;
import shizuku.textanimation.client.animation.GlyphItemInfo;
import shizuku.textanimation.client.animation.GlyphItemRegistry;
import shizuku.textanimation.client.animation.GlyphSupportSampler;

/**
 * Glyph slabs land like wooden boards: they stop dead, and a slab whose centre or majority hangs
 * over an edge tips over it and falls to the surface below.
 */
@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
	private static final float TIP_MAX_DEGREES = 50.0F;
	private static final float TIP_DEGREES_PER_TICK = 8.0F;
	private static final float TIP_DECAY_PER_TICK = 10.0F;
	private static final double TIP_PUSH = 0.15;
	private static final double TIP_FALL_SPEED = 0.03;
	private static final int MAX_TIP_TICKS = 30;
	private static final int REMEASURE_INTERVAL = 10;

	@Inject(method = "tick", at = @At("TAIL"))
	private void textAnimationCrafter$settleOnGround(CallbackInfo callbackInfo) {
		ItemEntity entity = (ItemEntity)(Object)this;
		GlyphItemInfo info = GlyphItemRegistry.get(entity.getId());
		if (info == null) {
			return;
		}

		if (!entity.onGround()) {
			// A slab that slid off a ledge falls again, so its rest on the ground starts over. A tipping
			// slab keeps rolling while it drops, but drifts sideways only slowly, so that it lands
			// beside the ledge instead of sailing across the world.
			if (info.landTick() >= 0) {
				info.setLandTick(-1);
			}
			if (info.tipping()) {
				Vec3 movement = entity.getDeltaMovement();
				double horizontal = Math.sqrt(movement.x * movement.x + movement.z * movement.z);
				if (horizontal > TIP_FALL_SPEED) {
					double scale = TIP_FALL_SPEED / horizontal;
					entity.setDeltaMovement(movement.x * scale, movement.y, movement.z * scale);
				}
				info.setTipAngle(Math.min(TIP_MAX_DEGREES, info.tipAngle() + TIP_DEGREES_PER_TICK));
			}
			return;
		}

		if (info.landTick() < 0) {
			info.setLandTick(entity.tickCount);
			info.setTipAttempts(0);
			measure(entity, info);
		}

		info.setLandedTicks(info.landedTicks() + 1);
		if (info.tipping()) {
			info.setTipTicks(info.tipTicks() + 1);
			if (info.tipTicks() <= MAX_TIP_TICKS) {
				// Slide towards the unsupported side until the entity box clears the block; gravity takes
				// over from there.
				Vec3 push = GlyphSupportSampler.tipDirection(info);
				entity.setDeltaMovement(push.x * TIP_PUSH, 0.0, push.z * TIP_PUSH);
				info.setTipAngle(Math.min(TIP_MAX_DEGREES, info.tipAngle() + TIP_DEGREES_PER_TICK));
				return;
			}
			// Wedged against something: settle where it is instead of pushing forever.
			info.setTipping(false);
		} else if (info.tipAttempts() == 0 && info.landedTicks() % REMEASURE_INTERVAL == 0) {
			// The blocks around a resting slab can change, so measure again now and then.
			measure(entity, info);
		}

		if (info.tipAngle() > 0.0F) {
			info.setTipAngle(Math.max(0.0F, info.tipAngle() - TIP_DECAY_PER_TICK));
		}
		Vec3 movement = entity.getDeltaMovement();
		if (movement.y != 0.0) {
			entity.setDeltaMovement(movement.x, 0.0, movement.z);
		}
	}

	private static void measure(ItemEntity entity, GlyphItemInfo info) {
		GlyphSupport.Result support = GlyphSupportSampler.sample(
			entity.level(), info, entity.getX(), entity.getY(), entity.getZ()
		);
		info.setTipDirection(support.tipWidth(), support.tipDepth());
		if (!support.stable()) {
			info.setTipAttempts(info.tipAttempts() + 1);
			info.setTipping(true);
		}
	}
}
