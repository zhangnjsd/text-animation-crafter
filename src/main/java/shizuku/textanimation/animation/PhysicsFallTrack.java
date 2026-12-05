package shizuku.textanimation.animation;

import shizuku.textanimation.animation.AnimationDefinition.Track;
import shizuku.textanimation.animation.AnimationDefinition.TrackType;
import shizuku.textanimation.animation.AnimationDefinition.Vector;

public record PhysicsFallTrack(
	float start,
	float duration,
	float stagger,
	AnimationOrder order,
	Easing easing,
	float gravity,
	float initialVelocity,
	float height,
	Vector drift,
	Vector spin,
	float ground,
	Materialize materialize
) implements Track {
	@Override
	public TrackType type() {
		return TrackType.PHYSICS_FALL;
	}

	public float impactTime() {
		float distance = height - ground;
		if (distance <= 0.0F) {
			return 0.0F;
		}
		float verticalVelocity = initialVelocity + drift.y();
		double discriminant = (double)verticalVelocity * verticalVelocity + 2.0 * gravity * distance;
		return (float)((verticalVelocity + Math.sqrt(Math.max(0.0, discriminant))) / gravity);
	}

	public record Materialize(
		float duration,
		float fromScale,
		float toScale,
		float fromOpacity,
		float toOpacity
	) {
	}
}
