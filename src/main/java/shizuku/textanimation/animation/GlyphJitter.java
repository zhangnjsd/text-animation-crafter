package shizuku.textanimation.animation;

import shizuku.textanimation.animation.AnimationDefinition.Vector;

/**
 * Gives every released glyph its own small random push and tumble rate, so glyphs that leave the
 * text together do not travel as one rigid block. The caller supplies the random values, which
 * keeps this class free of any random source.
 */
public final class GlyphJitter {
	/** Largest horizontal push at strength 1, in blocks per tick. */
	private static final float VELOCITY = 0.02F;
	/** Largest extra tumble rate per axis at strength 1, in degrees per tick. */
	private static final float SPIN = 3.0F;

	private GlyphJitter() {
	}

	/**
	 * @param jitter strength of the disturbance; 0 turns it off
	 * @param angle  direction of the push, in radians
	 * @param radius share of the full push that is used, in 0..1
	 */
	public static Vector velocity(float jitter, double angle, double radius) {
		double magnitude = VELOCITY * strength(jitter) * Math.sqrt(unit(radius));
		return new Vector((float)(magnitude * Math.cos(angle)), 0.0F, (float)(magnitude * Math.sin(angle)));
	}

	/**
	 * @param jitter strength of the disturbance; 0 turns it off
	 * @param x      extra rate around the width axis, in -1..1
	 * @param y      extra rate around the upright axis, in -1..1
	 * @param z      extra rate around the depth axis, in -1..1
	 */
	public static Vector spin(float jitter, double x, double y, double z) {
		double rate = SPIN * strength(jitter);
		return new Vector((float)(rate * signed(x)), (float)(rate * signed(y)), (float)(rate * signed(z)));
	}

	private static double strength(float jitter) {
		return Float.isFinite(jitter) ? Math.max(0.0F, jitter) : 0.0;
	}

	private static double unit(double value) {
		return Math.max(0.0, Math.min(1.0, value));
	}

	private static double signed(double value) {
		return Math.max(-1.0, Math.min(1.0, value));
	}
}
