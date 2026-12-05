package shizuku.textanimation.animation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;

import org.junit.Test;

public class GlyphSupportTest {
	@Test
	public void fullySupportedGlyphStays() {
		GlyphSupport.Result result = GlyphSupport.evaluate(grid(5, 3, true));

		assertTrue(result.stable());
		assertEquals(0.0F, result.tipWidth(), 0.0001F);
		assertEquals(0.0F, result.tipDepth(), 0.0001F);
	}

	@Test
	public void emptyGridIsStable() {
		assertTrue(GlyphSupport.evaluate(new boolean[0][0]).stable());
	}

	@Test
	public void centreOverTheEdgeTips() {
		boolean[][] supported = grid(5, 3, true);
		supported[2][1] = false;

		GlyphSupport.Result result = GlyphSupport.evaluate(supported);

		assertFalse(result.stable());
	}

	@Test
	public void majorityOverTheEdgeTips() {
		// Eight of fifteen samples hang over the edge while the centre sample still rests on a block.
		boolean[][] supported = grid(5, 3, true);
		for (int d = 0; d < 3; d++) {
			supported[3][d] = false;
			supported[4][d] = false;
		}
		supported[2][0] = false;
		supported[2][2] = false;

		GlyphSupport.Result result = GlyphSupport.evaluate(supported);

		assertFalse(result.stable());
		assertTrue(result.tipWidth() > 0.0F);
	}

	@Test
	public void halfSupportedWithHeldCentreStays() {
		// Only the outermost width column hangs over the edge, so the centre still rests on a block.
		boolean[][] supported = grid(5, 3, true);
		for (int d = 0; d < 3; d++) {
			supported[4][d] = false;
		}

		GlyphSupport.Result result = GlyphSupport.evaluate(supported);

		assertTrue(result.stable());
		assertTrue(result.tipWidth() > 0.0F);
	}

	@Test
	public void centreLineHangingOverTheEdgeTips() {
		// The centre still rests on a block and most of the glyph does too, but two of the five
		// samples along its centre line hang over the edge.
		boolean[][] supported = grid(5, 3, true);
		supported[3][1] = false;
		supported[4][1] = false;

		GlyphSupport.Result result = GlyphSupport.evaluate(supported);

		assertFalse(result.stable());
		assertTrue(result.tipWidth() > 0.0F);
	}

	@Test
	public void depthOverhangStays() {
		// The glyph is thin, so an overhang across its depth alone never tips it.
		boolean[][] supported = grid(5, 3, true);
		for (int w = 0; w < 5; w++) {
			supported[w][2] = false;
		}

		assertTrue(GlyphSupport.evaluate(supported).stable());
	}

	@Test
	public void tipDirectionFollowsTheUnsupportedSide() {
		boolean[][] lowSide = grid(5, 3, true);
		boolean[][] highSide = grid(5, 3, true);
		boolean[][] farSide = grid(5, 3, true);
		for (int d = 0; d < 3; d++) {
			lowSide[0][d] = false;
			highSide[4][d] = false;
		}
		for (int w = 0; w < 5; w++) {
			farSide[w][2] = false;
		}

		assertTrue(GlyphSupport.evaluate(lowSide).tipWidth() < 0.0F);
		assertTrue(GlyphSupport.evaluate(highSide).tipWidth() > 0.0F);
		assertTrue(GlyphSupport.evaluate(farSide).tipDepth() > 0.0F);
	}

	private static boolean[][] grid(int width, int depth, boolean value) {
		boolean[][] supported = new boolean[width][depth];
		for (boolean[] row : supported) {
			Arrays.fill(row, value);
		}

		return supported;
	}
}
