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
	private float textScaleX = 1.0F;
	private float textScaleY = 1.0F;
	private float glow;
	private float glowRadius;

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

	/** Scales the place of the grapheme in the text, so the whole text scales around its own centre. */
	public void multiplyTextScale(float x, float y) {
		textScaleX *= x;
		textScaleY *= y;
	}

	public void addGlow(float intensity, float radius) {
		glow += intensity;
		glowRadius = Math.max(glowRadius, radius);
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

	public float textScaleX() {
		return textScaleX;
	}

	public float textScaleY() {
		return textScaleY;
	}

	/**
	 * Horizontal offset that keeps the text centred while it is scaled as a whole.
	 *
	 * @param centerX the centre of the grapheme, in font pixels
	 * @param textCenterX the centre of the whole text, in font pixels
	 */
	public float textOffsetX(float centerX, float textCenterX) {
		return (textScaleX - 1.0F) * (centerX - textCenterX);
	}

	/**
	 * Vertical offset that keeps the text centred while it is scaled as a whole.
	 *
	 * @param centerY the centre of the grapheme, in font pixels
	 * @param textCenterY the centre of the whole text, in font pixels
	 */
	public float textOffsetY(float centerY, float textCenterY) {
		return (textScaleY - 1.0F) * (centerY - textCenterY);
	}

	/** Strength of the halo behind the grapheme, between 0 and 1. */
	public float glow() {
		return Math.max(0.0F, Math.min(1.0F, glow));
	}

	/** Size of the outermost halo copy, as a fraction of the grapheme size. */
	public float glowRadius() {
		return glowRadius;
	}
}
