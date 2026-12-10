package shizuku.textanimation.animation;

import org.joml.Vector3f;
import org.junit.Test;

import shizuku.textanimation.animation.AnimationDefinition.SixtySevenMode;
import shizuku.textanimation.animation.AnimationDefinition.SixtySevenTrack;
import shizuku.textanimation.animation.AnimationDefinition.TrackType;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * The 67 track moves the whole text as one body. The text block is {@value #WIDTH} by
 * {@value #HEIGHT} font pixels, so its centre is at (20, 4.5).
 */
public class SixtySevenTest {
	private static final float WIDTH = 40.0F;
	private static final float HEIGHT = 9.0F;
	private static final float DELTA = 1.0E-4F;

	private static BodyTransform body(String tracks, float time) {
		AnimationDefinition definition = AnimationDefinition.parse("{\"duration\": 40, \"tracks\": [" + tracks + "]}");
		return AnimationEvaluator.evaluateBodyAtTime(definition, time, WIDTH, HEIGHT);
	}

	private static Vector3f moved(BodyTransform body, float x, float y) {
		Vector3f point = new Vector3f(x, y, 0.0F);
		body.pose().transformPosition(point);
		return point;
	}

	private static void assertPoint(String what, Vector3f point, float x, float y, float z) {
		assertEquals(what + " x", x, point.x, DELTA);
		assertEquals(what + " y", y, point.y, DELTA);
		assertEquals(what + " z", z, point.z, DELTA);
	}

	@Test
	public void aLeanMovesEveryPointByItsDistanceFromThePivot() {
		BodyTransform body = body("{\"type\": \"67\", \"duration\": 10, \"from\": 0, \"to\": 1}", 10.0F);

		// The pivot sits in the middle of the text and does not move.
		assertPoint("pivot", moved(body, 20.0F, 4.5F), 20.0F, 4.5F, 0.0F);
		// The default direction is down and the default axis points right, so the right side sinks.
		assertPoint("right", moved(body, 40.0F, 4.5F), 40.0F, 24.5F, 0.0F);
		assertPoint("left", moved(body, 0.0F, 4.5F), 0.0F, -15.5F, 0.0F);
		// Points above and below the pivot keep their height: the text slants instead of stretching.
		assertPoint("top", moved(body, 20.0F, 0.0F), 20.0F, 0.0F, 0.0F);
		assertPoint("bottom", moved(body, 20.0F, 9.0F), 20.0F, 9.0F, 0.0F);
		// A shear keeps the area of the text.
		assertEquals(1.0F, body.pose().determinant3x3(), DELTA);
	}

	@Test
	public void theAnchorChoosesThePivot() {
		BodyTransform body = body("{\"type\": \"67\", \"duration\": 10, \"from\": 0, \"to\": 1, \"anchor\": [-10, 0]}", 10.0F);

		assertPoint("pivot", moved(body, 10.0F, 4.5F), 10.0F, 4.5F, 0.0F);
		assertPoint("right", moved(body, 40.0F, 4.5F), 40.0F, 34.5F, 0.0F);
		assertPoint("left", moved(body, 0.0F, 4.5F), 0.0F, -5.5F, 0.0F);
	}

	@Test
	public void theDirectionAndAxisDecideWhereTheTextSlants() {
		// Displacement towards the right, growing upwards: the top of the text leans to the right.
		BodyTransform sideways = body("{\"type\": \"67\", \"duration\": 10, \"from\": 0, \"to\": 1, \"direction\": [1, 0, 0]}", 10.0F);
		assertPoint("top", moved(sideways, 20.0F, 0.0F), 24.5F, 0.0F, 0.0F);
		assertPoint("bottom", moved(sideways, 20.0F, 9.0F), 15.5F, 9.0F, 0.0F);

		// Displacement out of the plane of the text, growing to the right: the right side comes forward.
		BodyTransform depth = body("{\"type\": \"67\", \"duration\": 10, \"from\": 0, \"to\": 1, \"direction\": [0, 0, 1]}", 10.0F);
		assertPoint("right", moved(depth, 40.0F, 4.5F), 40.0F, 4.5F, 20.0F);
		assertPoint("left", moved(depth, 0.0F, 4.5F), 0.0F, 4.5F, -20.0F);

		// A direction that is not a unit vector is normalized.
		BodyTransform scaled = body("{\"type\": \"67\", \"duration\": 10, \"from\": 0, \"to\": 1, \"direction\": [0, 5, 0]}", 10.0F);
		assertPoint("right", moved(scaled, 40.0F, 4.5F), 40.0F, 24.5F, 0.0F);
	}

	@Test
	public void aTransitionGoesFromOneLeanToAnother() {
		String track = "{\"type\": \"67\", \"duration\": 10, \"start\": 5, \"from\": 0, \"to\": 0.5}";

		// Before the track the text already leans by from, and after it by to.
		assertTrue("before the track", body(track, 0.0F).isIdentity());
		assertPoint("half way", moved(body(track, 10.0F), 40.0F, 4.5F), 40.0F, 9.5F, 0.0F);
		assertPoint("at the end", moved(body(track, 15.0F), 40.0F, 4.5F), 40.0F, 14.5F, 0.0F);
		assertPoint("after the end", moved(body(track, 30.0F), 40.0F, 4.5F), 40.0F, 14.5F, 0.0F);
	}

	@Test
	public void theStretchLengthensTheTextAwayFromThePivot() {
		// The anchor is ten pixels left of the centre, so the pivot is at x = 10.
		BodyTransform body = body("{\"type\": \"67\", \"duration\": 10, \"from\": 0, \"to\": 1, \"anchor\": [-10, 0], \"stretch\": [0.5, 0, 0]}", 10.0F);

		assertPoint("pivot", moved(body, 10.0F, 4.5F), 10.0F, 4.5F, 0.0F);
		// Half of the lean stretches the text, so the right edge moves from 40 to 55 pixels and
		// then sinks by its new distance from the pivot.
		assertPoint("right", moved(body, 40.0F, 4.5F), 55.0F, 49.5F, 0.0F);
		assertPoint("left", moved(body, 0.0F, 4.5F), -5.0F, -10.5F, 0.0F);
		// The stretch widens the text by one and a half.
		assertEquals(1.5F, body.pose().determinant3x3(), DELTA);
	}

	@Test
	public void theStretchFollowsTheLean() {
		String track = "{\"type\": \"67\", \"duration\": 10, \"from\": 0, \"to\": 1, \"anchor\": [-10, 0], \"stretch\": [0.5, 0, 0]}";

		assertTrue("without a lean", body(track, 0.0F).isIdentity());
		assertPoint("half way", moved(body(track, 5.0F), 40.0F, 4.5F), 47.5F, 23.25F, 0.0F);
		assertPoint("after the end", moved(body(track, 30.0F), 40.0F, 4.5F), 55.0F, 49.5F, 0.0F);

		// A lean the other way shortens the text.
		BodyTransform other = body("{\"type\": \"67\", \"duration\": 10, \"from\": 0, \"to\": -1, \"anchor\": [-10, 0], \"stretch\": [0.5, 0, 0]}", 10.0F);
		assertPoint("shortened", moved(other, 40.0F, 4.5F), 25.0F, -10.5F, 0.0F);
	}

	@Test
	public void aSingleNumberStretchesTheTextOnEveryAxis() {
		BodyTransform body = body("{\"type\": \"67\", \"duration\": 10, \"from\": 0, \"to\": 1, \"stretch\": 0.5}", 10.0F);

		// The top right corner moves from (40, 0) to (50, -2.25) and then sinks by 30 pixels.
		assertPoint("corner", moved(body, 40.0F, 0.0F), 50.0F, 27.75F, 0.0F);
		assertEquals(3.375F, body.pose().determinant3x3(), DELTA);
	}

	@Test
	public void aSwingStretchesAndShortensTheTextWithEachLean() {
		String track = "{\"type\": \"67\", \"duration\": 10, \"mode\": \"swing\", \"from\": -0.2, \"to\": 0.2, \"stretch\": [0.5, 0, 0]}";

		assertTrue("at the start", body(track, 0.0F).isIdentity());
		assertTrue("half way", body(track, 5.0F).isIdentity());
		assertPoint("far lean", moved(body(track, 2.5F), 40.0F, 4.5F), 42.0F, 8.9F, 0.0F);
		assertPoint("near lean", moved(body(track, 7.5F), 40.0F, 4.5F), 38.0F, 0.9F, 0.0F);
	}

	@Test
	public void theSpringWobblesAndDiesOut() {
		// Two wobbles in eight ticks, reduced to nothing by a linear curve.
		String track = "{\"type\": \"67\", \"duration\": 8, \"spring\": 0.5, \"decay\": \"linear\", \"frequency\": 2}";

		assertTrue("at the start", body(track, 0.0F).isIdentity());
		assertPoint("first crest", moved(body(track, 1.0F), 40.0F, 4.5F), 40.0F, 13.25F, 0.0F);
		assertPoint("zero crossing", moved(body(track, 2.0F), 40.0F, 4.5F), 40.0F, 4.5F, 0.0F);
		assertPoint("first trough", moved(body(track, 3.0F), 40.0F, 4.5F), 40.0F, -1.75F, 0.0F);
		assertTrue("at the end", body(track, 8.0F).isIdentity());
		assertTrue("after the end", body(track, 20.0F).isIdentity());
	}

	@Test
	public void aSwingRocksBetweenTwoLeans() {
		String track = "{\"type\": \"67\", \"duration\": 10, \"mode\": \"swing\", \"from\": -0.2, \"to\": 0.2}";

		assertTrue("before the swing", body(track, -1.0F).isIdentity());
		assertTrue("at the start", body(track, 0.0F).isIdentity());
		assertPoint("far lean", moved(body(track, 2.5F), 40.0F, 4.5F), 40.0F, 8.5F, 0.0F);
		assertPoint("near lean", moved(body(track, 7.5F), 40.0F, 4.5F), 40.0F, 0.5F, 0.0F);
		assertTrue("at the end", body(track, 10.0F).isIdentity());
		assertTrue("after the swing", body(track, 11.0F).isIdentity());

		// The phase picks where in the swing the text starts.
		String shifted = "{\"type\": \"67\", \"duration\": 10, \"mode\": \"swing\", \"from\": -0.2, \"to\": 0.2, \"phase\": 0.25}";
		assertPoint("phase", moved(body(shifted, 0.0F), 40.0F, 4.5F), 40.0F, 8.5F, 0.0F);
	}

	@Test
	public void stackedLeansComposeInTrackOrder() {
		String tracks = """
			{"type": "67", "duration": 10, "from": 0, "to": 1},
			{"type": "67", "start": 5, "duration": 10, "from": 0, "to": 1, "direction": [1, 0, 0]}
			""";

		// The first track sinks the right side by 20 pixels, then the second one moves that point
		// 20 pixels back towards the left.
		assertPoint("right", moved(body(tracks, 10.0F), 40.0F, 4.5F), 30.0F, 24.5F, 0.0F);
	}

	@Test
	public void theLeanIsSharedByEveryGrapheme() {
		AnimationDefinition definition = AnimationDefinition.parse("""
			{"duration": 10, "tracks": [{"type": "67", "duration": 10, "from": 0, "to": 1}]}
			""");

		for (int index = 0; index < 8; index++) {
			GlyphTransform transform = AnimationEvaluator.evaluateAtTime(definition, 10.0F, index, 8);
			assertEquals(1.0F, transform.opacity(), DELTA);
			assertEquals(0.0F, transform.offsetX(), DELTA);
			assertEquals(0.0F, transform.offsetY(), DELTA);
			assertEquals(1.0F, transform.scaleX(), DELTA);
			assertEquals(0.0F, transform.rotationZ(), DELTA);
		}
	}

	@Test
	public void parsingFillsInTheDefaults() {
		AnimationDefinition definition = AnimationDefinition.parse("""
			{
				"duration": 20,
				"tracks": [
					{"type": "67"},
					{
						"type": "67",
						"start": 5,
						"duration": 10,
						"role": "exit",
						"mode": "swing",
						"direction": [2, 0, 0],
						"axis": [0, 3],
						"anchor": [-10, 4],
						"from": -0.2,
						"to": 0.2,
						"frequency": 2,
						"phase": 0.25,
						"stretch": [0.5, 0, 0]
					},
					{"type": "67", "stretch": 0.25}
				]
			}
			""");

		SixtySevenTrack plain = (SixtySevenTrack)definition.tracks().get(0);
		assertEquals(TrackType.SIXTY_SEVEN, plain.type());
		assertEquals("67", plain.type().id());
		assertEquals(SixtySevenMode.TRANSITION, plain.mode());
		assertEquals(0.0F, plain.direction().x(), DELTA);
		assertEquals(1.0F, plain.direction().y(), DELTA);
		assertEquals(0.0F, plain.direction().z(), DELTA);
		// The axis defaults to the in-plane direction that lies across the displacement.
		assertEquals(1.0F, plain.axis().x(), DELTA);
		assertEquals(0.0F, plain.axis().y(), DELTA);
		assertEquals(0.0F, plain.anchor().x(), DELTA);
		assertEquals(0.0F, plain.anchor().y(), DELTA);
		assertEquals(0.0F, plain.from(), DELTA);
		assertEquals(0.0F, plain.to(), DELTA);
		assertEquals(0.0F, plain.spring(), DELTA);
		assertEquals(Easing.OUT_QUAD, plain.decay());
		assertEquals(1.0F, plain.frequency(), DELTA);
		assertEquals(0.0F, plain.phase(), DELTA);
		assertEquals(0.0F, plain.stretch().x(), DELTA);
		assertEquals(0.0F, plain.stretch().y(), DELTA);
		assertEquals(0.0F, plain.stretch().z(), DELTA);

		SixtySevenTrack swing = (SixtySevenTrack)definition.tracks().get(1);
		assertEquals(SixtySevenMode.SWING, swing.mode());
		assertEquals(Phase.EXIT, swing.animationPhase());
		assertEquals(1.0F, swing.direction().x(), DELTA);
		assertEquals(0.0F, swing.axis().x(), DELTA);
		assertEquals(1.0F, swing.axis().y(), DELTA);
		assertEquals(-10.0F, swing.anchor().x(), DELTA);
		assertEquals(4.0F, swing.anchor().y(), DELTA);
		assertEquals(2.0F, swing.frequency(), DELTA);
		assertEquals(0.25F, swing.phase(), DELTA);
		assertEquals(0.5F, swing.stretch().x(), DELTA);
		assertEquals(0.0F, swing.stretch().y(), DELTA);

		SixtySevenTrack uniform = (SixtySevenTrack)definition.tracks().get(2);
		assertEquals(0.25F, uniform.stretch().x(), DELTA);
		assertEquals(0.25F, uniform.stretch().y(), DELTA);
		assertEquals(0.25F, uniform.stretch().z(), DELTA);
	}

	@Test
	public void parsingRejectsValuesThatWouldNotMakeSense() {
		String[] invalid = {
			"{\"type\": \"67\", \"stagger\": 2}",
			"{\"type\": \"67\", \"direction\": [0, 0, 0]}",
			"{\"type\": \"67\", \"direction\": [0, 1, 0], \"axis\": [0, 2]}",
			"{\"type\": \"67\", \"axis\": [0, 0]}",
			"{\"type\": \"67\", \"spring\": -0.1}",
			"{\"type\": \"67\", \"frequency\": 0}",
			"{\"type\": \"67\", \"mode\": \"wobble\"}",
			"{\"type\": \"67\", \"mode\": \"swing\", \"spring\": 0.2}",
			"{\"type\": \"67\", \"mode\": \"swing\", \"decay\": \"linear\"}",
			"{\"type\": \"67\", \"mode\": \"transition\", \"phase\": 0.5}",
			"{\"type\": \"67\", \"mode\": \"swing\", \"phase\": 2}",
			"{\"type\": \"67\", \"stretch\": [0.5, 0]}",
			"{\"type\": \"67\", \"stretch\": \"wide\"}"
		};

		for (String track : invalid) {
			try {
				AnimationDefinition.parse("{\"duration\": 10, \"tracks\": [" + track + "]}");
			} catch (IllegalArgumentException expected) {
				continue;
			}
			throw new AssertionError("accepted " + track);
		}
	}
}
