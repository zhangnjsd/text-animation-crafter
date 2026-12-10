package shizuku.textanimation.animation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.Map;

import net.minecraft.resources.Identifier;

import org.junit.Test;

import shizuku.textanimation.animation.AnimationDefinition.FadeTrack;
import shizuku.textanimation.animation.AnimationDefinition.GlowTrack;
import shizuku.textanimation.animation.AnimationDefinition.TranslateTrack;

public class AnimationDefinitionTest {
	@Test
	public void parsesCompositeDefinition() {
		AnimationDefinition definition = AnimationDefinition.parse("""
			{
				"version": 1,
				"duration": 20,
				"delay": 2,
				"speed": 1.5,
				"loop": true,
				"tracks": [
					{"type": "fade", "from": 0, "to": 1, "duration": 4, "stagger": 2},
					{"type": "translate", "from": [0, 1, 0], "to": [0, 0, 0], "duration": 4}
				]
			}
			""");

		assertEquals(1, definition.version());
		assertEquals(20.0F, definition.duration(), 0.0001F);
		assertEquals(2.0F, definition.delay(), 0.0001F);
		assertEquals(1.5F, definition.speed(), 0.0001F);
		assertTrue(definition.loop());
		assertFalse(definition.pingPong());
		assertEquals(2, definition.tracks().size());
		assertTrue(definition.tracks().get(0) instanceof FadeTrack);
		assertTrue(definition.tracks().get(1) instanceof TranslateTrack);
	}

	@Test
	public void rejectsUnsupportedVersionAndUnknownTrack() {
		assertThrows(IllegalArgumentException.class, () -> AnimationDefinition.parse("""
			{"version": 2, "duration": 10, "tracks": [{"type": "fade"}]}
			"""));
		assertThrows(IllegalArgumentException.class, () -> AnimationDefinition.parse("""
			{"duration": 10, "tracks": [{"type": "unknown"}]}
			"""));
		assertThrows(IllegalArgumentException.class, () -> AnimationDefinition.parse("""
			{"duration": 10, "tracks": [{"type": "wave", "property": "translate", "amplitude": [0, 1, 0], "phase": 2}]}
			"""));
	}

	@Test
	public void evaluatesForwardStagger() {
		AnimationDefinition definition = AnimationDefinition.parse("""
			{"duration": 10, "tracks": [{"type": "fade", "duration": 4, "stagger": 2, "from": 0, "to": 1}]}
			""");

		assertEquals(0.0F, AnimationEvaluator.evaluate(definition, 0.0F, 0, 3).opacity(), 0.0001F);
		assertEquals(0.5F, AnimationEvaluator.evaluate(definition, 2.0F, 0, 3).opacity(), 0.0001F);
		assertEquals(0.25F, AnimationEvaluator.evaluate(definition, 2.0F, 1, 3).opacity(), 0.0001F);
		assertEquals(1.0F, AnimationEvaluator.evaluate(definition, 6.0F, 1, 3).opacity(), 0.0001F);
	}

	@Test
	public void centerOrderStartsAtMiddle() {
		AnimationDefinition definition = AnimationDefinition.parse("""
			{"duration": 10, "tracks": [{"type": "translate", "duration": 2, "stagger": 2, "order": "center", "from": [0, 0, 0], "to": [0, 10, 0]}]}
			""");

		assertEquals(10.0F, AnimationEvaluator.evaluate(definition, 4.0F, 2, 5).offsetY(), 0.0001F);
		assertEquals(0.0F, AnimationEvaluator.evaluate(definition, 0.0F, 0, 5).offsetY(), 0.0001F);
		assertEquals(0.0F, AnimationOrder.CENTER.weight(2, 5), 0.0001F);
		assertEquals(1.0F, AnimationOrder.CENTER.weight(0, 5), 0.0001F);
		assertEquals(0.0F, AnimationOrder.EDGES.weight(0, 5), 0.0001F);
		assertEquals(1.0F, AnimationOrder.EDGES.weight(2, 5), 0.0001F);
	}

	@Test
	public void loopsAndPingPongs() {
		AnimationDefinition loop = AnimationDefinition.parse("""
			{"duration": 20, "loop": true, "tracks": [{"type": "fade"}]}
			""");
		assertEquals(5.0F, loop.timeAt(25.0F), 0.0001F);

		AnimationDefinition pingPong = AnimationDefinition.parse("""
			{"duration": 20, "ping_pong": true, "tracks": [{"type": "fade"}]}
			""");
		assertTrue(pingPong.loop());
		assertEquals(15.0F, pingPong.timeAt(25.0F), 0.0001F);
		assertEquals(5.0F, pingPong.timeAt(35.0F), 0.0001F);
	}

	@Test
	public void composesTracks() {
		AnimationDefinition definition = AnimationDefinition.parse("""
			{
				"duration": 10,
				"tracks": [
					{"type": "fade", "from": 0.5, "to": 1},
					{"type": "fade", "from": 0.25, "to": 1},
					{"type": "scale", "from": 2, "to": 2},
					{"type": "scale", "from": 0.5, "to": 0.5}
				]
			}
			""");

		GlyphTransform transform = AnimationEvaluator.evaluate(definition, 10.0F, 0, 1);
		assertEquals(1.0F, transform.opacity(), 0.0001F);
		assertEquals(1.0F, transform.scaleX(), 0.0001F);
		assertEquals(1.0F, transform.scaleY(), 0.0001F);
		assertEquals(1.0F, transform.scaleZ(), 0.0001F);
	}

	@Test
	public void waveIsZeroOutsideItsTrack() {
		AnimationDefinition definition = AnimationDefinition.parse("""
			{"duration": 20, "tracks": [{"type": "wave", "property": "translate", "start": 5, "duration": 10, "amplitude": [0, 2, 0], "frequency": 1}]}
			""");

		assertEquals(0.0F, AnimationEvaluator.evaluate(definition, 2.0F, 0, 1).offsetY(), 0.0001F);
		assertEquals(0.0F, AnimationEvaluator.evaluate(definition, 18.0F, 0, 1).offsetY(), 0.0001F);
	}

	@Test
	public void waveAppliesEasingWithinEachCycle() {
		AnimationDefinition definition = AnimationDefinition.parse("""
			{"duration": 10, "tracks": [{"type": "wave", "property": "translate", "duration": 10, "amplitude": [0, 1, 0], "frequency": 1, "easing": "in_quad"}]}
			""");

		float expected = (float)Math.sin(0.0625F * Math.PI * 2.0);
		assertEquals(expected, AnimationEvaluator.evaluate(definition, 2.5F, 0, 1).offsetY(), 0.0001F);
	}

	@Test
	public void everyEasingHitsBothEndpoints() {
		for (Easing easing : Easing.values()) {
			assertEquals(easing.name(), 0.0F, easing.apply(0.0F), 0.0001F);
			assertEquals(easing.name(), 1.0F, easing.apply(1.0F), 0.0001F);
		}
		assertEquals(0.5F, Easing.IN_OUT_BACK.apply(0.5F), 0.0001F);
		assertEquals(0.5F, Easing.IN_OUT_ELASTIC.apply(0.5F), 0.0001F);
	}

	@Test
	public void randomOrderIsDeterministic() {
		float first = AnimationOrder.RANDOM.weight(7, 20);
		float second = AnimationOrder.RANDOM.weight(8, 20);

		assertTrue(first >= 0.0F && first < 1.0F);
		assertTrue(second >= 0.0F && second < 1.0F);
		assertTrue(first != second);
		assertEquals(first, AnimationOrder.RANDOM.weight(7, 20), 0.0F);
	}

	@Test
	public void parsesTrackRoles() {
		AnimationDefinition definition = AnimationDefinition.parse("""
			{
				"duration": 30,
				"tracks": [
					{"type": "fade", "role": "enter"},
					{"type": "fade", "role": "out"},
					{"type": "fade"}
				]
			}
			""");

		assertEquals(Phase.ENTER, definition.tracks().get(0).animationPhase());
		assertEquals(Phase.EXIT, definition.tracks().get(1).animationPhase());
		assertEquals(Phase.BOTH, definition.tracks().get(2).animationPhase());
		assertTrue(Phase.ENTER.playsIn(Phase.ENTER));
		assertFalse(Phase.ENTER.playsIn(Phase.EXIT));
		assertTrue(Phase.BOTH.playsIn(Phase.EXIT));
		assertThrows(IllegalArgumentException.class, () -> AnimationDefinition.parse("""
			{"duration": 10, "tracks": [{"type": "fade", "role": "sideways"}]}
			"""));
	}

	@Test
	public void playbackPersistsAcrossRenderStateFrames() {
		TextAnimationPlayback playback = new TextAnimationPlayback();
		playback.update("""
			{"duration": 20, "loop": true, "tracks": [{"type": "fade"}]}
			""", "");

		assertTrue(playback.getDefinition().isPresent());
		assertEquals(0.0F, playback.elapsedTicks(100, 0.5F), 0.0001F);
		assertEquals(5.0F, playback.elapsedTicks(105, 0.5F), 0.0001F);
		assertEquals(9.5F, playback.elapsedTicks(110, 0.0F), 0.0001F);
	}

	@Test
	public void playbackTracksSubTickStartTime() {
		TextAnimationPlayback playback = new TextAnimationPlayback();
		playback.update("""
			{"duration": 20, "tracks": [{"type": "fade"}]}
			""", "");
		playback.getDefinition();

		assertEquals(0.0F, playback.elapsedTicks(100, 0.9F), 0.0001F);
		assertEquals(0.2F, playback.elapsedTicks(101, 0.1F), 0.0001F);
	}

	@Test
	public void changingAnimationDataRestartsPlayback() {
		TextAnimationPlayback playback = new TextAnimationPlayback();
		playback.update("""
			{"duration": 20, "tracks": [{"type": "fade"}]}
			""", "");
		playback.getDefinition();
		assertEquals(0.0F, playback.elapsedTicks(100, 0.0F), 0.0001F);
		assertEquals(5.0F, playback.elapsedTicks(105, 0.0F), 0.0001F);

		playback.update("""
			{"duration": 20, "tracks": [{"type": "translate", "from": [0, 1, 0], "to": [0, 0, 0]}]}
			""", "");
		playback.getDefinition();
		assertEquals(0.0F, playback.elapsedTicks(105, 0.0F), 0.0001F);
	}

	@Test
	public void extendedDurationControlsLoopPhase() {
		AnimationDefinition definition = AnimationDefinition.parse("""
			{"duration": 20, "loop": true, "tracks": [{"type": "fade", "duration": 20}]}
			""");

		assertEquals(5.0F, definition.timeAt(25.0F), 0.0001F);
		assertEquals(25.0F, definition.timeAt(25.0F, 40.0F), 0.0001F);
		assertEquals(1.0F, AnimationEvaluator.evaluateAtTime(definition, 25.0F, 0, 1).opacity(), 0.0001F);
	}

	@Test
	public void scaleAroundAPivotKeepsThePivotInPlace() {
		AnimationDefinition definition = AnimationDefinition.parse("""
			{"duration": 10, "tracks": [{"type": "scale", "duration": 10, "from": [1, 0.5, 1], "to": [1, 1, 1], "pivot": [0, -5]}]}
			""");

		GlyphTransform start = AnimationEvaluator.evaluate(definition, 0.0F, 0, 1);
		assertEquals(0.5F, start.scaleY(), 0.0001F);
		assertEquals(-2.5F, start.offsetY(), 0.0001F);
		// The pivot is at offset + scale * pivot, so it never moves while the grapheme grows.
		assertEquals(-5.0F, start.offsetY() + start.scaleY() * -5.0F, 0.0001F);
		assertEquals(1.0F, start.textScaleY(), 0.0001F);

		GlyphTransform end = AnimationEvaluator.evaluate(definition, 10.0F, 0, 1);
		assertEquals(1.0F, end.scaleY(), 0.0001F);
		assertEquals(0.0F, end.offsetY(), 0.0001F);
	}

	@Test
	public void textScopeScaleConvergesTowardsTheTextCentre() {
		AnimationDefinition definition = AnimationDefinition.parse("""
			{"duration": 10, "tracks": [{"type": "scale", "duration": 10, "from": [0.5, 1, 1], "to": [1, 1, 1], "scope": "text"}]}
			""");

		GlyphTransform start = AnimationEvaluator.evaluate(definition, 0.0F, 0, 1);
		// The text scope scales each grapheme as well, and moves it as if the whole text were scaled.
		assertEquals(0.5F, start.scaleX(), 0.0001F);
		assertEquals(0.5F, start.textScaleX(), 0.0001F);
		assertEquals(-5.0F, start.textOffsetX(10.0F, 0.0F), 0.0001F);
		assertEquals(0.0F, start.textOffsetX(0.0F, 0.0F), 0.0001F);
		assertEquals(1.0F, AnimationEvaluator.evaluate(definition, 10.0F, 0, 1).textScaleX(), 0.0001F);
	}

	@Test
	public void rejectsMalformedPivotAndScope() {
		assertThrows(IllegalArgumentException.class, () -> AnimationDefinition.parse("""
			{"duration": 10, "tracks": [{"type": "scale", "pivot": [0, 1, 2]}]}
			"""));
		assertThrows(IllegalArgumentException.class, () -> AnimationDefinition.parse("""
			{"duration": 10, "tracks": [{"type": "scale", "pivot": 3}]}
			"""));
		assertThrows(IllegalArgumentException.class, () -> AnimationDefinition.parse("""
			{"duration": 10, "tracks": [{"type": "scale", "scope": "screen"}]}
			"""));
	}

	@Test
	public void parsesAndEvaluatesGlow() {
		AnimationDefinition definition = AnimationDefinition.parse("""
			{
				"duration": 20,
				"tracks": [
					{"type": "glow", "duration": 10, "from": 1, "to": 0},
					{"type": "glow", "duration": 10, "from": 0, "to": 0.5, "radius": 0.8}
				]
			}
			""");

		assertTrue(definition.tracks().get(0) instanceof GlowTrack);
		GlyphTransform start = AnimationEvaluator.evaluate(definition, 0.0F, 0, 1);
		assertEquals(1.0F, start.glow(), 0.0001F);
		// The widest halo of the timeline wins, whatever the strength of each track is.
		assertEquals(0.8F, start.glowRadius(), 0.0001F);

		GlyphTransform end = AnimationEvaluator.evaluate(definition, 20.0F, 0, 1);
		assertEquals(0.5F, end.glow(), 0.0001F);
		assertEquals(0.8F, end.glowRadius(), 0.0001F);
		// Two halos at full strength never add up to more than one.
		assertEquals(1.0F, AnimationEvaluator.evaluate(AnimationDefinition.parse("""
			{"duration": 10, "tracks": [{"type": "glow", "from": 1, "to": 1}, {"type": "glow", "from": 1, "to": 1}]}
			"""), 0.0F, 0, 1).glow(), 0.0001F);
		assertEquals(0.3F, AnimationEvaluator.evaluate(AnimationDefinition.parse("""
			{"duration": 10, "tracks": [{"type": "glow", "duration": 10, "from": 1, "to": 0}]}
			"""), 0.0F, 0, 1).glowRadius(), 0.0001F);
		assertThrows(IllegalArgumentException.class, () -> AnimationDefinition.parse("""
			{"duration": 10, "tracks": [{"type": "glow", "radius": 2.5}]}
			"""));
		assertThrows(IllegalArgumentException.class, () -> AnimationDefinition.parse("""
			{"duration": 10, "tracks": [{"type": "glow", "from": 2}]}
			"""));
	}

	@Test
	public void rejectsMultiplePhysicsTracks() {
		assertThrows(IllegalArgumentException.class, () -> AnimationDefinition.parse("""
			{
				"duration": 100,
				"tracks": [
					{"type": "physics_fall"},
					{"type": "physics_fall"}
				]
			}
			"""));
	}

	@Test
	public void reloadingProfilesRestartsPlayback() {
		Identifier profileId = Identifier.fromNamespaceAndPath("test", "playback_reload");
		AnimationDefinition first = AnimationDefinition.parse("""
			{"duration": 20, "tracks": [{"type": "fade"}]}
			""");
		AnimationDefinition second = AnimationDefinition.parse("""
			{"duration": 20, "tracks": [{"type": "translate", "from": [0, 1, 0], "to": [0, 0, 0]}]}
			""");
		TextAnimationProfiles.replaceProfiles(Map.of(profileId, first));

		TextAnimationPlayback playback = new TextAnimationPlayback();
		playback.update("test:playback_reload", "");
		assertTrue(playback.getDefinition().isPresent());
		assertEquals(0.0F, playback.elapsedTicks(100, 0.0F), 0.0001F);
		assertEquals(5.0F, playback.elapsedTicks(105, 0.0F), 0.0001F);

		TextAnimationProfiles.replaceProfiles(Map.of(profileId, second));
		assertTrue(playback.getDefinition().isPresent());
		assertEquals(0.0F, playback.elapsedTicks(105, 0.0F), 0.0001F);
		assertEquals(5.0F, playback.elapsedTicks(110, 0.0F), 0.0001F);
	}
}
