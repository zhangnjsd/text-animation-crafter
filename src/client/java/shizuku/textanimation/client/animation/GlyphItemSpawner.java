package shizuku.textanimation.client.animation;

import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import shizuku.textanimation.animation.AnimationDefinition.Vector;
import shizuku.textanimation.animation.GlyphJitter;

/**
 * Creates and retires the client-only item entities that carry falling glyphs. Spawns are queued
 * while rendering and applied on the client tick, because entities may only be added from the tick.
 */
public final class GlyphItemSpawner {
	private static final Queue<Runnable> TASKS = new ConcurrentLinkedQueue<>();
	private static final double ITEM_GRAVITY = 0.04;
	private static final double ITEM_AIR_DRAG = 0.98;
	private static final double DROP_SEARCH_DISTANCE = 64.0;
	private static final int MAX_SPAWN_RETRIES = 3;
	private static final int MAX_LIFT_ATTEMPTS = 8;
	private static final double LIFT_STEP = 0.25;
	private static int nextEntityId = -1;

	private GlyphItemSpawner() {
	}

	public static void enqueueSpawn(
		GlyphItemInfo info,
		GlyphSpawnTracker tracker,
		int glyphIndex,
		int generation,
		double x,
		double y,
		double z,
		double velocityX,
		double velocityY,
		double velocityZ
	) {
		TASKS.add(() -> spawn(info, tracker, glyphIndex, generation, x, y, z, velocityX, velocityY, velocityZ));
	}

	public static void enqueueDiscardGroup(int groupId) {
		TASKS.add(() -> {
			ClientLevel level = Minecraft.getInstance().level;
			if (level != null) {
				GlyphItemRegistry.removeGroup(level, groupId);
			}
		});
	}

	public static void tick(Minecraft client) {
		Runnable task;
		while ((task = TASKS.poll()) != null) {
			task.run();
		}

		ClientLevel level = client.level;
		if (level == null) {
			GlyphItemRegistry.clear();
			return;
		}
		GlyphItemRegistry.prune(level);
	}

	private static void spawn(
		GlyphItemInfo info,
		GlyphSpawnTracker tracker,
		int glyphIndex,
		int generation,
		double x,
		double y,
		double z,
		double velocityX,
		double velocityY,
		double velocityZ
	) {
		if (tracker.generation() != generation) {
			// The timeline started over while this spawn waited for the client tick. The current cycle
			// releases the glyph again on its own, so this stale request is dropped.
			return;
		}
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) {
			// Let the display keep drawing the glyph as text and try again next frame.
			tracker.clearPending(glyphIndex);
			return;
		}
		if (!level.isLoaded(BlockPos.containing(x, y, z)) && tracker.failures(glyphIndex) < MAX_SPAWN_RETRIES) {
			// The chunk is not there yet. After a few frames the glyph is released anyway, because a
			// glyph stuck as tilted text forever looks worse than one that misses its landing.
			tracker.recordFailure(glyphIndex);
			tracker.clearPending(glyphIndex);
			return;
		}

		// Every glyph gets its own small push and tumble rate, so a row of glyphs released in the
		// same tick does not travel as one rigid block.
		RandomSource random = level.getRandom();
		float jitter = info.track().jitter();
		Vector push = GlyphJitter.velocity(jitter, random.nextDouble() * Math.PI * 2.0, random.nextDouble());
		info.setSpinJitter(Objects.requireNonNull(GlyphJitter.spin(
			jitter,
			random.nextDouble() * 2.0 - 1.0,
			random.nextDouble() * 2.0 - 1.0,
			random.nextDouble() * 2.0 - 1.0
		)));
		double horizontalX = velocityX + push.x();
		double horizontalZ = velocityZ + push.z();

		double initialDownwardVelocity = -velocityY;
		if (info.track().drop() > 0.0F) {
			Double solved = solveDropVelocity(level, x, y, z, horizontalX, horizontalZ, info.track().drop());
			if (solved != null) {
				initialDownwardVelocity = solved;
			}
		}

		ItemEntity entity = new ItemEntity(
			level,
			x,
			y,
			z,
			new ItemStack(Items.STONE),
			horizontalX,
			-initialDownwardVelocity,
			horizontalZ
		);
		entity.setId(nextEntityId--);
		if (nextEntityId < Integer.MIN_VALUE + 1024) {
			// Keep the client-only ids clear of the ids the server assigns.
			nextEntityId = -1;
		}
		entity.setUnlimitedLifetime();

		// A glyph at the edge of a wide text can be released inside a neighbouring block, where the
		// item entity would be wedged in place, so it is lifted until its box is free.
		double spawnY = y;
		for (int attempt = 0; attempt < MAX_LIFT_ATTEMPTS && !level.noCollision(entity); attempt++) {
			spawnY += LIFT_STEP;
			entity.setPos(x, spawnY, z);
		}
		if (spawnY != y && info.track().drop() > 0.0F) {
			Double solved = solveDropVelocity(level, x, spawnY, z, horizontalX, horizontalZ, info.track().drop());
			if (solved != null) {
				entity.setDeltaMovement(horizontalX, -solved, horizontalZ);
			}
		}

		level.addEntity(entity);
		GlyphItemRegistry.register(entity.getId(), info);
		tracker.markSpawned(glyphIndex);
	}

	/**
	 * Finds the downward speed that makes the glyph land on the block below after the configured
	 * drop time. Returns null when there is no block underneath and vanilla free fall should apply.
	 */
	private static Double solveDropVelocity(
		ClientLevel level,
		double x,
		double y,
		double z,
		double velocityX,
		double velocityZ,
		float drop
	) {
		int ticks = Math.max(1, Math.round(drop));
		Vec3 start = new Vec3(x, y, z);
		Vec3 end = start.add(velocityX * ticks, -DROP_SEARCH_DISTANCE, velocityZ * ticks);
		BlockHitResult hit = level.clip(
			new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty())
		);
		if (hit.getType() != HitResult.Type.BLOCK) {
			return null;
		}

		double distance = start.y - hit.getLocation().y;
		if (!(distance > 0.0)) {
			return null;
		}

		double withoutInitialVelocity = fallDistance(0.0, ticks);
		double perUnit = fallDistance(1.0, ticks) - withoutInitialVelocity;
		if (!(perUnit > 0.0)) {
			return null;
		}
		return Math.max(0.0, (distance - withoutInitialVelocity) / perUnit);
	}

	/** Distance covered in the given ticks with the vanilla item entity gravity and air drag. */
	private static double fallDistance(double initialDownwardVelocity, int ticks) {
		double velocity = -initialDownwardVelocity;
		double travelled = 0.0;
		for (int tick = 0; tick < ticks; tick++) {
			velocity -= ITEM_GRAVITY;
			travelled -= velocity;
			velocity *= ITEM_AIR_DRAG;
		}
		return travelled;
	}
}
