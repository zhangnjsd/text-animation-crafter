package shizuku.textanimation.client.animation;

import java.util.Arrays;
import java.util.BitSet;
import java.util.concurrent.atomic.AtomicInteger;

import shizuku.textanimation.animation.AnimationDefinition;

/**
 * Per-display record of which graphemes already spawned an item entity. Kept on the display entity
 * so that a new render state every frame does not spawn the same glyph twice.
 */
public final class GlyphSpawnTracker {
	private static final AtomicInteger NEXT_GROUP = new AtomicInteger(1);

	private final int groupId = NEXT_GROUP.getAndIncrement();
	private final BitSet spawned = new BitSet();
	private final BitSet pending = new BitSet();
	private int[] failures = new int[0];
	private int ownerEntityId = -1;
	private AnimationDefinition definition;
	private float lastTime = Float.NaN;
	private int generation;

	public int groupId() {
		return this.groupId;
	}

	/** Entity id of the display this tracker belongs to, used to retire glyphs of a replaced display. */
	public int ownerEntityId() {
		return this.ownerEntityId;
	}

	public void setOwnerEntityId(int ownerEntityId) {
		this.ownerEntityId = ownerEntityId;
	}

	/**
	 * Restarts the per-glyph bookkeeping when the timeline starts over, and returns true when the
	 * definition itself changed, in which case the glyph entities of the old animation are retired.
	 */
	public boolean sync(AnimationDefinition definition, float animationTime) {
		boolean newDefinition = this.definition != definition;
		boolean wrapped = Float.isFinite(this.lastTime) && animationTime + 0.001F < this.lastTime;
		this.definition = definition;
		this.lastTime = animationTime;
		if (newDefinition || wrapped) {
			this.spawned.clear();
			this.pending.clear();
			this.failures = new int[0];
			this.generation++;
		}
		return newDefinition;
	}

	/**
	 * Counts the restarts of the bookkeeping. A spawn that was queued for an earlier cycle carries
	 * an older generation and must not mark the glyph of the current cycle as released.
	 */
	public int generation() {
		return this.generation;
	}

	/** True when the glyph has neither a live item entity nor a spawn waiting for the next tick. */
	public boolean needsSpawn(int glyphIndex) {
		return !this.spawned.get(glyphIndex) && !this.pending.get(glyphIndex);
	}

	public boolean isSpawned(int glyphIndex) {
		return this.spawned.get(glyphIndex);
	}

	public void markPending(int glyphIndex) {
		this.pending.set(glyphIndex);
	}

	public void clearPending(int glyphIndex) {
		this.pending.clear(glyphIndex);
	}

	public void markSpawned(int glyphIndex) {
		this.spawned.set(glyphIndex);
		this.pending.clear(glyphIndex);
	}

	/** Counts a spawn that could not be applied yet and returns how many times this glyph failed. */
	public int recordFailure(int glyphIndex) {
		if (glyphIndex >= this.failures.length) {
			this.failures = Arrays.copyOf(this.failures, Math.max(glyphIndex + 1, this.failures.length * 2));
		}
		return ++this.failures[glyphIndex];
	}

	public int failures(int glyphIndex) {
		return glyphIndex >= 0 && glyphIndex < this.failures.length ? this.failures[glyphIndex] : 0;
	}
}
