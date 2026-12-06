package shizuku.textanimation.animation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.Test;

public class GlyphOrientationTest {
	private static final float EPSILON = 1.0E-4F;

	/** The pose the display uses for unrotated text: a half turn around Y and a mirrored scale. */
	private static Matrix4f vanillaTextPose() {
		return new Matrix4f().rotateY((float)Math.PI).scale(-0.025F, -0.025F, -0.025F);
	}

	@Test
	public void unrotatedTextContinuesAsAnUnrotatedGlyph() {
		Quaternionf rotation = GlyphOrientation.fromHeldPose(vanillaTextPose());

		assertEquals(1.0F, lengthSquared(rotation), EPSILON);
		assertVector(new Vector3f(1.0F, 0.0F, 0.0F), rotation.transform(new Vector3f(1.0F, 0.0F, 0.0F)));
		assertVector(new Vector3f(0.0F, 1.0F, 0.0F), rotation.transform(new Vector3f(0.0F, 1.0F, 0.0F)));
	}

	@Test
	public void aDetachTiltInFontSpaceContinuesAsTheOppositeRotation() {
		Matrix4f held = vanillaTextPose().rotateZ((float)Math.toRadians(12.0F));

		Quaternionf rotation = GlyphOrientation.fromHeldPose(held);

		Vector3f fontRight = new Vector3f();
		held.transformDirection(1.0F, 0.0F, 0.0F, fontRight);
		fontRight.normalize();
		assertVector(fontRight, rotation.transform(new Vector3f(1.0F, 0.0F, 0.0F)));

		// Font Y points down, the entity draws Y up, so the down axis becomes the negative up axis.
		Vector3f fontDown = new Vector3f();
		held.transformDirection(0.0F, 1.0F, 0.0F, fontDown);
		fontDown.normalize();
		assertVector(fontDown.negate(), rotation.transform(new Vector3f(0.0F, 1.0F, 0.0F)));
	}

	@Test
	public void everyAxisOfTheGlyphKeepsItsWorldDirection() {
		Matrix4f held = vanillaTextPose()
			.rotateX((float)Math.toRadians(33.0F))
			.rotateY((float)Math.toRadians(-71.0F))
			.rotateZ((float)Math.toRadians(140.0F))
			.scale(1.7F, 1.7F, 1.7F);

		Quaternionf rotation = GlyphOrientation.fromHeldPose(held);

		Vector3f fontRight = new Vector3f();
		Vector3f fontDown = new Vector3f();
		Vector3f fontForward = new Vector3f();
		held.transformDirection(1.0F, 0.0F, 0.0F, fontRight);
		held.transformDirection(0.0F, 1.0F, 0.0F, fontDown);
		held.transformDirection(0.0F, 0.0F, 1.0F, fontForward);
		fontRight.normalize();
		fontDown.normalize();
		fontForward.normalize();

		assertVector(fontRight, rotation.transform(new Vector3f(1.0F, 0.0F, 0.0F)));
		assertVector(fontDown.negate(), rotation.transform(new Vector3f(0.0F, 1.0F, 0.0F)));
		assertVector(fontForward, rotation.transform(new Vector3f(0.0F, 0.0F, 1.0F)));
	}

	@Test
	public void aDegeneratePoseFallsBackToNoRotation() {
		Quaternionf rotation = GlyphOrientation.fromHeldPose(new Matrix4f().scale(0.0F, 0.0F, 0.0F));

		assertEquals(1.0F, lengthSquared(rotation), EPSILON);
		assertVector(new Vector3f(1.0F, 0.0F, 0.0F), rotation.transform(new Vector3f(1.0F, 0.0F, 0.0F)));
	}

	@Test
	public void aShearedPoseStillReturnsAUnitRotation() {
		Matrix4f held = vanillaTextPose().scale(2.0F, 0.5F, 1.0F);

		Quaternionf rotation = GlyphOrientation.fromHeldPose(held);

		assertEquals(1.0F, lengthSquared(rotation), EPSILON);
		Vector3f right = rotation.transform(new Vector3f(1.0F, 0.0F, 0.0F));
		Vector3f up = rotation.transform(new Vector3f(0.0F, 1.0F, 0.0F));
		assertEquals(0.0F, right.dot(up), EPSILON);
		assertTrue(Float.isFinite(rotation.x) && Float.isFinite(rotation.w));
	}

	private static float lengthSquared(Quaternionf rotation) {
		return rotation.x * rotation.x + rotation.y * rotation.y + rotation.z * rotation.z + rotation.w * rotation.w;
	}

	private static void assertVector(Vector3f expected, Vector3f actual) {
		assertEquals(expected.x, actual.x, EPSILON);
		assertEquals(expected.y, actual.y, EPSILON);
		assertEquals(expected.z, actual.z, EPSILON);
	}
}
