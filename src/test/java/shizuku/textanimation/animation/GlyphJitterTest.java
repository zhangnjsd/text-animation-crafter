package shizuku.textanimation.animation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import shizuku.textanimation.animation.AnimationDefinition.Vector;

public class GlyphJitterTest {
	private static final float VELOCITY_LIMIT = 0.02F;
	private static final float SPIN_LIMIT = 3.0F;

	@Test
	public void zeroStrengthAddsNothing() {
		Vector velocity = GlyphJitter.velocity(0.0F, 1.0, 1.0);
		Vector spin = GlyphJitter.spin(0.0F, 1.0, -1.0, 0.5);

		assertEquals(0.0F, velocity.x(), 0.0F);
		assertEquals(0.0F, velocity.y(), 0.0F);
		assertEquals(0.0F, velocity.z(), 0.0F);
		assertEquals(0.0F, spin.x(), 0.0F);
		assertEquals(0.0F, spin.y(), 0.0F);
		assertEquals(0.0F, spin.z(), 0.0F);
	}

	@Test
	public void pushStaysInsideTheLimit() {
		for (int step = 0; step < 64; step++) {
			double angle = step * 0.37;
			double radius = step / 64.0;
			Vector velocity = GlyphJitter.velocity(1.0F, angle, radius);
			double speed = Math.hypot(velocity.x(), velocity.z());

			assertTrue(speed <= VELOCITY_LIMIT + 0.0001F);
			assertEquals(0.0F, velocity.y(), 0.0F);
		}
	}

	@Test
	public void fullPushUsesTheWholeLimit() {
		Vector velocity = GlyphJitter.velocity(1.0F, 0.0, 1.0);

		assertEquals(VELOCITY_LIMIT, velocity.x(), 0.0001F);
		assertEquals(0.0F, velocity.z(), 0.0001F);
	}

	@Test
	public void pushDirectionFollowsTheAngle() {
		Vector east = GlyphJitter.velocity(1.0F, 0.0, 1.0);
		Vector south = GlyphJitter.velocity(1.0F, Math.PI / 2.0, 1.0);

		assertTrue(east.x() > 0.0F);
		assertEquals(0.0F, east.z(), 0.0001F);
		assertEquals(0.0F, south.x(), 0.0001F);
		assertTrue(south.z() > 0.0F);
	}

	@Test
	public void tumbleStaysInsideTheLimit() {
		for (int step = 0; step < 64; step++) {
			double share = step / 32.0 - 1.0;
			Vector spin = GlyphJitter.spin(1.0F, share, -share, share * 0.5);

			assertTrue(Math.abs(spin.x()) <= SPIN_LIMIT + 0.0001F);
			assertTrue(Math.abs(spin.y()) <= SPIN_LIMIT + 0.0001F);
			assertTrue(Math.abs(spin.z()) <= SPIN_LIMIT + 0.0001F);
		}
	}

	@Test
	public void tumbleScalesWithStrength() {
		Vector half = GlyphJitter.spin(0.5F, 1.0, 0.0, 0.0);

		assertEquals(SPIN_LIMIT * 0.5F, half.x(), 0.0001F);
		assertEquals(0.0F, half.y(), 0.0F);
		assertEquals(0.0F, half.z(), 0.0F);
	}

	@Test
	public void outOfRangeRandomValuesAreClamped() {
		Vector velocity = GlyphJitter.velocity(1.0F, 0.0, 4.0);
		Vector spin = GlyphJitter.spin(1.0F, 7.0, -7.0, 0.0);

		assertEquals(VELOCITY_LIMIT, velocity.x(), 0.0001F);
		assertEquals(SPIN_LIMIT, spin.x(), 0.0001F);
		assertEquals(-SPIN_LIMIT, spin.y(), 0.0001F);
	}

	@Test
	public void invalidStrengthAddsNothing() {
		Vector velocity = GlyphJitter.velocity(-1.0F, 0.0, 1.0);
		Vector spin = GlyphJitter.spin(Float.NaN, 1.0, 1.0, 1.0);

		assertEquals(0.0F, velocity.x(), 0.0F);
		assertEquals(0.0F, spin.x(), 0.0F);
	}
}
