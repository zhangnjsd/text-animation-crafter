package shizuku.textanimation.animation;

import shizuku.textanimation.animation.AnimationDefinition.Track;
import shizuku.textanimation.animation.AnimationDefinition.TrackType;
import shizuku.textanimation.animation.AnimationDefinition.Vector;

/**
 * Shows every grapheme as text, lets it come loose, and then drops it as a real item entity.
 * Gravity, collision and landing are handled by the vanilla item entity, so the track only decides
 * when each glyph is shown, when it detaches, how long it falls, how long it stays on the ground,
 * and how much random disturbance each glyph gets on top of the shared drift and spin.
 */
public record PhysicsFallTrack(
	float start,
	float duration,
	float stagger,
	AnimationOrder order,
	Easing easing,
	float initialVelocity,
	Vector drift,
	Vector spin,
	Materialize materialize,
	float hold,
	float detach,
	float drop,
	int lifetime,
	float fade,
	float jitter,
	Phase animationPhase
) implements Track {
	@Override
	public TrackType type() {
		return TrackType.PHYSICS_FALL;
	}

	/** Tick at which the glyph starts to materialize as text. */
	public float spawnTime(int index, int count) {
		return start + characterDelay(index, count);
	}

	/** Tick at which the glyph starts to come loose. */
	public float detachTime(int index, int count) {
		return spawnTime(index, count) + hold;
	}

	/** Tick at which the glyph is released and becomes an item entity. */
	public float releaseTime(int index, int count) {
		return detachTime(index, count) + detach;
	}

	/** Tick at which the last glyph is released. */
	public float endTime(int count) {
		float lastDelay = count <= 1 ? 0.0F : characterDelay(count - 1, count);
		return start + lastDelay + hold + detach;
	}

	/** Ticks a glyph stays on the ground, including the fade out. */
	public float restTime() {
		return lifetime + fade;
	}

	public record Materialize(
		float duration,
		float fromScale,
		float toScale,
		float fromOpacity,
		float toOpacity
	) {
		/** Leaves the glyph exactly as it is, for glyphs that are already visible. */
		public static final Materialize IDENTITY = new Materialize(0.0F, 1.0F, 1.0F, 1.0F, 1.0F);
	}
}
