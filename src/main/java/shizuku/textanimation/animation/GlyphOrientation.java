package shizuku.textanimation.animation;

import org.joml.Matrix3f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * World orientation of a grapheme at the moment the display hands it over to an item entity.
 *
 * <p>The display draws in font space, where Y points down, and its pose mirrors every axis. An item
 * entity draws the same grapheme with Y pointing up. The orientation of the entity is therefore the
 * pose of the text with the Y axis flipped, which turns the mirrored pose back into a rotation.
 */
public final class GlyphOrientation {
	private GlyphOrientation() {
	}

	/**
	 * Returns the rotation an item entity needs so that its grapheme continues from {@code held},
	 * the pose of the display text that maps font space to world space.
	 */
	public static Quaternionf fromHeldPose(Matrix4fc held) {
		Vector3f right = new Vector3f();
		Vector3f down = new Vector3f();
		held.transformDirection(1.0F, 0.0F, 0.0F, right);
		held.transformDirection(0.0F, 1.0F, 0.0F, down);
		if (!isFinite(right) || !isFinite(down) || right.lengthSquared() < 1.0E-12F) {
			return new Quaternionf();
		}
		right.normalize();

		// The entity draws its grapheme with Y up, so the font axis that points down becomes -Y.
		Vector3f up = new Vector3f(down).negate();
		up.sub(new Vector3f(right).mul(right.dot(up)));
		if (up.lengthSquared() < 1.0E-12F) {
			// A degenerate pose leaves no usable up axis, so any axis across the glyph will do.
			up.set(Math.abs(right.y) > 0.9F ? 1.0F : 0.0F, Math.abs(right.y) > 0.9F ? 0.0F : 1.0F, 0.0F);
			up.sub(new Vector3f(right).mul(right.dot(up)));
		}
		up.normalize();
		// Scales in the pose can shear the axes, so the third axis is rebuilt instead of reused.
		Vector3f forward = new Vector3f(right).cross(up);

		// setFromNormalized reads the matrix row by row: the rotation it returns maps each unit axis
		// to the matching row, so the three axes of the glyph are written as rows here.
		Matrix3f basis = new Matrix3f().set(
			right.x, right.y, right.z,
			up.x, up.y, up.z,
			forward.x, forward.y, forward.z
		);
		Quaternionf rotation = new Quaternionf().setFromNormalized(basis);
		return isFinite(rotation) ? rotation : new Quaternionf();
	}

	private static boolean isFinite(Vector3f vector) {
		return Float.isFinite(vector.x) && Float.isFinite(vector.y) && Float.isFinite(vector.z);
	}

	private static boolean isFinite(Quaternionf rotation) {
		return Float.isFinite(rotation.x) && Float.isFinite(rotation.y)
			&& Float.isFinite(rotation.z) && Float.isFinite(rotation.w);
	}
}
