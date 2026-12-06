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
						"stagger": 9,
						"order": "reverse",
						"easing": "in_out_sine",
						"initial_velocity": 2,
						"drift": [1, 0, -0.25],
						"spin": [10, 20, 30],
						"hold": 30,
						"detach": 5,
						"drop": 14,
						"lifetime": 70,
						"fade": 10,
						"jitter": 0.4,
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
		assertEquals(100.0F, track.duration(), 0.0001F);
		assertEquals(9.0F, track.stagger(), 0.0001F);
		assertEquals(AnimationOrder.REVERSE, track.order());
		assertEquals(Easing.IN_OUT_SINE, track.easing());
		assertEquals(2.0F, track.initialVelocity(), 0.0001F);
		assertEquals(1.0F, track.drift().x(), 0.0001F);
		assertEquals(0.0F, track.drift().y(), 0.0001F);
		assertEquals(-0.25F, track.drift().z(), 0.0001F);
		assertEquals(10.0F, track.spin().x(), 0.0001F);
		assertEquals(20.0F, track.spin().y(), 0.0001F);
		assertEquals(30.0F, track.spin().z(), 0.0001F);
		assertEquals(70, track.lifetime());
		assertEquals(30.0F, track.hold(), 0.0001F);
		assertEquals(5.0F, track.detach(), 0.0001F);
		assertEquals(14.0F, track.drop(), 0.0001F);
		assertEquals(10.0F, track.fade(), 0.0001F);
		assertEquals(0.4F, track.jitter(), 0.0001F);
		assertEquals(8.0F, track.materialize().duration(), 0.0001F);
		assertEquals(0.1F, track.materialize().fromScale(), 0.0001F);
		assertEquals(1.2F, track.materialize().toScale(), 0.0001F);
		assertEquals(0.2F, track.materialize().fromOpacity(), 0.0001F);
		assertEquals(0.9F, track.materialize().toOpacity(), 0.0001F);
	}

	@Test
	public void defaultDurationCoversStaggerHoldAndDetach() {
		AnimationDefinition definition = AnimationDefinition.parse("""
			{
				"duration": 40,
				"tracks": [{"type": "physics_fall", "stagger": 20, "lifetime": 60}]
			}
			""");
		PhysicsFallTrack track = (PhysicsFallTrack)definition.tracks().get(0);

		assertEquals(20.0F, track.hold(), 0.0001F);
		assertEquals(6.0F, track.detach(), 0.0001F);
		assertEquals(1.0F, track.jitter(), 0.0001F);
		assertEquals(46.0F, track.duration(), 0.0001F);
		assertEquals(46.0F, track.endTime(3), 0.0001F);
	}

	@Test
	public void staggersEachGrapheme() {
		AnimationDefinition definition = AnimationDefinition.parse("""
			{
				"duration": 100,
				"tracks": [{"type": "physics_fall", "start": 4, "stagger": 10, "lifetime": 40}]
			}
			""");
		PhysicsFallTrack track = (PhysicsFallTrack)definition.tracks().get(0);

		assertEquals(4.0F, track.spawnTime(0, 3), 0.0001F);
		assertEquals(9.0F, track.spawnTime(1, 3), 0.0001F);
		assertEquals(14.0F, track.spawnTime(2, 3), 0.0001F);
		assertEquals(24.0F, track.detachTime(0, 3), 0.0001F);
		assertEquals(30.0F, track.releaseTime(0, 3), 0.0001F);
		assertEquals(30.0F, track.endTime(1), 0.0001F);
		assertEquals(40.0F, track.endTime(3), 0.0001F);
		assertEquals(40.0F, track.restTime(), 0.0001F);
	}

	@Test
	public void evaluatorLeavesDisplayUntouched() {
		AnimationDefinition definition = AnimationDefinition.parse("""
			{
				"duration": 100,
				"tracks": [{"type": "physics_fall", "spin": [10, 0, 0], "drift": [1, 0, 1]}]
			}
			""");

		GlyphTransform transform = AnimationEvaluator.evaluate(definition, 30.0F, 0, 1);
		assertEquals(1.0F, transform.opacity(), 0.0001F);
		assertEquals(1.0F, transform.scaleX(), 0.0001F);
		assertEquals(0.0F, transform.offsetY(), 0.0001F);
		assertEquals(0.0F, transform.rotationX(), 0.0001F);
	}

	@Test
	public void legacyGravityAndHeightKeysAreIgnored() {
		AnimationDefinition definition = AnimationDefinition.parse("""
			{
				"duration": 100,
				"tracks": [{"type": "physics_fall", "gravity": 0.08, "height": 18, "ground": -2}]
			}
			""");

		assertTrue(definition.tracks().get(0) instanceof PhysicsFallTrack);
	}

	@Test
	public void rejectsInvalidPhysicsParameters() {
		assertThrows(IllegalArgumentException.class, () -> AnimationDefinition.parse("""
			{"duration": 20, "tracks": [{"type": "physics_fall", "lifetime": 0}]}
			"""));
		assertThrows(IllegalArgumentException.class, () -> AnimationDefinition.parse("""
			{"duration": 20, "tracks": [{"type": "physics_fall", "hold": 2, "detach": 2, "materialize": {"duration": 6}}]}
			"""));
		assertThrows(IllegalArgumentException.class, () -> AnimationDefinition.parse("""
			{"duration": 20, "tracks": [{"type": "physics_fall", "hold": -1}]}
			"""));
		assertThrows(IllegalArgumentException.class, () -> AnimationDefinition.parse("""
			{"duration": 20, "tracks": [{"type": "physics_fall", "drop": -1}]}
			"""));
		assertThrows(IllegalArgumentException.class, () -> AnimationDefinition.parse("""
			{"duration": 20, "tracks": [{"type": "physics_fall", "lifetime": 10, "fade": 20}]}
			"""));
		assertThrows(IllegalArgumentException.class, () -> AnimationDefinition.parse("""
			{"duration": 20, "tracks": [{"type": "physics_fall", "materialize": {"from_opacity": 2}}]}
			"""));
		assertThrows(IllegalArgumentException.class, () -> AnimationDefinition.parse("""
			{"duration": 20, "tracks": [{"type": "physics_fall", "materialize": {"from_scale": -1}}]}
			"""));
		assertThrows(IllegalArgumentException.class, () -> AnimationDefinition.parse("""
			{"duration": 20, "tracks": [{"type": "physics_fall", "jitter": -0.5}]}
			"""));
	}
}
