package shizuku.textanimation.animation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import shizuku.textanimation.animation.AnimationDefinition.Track;

public class CompositionTest {
	private static final String ENTRANCE = """
		{
			"duration": 60,
			"loop": true,
			"speed": 1.5,
			"tracks": [
				{"type": "fade", "role": "enter", "start": 10, "duration": 20, "stagger": 20, "from": 0, "to": 1}
			]
		}
		""";

	private static final String EXIT = """
		{
			"duration": 80,
			"delay": 30,
			"ping_pong": true,
			"tracks": [
				{"type": "fade", "role": "exit", "start": 40, "duration": 20, "stagger": 10, "from": 1, "to": 0}
			]
		}
		""";

	@Test
	public void exitStartsAfterTheEntrancePlusItsDelay() {
		AnimationDefinition entrance = AnimationDefinition.parse(ENTRANCE);
		AnimationDefinition exit = AnimationDefinition.parse(EXIT);

		AnimationDefinition combined = AnimationDefinition.compose(entrance, exit);

		assertEquals(2, combined.tracks().size());
		Track enter = combined.tracks().get(0);
		Track leave = combined.tracks().get(1);
		assertEquals(0.0F, enter.start(), 0.0001F);
		assertEquals(70.0F, leave.start(), 0.0001F);
		assertEquals(Phase.ENTER, enter.animationPhase());
		assertEquals(Phase.EXIT, leave.animationPhase());
		assertEquals(100.0F, combined.duration(), 0.0001F);
		assertEquals(0.0F, combined.delay(), 0.0001F);
		assertEquals(1.5F, combined.speed(), 0.0001F);
		assertTrue(combined.loop());
		assertFalse(combined.pingPong());
	}

	@Test
	public void combinedTimelineEvaluatesEntranceThenExit() {
		AnimationDefinition combined = AnimationDefinition.compose(AnimationDefinition.parse(ENTRANCE), AnimationDefinition.parse(EXIT));

		assertEquals(0.0F, AnimationEvaluator.evaluateAtTime(combined, 0.0F, 0, 1).opacity(), 0.0001F);
		assertEquals(1.0F, AnimationEvaluator.evaluateAtTime(combined, 20.0F, 0, 1).opacity(), 0.0001F);
		assertEquals(1.0F, AnimationEvaluator.evaluateAtTime(combined, 70.0F, 0, 1).opacity(), 0.0001F);
		assertEquals(0.0F, AnimationEvaluator.evaluateAtTime(combined, 90.0F, 0, 1).opacity(), 0.0001F);
	}

	@Test
	public void untaggedTracksPlayInBothRoles() {
		AnimationDefinition entrance = AnimationDefinition.parse("""
			{"duration": 30, "tracks": [{"type": "wave", "property": "translate", "duration": 10, "amplitude": [0, 1, 0], "frequency": 1}]}
			""");
		AnimationDefinition exit = AnimationDefinition.parse("""
			{"duration": 30, "tracks": [{"type": "fade", "duration": 10, "from": 1, "to": 0}]}
			""");

		AnimationDefinition combined = AnimationDefinition.compose(entrance, exit);

		assertEquals(2, combined.tracks().size());
		assertEquals(Phase.BOTH, combined.tracks().get(0).animationPhase());
		assertEquals(Phase.BOTH, combined.tracks().get(1).animationPhase());
		assertEquals(0.0F, combined.tracks().get(0).start(), 0.0001F);
		assertEquals(10.0F, combined.tracks().get(1).start(), 0.0001F);
		assertEquals(20.0F, combined.duration(), 0.0001F);
	}

	@Test
	public void anEntranceAlonePlaysEveryTrackAndAnExitAlonePlaysOnlyItsExitTracks() {
		AnimationDefinition entrance = AnimationDefinition.parse(ENTRANCE);
		AnimationDefinition exit = AnimationDefinition.parse(EXIT);

		assertSame(entrance, AnimationDefinition.compose(entrance, null));
		assertNull(AnimationDefinition.compose(null, null));

		AnimationDefinition alone = AnimationDefinition.compose(null, exit);
		assertEquals(1, alone.tracks().size());
		assertEquals(Phase.EXIT, alone.tracks().get(0).animationPhase());
		assertEquals(0.0F, alone.tracks().get(0).start(), 0.0001F);
		assertEquals(30.0F, alone.duration(), 0.0001F);
		assertEquals(30.0F, alone.delay(), 0.0001F);
		assertTrue(alone.pingPong());
		assertEquals(1.0F, AnimationEvaluator.evaluateAtTime(alone, 0.0F, 0, 1).opacity(), 0.0001F);
	}

	@Test
	public void anExitAloneSkipsTheEntranceTracksThatWouldHideTheText() {
		AnimationDefinition exit = AnimationDefinition.parse("""
			{
				"duration": 60,
				"tracks": [
					{"type": "fade", "role": "enter", "start": 0, "duration": 10, "from": 0, "to": 1},
					{"type": "fade", "role": "exit", "start": 40, "duration": 10, "from": 1, "to": 0}
				]
			}
			""");

		AnimationDefinition alone = AnimationDefinition.compose(null, exit);

		assertEquals(1, alone.tracks().size());
		assertEquals(Phase.EXIT, alone.tracks().get(0).animationPhase());
		assertEquals(0.0F, alone.tracks().get(0).start(), 0.0001F);
		assertEquals(10.0F, alone.duration(), 0.0001F);
		assertEquals(1.0F, AnimationEvaluator.evaluateAtTime(alone, 0.0F, 0, 1).opacity(), 0.0001F);
		assertEquals(0.0F, AnimationEvaluator.evaluateAtTime(alone, 10.0F, 0, 1).opacity(), 0.0001F);
	}

	@Test
	public void anExitAloneWithoutAnExitTrackStillPlaysEveryTrack() {
		AnimationDefinition exit = AnimationDefinition.parse("""
			{"duration": 60, "tracks": [{"type": "fade", "role": "enter", "start": 20, "duration": 10, "from": 1, "to": 0}]}
			""");

		AnimationDefinition alone = AnimationDefinition.compose(null, exit);

		assertEquals(1, alone.tracks().size());
		assertEquals(0.0F, alone.tracks().get(0).start(), 0.0001F);
		assertEquals(10.0F, alone.duration(), 0.0001F);
	}

	@Test
	public void anExitAloneDropsGlyphsThatAreAlreadyVisible() {
		AnimationDefinition exit = AnimationDefinition.parse("""
			{
				"duration": 60,
				"tracks": [
					{
						"type": "physics_fall",
						"role": "exit",
						"hold": 10,
						"detach": 4,
						"materialize": {"duration": 4, "from_scale": 0.3, "from_opacity": 0}
					}
				]
			}
			""");

		AnimationDefinition alone = AnimationDefinition.compose(null, exit);
		PhysicsFallTrack physics = (PhysicsFallTrack)alone.tracks().get(0);

		assertSame(PhysicsFallTrack.Materialize.IDENTITY, physics.materialize());
		assertEquals(0.0F, physics.start(), 0.0001F);
		assertEquals(10.0F + 4.0F + 1.0F, alone.duration(), 0.0001F);
	}

	@Test
	public void rejectsTwoPhysicsTracks() {
		AnimationDefinition entrance = AnimationDefinition.parse("""
			{"duration": 60, "tracks": [{"type": "physics_fall", "role": "enter"}]}
			""");
		AnimationDefinition exit = AnimationDefinition.parse("""
			{"duration": 60, "tracks": [{"type": "physics_fall", "role": "exit"}]}
			""");

		assertThrows(IllegalArgumentException.class, () -> AnimationDefinition.compose(entrance, exit));
	}

	@Test
	public void playsEveryTrackWhenARoleHasNone() {
		AnimationDefinition entrance = AnimationDefinition.parse("""
			{"duration": 60, "tracks": [{"type": "fade", "role": "exit"}]}
			""");
		AnimationDefinition exit = AnimationDefinition.parse("""
			{"duration": 60, "tracks": [{"type": "fade", "role": "enter"}]}
			""");

		AnimationDefinition combined = AnimationDefinition.compose(entrance, exit);

		assertEquals(2, combined.tracks().size());
		assertEquals(0.0F, combined.tracks().get(0).start(), 0.0001F);
		assertEquals(60.0F, combined.tracks().get(1).start(), 0.0001F);
		assertEquals(120.0F, combined.duration(), 0.0001F);
	}

	@Test
	public void keepsAPresetWhoseOnlyTrackHasTheOtherRole() {
		AnimationDefinition entrance = AnimationDefinition.parse("""
			{
				"duration": 60,
				"tracks": [
					{
						"type": "physics_fall",
						"role": "exit",
						"hold": 10,
						"detach": 4,
						"materialize": {"duration": 4, "from_scale": 0.3, "from_opacity": 0}
					}
				]
			}
			""");
		AnimationDefinition exit = AnimationDefinition.parse("""
			{"duration": 60, "tracks": [{"type": "fade", "role": "exit", "duration": 10, "from": 1, "to": 0}]}
			""");

		AnimationDefinition combined = AnimationDefinition.compose(entrance, exit);

		PhysicsFallTrack physics = (PhysicsFallTrack)combined.tracks().get(0);
		assertEquals(0.3F, physics.materialize().fromScale(), 0.0001F);
		assertEquals(1, combined.tracks().size() - 1);
	}

	@Test
	public void aLoopingTimelineStillReleasesTheLastGlyph() {
		AnimationDefinition entrance = AnimationDefinition.parse("""
			{"duration": 52, "loop": true, "tracks": [{"type": "fade", "role": "enter", "duration": 12, "stagger": 40, "from": 0, "to": 1}]}
			""");
		AnimationDefinition exit = AnimationDefinition.parse("""
			{"duration": 80, "tracks": [{"type": "physics_fall", "role": "exit", "stagger": 10, "hold": 20, "detach": 8}]}
			""");

		AnimationDefinition combined = AnimationDefinition.compose(entrance, exit);
		PhysicsFallTrack physics = (PhysicsFallTrack)combined.tracks().get(1);

		assertTrue(combined.loop());
		// A looping timeline never reaches its own duration, so the last glyph needs a tick past it.
		assertTrue(physics.releaseTime(7, 8) < combined.duration());
		assertEquals(physics.endTime(8) + 1.0F, combined.duration(), 0.0001F);
	}

	@Test
	public void extendsASingleDefinitionWhosePhysicsTrackEndsAtItsDuration() {
		AnimationDefinition definition = AnimationDefinition.parse("""
			{"duration": 38, "loop": true, "tracks": [{"type": "physics_fall", "stagger": 10, "hold": 20, "detach": 8}]}
			""");

		PhysicsFallTrack physics = (PhysicsFallTrack)definition.tracks().get(0);
		assertEquals(38.0F, physics.endTime(8), 0.0001F);
		assertEquals(39.0F, definition.duration(), 0.0001F);
	}

	@Test
	public void exitPhysicsDropsGlyphsThatAreAlreadyVisible() {
		AnimationDefinition entrance = AnimationDefinition.parse("""
			{"duration": 60, "tracks": [{"type": "fade", "role": "enter", "duration": 10, "from": 0, "to": 1}]}
			""");
		AnimationDefinition exit = AnimationDefinition.parse("""
			{
				"duration": 60,
				"tracks": [
					{
						"type": "physics_fall",
						"role": "exit",
						"hold": 10,
						"detach": 4,
						"materialize": {"duration": 4, "from_scale": 0.3, "from_opacity": 0}
					}
				]
			}
			""");

		AnimationDefinition combined = AnimationDefinition.compose(entrance, exit);

		PhysicsFallTrack physics = (PhysicsFallTrack)combined.tracks().get(1);
		assertEquals(10.0F, physics.start(), 0.0001F);
		assertSame(PhysicsFallTrack.Materialize.IDENTITY, physics.materialize());
		assertEquals(10.0F + 10.0F + 4.0F + 1.0F, combined.duration(), 0.0001F);
	}

	@Test
	public void entrancePhysicsKeepsItsOwnMaterialize() {
		AnimationDefinition entrance = AnimationDefinition.parse("""
			{
				"duration": 60,
				"tracks": [
					{
						"type": "physics_fall",
						"role": "enter",
						"hold": 10,
						"detach": 4,
						"materialize": {"duration": 4, "from_scale": 0.3, "from_opacity": 0}
					}
				]
			}
			""");
		AnimationDefinition exit = AnimationDefinition.parse("""
			{"duration": 60, "tracks": [{"type": "fade", "role": "exit", "duration": 10, "from": 1, "to": 0}]}
			""");

		AnimationDefinition combined = AnimationDefinition.compose(entrance, exit);

		PhysicsFallTrack physics = (PhysicsFallTrack)combined.tracks().get(0);
		assertEquals(0.3F, physics.materialize().fromScale(), 0.0001F);
		assertEquals(4.0F, physics.materialize().duration(), 0.0001F);
	}

	@Test
	public void playbackCombinesEntranceAndExit() {
		TextAnimationPlayback playback = new TextAnimationPlayback();
		playback.update(ENTRANCE, EXIT);

		AnimationDefinition combined = playback.getDefinition().orElseThrow();
		assertEquals(100.0F, combined.duration(), 0.0001F);
		assertEquals(2, combined.tracks().size());
	}

	@Test
	public void changingTheExitRestartsPlayback() {
		TextAnimationPlayback playback = new TextAnimationPlayback();
		playback.update(ENTRANCE, EXIT);
		playback.getDefinition();
		assertEquals(0.0F, playback.elapsedTicks(100, 0.0F), 0.0001F);
		assertEquals(5.0F, playback.elapsedTicks(105, 0.0F), 0.0001F);

		playback.update(ENTRANCE, """
			{"duration": 40, "tracks": [{"type": "fade", "role": "exit", "duration": 10, "from": 1, "to": 0}]}
			""");
		playback.getDefinition();
		assertEquals(0.0F, playback.elapsedTicks(105, 0.0F), 0.0001F);
	}

	@Test
	public void playbackFallsBackToStaticTextWhenTheCombinationFails() {
		TextAnimationPlayback playback = new TextAnimationPlayback();
		playback.update("""
			{"duration": 60, "tracks": [{"type": "physics_fall", "role": "enter"}]}
			""", """
			{"duration": 60, "tracks": [{"type": "physics_fall", "role": "exit"}]}
			""");

		assertTrue(playback.getDefinition().isEmpty());
	}
}
