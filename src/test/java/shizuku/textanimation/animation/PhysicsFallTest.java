package shizuku.textanimation.animation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PhysicsFallTest {
	@Test
	public void parsesPhysicsFallTrack() {
		AnimationDefinition definition = AnimationDefinition.parse("""
			{
				"duration": 100,
				"tracks": [
					{
						"type": "physics_fall",
						"start": 3,
						"duration": 80,
						"stagger": 9,
						"order": "reverse",
						"easing": "in_out_sine",
						"gravity": 0.1,
						"initial_velocity": 2,
						"height": 14,
						"drift": [1, 0.5, -0.25],
						"spin": [10, 20, 30],
						"ground": -2,
						"materialize": {
							"duration": 8,
							"from_scale": 0.1,
							"to_scale": 1.2,
							"from_opacity": 0.2,
							"to_opacity": 0.9
						}
					}
				]
			}
			""");

		assertTrue(definition.tracks().get(0) instanceof PhysicsFallTrack);
		PhysicsFallTrack track = (PhysicsFallTrack)definition.tracks().get(0);
		assertEquals(3.0F, track.start(), 0.0001F);
		assertEquals(80.0F, track.duration(), 0.0001F);
		assertEquals(9.0F, track.stagger(), 0.0001F);
		assertEquals(AnimationOrder.REVERSE, track.order());
		assertEquals(Easing.IN_OUT_SINE, track.easing());
		assertEquals(0.1F, track.gravity(), 0.0001F);
		assertEquals(2.0F, track.initialVelocity(), 0.0001F);
		assertEquals(14.0F, track.height(), 0.0001F);
		assertEquals(1.0F, track.drift().x(), 0.0001F);
		assertEquals(0.5F, track.drift().y(), 0.0001F);
		assertEquals(-0.25F, track.drift().z(), 0.0001F);
		assertEquals(10.0F, track.spin().x(), 0.0001F);
		assertEquals(-2.0F, track.ground(), 0.0001F);
		assertEquals(8.0F, track.materialize().duration(), 0.0001F);
		assertEquals(0.1F, track.materialize().fromScale(), 0.0001F);
		assertEquals(1.2F, track.materialize().toScale(), 0.0001F);
		assertEquals(0.2F, track.materialize().fromOpacity(), 0.0001F);
		assertEquals(0.9F, track.materialize().toOpacity(), 0.0001F);
	}

	@Test
	public void materializesBeforeFalling() {
		AnimationDefinition definition = AnimationDefinition.parse("""
			{
				"duration": 100,
				"tracks": [
					{
						"type": "physics_fall",
						"duration": 60,
						"gravity": 0.1,
						"height": 10,
						"easing": "out_quad",
						"materialize": {
							"duration": 10,
							"from_scale": 0.2,
							"to_scale": 1,
							"from_opacity": 0,
							"to_opacity": 1
						}
					}
				]
			}
			""");

		GlyphTransform start = AnimationEvaluator.evaluate(definition, 0.0F, 0, 1);
		assertEquals(0.0F, start.opacity(), 0.0001F);
		assertEquals(0.2F, start.scaleX(), 0.0001F);
		assertEquals(10.0F, start.offsetY(), 0.0001F);

		GlyphTransform middle = AnimationEvaluator.evaluate(definition, 5.0F, 0, 1);
		assertEquals(0.75F, middle.opacity(), 0.0001F);
		assertEquals(0.8F, middle.scaleX(), 0.0001F);
		assertEquals(10.0F, middle.offsetY(), 0.0001F);

		GlyphTransform materialized = AnimationEvaluator.evaluate(definition, 10.0F, 0, 1);
		assertEquals(1.0F, materialized.opacity(), 0.0001F);
		assertEquals(1.0F, materialized.scaleX(), 0.0001F);
		assertEquals(10.0F, materialized.offsetY(), 0.0001F);

		GlyphTransform falling = AnimationEvaluator.evaluate(definition, 15.0F, 0, 1);
		assertEquals(8.75F, falling.offsetY(), 0.0001F);
	}

	@Test
	public void staggersEachGrapheme() {
		AnimationDefinition definition = AnimationDefinition.parse("""
			{
				"duration": 100,
				"tracks": [
					{
						"type": "physics_fall",
						"duration": 60,
						"stagger": 10,
						"gravity": 0.1,
						"height": 10,
						"materialize": {"duration": 0, "from_scale": 1, "to_scale": 1, "from_opacity": 1, "to_opacity": 1}
					}
				]
			}
			""");
		PhysicsFallTrack track = (PhysicsFallTrack)definition.tracks().get(0);

		assertEquals(5.0F, track.characterDelay(1, 3), 0.0001F);
		assertEquals(0.0F, AnimationEvaluator.evaluate(definition, 0.0F, 1, 3).opacity(), 0.0001F);
		assertEquals(1.0F, AnimationEvaluator.evaluate(definition, 0.0F, 0, 3).opacity(), 0.0001F);
		assertEquals(8.75F, AnimationEvaluator.evaluate(definition, 5.0F, 0, 3).offsetY(), 0.0001F);
		assertEquals(10.0F, AnimationEvaluator.evaluate(definition, 5.0F, 1, 3).offsetY(), 0.0001F);
	}

	@Test
	public void clampsAtGroundWithoutBounce() {
		AnimationDefinition definition = AnimationDefinition.parse("""
			{
				"duration": 100,
				"tracks": [
					{
						"type": "physics_fall",
						"duration": 80,
						"gravity": 0.1,
						"height": 10,
						"drift": [1, 0, 0.5],
						"materialize": {"duration": 0, "from_scale": 1, "to_scale": 1, "from_opacity": 1, "to_opacity": 1}
					}
				]
			}
			""");
		PhysicsFallTrack track = (PhysicsFallTrack)definition.tracks().get(0);
		float impactTime = track.impactTime();

		assertEquals(14.142136F, impactTime, 0.0001F);
		assertEquals(0.0F, AnimationEvaluator.evaluate(definition, 15.0F, 0, 1).offsetY(), 0.0001F);
		assertEquals(0.0F, AnimationEvaluator.evaluate(definition, 20.0F, 0, 1).offsetY(), 0.0001F);
		assertEquals(0.0F, AnimationEvaluator.evaluate(definition, 40.0F, 0, 1).offsetY(), 0.0001F);
		assertEquals(impactTime, AnimationEvaluator.evaluate(definition, 20.0F, 0, 1).offsetX(), 0.0001F);
		assertEquals(impactTime * 0.5F, AnimationEvaluator.evaluate(definition, 20.0F, 0, 1).offsetZ(), 0.0001F);
	}

	@Test
	public void stopsRotationAtImpact() {
		AnimationDefinition definition = AnimationDefinition.parse("""
			{
				"duration": 100,
				"tracks": [
					{
						"type": "physics_fall",
						"duration": 80,
						"gravity": 0.1,
						"height": 10,
						"drift": [0.5, 0, 0.25],
						"spin": [10, 20, 30],
						"materialize": {"duration": 0, "from_scale": 1, "to_scale": 1, "from_opacity": 1, "to_opacity": 1}
					}
				]
			}
			""");

		GlyphTransform falling = AnimationEvaluator.evaluate(definition, 8.0F, 0, 1);
		GlyphTransform landed = AnimationEvaluator.evaluate(definition, 20.0F, 0, 1);
		GlyphTransform later = AnimationEvaluator.evaluate(definition, 40.0F, 0, 1);
		assertTrue(falling.rotationZ() < landed.rotationZ());
		assertEquals(landed.rotationX(), later.rotationX(), 0.0001F);
		assertEquals(landed.rotationY(), later.rotationY(), 0.0001F);
		assertEquals(landed.rotationZ(), later.rotationZ(), 0.0001F);
	}

	@Test
	public void rejectsDurationThatEndsBeforeImpact() {
		assertThrows(IllegalArgumentException.class, () -> AnimationDefinition.parse("""
			{
				"duration": 100,
				"tracks": [
					{
						"type": "physics_fall",
						"duration": 10,
						"gravity": 0.001,
						"height": 100,
						"materialize": {"duration": 0, "from_scale": 1, "to_scale": 1, "from_opacity": 1, "to_opacity": 1}
					}
				]
			}
			"""));
	}

	@Test
	public void rejectsInvalidPhysicsParameters() {
		assertThrows(IllegalArgumentException.class, () -> AnimationDefinition.parse("""
			{"duration": 20, "tracks": [{"type": "physics_fall", "gravity": 0}]}
			"""));
		assertThrows(IllegalArgumentException.class, () -> AnimationDefinition.parse("""
			{"duration": 20, "tracks": [{"type": "physics_fall", "duration": 5, "materialize": {"duration": 6}}]}
			"""));
		assertThrows(IllegalArgumentException.class, () -> AnimationDefinition.parse("""
			{"duration": 20, "tracks": [{"type": "physics_fall", "materialize": {"from_opacity": 2}}]}
			"""));
		assertThrows(IllegalArgumentException.class, () -> AnimationDefinition.parse("""
			{"duration": 20, "tracks": [{"type": "physics_fall", "materialize": {"from_scale": -1}}]}
			"""));
	}
}
