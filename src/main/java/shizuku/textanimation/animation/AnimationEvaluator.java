package shizuku.textanimation.animation;

import shizuku.textanimation.animation.AnimationDefinition.FadeTrack;
import shizuku.textanimation.animation.AnimationDefinition.GlowTrack;
import shizuku.textanimation.animation.AnimationDefinition.RotateTrack;
import shizuku.textanimation.animation.AnimationDefinition.ScaleScope;
import shizuku.textanimation.animation.AnimationDefinition.ScaleTrack;
import shizuku.textanimation.animation.AnimationDefinition.SixtySevenMode;
import shizuku.textanimation.animation.AnimationDefinition.SixtySevenTrack;
import shizuku.textanimation.animation.AnimationDefinition.Track;
import shizuku.textanimation.animation.AnimationDefinition.TranslateTrack;
import shizuku.textanimation.animation.AnimationDefinition.Vector;
import shizuku.textanimation.animation.AnimationDefinition.WaveTrack;

public final class AnimationEvaluator {
	private static final float TWO_PI = (float)(Math.PI * 2.0);

	private AnimationEvaluator() {
	}

	public static GlyphTransform evaluate(AnimationDefinition definition, float elapsedTicks, int index, int count) {
		return evaluateAtTime(definition, definition.timeAt(elapsedTicks), index, count);
	}

	public static GlyphTransform evaluateAtTime(AnimationDefinition definition, float time, int index, int count) {
		GlyphTransform transform = new GlyphTransform();
		for (Track track : definition.tracks()) {
			switch (track) {
				case FadeTrack fade -> applyFade(transform, fade, time, index, count);
				case TranslateTrack translate -> applyTranslate(transform, translate, time, index, count);
				case ScaleTrack scale -> applyScale(transform, scale, time, index, count);
				case RotateTrack rotate -> applyRotate(transform, rotate, time, index, count);
				case WaveTrack wave -> applyWave(transform, wave, time, index, count);
				case GlowTrack glow -> applyGlow(transform, glow, time, index, count);
				case PhysicsFallTrack _ -> {
					// Falling glyphs are real item entities; the display itself draws nothing for them.
				}
				case SixtySevenTrack _ -> {
					// The whole text leans as one body; see evaluateBodyAtTime.
				}
			}
		}
		return transform;
	}

	public static BodyTransform evaluateBody(AnimationDefinition definition, float elapsedTicks, float textWidth, float textHeight) {
		return evaluateBodyAtTime(definition, definition.timeAt(elapsedTicks), textWidth, textHeight);
	}

	/**
	 * Evaluates the tracks that move the whole text as one body. They do not depend on the
	 * grapheme, so every grapheme shares the result.
	 *
	 * @param textWidth the width of the text block in font pixels
	 * @param textHeight the height of the text block in font pixels
	 */
	public static BodyTransform evaluateBodyAtTime(AnimationDefinition definition, float time, float textWidth, float textHeight) {
		BodyTransform body = new BodyTransform();
		for (Track track : definition.tracks()) {
			if (track instanceof SixtySevenTrack sixtySeven) {
				float amount = lean(sixtySeven, time);
				// The text stretches first and leans on top of the stretched shape.
				body.addStretch(sixtySeven, amount, textWidth, textHeight);
				body.addShear(sixtySeven, amount, textWidth, textHeight);
			}
		}
		return body;
	}

	/** How far the text leans at a moment of the timeline. */
	private static float lean(SixtySevenTrack track, float time) {
		float localTime = time - track.start();
		if (track.mode() == SixtySevenMode.SWING) {
			if (localTime < 0.0F || localTime > track.duration()) {
				return 0.0F;
			}
			// The text swings between the two leans and crosses the middle of them at full speed,
			// like a plank rocking on a pivot.
			float cycles = localTime / track.duration() * track.frequency() + track.phase();
			float wholeCycles = (float)Math.floor(cycles);
			float easedCycle = track.easing().apply(cycles - wholeCycles);
			float swing = (float)Math.sin((wholeCycles + easedCycle) * TWO_PI);
			return (track.from() + track.to()) / 2.0F + (track.to() - track.from()) / 2.0F * swing;
		}

		float phase = Easing.clamp(localTime / track.duration());
		float lean = lerp(track.from(), track.to(), track.easing().apply(phase));
		if (localTime > 0.0F && localTime < track.duration()) {
			// The wobble dies out as the track ends, so the text settles exactly on its final lean.
			float wobble = (float)Math.sin(phase * track.frequency() * TWO_PI);
			lean += track.spring() * wobble * (1.0F - track.decay().apply(phase));
		}
		return lean;
	}

	private static void applyFade(GlyphTransform transform, FadeTrack track, float time, int index, int count) {
		float progress = progress(track, time, index, count);
		transform.multiplyOpacity(lerp(track.from(), track.to(), progress));
	}

	private static void applyTranslate(GlyphTransform transform, TranslateTrack track, float time, int index, int count) {
		float progress = progress(track, time, index, count);
		Vector offset = lerp(track.from(), track.to(), progress);
		transform.addOffset(offset.x(), offset.y(), offset.z());
	}

	private static void applyScale(GlyphTransform transform, ScaleTrack track, float time, int index, int count) {
		float progress = progress(track, time, index, count);
		Vector scale = lerp(track.from(), track.to(), progress);
		transform.multiplyScale(scale.x(), scale.y(), scale.z());
		if (track.scope() == ScaleScope.TEXT) {
			// The renderer knows where the grapheme sits in the text and turns this into an offset.
			transform.multiplyTextScale(scale.x(), scale.y());
		}
		Vector pivot = track.pivot();
		if (pivot.x() != 0.0F || pivot.y() != 0.0F) {
			// Scaling around a point is scaling around the centre plus moving the centre by the rest.
			transform.addOffset((1.0F - scale.x()) * pivot.x(), (1.0F - scale.y()) * pivot.y(), 0.0F);
		}
	}

	private static void applyGlow(GlyphTransform transform, GlowTrack track, float time, int index, int count) {
		float progress = progress(track, time, index, count);
		transform.addGlow(lerp(track.from(), track.to(), progress), track.radius());
	}

	private static void applyRotate(GlyphTransform transform, RotateTrack track, float time, int index, int count) {
		float progress = progress(track, time, index, count);
		Vector rotation = lerp(track.from(), track.to(), progress);
		transform.addRotation(rotation.x(), rotation.y(), rotation.z());
	}

	private static void applyWave(GlyphTransform transform, WaveTrack track, float time, int index, int count) {
		float localTime = time - track.start() - track.characterDelay(index, count);
		if (localTime < 0.0F || localTime > track.duration()) {
			return;
		}
		float phase = localTime / track.duration();
		float cycles = phase * track.frequency();
		float wholeCycles = (float)Math.floor(cycles);
		float cyclePhase = cycles - wholeCycles;
		float easedCycle = track.easing().apply(cyclePhase);
		float wave = (float)Math.sin(((wholeCycles + easedCycle + track.phase()) * TWO_PI));
		Vector amplitude = track.amplitude();
		switch (track.property()) {
			case TRANSLATE -> transform.addOffset(wave * amplitude.x(), wave * amplitude.y(), wave * amplitude.z());
			case SCALE -> transform.multiplyScale(
				1.0F + wave * amplitude.x(),
				1.0F + wave * amplitude.y(),
				1.0F + wave * amplitude.z()
			);
			case ROTATE -> transform.addRotation(wave * amplitude.x(), wave * amplitude.y(), wave * amplitude.z());
			case OPACITY -> transform.multiplyOpacity(1.0F + wave * amplitude.x());
		}
	}

	private static float progress(Track track, float time, int index, int count) {
		float localTime = time - track.start() - track.characterDelay(index, count);
		float raw = localTime / track.duration();
		return track.easing().apply(Easing.clamp(raw));
	}

	private static float lerp(float from, float to, float progress) {
		return from + (to - from) * progress;
	}

	private static Vector lerp(Vector from, Vector to, float progress) {
		return new Vector(
			lerp(from.x(), to.x(), progress),
			lerp(from.y(), to.y(), progress),
			lerp(from.z(), to.z(), progress)
		);
	}
}
