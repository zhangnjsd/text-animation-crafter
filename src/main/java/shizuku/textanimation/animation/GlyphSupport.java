package shizuku.textanimation.animation;

/**
 * Decides whether a glyph that came to rest is held up by the blocks under it. A glyph whose centre
 * hangs over an edge, whose centre line is mostly unsupported, or whose majority is unsupported, has
 * to tip over that edge and fall to the surface below.
 */
public final class GlyphSupport {
	/** How many samples of the centre line may hang over an edge before the glyph tips. */
	private static final int MAX_CENTRE_LINE_OVERHANG = 1;

	private GlyphSupport() {
	}

	/**
	 * @param supported support samples, indexed by width sample and then by depth sample; the middle
	 *                  entry of both axes is the centre of the glyph
	 */
	public static Result evaluate(boolean[][] supported) {
		int width = supported.length;
		int depth = width == 0 ? 0 : supported[0].length;
		if (width == 0 || depth == 0) {
			return new Result(true, 0.0F, 0.0F);
		}

		int centreDepth = depth / 2;
		int held = 0;
		int loose = 0;
		int centreLineLoose = 0;
		float tipWidth = 0.0F;
		float tipDepth = 0.0F;
		for (int w = 0; w < width; w++) {
			float offsetWidth = width == 1 ? 0.0F : (w / (float)(width - 1)) * 2.0F - 1.0F;
			for (int d = 0; d < depth; d++) {
				float offsetDepth = depth == 1 ? 0.0F : (d / (float)(depth - 1)) * 2.0F - 1.0F;
				if (supported[w][d]) {
					held++;
				} else {
					loose++;
					if (d == centreDepth) {
						centreLineLoose++;
					}
					tipWidth += offsetWidth;
					tipDepth += offsetDepth;
				}
			}
		}

		if (loose == 0) {
			return new Result(true, 0.0F, 0.0F);
		}

		boolean centreHeld = supported[width / 2][centreDepth];
		boolean stable = centreHeld
			&& centreLineLoose <= MAX_CENTRE_LINE_OVERHANG
			&& held * 2 >= width * depth;
		return new Result(stable, tipWidth / loose, tipDepth / loose);
	}

	/**
	 * @param stable   whether the glyph may stay where it landed
	 * @param tipWidth which side of the width the unsupported part leans to, in -1..1
	 * @param tipDepth which side of the depth the unsupported part leans to, in -1..1
	 */
	public record Result(boolean stable, float tipWidth, float tipDepth) {
	}
}
