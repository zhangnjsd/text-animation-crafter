package shizuku.textanimation.animation;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.Test;

import shizuku.textanimation.animation.AnimationDefinition.Track;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class PresetTest {
	private static final Path PRESET_DIRECTORY = Path.of(
		"src/client/resources/assets/text-animation-crafter/text_animation"
	);

	@Test
	public void allPresetsParseAndFitTheirLoopDuration() throws Exception {
		try (Stream<Path> files = Files.list(PRESET_DIRECTORY)) {
			List<Path> presets = files.filter(path -> path.toString().endsWith(".json")).sorted().toList();
			assertTrue("Expected at least six built-in presets", presets.size() >= 6);

			for (Path preset : presets) {
				AnimationDefinition definition = AnimationDefinition.parse(Files.readString(preset));
				assertEquals(preset.toString(), 1, definition.version());
				assertTrue(preset.toString(), definition.duration() > 0.0F);

				for (Track track : definition.tracks()) {
					float completion = track instanceof PhysicsFallTrack physicsFall
						? physicsFall.endTime(8)
						: track.start() + track.duration() + track.stagger();
					assertTrue(
						preset + " track finishes after the loop duration: " + completion,
						completion <= definition.duration() + 0.001F
					);
				}
			}
		}
	}

	@Test
	public void physicsFallPresetSpawnsItemEntitiesOnce() throws Exception {
		AnimationDefinition definition = AnimationDefinition.parse(
			Files.readString(PRESET_DIRECTORY.resolve("physics_fall.json"))
		);
		List<PhysicsFallTrack> physicsTracks = definition.tracks().stream()
			.filter(PhysicsFallTrack.class::isInstance)
			.map(PhysicsFallTrack.class::cast)
			.toList();
		assertFalse("physics_fall preset has no physics_fall track", physicsTracks.isEmpty());
		PhysicsFallTrack track = physicsTracks.get(0);

		assertFalse(definition.loop());
		assertEquals(Phase.EXIT, track.animationPhase());
		assertEquals(0.0F, track.spin().y(), 0.0001F);
		assertEquals(0.0F, track.spin().z(), 0.0001F);
		assertEquals(10.0F, track.spin().x(), 0.0001F);
		assertEquals(6.0F, track.materialize().duration(), 0.0001F);
		assertEquals(0.0F, track.initialVelocity(), 0.0001F);
		assertEquals(20.0F, track.hold(), 0.0001F);
		assertEquals(8.0F, track.detach(), 0.0001F);
		assertEquals(18.0F, track.drop(), 0.0001F);
		assertEquals(60, track.lifetime());
		assertEquals(12.0F, track.fade(), 0.0001F);
		assertEquals(1.0F, track.jitter(), 0.0001F);
		assertTrue(track.materialize().duration() <= track.hold() + track.detach());
		assertTrue(track.endTime(4) <= definition.duration() + 0.001F);
	}

	@Test
	public void builtInPresetsDeclareTheirRoles() throws Exception {
		Map<String, List<Phase>> expected = Map.ofEntries(
			Map.entry("67.json", List.of(Phase.ENTER, Phase.ENTER, Phase.EXIT, Phase.EXIT)),
			Map.entry("67_swing.json", List.of(Phase.ENTER, Phase.BOTH, Phase.EXIT)),
			Map.entry("burn_light.json", List.of(Phase.ENTER, Phase.ENTER, Phase.ENTER, Phase.ENTER, Phase.EXIT, Phase.EXIT, Phase.EXIT)),
			Map.entry("channel_flip.json", List.of(Phase.ENTER, Phase.ENTER, Phase.ENTER, Phase.ENTER, Phase.EXIT, Phase.EXIT, Phase.EXIT, Phase.EXIT)),
			Map.entry("crt_power.json", List.of(Phase.ENTER, Phase.ENTER, Phase.ENTER, Phase.EXIT, Phase.EXIT, Phase.EXIT, Phase.EXIT)),
			Map.entry("fade_out.json", List.of(Phase.ENTER, Phase.EXIT)),
			Map.entry("fade_up.json", List.of(Phase.ENTER, Phase.ENTER, Phase.EXIT)),
			Map.entry("physics_fall.json", List.of(Phase.EXIT)),
			Map.entry("pop.json", List.of(Phase.ENTER, Phase.ENTER, Phase.EXIT)),
			Map.entry("roll_paper.json", List.of(Phase.ENTER, Phase.ENTER, Phase.EXIT, Phase.EXIT)),
			Map.entry("spiral.json", List.of(Phase.ENTER, Phase.ENTER, Phase.BOTH, Phase.BOTH, Phase.EXIT)),
			Map.entry("static_noise.json", List.of(Phase.ENTER, Phase.ENTER, Phase.ENTER, Phase.EXIT, Phase.EXIT, Phase.EXIT)),
			Map.entry("typewriter.json", List.of(Phase.ENTER, Phase.EXIT)),
			Map.entry("wave.json", List.of(Phase.BOTH, Phase.BOTH))
		);

		try (Stream<Path> files = Files.list(PRESET_DIRECTORY)) {
			List<Path> presets = files.filter(path -> path.toString().endsWith(".json")).sorted().toList();
			assertEquals(expected.keySet().size(), presets.size());

			for (Path preset : presets) {
				AnimationDefinition definition = AnimationDefinition.parse(Files.readString(preset));
				List<Phase> roles = definition.tracks().stream().map(track -> track.animationPhase()).toList();
				assertEquals(preset.toString(), expected.get(preset.getFileName().toString()), roles);
			}
		}
	}

	@Test
	public void everyPresetCanPlayAsAnExitFromTheVisibleRestState() throws Exception {
		for (Path preset : presets()) {
			AnimationDefinition exit = AnimationDefinition.compose(null, AnimationDefinition.parse(Files.readString(preset)));

			for (Track track : exit.tracks()) {
				assertNotEquals(preset + " plays an entrance track on the exit field", Phase.ENTER, track.animationPhase());
				if (track instanceof PhysicsFallTrack physicsFall) {
					assertSame(
						preset + " materializes the text again on the exit field",
						PhysicsFallTrack.Materialize.IDENTITY,
						physicsFall.materialize()
					);
				}
			}

			for (int index : new int[] {0, 7}) {
				assertRest(preset + " when the exit begins", AnimationEvaluator.evaluateAtTime(exit, 0.0F, index, 8));
			}
			assertUpright(preset + " when the exit begins", AnimationEvaluator.evaluateBodyAtTime(exit, 0.0F, 40.0F, 9.0F));
		}
	}

	@Test
	public void everyPresetWithAnExitTrackTakesTheTextOffScreen() throws Exception {
		for (Path preset : presets()) {
			AnimationDefinition definition = AnimationDefinition.parse(Files.readString(preset));
			boolean hasExitTrack = definition.tracks().stream().anyMatch(track -> track.animationPhase() == Phase.EXIT);
			if (!hasExitTrack) {
				continue;
			}

			AnimationDefinition exit = AnimationDefinition.compose(null, definition);
			List<PhysicsFallTrack> physicsFalls = exit.tracks().stream()
				.filter(PhysicsFallTrack.class::isInstance)
				.map(PhysicsFallTrack.class::cast)
				.toList();

			if (!physicsFalls.isEmpty()) {
				PhysicsFallTrack track = physicsFalls.get(0);
				assertTrue(
					preset + " releases its last glyph after the timeline ends",
					track.releaseTime(7, 8) < exit.duration()
				);
				continue;
			}

			for (int index : new int[] {0, 7}) {
				float opacity = AnimationEvaluator.evaluateAtTime(exit, exit.duration(), index, 8).opacity();
				assertEquals(preset + " still shows the text at the end of the exit", 0.0F, opacity, 0.001F);
			}
		}
	}

	@Test
	public void everyEntranceAndExitPairHandsOverVisibleText() throws Exception {
		List<AnimationDefinition> definitions = new ArrayList<>();
		for (Path preset : presets()) {
			definitions.add(AnimationDefinition.parse(Files.readString(preset)));
		}

		for (AnimationDefinition entrance : definitions) {
			for (AnimationDefinition exit : definitions) {
				String pair = entrance + " then " + exit;
				assertTrue(pair + " has no track that can play as an exit", exit.tracks().stream()
					.anyMatch(track -> track.animationPhase() != Phase.ENTER));

				if (hasPhysicsTrack(entrance) && hasPhysicsTrack(exit)) {
					try {
						AnimationDefinition.compose(entrance, exit);
						fail(pair + " accepted two physics_fall tracks");
					} catch (IllegalArgumentException expected) {
						// Two falling tracks cannot share one timeline, so the combination is rejected.
					}
					continue;
				}

				// compose keeps the entrance tracks in front of the exit tracks, and a role without any
				// track of its own falls back to every track of that definition.
				List<Track> entrancePart = entrance.tracks().stream()
					.filter(track -> track.animationPhase() != Phase.EXIT)
					.toList();
				if (entrancePart.isEmpty()) {
					entrancePart = entrance.tracks();
				}
				List<Track> exitPart = exit.tracks().stream()
					.filter(track -> track.animationPhase() != Phase.ENTER)
					.toList();
				if (exitPart.isEmpty()) {
					exitPart = exit.tracks();
				}

				AnimationDefinition combined = AnimationDefinition.compose(entrance, exit);
				List<Track> combinedTracks = combined.tracks();
				assertEquals(pair + " lost or duplicated a track", entrancePart.size() + exitPart.size(), combinedTracks.size());
				List<Track> combinedEntrance = combinedTracks.subList(0, entrancePart.size());
				List<Track> combinedExit = combinedTracks.subList(entrancePart.size(), combinedTracks.size());

				float exitStart = (float)combinedExit.stream().mapToDouble(track -> track.start()).min().orElse(Float.MAX_VALUE);
				float exitEnd = (float)combinedExit.stream().mapToDouble(track -> endOf(track, 8)).max().orElse(0.0);

				for (Track track : combinedEntrance) {
					assertTrue(pair + " runs the entrance into the exit", endOf(track, 8) <= exitStart + 0.001F);
				}
				assertTrue(pair + " cuts the exit short", combined.duration() >= exitEnd - 0.001F);

				for (int index : new int[] {0, 7}) {
					GlyphTransform handover = AnimationEvaluator.evaluateAtTime(combined, exitStart, index, 8);
					assertEquals(pair + " hides the text when the exit begins", 1.0F, handover.opacity(), 0.001F);
					assertRest(pair + " when the exit begins", handover);
				}
				assertUpright(pair + " when the exit begins", AnimationEvaluator.evaluateBodyAtTime(combined, exitStart, 40.0F, 9.0F));
			}
		}
	}

	@Test
	public void noPresetShowsAGlyphBeforeItsTransformStarts() throws Exception {
		for (Path preset : presets()) {
			AnimationDefinition definition = AnimationDefinition.parse(Files.readString(preset));

			for (int count : new int[] {2, 8, 12}) {
				for (int glyph = 0; glyph < count; glyph++) {
					for (float time = 0.0F; time <= definition.duration(); time += 0.5F) {
						GlyphTransform state = AnimationEvaluator.evaluateAtTime(definition, time, glyph, count);
						if (state.opacity() <= 0.05F) {
							continue;
						}

						for (Track track : definition.tracks()) {
							if (startsFromRest(track)) {
								continue;
							}
							float begins = track.start() + track.characterDelay(glyph, count);
							assertTrue(
								preset + " shows glyph " + glyph + " of " + count + " at t=" + time + " while "
									+ track.getClass().getSimpleName() + " still waits until t=" + begins,
								time >= begins
							);
						}
					}
				}
			}
		}
	}

	private static boolean startsFromRest(Track track) {
		if (track instanceof AnimationDefinition.FadeTrack fade) {
			return fade.from() == 1.0F;
		}
		if (track instanceof AnimationDefinition.TranslateTrack translate) {
			return isZero(translate.from());
		}
		if (track instanceof AnimationDefinition.ScaleTrack scale) {
			return isOne(scale.from());
		}
		if (track instanceof AnimationDefinition.RotateTrack rotate) {
			return isZero(rotate.from());
		}
		if (track instanceof AnimationDefinition.GlowTrack glow) {
			return glow.from() == 0.0F;
		}
		if (track instanceof AnimationDefinition.SixtySevenTrack sixtySeven) {
			// A swing starts halfway between its two leans, which is upright when they are opposite.
			return sixtySeven.mode() == AnimationDefinition.SixtySevenMode.SWING
				? sixtySeven.from() + sixtySeven.to() == 0.0F && sixtySeven.phase() == 0.0F
				: sixtySeven.from() == 0.0F;
		}
		return true;
	}

	private static boolean isZero(AnimationDefinition.Vector vector) {
		return vector.x() == 0.0F && vector.y() == 0.0F && vector.z() == 0.0F;
	}

	private static boolean isOne(AnimationDefinition.Vector vector) {
		return vector.x() == 1.0F && vector.y() == 1.0F && vector.z() == 1.0F;
	}

	private static List<Path> presets() throws Exception {
		try (Stream<Path> files = Files.list(PRESET_DIRECTORY)) {
			return files.filter(path -> path.toString().endsWith(".json")).sorted().toList();
		}
	}

	private static float endOf(Track track, int count) {
		return track instanceof PhysicsFallTrack physicsFall
			? physicsFall.endTime(count)
			: track.start() + track.stagger() + track.duration();
	}

	private static boolean hasPhysicsTrack(AnimationDefinition definition) {
		return definition.tracks().stream().anyMatch(PhysicsFallTrack.class::isInstance);
	}

	private static void assertRest(String what, GlyphTransform state) {
		assertEquals(what + " opacity", 1.0F, state.opacity(), 0.001F);
		assertEquals(what + " scaleX", 1.0F, state.scaleX(), 0.001F);
		assertEquals(what + " scaleY", 1.0F, state.scaleY(), 0.001F);
		assertEquals(what + " scaleZ", 1.0F, state.scaleZ(), 0.001F);
		assertEquals(what + " offsetX", 0.0F, state.offsetX(), 0.001F);
		assertEquals(what + " offsetY", 0.0F, state.offsetY(), 0.001F);
		assertEquals(what + " offsetZ", 0.0F, state.offsetZ(), 0.001F);
		assertEquals(what + " textScaleX", 1.0F, state.textScaleX(), 0.001F);
		assertEquals(what + " textScaleY", 1.0F, state.textScaleY(), 0.001F);
		assertEquals(what + " glow", 0.0F, state.glow(), 0.001F);
		assertEquals(what + " rotationX", 0.0F, java.lang.Math.abs(state.rotationX()) % 360.0F, 0.001F);
		assertEquals(what + " rotationY", 0.0F, java.lang.Math.abs(state.rotationY()) % 360.0F, 0.001F);
		assertEquals(what + " rotationZ", 0.0F, java.lang.Math.abs(state.rotationZ()) % 360.0F, 0.001F);
	}

	private static void assertUpright(String what, BodyTransform body) {
		assertTrue(what + " leans the text", body.isIdentity());
	}

	@Test
	public void wavePresetHasContinuousTransformBoundaries() throws Exception {
		AnimationDefinition definition = AnimationDefinition.parse(
			Files.readString(PRESET_DIRECTORY.resolve("wave.json"))
		);
		float startTime = definition.timeAt(0.0F);
		float endTime = definition.timeAt(definition.duration() - 0.001F);

		for (int index = 0; index < 8; index++) {
			GlyphTransform start = AnimationEvaluator.evaluate(definition, startTime, index, 8);
			GlyphTransform end = AnimationEvaluator.evaluate(definition, endTime, index, 8);
			assertEquals(start.offsetX(), end.offsetX(), 0.001F);
			assertEquals(start.offsetY(), end.offsetY(), 0.001F);
			assertEquals(start.offsetZ(), end.offsetZ(), 0.001F);
			assertEquals(start.rotationX(), end.rotationX(), 0.001F);
			assertEquals(start.rotationY(), end.rotationY(), 0.001F);
			assertEquals(start.rotationZ(), end.rotationZ(), 0.001F);
		}
	}

	@Test
	public void loopingPresetsHaveMatchingBoundaryOpacity() throws Exception {
		try (Stream<Path> files = Files.list(PRESET_DIRECTORY)) {
			List<Path> presets = files.filter(path -> path.toString().endsWith(".json")).sorted().toList();

			for (Path preset : presets) {
				AnimationDefinition definition = AnimationDefinition.parse(Files.readString(preset));
				if (!definition.loop()) {
					continue;
				}

				float startTime = definition.timeAt(0.0F);
				float endTime = definition.timeAt(definition.duration() - 0.001F);
				for (int index = 0; index < 8; index++) {
					float startOpacity = AnimationEvaluator
						.evaluate(definition, startTime, index, 8)
						.opacity();
					float endOpacity = AnimationEvaluator
						.evaluate(definition, endTime, index, 8)
						.opacity();
					assertEquals(preset + " opacity jumps at the loop boundary", startOpacity, endOpacity, 0.001F);
				}
			}
		}
	}
}
