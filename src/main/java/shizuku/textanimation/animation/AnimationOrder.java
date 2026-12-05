package shizuku.textanimation.animation;

import java.util.Locale;

public enum AnimationOrder {
	FORWARD,
	REVERSE,
	CENTER,
	EDGES,
	RANDOM;

	public static AnimationOrder fromId(String id) {
		String normalized = id.toLowerCase(Locale.ROOT).replace('-', '_');
		for (AnimationOrder order : values()) {
			if (order.name().toLowerCase(Locale.ROOT).equals(normalized)) {
				return order;
			}
		}
		throw new IllegalArgumentException("Unknown character order: " + id);
	}

	public float weight(int index, int count) {
		if (count <= 1) {
			return 0.0F;
		}
		float position = index / (float)(count - 1);
		return switch (this) {
			case FORWARD -> position;
			case REVERSE -> 1.0F - position;
			case CENTER -> Math.abs(position * 2.0F - 1.0F);
			case EDGES -> 1.0F - Math.abs(position * 2.0F - 1.0F);
			case RANDOM -> random(index);
		};
	}

	private static float random(int index) {
		int value = index * 0x9E3779B9;
		value ^= value >>> 16;
		value *= 0x85EBCA6B;
		value ^= value >>> 13;
		value *= 0xC2B2AE35;
		value ^= value >>> 16;
		return (value & 0x00FFFFFF) / (float)0x01000000;
	}
}
