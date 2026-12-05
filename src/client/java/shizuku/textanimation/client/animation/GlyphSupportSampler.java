package shizuku.textanimation.client.animation;

import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import shizuku.textanimation.animation.GlyphSupport;

/** Measures how much of a resting glyph is still held up by the blocks under it. */
public final class GlyphSupportSampler {
	public static final int WIDTH_SAMPLES = 5;
	public static final int DEPTH_SAMPLES = 3;
	private static final double SUPPORT_ABOVE = 0.05;
	private static final double SUPPORT_BELOW = 0.1;
	private static final double PROBE = 0.01;
	private static final double FONT_UNIT = 0.025;
	private static final double GLYPH_HEIGHT_UNITS = 8.0;

	private GlyphSupportSampler() {
	}

	/** Samples the blocks under the footprint of a glyph whose entity rests at the given position. */
	public static GlyphSupport.Result sample(Level level, GlyphItemInfo info, double x, double y, double z) {
		double yaw = Math.toRadians(info.yawDegrees());
		double rightX = Math.cos(yaw);
		double rightZ = -Math.sin(yaw);
		double forwardX = -Math.sin(yaw);
		double forwardZ = -Math.cos(yaw);
		double halfWidth = info.advance() * FONT_UNIT * info.displayScale() / 2.0;
		double halfDepth = GLYPH_HEIGHT_UNITS * FONT_UNIT * info.displayScale() / 2.0;

		boolean[][] supported = new boolean[WIDTH_SAMPLES][DEPTH_SAMPLES];
		for (int w = 0; w < WIDTH_SAMPLES; w++) {
			double offsetWidth = offset(w, WIDTH_SAMPLES);
			for (int d = 0; d < DEPTH_SAMPLES; d++) {
				double offsetDepth = offset(d, DEPTH_SAMPLES);
				double sampleX = x + rightX * offsetWidth * halfWidth + forwardX * offsetDepth * halfDepth;
				double sampleZ = z + rightZ * offsetWidth * halfWidth + forwardZ * offsetDepth * halfDepth;
				supported[w][d] = isSupported(level, sampleX, y, sampleZ);
			}
		}

		return GlyphSupport.evaluate(supported);
	}

	/** World space direction a tipping glyph has to slide in, as a horizontal unit vector. */
	public static Vec3 tipDirection(GlyphItemInfo info) {
		double yaw = Math.toRadians(info.yawDegrees());
		double rightX = Math.cos(yaw);
		double rightZ = -Math.sin(yaw);
		double forwardX = -Math.sin(yaw);
		double forwardZ = -Math.cos(yaw);
		double width = info.tipWidth();
		double depth = info.tipDepth();
		double x = rightX * width + forwardX * depth;
		double z = rightZ * width + forwardZ * depth;
		double length = Math.sqrt(x * x + z * z);
		if (length < 1.0E-6) {
			return new Vec3(rightX, 0.0, rightZ);
		}

		return new Vec3(x / length, 0.0, z / length);
	}

	private static boolean isSupported(Level level, double x, double y, double z) {
		BlockHitResult hit = level.clip(new ClipContext(
			new Vec3(x, y + SUPPORT_ABOVE, z),
			new Vec3(x, y - SUPPORT_BELOW, z),
			ClipContext.Block.COLLIDER,
			ClipContext.Fluid.NONE,
			CollisionContext.empty()
		));
		if (hit.getType() == HitResult.Type.BLOCK) {
			return true;
		}

		// A sample that starts inside a taller neighbouring block cannot fall either, so a glyph
		// leaning against a wall counts as held instead of pushing into that wall forever.
		return !level.noCollision(new AABB(
			x - PROBE, y + SUPPORT_ABOVE, z - PROBE,
			x + PROBE, y + SUPPORT_ABOVE + PROBE, z + PROBE
		));
	}

	private static double offset(int index, int count) {
		return count == 1 ? 0.0 : (index / (double)(count - 1)) * 2.0 - 1.0;
	}
}
