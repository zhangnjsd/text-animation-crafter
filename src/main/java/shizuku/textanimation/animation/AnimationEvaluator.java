package shizuku.textanimation.animation;

import shizuku.textanimation.animation.AnimationDefinition.FadeTrack;
import shizuku.textanimation.animation.AnimationDefinition.RotateTrack;
import shizuku.textanimation.animation.AnimationDefinition.ScaleTrack;
import shizuku.textanimation.animation.AnimationDefinition.Track;
import shizuku.textanimation.animation.AnimationDefinition.TranslateTrack;
import shizuku.textanimation.animation.AnimationDefinition.Vector;
import shizuku.textanimation.animation.AnimationDefinition.WaveTrack;

public final class AnimationEvaluator {
	private static final float TWO_PI = (float)(Math.PI * 2.0);

	private AnimationEvaluator() {
	}

	public static GlyphTransform evaluate(AnimationDefinition definition, float elapsedTicks, int index, int count) {
		GlyphTransform transform = new GlyphTransform();
		float time = definition.timeAt(elapsedTicks);
		for (Track track : definition.tracks()) {
			switch (track) {
				case FadeTrack fade -> applyFade(transform, fade, time, index, count);
				case TranslateTrack translate -> applyTranslate(transform, translate, time, index, count);
				case ScaleTrack scale -> applyScale(transform, scale, time, index, count);
				case RotateTrack rotate -> applyRotate(transform, rotate, time, index, count);
				case WaveTrack wave -> applyWave(transform, wave, time, index, count);
				case PhysicsFallTrack physicsFall -> applyPhysicsFall(transform, physicsFall, time, index, count);
			}
		}
		return transform;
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

	private static void applyPhysicsFall(GlyphTransform transform, PhysicsFallTrack track, float time, int index, int count) {
		PhysicsFallTrack.Materialize materialize = track.materialize();
		float localTime = time - track.start() - track.characterDelay(index, count);
		if (localTime < 0.0F) {
			transform.multiplyOpacity(0.0F);
			transform.multiplyScale(materialize.fromScale(), materialize.fromScale(), materialize.fromScale());
			transform.addOffset(0.0F, track.height(), 0.0F);
			return;
		}
		if (localTime < materialize.duration()) {
			float materializeProgress = track.easing().apply(localTime / materialize.duration());
			transform.multiplyOpacity(lerp(materialize.fromOpacity(), materialize.toOpacity(), materializeProgress));
			float scale = lerp(materialize.fromScale(), materialize.toScale(), materializeProgress);
			transform.multiplyScale(scale, scale, scale);
			transform.addOffset(0.0F, track.height(), 0.0F);
			return;
		}

		float fallTime = localTime - materialize.duration();
		float stopTime = track.impactTime();
		float simulatedTime = Math.min(fallTime, stopTime);
		boolean landed = fallTime >= stopTime;
		float verticalVelocity = track.initialVelocity() + track.drift().y();
		float y = track.height() + verticalVelocity * simulatedTime - 0.5F * track.gravity() * simulatedTime * simulatedTime;
		if (landed) {
			y = track.ground();
		}
		float x = track.drift().x() * simulatedTime;
		float z = track.drift().z() * simulatedTime;
		float remainingHeight = Math.max(0.0F, y - track.ground());
		float tiltX = (float)Math.toDegrees(Math.atan2(track.drift().z() * simulatedTime, remainingHeight + 1.0F));
		float tiltZ = (float)Math.toDegrees(Math.atan2(track.drift().x() * simulatedTime, remainingHeight + 1.0F));
		Vector spin = track.spin();
		transform.multiplyOpacity(materialize.toOpacity());
		transform.multiplyScale(materialize.toScale(), materialize.toScale(), materialize.toScale());
		transform.addOffset(x, y, z);
		transform.addRotation(
			spin.x() * simulatedTime + tiltX,
			spin.y() * simulatedTime,
			spin.z() * simulatedTime + tiltZ
		);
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
