package shizuku.textanimation.animation;

import java.util.Locale;

/**
 * The part of a timeline a track belongs to, written as the {@code role} key of a track.
 *
 * <p>When an entrance and an exit animation are combined, an entrance only plays its
 * {@link #ENTER} and {@link #BOTH} tracks and an exit only plays its {@link #EXIT} and
 * {@link #BOTH} tracks. A definition used on its own plays every track, whatever its role.
 */
public enum Phase {
	ENTER,
	EXIT,
	BOTH;

	public static Phase fromId(String id) {
		String normalized = id.toLowerCase(Locale.ROOT).replace('-', '_');
		return switch (normalized) {
			case "enter", "in" -> ENTER;
			case "exit", "out" -> EXIT;
			case "both" -> BOTH;
			default -> throw new IllegalArgumentException("Unknown phase: " + id);
		};
	}

	/** Whether a track of this phase plays when its definition is used in the given role. */
	public boolean playsIn(Phase role) {
		return this == BOTH || this == role;
	}
}
