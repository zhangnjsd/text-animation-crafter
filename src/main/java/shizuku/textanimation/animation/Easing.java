package shizuku.textanimation.animation;

public enum Easing {
	LINEAR,
	STEP,
	IN_SINE,
	OUT_SINE,
	IN_OUT_SINE,
	IN_QUAD,
	OUT_QUAD,
	IN_OUT_QUAD,
	IN_CUBIC,
	OUT_CUBIC,
	IN_OUT_CUBIC,
	IN_QUART,
	OUT_QUART,
	IN_OUT_QUART,
	IN_EXPO,
	OUT_EXPO,
	IN_OUT_EXPO,
	IN_BACK,
	OUT_BACK,
	IN_OUT_BACK,
	IN_BOUNCE,
	OUT_BOUNCE,
	IN_OUT_BOUNCE,
	IN_ELASTIC,
	OUT_ELASTIC,
	IN_OUT_ELASTIC;

	private static final float C1 = 1.70158F;
	private static final float C2 = C1 * 1.525F;
	private static final float C3 = 2.70158F;
	private static final float C4 = (float)(Math.PI * 2.0 / 3.0);
	private static final float C5 = (float)(Math.PI * 2.0 / 4.5F);

	public static Easing fromId(String id) {
		String normalized = id.toLowerCase(java.util.Locale.ROOT).replace('-', '_');
		for (Easing easing : values()) {
			if (easing.name().toLowerCase(java.util.Locale.ROOT).equals(normalized)) {
				return easing;
			}
		}
		throw new IllegalArgumentException("Unknown easing: " + id);
	}

	public float apply(float value) {
		float t = clamp(value);
		return switch (this) {
			case LINEAR -> t;
			case STEP -> t < 1.0F ? 0.0F : 1.0F;
			case IN_SINE -> 1.0F - (float)Math.cos(t * Math.PI / 2.0);
			case OUT_SINE -> (float)Math.sin(t * Math.PI / 2.0);
			case IN_OUT_SINE -> -(float)(Math.cos(Math.PI * t) - 1.0) / 2.0F;
			case IN_QUAD -> t * t;
			case OUT_QUAD -> 1.0F - (1.0F - t) * (1.0F - t);
			case IN_OUT_QUAD -> t < 0.5F ? 2.0F * t * t : 1.0F - square(-2.0F * t + 2.0F) / 2.0F;
			case IN_CUBIC -> t * t * t;
			case OUT_CUBIC -> 1.0F - cube(1.0F - t);
			case IN_OUT_CUBIC -> t < 0.5F ? 4.0F * t * t * t : 1.0F - cube(-2.0F * t + 2.0F) / 2.0F;
			case IN_QUART -> square(t) * square(t);
			case OUT_QUART -> 1.0F - square(square(1.0F - t));
			case IN_OUT_QUART -> t < 0.5F ? 8.0F * square(square(t)) : 1.0F - square(square(-2.0F * t + 2.0F)) / 2.0F;
			case IN_EXPO -> t == 0.0F ? 0.0F : (float)Math.pow(2.0, 10.0 * t - 10.0);
			case OUT_EXPO -> t == 1.0F ? 1.0F : 1.0F - (float)Math.pow(2.0, -10.0 * t);
			case IN_OUT_EXPO -> inOutExpo(t);
			case IN_BACK -> C3 * cube(t) - C1 * square(t);
			case OUT_BACK -> 1.0F + C3 * cube(t - 1.0F) + C1 * square(t - 1.0F);
			case IN_OUT_BACK -> t < 0.5F
				? square(2.0F * t) * ((C2 + 1.0F) * 2.0F * t - C2) / 2.0F
				: (square(2.0F * t - 2.0F) * ((C2 + 1.0F) * (t * 2.0F - 2.0F) + C2) + 2.0F) / 2.0F;
			case IN_BOUNCE -> 1.0F - OUT_BOUNCE.apply(1.0F - t);
			case OUT_BOUNCE -> bounceOut(t);
			case IN_OUT_BOUNCE -> t < 0.5F
				? (1.0F - bounceOut(1.0F - 2.0F * t)) / 2.0F
				: (1.0F - bounceOut(2.0F - 2.0F * t)) / 2.0F + 0.5F;
			case IN_ELASTIC -> t == 0.0F || t == 1.0F ? t : -(float)Math.pow(2.0, 10.0 * t - 10.0) * (float)Math.sin((t * 10.0 - 10.75) * C4);
			case OUT_ELASTIC -> t == 0.0F || t == 1.0F ? t : (float)Math.pow(2.0, -10.0 * t) * (float)Math.sin((t * 10.0 - 0.75) * C4) + 1.0F;
			case IN_OUT_ELASTIC -> inOutElastic(t);
		};
	}

	private static float inOutExpo(float t) {
		if (t == 0.0F) {
			return 0.0F;
		}
		if (t == 1.0F) {
			return 1.0F;
		}
		return t < 0.5F ? (float)Math.pow(2.0, 20.0 * t - 10.0) / 2.0F : (2.0F - (float)Math.pow(2.0, -20.0 * t + 10.0)) / 2.0F;
	}

	private static float inOutElastic(float t) {
		if (t == 0.0F || t == 1.0F) {
			return t;
		}
		return t < 0.5F
			? -(float)(Math.pow(2.0, 20.0 * t - 10.0) * Math.sin((20.0 * t - 11.125) * C5)) / 2.0F
			: (float)(Math.pow(2.0, -20.0 * t + 10.0) * Math.sin((20.0 * t - 11.125) * C5)) / 2.0F + 1.0F;
	}

	private static float bounceOut(float t) {
		float n1 = 7.5625F;
		float d1 = 2.75F;
		if (t < 1.0F / d1) {
			return n1 * t * t;
		}
		if (t < 2.0F / d1) {
			float shifted = t - 1.5F / d1;
			return n1 * shifted * shifted + 0.75F;
		}
		if (t < 2.5F / d1) {
			float shifted = t - 2.25F / d1;
			return n1 * shifted * shifted + 0.9375F;
		}
		float shifted = t - 2.625F / d1;
		return n1 * shifted * shifted + 0.984375F;
	}

	private static float square(float value) {
		return value * value;
	}

	private static float cube(float value) {
		return value * value * value;
	}

	public static float clamp(float value) {
		return Math.max(0.0F, Math.min(1.0F, value));
	}
}
