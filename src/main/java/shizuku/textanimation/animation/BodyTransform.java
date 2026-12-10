package shizuku.textanimation.animation;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;

import shizuku.textanimation.animation.AnimationDefinition.SixtySevenTrack;
import shizuku.textanimation.animation.AnimationDefinition.Vector;

/**
 * The pose of the whole text block, shared by every grapheme. It works in font space, where the
 * block spans from the origin to the width and height of the text, and is applied on top of the
 * pose of the display before the graphemes are placed.
 */
public final class BodyTransform {
	private static final float EPSILON = 1.0E-5F;

	private final Matrix4f matrix = new Matrix4f();

	/**
	 * Adds the lean of a 67 track: every point moves by its distance from the pivot along the axis,
	 * in the direction of the displacement, so the pivot stays in place.
	 *
	 * @param amount how far the text leans
	 * @param textWidth the width of the text block in font pixels
	 * @param textHeight the height of the text block in font pixels
	 */
	public void addShear(SixtySevenTrack track, float amount, float textWidth, float textHeight) {
		if (Math.abs(amount) < EPSILON) {
			return;
		}
		Vector direction = track.direction();
		Vector axis = track.axis();
		float pivotX = textWidth / 2.0F + track.anchor().x();
		float pivotY = textHeight / 2.0F + track.anchor().y();
		float offset = -(axis.x() * pivotX + axis.y() * pivotY);
		float dx = amount * direction.x();
		float dy = amount * direction.y();
		float dz = amount * direction.z();
		// A point moves by (dx, dy, dz) * (axis . point + offset), so the pose is the identity plus the
		// outer product of that displacement and the row (axis, offset).
		Matrix4f shear = new Matrix4f()
			.m00(1.0F + dx * axis.x()).m10(dx * axis.y()).m20(0.0F)
			.m01(dy * axis.x()).m11(1.0F + dy * axis.y()).m21(0.0F)
			.m02(dz * axis.x()).m12(dz * axis.y()).m22(1.0F)
			.m30(dx * offset).m31(dy * offset).m32(dz * offset);
		matrix.set(shear.mul(matrix));
	}

	/**
	 * Adds the stretch of a 67 track: every point moves away from the pivot along the axes of the
	 * text, by a share of its distance from the pivot that follows the lean of the track, so the
	 * pivot stays in place.
	 *
	 * @param amount how far the text leans
	 * @param textWidth the width of the text block in font pixels
	 * @param textHeight the height of the text block in font pixels
	 */
	public void addStretch(SixtySevenTrack track, float amount, float textWidth, float textHeight) {
		Vector stretch = track.stretch();
		if (Math.abs(amount) < EPSILON || (stretch.x() == 0.0F && stretch.y() == 0.0F && stretch.z() == 0.0F)) {
			return;
		}
		float pivotX = textWidth / 2.0F + track.anchor().x();
		float pivotY = textHeight / 2.0F + track.anchor().y();
		float x = 1.0F + stretch.x() * amount;
		float y = 1.0F + stretch.y() * amount;
		float z = 1.0F + stretch.z() * amount;
		// A point moves by (factor - 1) * (point - pivot) on every axis, so the pose is a scale
		// around the pivot.
		Matrix4f scale = new Matrix4f()
			.m00(x).m11(y).m22(z)
			.m30((1.0F - x) * pivotX).m31((1.0F - y) * pivotY);
		matrix.set(scale.mul(matrix));
	}

	/** Whether the text block still stands where the display puts it. */
	public boolean isIdentity() {
		return near(matrix.m00(), 1.0F) && near(matrix.m11(), 1.0F) && near(matrix.m22(), 1.0F) && near(matrix.m33(), 1.0F)
			&& near(matrix.m01(), 0.0F) && near(matrix.m02(), 0.0F) && near(matrix.m03(), 0.0F)
			&& near(matrix.m10(), 0.0F) && near(matrix.m12(), 0.0F) && near(matrix.m13(), 0.0F)
			&& near(matrix.m20(), 0.0F) && near(matrix.m21(), 0.0F) && near(matrix.m23(), 0.0F)
			&& near(matrix.m30(), 0.0F) && near(matrix.m31(), 0.0F) && near(matrix.m32(), 0.0F);
	}

	/** The pose of the text block, for the renderer to apply. */
	public Matrix4fc pose() {
		return matrix;
	}

	private static boolean near(float value, float expected) {
		return Math.abs(value - expected) <= EPSILON;
	}
}
