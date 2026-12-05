package shizuku.textanimation.animation;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.Test;

import shizuku.textanimation.animation.AnimationDefinition.Track;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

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
		PhysicsFallTrack track = definition.tracks().stream()
			.filter(PhysicsFallTrack.class::isInstance)
			.map(PhysicsFallTrack.class::cast)
			.findFirst()
			.orElseThrow();

		assertFalse(definition.loop());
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
		assertTrue(track.materialize().duration() <= track.hold() + track.detach());
		assertTrue(track.endTime(4) <= definition.duration() + 0.001F);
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
