package shizuku.textanimation.client.animation;

import java.util.Objects;

import net.minecraft.client.gui.Font;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Quaternionf;
import org.jspecify.annotations.NonNull;

import shizuku.textanimation.animation.AnimationDefinition.Vector;
import shizuku.textanimation.animation.PhysicsFallTrack;

/** Everything a spawned item entity needs to draw one falling grapheme. */
public final class GlyphItemInfo {
	private final @NonNull FormattedCharSequence sequence;
	private final float advance;
	private final int baseAlpha;
	private final boolean shadow;
	private final Font.@NonNull DisplayMode displayMode;
	private final @NonNull PhysicsFallTrack track;
	private final float yawDegrees;
	private final float displayScale;
	private final int groupId;
	private final int ownerEntityId;
	private final @NonNull Quaternionf initialRotation;
	private final @NonNull Vector trackScale;
	private final boolean materialized;
	private final long spawnMillis = System.currentTimeMillis();
	private volatile int landTick = -1;
	private volatile int landedTicks;
	private volatile boolean tipping;
	private volatile int tipTicks;
	private volatile int tipAttempts;
	private volatile float tipAngle;
	private volatile float tipWidth;
	private volatile float tipDepth;
	private volatile @NonNull Vector spinJitter = Objects.requireNonNull(Vector.ZERO);

	public GlyphItemInfo(
		@NonNull FormattedCharSequence sequence,
		float advance,
		int baseAlpha,
		boolean shadow,
		Font.@NonNull DisplayMode displayMode,
		@NonNull PhysicsFallTrack track,
		float yawDegrees,
		float displayScale,
		int groupId,
		int ownerEntityId,
		@NonNull Quaternionf initialRotation,
		@NonNull Vector trackScale,
		boolean materialized
	) {
		this.sequence = sequence;
		this.advance = advance;
		this.baseAlpha = baseAlpha;
		this.shadow = shadow;
		this.displayMode = displayMode;
		this.track = track;
		this.yawDegrees = yawDegrees;
		this.displayScale = displayScale;
		this.groupId = groupId;
		this.ownerEntityId = ownerEntityId;
		this.initialRotation = initialRotation;
		this.trackScale = trackScale;
		this.materialized = materialized;
	}

	public @NonNull FormattedCharSequence sequence() {
		return this.sequence;
	}

	public float advance() {
		return this.advance;
	}

	public int baseAlpha() {
		return this.baseAlpha;
	}

	public boolean shadow() {
		return this.shadow;
	}

	public Font.@NonNull DisplayMode displayMode() {
		return this.displayMode;
	}

	public @NonNull PhysicsFallTrack track() {
		return this.track;
	}

	public float yawDegrees() {
		return this.yawDegrees;
	}

	public float displayScale() {
		return this.displayScale;
	}

	public int groupId() {
		return this.groupId;
	}

	/** Entity id of the text display that released this glyph. */
	public int ownerEntityId() {
		return this.ownerEntityId;
	}

	/** World orientation the glyph has at the moment it is released, as a rotation of the entity. */
	public @NonNull Quaternionf initialRotation() {
		return this.initialRotation;
	}

	/** Scale the other tracks of the timeline gave the glyph when it was released. */
	public @NonNull Vector trackScale() {
		return this.trackScale;
	}

	/** True when the display already showed this glyph, so the item entity must not materialize again. */
	public boolean materialized() {
		return this.materialized;
	}

	public int landTick() {
		return this.landTick;
	}

	public long spawnMillis() {
		return this.spawnMillis;
	}

	public void setLandTick(int landTick) {
		this.landTick = landTick;
	}

	/** Ticks this glyph has spent resting on a surface, across every landing it made. */
	public int landedTicks() {
		return this.landedTicks;
	}

	public void setLandedTicks(int landedTicks) {
		this.landedTicks = landedTicks;
	}

	/** True while the glyph is tipping over an edge because too little of it is supported. */
	public boolean tipping() {
		return this.tipping;
	}

	public void setTipping(boolean tipping) {
		this.tipping = tipping;
		this.tipTicks = 0;
	}

	/** How many ticks the glyph has been pushing towards the edge. */
	public int tipTicks() {
		return this.tipTicks;
	}

	public void setTipTicks(int tipTicks) {
		this.tipTicks = tipTicks;
	}

	/** How often this landing already tipped the glyph, so a wedged glyph stops retrying. */
	public int tipAttempts() {
		return this.tipAttempts;
	}

	public void setTipAttempts(int tipAttempts) {
		this.tipAttempts = tipAttempts;
	}

	/** Current roll towards the unsupported side, in degrees. */
	public float tipAngle() {
		return this.tipAngle;
	}

	public void setTipAngle(float tipAngle) {
		this.tipAngle = tipAngle;
	}

	public float tipWidth() {
		return this.tipWidth;
	}

	public float tipDepth() {
		return this.tipDepth;
	}

	public void setTipDirection(float tipWidth, float tipDepth) {
		this.tipWidth = tipWidth;
		this.tipDepth = tipDepth;
	}

	/** Extra tumble rate this glyph got on release, in degrees per tick. */
	public @NonNull Vector spinJitter() {
		return this.spinJitter;
	}

	public void setSpinJitter(@NonNull Vector spinJitter) {
		this.spinJitter = spinJitter;
	}
}
