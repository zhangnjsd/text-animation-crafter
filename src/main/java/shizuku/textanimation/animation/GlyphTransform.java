package shizuku.textanimation.animation;

public final class GlyphTransform {
	private float opacity = 1.0F;
	private float offsetX;
	private float offsetY;
	private float offsetZ;
	private float scaleX = 1.0F;
	private float scaleY = 1.0F;
	private float scaleZ = 1.0F;
	private float rotationX;
	private float rotationY;
	private float rotationZ;

	public void multiplyOpacity(float value) {
		opacity *= value;
	}

	public void addOffset(float x, float y, float z) {
		offsetX += x;
		offsetY += y;
		offsetZ += z;
	}

	public void multiplyScale(float x, float y, float z) {
		scaleX *= x;
		scaleY *= y;
		scaleZ *= z;
	}

	public void addRotation(float x, float y, float z) {
		rotationX += x;
		rotationY += y;
		rotationZ += z;
	}

	public float opacity() {
		return Math.max(0.0F, Math.min(1.0F, opacity));
	}

	public float offsetX() {
		return offsetX;
	}

	public float offsetY() {
		return offsetY;
	}

	public float offsetZ() {
		return offsetZ;
	}

	public float scaleX() {
		return scaleX;
	}

	public float scaleY() {
		return scaleY;
	}

	public float scaleZ() {
		return scaleZ;
	}

	public float rotationX() {
		return rotationX;
	}

	public float rotationY() {
		return rotationY;
	}

	public float rotationZ() {
		return rotationZ;
	}
}
