package shizuku.textanimation.animation;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

public record AnimationDefinition(
	int version,
	float duration,
	float delay,
	float speed,
	boolean loop,
	boolean pingPong,
	List<Track> tracks
) {
	public static final int CURRENT_VERSION = 1;

	/** Largest halo a glow track may ask for, as a fraction of the grapheme size. */
	public static final float MAX_GLOW_RADIUS = 2.0F;

	public static AnimationDefinition parse(String json) {
		if (json == null || json.isBlank()) {
			throw new IllegalArgumentException("Animation JSON cannot be empty");
		}

		JsonElement parsed;
		try {
			parsed = JsonParser.parseString(json);
		} catch (JsonParseException exception) {
			throw new IllegalArgumentException("Invalid animation JSON: " + exception.getMessage(), exception);
		}
		if (!parsed.isJsonObject()) {
			throw new IllegalArgumentException("Animation definition must be a JSON object");
		}

		JsonObject root = parsed.getAsJsonObject();
		float version = number(root, "version", CURRENT_VERSION);
		if (version != CURRENT_VERSION) {
			throw new IllegalArgumentException("Unsupported animation version: " + version);
		}

		float duration = requiredNumber(root, "duration");
		positive(duration, "duration");
		float delay = number(root, "delay", 0.0F);
		float speed = number(root, "speed", 1.0F);
		positive(speed, "speed");
		boolean loop = bool(root, "loop", false);
		boolean pingPong = bool(root, "ping_pong", false);
		if (pingPong) {
			loop = true;
		}

		JsonElement tracksElement = required(root, "tracks");
		if (!tracksElement.isJsonArray()) {
			throw new IllegalArgumentException("tracks must be an array");
		}
		JsonArray trackArray = tracksElement.getAsJsonArray();
		if (trackArray.isEmpty()) {
			throw new IllegalArgumentException("tracks must contain at least one track");
		}

		List<Track> tracks = new ArrayList<>(trackArray.size());
		int physicsTrackCount = 0;
		for (int index = 0; index < trackArray.size(); index++) {
			JsonElement trackElement = trackArray.get(index);
			if (!trackElement.isJsonObject()) {
				throw new IllegalArgumentException("tracks[" + index + "] must be an object");
			}
			Track track = parseTrack(trackElement.getAsJsonObject(), duration, index);
			if (track instanceof PhysicsFallTrack) {
				physicsTrackCount++;
			}
			tracks.add(track);
		}
		if (physicsTrackCount > 1) {
			throw new IllegalArgumentException("only one physics_fall track is allowed per animation");
		}
		if (physicsTrackCount == 1) {
			// The last glyph is released exactly at the end of its track, and a looping timeline never
			// reaches its own duration, so one more tick is needed for that glyph to be released at all.
			for (Track track : tracks) {
				if (track instanceof PhysicsFallTrack physics && duration <= endOf(physics)) {
					duration = endOf(physics) + 1.0F;
				}
			}
		}
		return new AnimationDefinition(CURRENT_VERSION, duration, delay, speed, loop, pingPong, List.copyOf(tracks));
	}

	public float timeAt(float elapsedTicks) {
		return timeAt(elapsedTicks, duration);
	}

	public float timeAt(float elapsedTicks, float durationOverride) {
		float effectiveDuration = Float.isFinite(durationOverride) && durationOverride > 0.0F
			? Math.max(duration, durationOverride)
			: duration;
		float elapsedAfterDelay = Math.max(0.0F, elapsedTicks - delay) * speed;
		if (elapsedAfterDelay <= 0.0F) {
			return 0.0F;
		}
		if (pingPong) {
			float cycle = effectiveDuration * 2.0F;
			float phase = elapsedAfterDelay % cycle;
			return phase <= effectiveDuration ? phase : cycle - phase;
		}
		if (loop) {
			return elapsedAfterDelay % effectiveDuration;
		}
		return Math.min(elapsedAfterDelay, effectiveDuration);
	}

	/**
	 * Combines an entrance and an exit animation into a single timeline.
	 *
	 * <p>The entrance plays its {@link Phase#ENTER} and {@link Phase#BOTH} tracks, then the exit
	 * plays its {@link Phase#EXIT} and {@link Phase#BOTH} tracks. Each part starts at its own
	 * earliest track, and the exit starts once the entrance is over plus the delay of the exit.
	 * Glyphs are already visible when the exit begins, so an exit never materializes them again.
	 * Only the entrance decides the delay, the speed and whether the result loops.
	 *
	 * <p>An entrance on its own plays every track of its definition, which is what makes a preset
	 * loop. An exit on its own plays only its exit tracks, because the text is already on screen:
	 * entrance tracks would hide it again at the very moment the exit begins.
	 *
	 * @param entrance the entrance animation, or {@code null} when none is set
	 * @param exit the exit animation, or {@code null} when none is set
	 * @return the combined animation, or the only definition when one side is {@code null}
	 */
	public static AnimationDefinition compose(AnimationDefinition entrance, AnimationDefinition exit) {
		if (entrance == null) {
			return exit == null ? null : exitOnly(exit);
		}
		if (exit == null) {
			return entrance;
		}

		List<Track> entranceTracks = tracksOf(entrance, Phase.ENTER);
		if (entranceTracks.isEmpty()) {
			// A definition without a track for its own role still plays as a whole, so a preset such as
			// physics_fall does not silently disappear when it is used on the other field.
			entranceTracks = entrance.tracks();
		}
		float entranceStart = earliestStart(entranceTracks);
		float entranceSpan = spanOf(entranceTracks) - entranceStart;

		List<Track> exitTracks = tracksOf(exit, Phase.EXIT);
		if (exitTracks.isEmpty()) {
			exitTracks = exit.tracks();
		}
		float shift = entranceSpan + Math.max(0.0F, exit.delay()) - earliestStart(exitTracks);

		List<Track> tracks = new ArrayList<>(entranceTracks.size() + exitTracks.size());
		int physicsTrackCount = 0;
		for (Track track : entranceTracks) {
			tracks.add(withStart(track, track.start() - entranceStart, false));
			physicsTrackCount += track instanceof PhysicsFallTrack ? 1 : 0;
		}
		float exitSpan = 0.0F;
		for (Track track : exitTracks) {
			Track shifted = withStart(track, track.start() + shift, true);
			tracks.add(shifted);
			exitSpan = Math.max(exitSpan, endOf(shifted));
			physicsTrackCount += shifted instanceof PhysicsFallTrack ? 1 : 0;
		}
		if (physicsTrackCount > 1) {
			throw new IllegalArgumentException("only one physics_fall track is allowed per animation");
		}

		float duration = Math.max(entranceSpan, exitSpan);
		if (physicsTrackCount > 0) {
			// The last glyph is released exactly at the end of its track, and a looping timeline never
			// reaches its own duration, so one more tick is needed for that glyph to be released at all.
			duration += 1.0F;
		}
		if (!(duration > 0.0F)) {
			throw new IllegalArgumentException("the entrance and the exit animation have no track to play in their role");
		}
		return new AnimationDefinition(
			CURRENT_VERSION,
			duration,
			entrance.delay(),
			entrance.speed(),
			entrance.loop(),
			false,
			List.copyOf(tracks)
		);
	}

	/**
	 * Builds the timeline of an exit that has no entrance in front of it. The text is already on
	 * screen, so only the exit tracks play and the first of them starts the timeline.
	 */
	private static AnimationDefinition exitOnly(AnimationDefinition exit) {
		List<Track> exitTracks = tracksOf(exit, Phase.EXIT);
		if (exitTracks.isEmpty()) {
			// A definition without an exit track still plays as a whole, so a preset such as wave
			// keeps working on the exit field.
			exitTracks = exit.tracks();
		}
		float start = earliestStart(exitTracks);
		List<Track> tracks = new ArrayList<>(exitTracks.size());
		int physicsTrackCount = 0;
		float span = 0.0F;
		for (Track track : exitTracks) {
			Track shifted = withStart(track, track.start() - start, true);
			tracks.add(shifted);
			span = Math.max(span, endOf(shifted));
			physicsTrackCount += shifted instanceof PhysicsFallTrack ? 1 : 0;
		}
		float duration = span;
		if (physicsTrackCount > 0) {
			// The last glyph is released exactly at the end of its track, and a looping timeline never
			// reaches its own duration, so one more tick is needed for that glyph to be released at all.
			duration += 1.0F;
		}
		if (!(duration > 0.0F)) {
			throw new IllegalArgumentException("the exit animation has no track to play");
		}
		return new AnimationDefinition(
			CURRENT_VERSION,
			duration,
			exit.delay(),
			exit.speed(),
			exit.loop(),
			exit.pingPong(),
			List.copyOf(tracks)
		);
	}

	private static List<Track> tracksOf(AnimationDefinition definition, Phase role) {
		List<Track> tracks = new ArrayList<>();
		for (Track track : definition.tracks()) {
			if (track.animationPhase().playsIn(role)) {
				tracks.add(track);
			}
		}
		return tracks;
	}

	private static float earliestStart(List<Track> tracks) {
		float start = Float.POSITIVE_INFINITY;
		for (Track track : tracks) {
			start = Math.min(start, track.start());
		}
		return tracks.isEmpty() ? 0.0F : start;
	}

	private static float spanOf(List<Track> tracks) {
		float end = 0.0F;
		for (Track track : tracks) {
			end = Math.max(end, endOf(track));
		}
		return end;
	}

	/** Tick at which a track is over for the glyph that starts last. */
	private static float endOf(Track track) {
		if (track instanceof PhysicsFallTrack physics) {
			return physics.start() + physics.stagger() + physics.hold() + physics.detach();
		}
		return track.start() + track.stagger() + track.duration();
	}

	private static Track withStart(Track track, float start, boolean asExit) {
		return switch (track) {
			case FadeTrack fade -> new FadeTrack(
				start, fade.duration(), fade.stagger(), fade.order(), fade.easing(), fade.from(), fade.to(), fade.animationPhase()
			);
			case TranslateTrack translate -> new TranslateTrack(
				start, translate.duration(), translate.stagger(), translate.order(), translate.easing(),
				translate.from(), translate.to(), translate.animationPhase()
			);
			case ScaleTrack scale -> new ScaleTrack(
				start, scale.duration(), scale.stagger(), scale.order(), scale.easing(),
				scale.from(), scale.to(), scale.pivot(), scale.scope(), scale.animationPhase()
			);
			case GlowTrack glow -> new GlowTrack(
				start, glow.duration(), glow.stagger(), glow.order(), glow.easing(),
				glow.from(), glow.to(), glow.radius(), glow.animationPhase()
			);
			case RotateTrack rotate -> new RotateTrack(
				start, rotate.duration(), rotate.stagger(), rotate.order(), rotate.easing(),
				rotate.from(), rotate.to(), rotate.animationPhase()
			);
			case WaveTrack wave -> new WaveTrack(
				start, wave.duration(), wave.stagger(), wave.order(), wave.easing(),
				wave.property(), wave.amplitude(), wave.frequency(), wave.phase(), wave.animationPhase()
			);
			case PhysicsFallTrack physics -> new PhysicsFallTrack(
				start, physics.duration(), physics.stagger(), physics.order(), physics.easing(),
				physics.initialVelocity(), physics.drift(), physics.spin(),
				asExit ? PhysicsFallTrack.Materialize.IDENTITY : physics.materialize(),
				physics.hold(), physics.detach(), physics.drop(), physics.lifetime(), physics.fade(),
				physics.jitter(), physics.animationPhase()
			);
			case SixtySevenTrack sixtySeven -> new SixtySevenTrack(
				start, sixtySeven.duration(), sixtySeven.stagger(), sixtySeven.order(), sixtySeven.easing(),
				sixtySeven.direction(), sixtySeven.axis(), sixtySeven.anchor(),
				sixtySeven.from(), sixtySeven.to(), sixtySeven.mode(), sixtySeven.spring(), sixtySeven.decay(),
				sixtySeven.frequency(), sixtySeven.phase(), sixtySeven.stretch(), sixtySeven.animationPhase()
			);
		};
	}

	private static Track parseTrack(JsonObject object, float defaultDuration, int index) {
		String path = "tracks[" + index + "]";
		String typeId = requiredString(object, "type").toLowerCase(Locale.ROOT);
		float start = number(object, "start", 0.0F);
		float duration = number(object, "duration", defaultDuration);
		positive(duration, path + ".duration");
		float stagger = number(object, "stagger", 0.0F);
		AnimationOrder order = AnimationOrder.fromId(string(object, "order", "forward"));
		Easing easing = Easing.fromId(string(object, "easing", "linear"));
		Phase animationPhase = Phase.fromId(string(object, "role", "both"));

		return switch (typeId) {
			case "fade" -> new FadeTrack(
				start, duration, stagger, order, easing,
				alpha(number(object, "from", 0.0F), path + ".from"),
				alpha(number(object, "to", 1.0F), path + ".to"),
				animationPhase
			);
			case "translate" -> new TranslateTrack(
				start, duration, stagger, order, easing,
				vector(object, "from", Vector.ZERO, false),
				vector(object, "to", Vector.ZERO, false),
				animationPhase
			);
			case "scale" -> new ScaleTrack(
				start, duration, stagger, order, easing,
				vector(object, "from", Vector.ONE, true),
				vector(object, "to", Vector.ONE, true),
				point(object, "pivot", Vector.ZERO, path + ".pivot"),
				ScaleScope.fromId(string(object, "scope", "glyph"), path + ".scope"),
				animationPhase
			);
			case "glow" -> {
				float radius = number(object, "radius", 0.3F);
				positive(radius, path + ".radius");
				if (radius > MAX_GLOW_RADIUS) {
					throw new IllegalArgumentException(path + ".radius must not exceed " + MAX_GLOW_RADIUS);
				}
				yield new GlowTrack(
					start, duration, stagger, order, easing,
					alpha(number(object, "from", 0.0F), path + ".from"),
					alpha(number(object, "to", 1.0F), path + ".to"),
					radius,
					animationPhase
				);
			}
			case "rotate" -> new RotateTrack(
				start, duration, stagger, order, easing,
				vector(object, "from", Vector.ZERO, false),
				vector(object, "to", Vector.ZERO, false),
				animationPhase
			);
			case "wave" -> {
				WaveProperty property = WaveProperty.fromId(string(object, "property", "translate"));
				Vector amplitude = vector(object, "amplitude", null, true);
				if (amplitude == null) {
					throw new IllegalArgumentException(path + ".amplitude is required");
				}
				float frequency = number(object, "frequency", 1.0F);
				positive(frequency, path + ".frequency");
				float wavePhase = alpha(number(object, "phase", 0.0F), path + ".phase");
				yield new WaveTrack(start, duration, stagger, order, easing, property, amplitude, frequency, wavePhase, animationPhase);
			}
			case "physics_fall" -> parsePhysicsFall(object, path, start, defaultDuration, stagger, order, easing, animationPhase);
			case "67" -> parseSixtySeven(object, path, start, duration, stagger, order, easing, animationPhase);
			default -> throw new IllegalArgumentException(path + " has unknown type: " + typeId);
		};
	}

	private static PhysicsFallTrack parsePhysicsFall(
		JsonObject object,
		String path,
		float start,
		float defaultDuration,
		float stagger,
		AnimationOrder order,
		Easing easing,
		Phase animationPhase
	) {
		float initialVelocity = number(object, "initial_velocity", 0.0F);
		Vector drift = vector(object, "drift", Vector.ZERO, false);
		Vector spin = vector(object, "spin", Vector.ZERO, false);
		float hold = number(object, "hold", 20.0F);
		nonNegative(hold, path + ".hold");
		float detach = number(object, "detach", 6.0F);
		nonNegative(detach, path + ".detach");
		float drop = number(object, "drop", 0.0F);
		nonNegative(drop, path + ".drop");
		int lifetime = integer(object, "lifetime", 120);
		if (lifetime <= 0) {
			throw new IllegalArgumentException(path + ".lifetime must be a positive integer");
		}
		float fade = number(object, "fade", 0.0F);
		nonNegative(fade, path + ".fade");
		if (fade > lifetime) {
			throw new IllegalArgumentException(path + ".fade must not exceed lifetime");
		}
		float duration = number(object, "duration", Math.max(defaultDuration, stagger + hold + detach));
		positive(duration, path + ".duration");
		float jitter = number(object, "jitter", 1.0F);
		nonNegative(jitter, path + ".jitter");
		// A glyph that is shown as text must finish materializing before it is released.
		float phaseLength = hold + detach;
		PhysicsFallTrack.Materialize materialize = materialize(object, path, phaseLength > 0.0F ? phaseLength : duration);
		return new PhysicsFallTrack(
			start,
			duration,
			stagger,
			order,
			easing,
			initialVelocity,
			drift,
			spin,
			materialize,
			hold,
			detach,
			drop,
			lifetime,
			fade,
			jitter,
			animationPhase
		);
	}

	private static PhysicsFallTrack.Materialize materialize(JsonObject object, String path, float limit) {
		JsonElement element = object.has("materialize") ? object.get("materialize") : null;
		float duration = Math.min(10.0F, limit);
		float fromScale = 0.2F;
		float toScale = 1.0F;
		float fromOpacity = 0.0F;
		float toOpacity = 1.0F;
		if (element != null && !element.isJsonNull()) {
			if (!element.isJsonObject()) {
				throw new IllegalArgumentException(path + ".materialize must be an object");
			}
			JsonObject materialize = element.getAsJsonObject();
			duration = number(materialize, "duration", duration);
			fromScale = number(materialize, "from_scale", fromScale);
			toScale = number(materialize, "to_scale", toScale);
			fromOpacity = number(materialize, "from_opacity", fromOpacity);
			toOpacity = number(materialize, "to_opacity", toOpacity);
		}
		if (!Float.isFinite(duration) || duration < 0.0F || duration > limit) {
			throw new IllegalArgumentException(path + ".materialize.duration must be between 0 and the hold plus detach time");
		}
		nonNegative(fromScale, path + ".materialize.from_scale");
		positive(toScale, path + ".materialize.to_scale");
		return new PhysicsFallTrack.Materialize(
			duration,
			fromScale,
			toScale,
			alpha(fromOpacity, path + ".materialize.from_opacity"),
			alpha(toOpacity, path + ".materialize.to_opacity")
		);
	}

	private static Track parseSixtySeven(
		JsonObject object,
		String path,
		float start,
		float duration,
		float stagger,
		AnimationOrder order,
		Easing easing,
		Phase animationPhase
	) {
		if (stagger != 0.0F) {
			throw new IllegalArgumentException(path + ".stagger has no effect: a 67 track moves the whole text as one body");
		}
		SixtySevenMode mode = SixtySevenMode.fromId(string(object, "mode", "transition"), path + ".mode");
		Vector direction = unit(vector(object, "direction", new Vector(0.0F, 1.0F, 0.0F), false), path + ".direction");
		Vector axis = sixtySevenAxis(object, path, direction);
		Vector anchor = point(object, "anchor", Vector.ZERO, path + ".anchor");
		Vector stretch = vector(object, "stretch", Vector.ZERO, true);
		float from = number(object, "from", 0.0F);
		float to = number(object, "to", 0.0F);
		float spring = number(object, "spring", 0.0F);
		nonNegative(spring, path + ".spring");
		Easing decay = Easing.fromId(string(object, "decay", "out_quad"));
		float frequency = number(object, "frequency", 1.0F);
		positive(frequency, path + ".frequency");
		float swingPhase = alpha(number(object, "phase", 0.0F), path + ".phase");
		if (mode == SixtySevenMode.SWING) {
			if (present(object, "spring") || present(object, "decay")) {
				throw new IllegalArgumentException(path + ".spring and " + path + ".decay only apply when the mode is transition");
			}
		} else if (present(object, "phase")) {
			throw new IllegalArgumentException(path + ".phase only applies when the mode is swing");
		}
		return new SixtySevenTrack(
			start, duration, stagger, order, easing,
			direction, axis, anchor, from, to, mode, spring, decay, frequency, swingPhase, stretch,
			animationPhase
		);
	}

	private static Vector sixtySevenAxis(JsonObject object, String path, Vector direction) {
		Vector axis = point(object, "axis", null, path + ".axis");
		if (axis == null) {
			// By default the displacement grows along the in-plane direction that lies across the
			// direction of the displacement, so that the text slants instead of stretching.
			float planar = (float)Math.sqrt(direction.x() * direction.x() + direction.y() * direction.y());
			axis = planar > 1.0E-6F
				? new Vector(direction.y() / planar, -direction.x() / planar, 0.0F)
				: new Vector(1.0F, 0.0F, 0.0F);
		} else {
			axis = unit(axis, path + ".axis");
		}
		float crossX = -direction.z() * axis.y();
		float crossY = direction.z() * axis.x();
		float crossZ = direction.x() * axis.y() - direction.y() * axis.x();
		if (crossX * crossX + crossY * crossY + crossZ * crossZ < 1.0E-10F) {
			throw new IllegalArgumentException(path + ".direction must not be parallel to " + path + ".axis");
		}
		return axis;
	}

	private static Vector unit(Vector vector, String path) {
		float length = (float)Math.sqrt(vector.x() * vector.x() + vector.y() * vector.y() + vector.z() * vector.z());
		if (!Float.isFinite(length) || length < 1.0E-6F) {
			throw new IllegalArgumentException(path + " must not be a zero vector");
		}
		return new Vector(vector.x() / length, vector.y() / length, vector.z() / length);
	}

	private static boolean present(JsonObject object, String key) {
		return object.has(key) && !object.get(key).isJsonNull();
	}

	private static Vector vector(JsonObject object, String key, Vector defaultValue, boolean allowScalar) {
		if (!object.has(key) || object.get(key).isJsonNull()) {
			return defaultValue;
		}
		JsonElement element = object.get(key);
		if (element.isJsonArray()) {
			JsonArray array = element.getAsJsonArray();
			if (array.size() != 3) {
				throw new IllegalArgumentException(key + " must contain exactly three numbers");
			}
			return new Vector(
				finite(array.get(0), key + "[0]"),
				finite(array.get(1), key + "[1]"),
				finite(array.get(2), key + "[2]")
			);
		}
		if (allowScalar && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
			float value = finite(element, key);
			return new Vector(value, value, value);
		}
		throw new IllegalArgumentException(key + " must be a three-number array");
	}

	/**
	 * Reads a two-number array, used for the point a scale track keeps in place.
	 */
	private static Vector point(JsonObject object, String key, Vector defaultValue, String path) {
		if (!object.has(key) || object.get(key).isJsonNull()) {
			return defaultValue;
		}
		JsonElement element = object.get(key);
		if (!element.isJsonArray()) {
			throw new IllegalArgumentException(path + " must be a two-number array");
		}
		JsonArray array = element.getAsJsonArray();
		if (array.size() != 2) {
			throw new IllegalArgumentException(path + " must contain exactly two numbers");
		}
		return new Vector(finite(array.get(0), path + "[0]"), finite(array.get(1), path + "[1]"), 0.0F);
	}

	private static float alpha(float value, String path) {
		if (!Float.isFinite(value) || value < 0.0F || value > 1.0F) {
			throw new IllegalArgumentException(path + " must be between 0 and 1");
		}
		return value;
	}

	private static void positive(float value, String path) {
		if (!Float.isFinite(value) || value <= 0.0F) {
			throw new IllegalArgumentException(path + " must be a positive finite number");
		}
	}

	private static void nonNegative(float value, String path) {
		if (!Float.isFinite(value) || value < 0.0F) {
			throw new IllegalArgumentException(path + " must be a non-negative finite number");
		}
	}

	private static JsonElement required(JsonObject object, String key) {
		if (!object.has(key) || object.get(key).isJsonNull()) {
			throw new IllegalArgumentException("Missing required property: " + key);
		}
		return object.get(key);
	}

	private static float requiredNumber(JsonObject object, String key) {
		return finite(required(object, key), key);
	}

	private static float number(JsonObject object, String key, float defaultValue) {
		return object.has(key) && !object.get(key).isJsonNull() ? finite(object.get(key), key) : defaultValue;
	}

	private static int integer(JsonObject object, String key, int defaultValue) {
		if (!object.has(key) || object.get(key).isJsonNull()) {
			return defaultValue;
		}
		JsonElement element = object.get(key);
		if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
			throw new IllegalArgumentException(key + " must be a number");
		}
		return element.getAsInt();
	}

	private static float finite(JsonElement element, String path) {
		if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
			throw new IllegalArgumentException(path + " must be a number");
		}
		float value = element.getAsFloat();
		if (!Float.isFinite(value)) {
			throw new IllegalArgumentException(path + " must be finite");
		}
		return value;
	}

	private static String string(JsonObject object, String key, String defaultValue) {
		if (!object.has(key) || object.get(key).isJsonNull()) {
			return defaultValue;
		}
		if (!object.get(key).isJsonPrimitive() || !object.get(key).getAsJsonPrimitive().isString()) {
			throw new IllegalArgumentException(key + " must be a string");
		}
		return object.get(key).getAsString();
	}

	private static String requiredString(JsonObject object, String key) {
		JsonElement element = required(object, key);
		if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
			throw new IllegalArgumentException(key + " must be a string");
		}
		return element.getAsString();
	}

	private static boolean bool(JsonObject object, String key, boolean defaultValue) {
		if (!object.has(key) || object.get(key).isJsonNull()) {
			return defaultValue;
		}
		JsonElement element = object.get(key);
		if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isBoolean()) {
			throw new IllegalArgumentException(key + " must be a boolean");
		}
		return element.getAsBoolean();
	}

	public sealed interface Track permits FadeTrack, TranslateTrack, ScaleTrack, RotateTrack, WaveTrack, GlowTrack, PhysicsFallTrack, SixtySevenTrack {
		TrackType type();

		float start();

		float duration();

		float stagger();

		AnimationOrder order();

		Easing easing();

		Phase animationPhase();

		default float characterDelay(int index, int count) {
			return stagger() * order().weight(index, count);
		}
	}

	public enum TrackType {
		FADE("fade"),
		TRANSLATE("translate"),
		SCALE("scale"),
		ROTATE("rotate"),
		WAVE("wave"),
		GLOW("glow"),
		PHYSICS_FALL("physics_fall"),
		SIXTY_SEVEN("67");

		private final String id;

		TrackType(String id) {
			this.id = id;
		}

		/** The value of the {@code type} property of a track of this kind. */
		public String id() {
			return id;
		}
	}

	/**
	 * How a 67 track moves the text: from one lean to another, or back and forth between two leans
	 * for as long as the track lasts.
	 */
	public enum SixtySevenMode {
		TRANSITION,
		SWING;

		public static SixtySevenMode fromId(String id, String path) {
			String normalized = id.toLowerCase(Locale.ROOT).replace('-', '_');
			for (SixtySevenMode mode : values()) {
				if (mode.name().toLowerCase(Locale.ROOT).equals(normalized)) {
					return mode;
				}
			}
			throw new IllegalArgumentException(path + " has unknown mode: " + id);
		}
	}

	/** What a scale track moves: the grapheme alone, or the grapheme together with its place in the text. */
	public enum ScaleScope {
		GLYPH,
		TEXT;

		public static ScaleScope fromId(String id, String path) {
			String normalized = id.toLowerCase(Locale.ROOT).replace('-', '_');
			for (ScaleScope scope : values()) {
				if (scope.name().toLowerCase(Locale.ROOT).equals(normalized)) {
					return scope;
				}
			}
			throw new IllegalArgumentException(path + " has unknown scope: " + id);
		}
	}

	public enum WaveProperty {
		TRANSLATE,
		SCALE,
		ROTATE,
		OPACITY;

		public static WaveProperty fromId(String id) {
			String normalized = id.toLowerCase(Locale.ROOT).replace('-', '_');
			for (WaveProperty property : values()) {
				if (property.name().toLowerCase(Locale.ROOT).equals(normalized)) {
					return property;
				}
			}
			throw new IllegalArgumentException("Unknown wave property: " + id);
		}
	}

	public record Vector(float x, float y, float z) {
		public static final Vector ZERO = new Vector(0.0F, 0.0F, 0.0F);
		public static final Vector ONE = new Vector(1.0F, 1.0F, 1.0F);
	}

	public record FadeTrack(
		float start,
		float duration,
		float stagger,
		AnimationOrder order,
		Easing easing,
		float from,
		float to,
		Phase animationPhase
	) implements Track {
		@Override
		public TrackType type() {
			return TrackType.FADE;
		}
	}

	public record TranslateTrack(
		float start,
		float duration,
		float stagger,
		AnimationOrder order,
		Easing easing,
		Vector from,
		Vector to,
		Phase animationPhase
	) implements Track {
		@Override
		public TrackType type() {
			return TrackType.TRANSLATE;
		}
	}

	/**
	 * @param from the scale at the start of the track
	 * @param to the scale at the end of the track
	 * @param pivot the point that stays in place, in font pixels from the centre of the grapheme;
	 *              negative Y is up
	 * @param scope whether the scale also moves the grapheme towards or away from the centre of the text
	 */
	public record ScaleTrack(
		float start,
		float duration,
		float stagger,
		AnimationOrder order,
		Easing easing,
		Vector from,
		Vector to,
		Vector pivot,
		ScaleScope scope,
		Phase animationPhase
	) implements Track {
		@Override
		public TrackType type() {
			return TrackType.SCALE;
		}
	}

	/**
	 * A halo of enlarged, faint copies drawn behind the grapheme. It does not change the grapheme
	 * itself, so the text can glow while it fades.
	 *
	 * @param from the halo intensity at the start of the track, between 0 and 1
	 * @param to the halo intensity at the end of the track, between 0 and 1
	 * @param radius how much larger the outermost copy is, as a fraction of the grapheme size
	 */
	public record GlowTrack(
		float start,
		float duration,
		float stagger,
		AnimationOrder order,
		Easing easing,
		float from,
		float to,
		float radius,
		Phase animationPhase
	) implements Track {
		@Override
		public TrackType type() {
			return TrackType.GLOW;
		}
	}

	public record RotateTrack(
		float start,
		float duration,
		float stagger,
		AnimationOrder order,
		Easing easing,
		Vector from,
		Vector to,
		Phase animationPhase
	) implements Track {
		@Override
		public TrackType type() {
			return TrackType.ROTATE;
		}
	}

	public record WaveTrack(
		float start,
		float duration,
		float stagger,
		AnimationOrder order,
		Easing easing,
		WaveProperty property,
		Vector amplitude,
		float frequency,
		float phase,
		Phase animationPhase
	) implements Track {
		@Override
		public TrackType type() {
			return TrackType.WAVE;
		}
	}

	/**
	 * The whole text leans as one body, like a plank rocking on a pivot. Every point moves by its
	 * distance from the pivot along the axis, in the direction of the displacement.
	 *
	 * @param direction where the displaced part of the text moves, as a unit vector in font space
	 *                  (Y points down)
	 * @param axis the direction along which the displacement grows, as a unit vector in the plane of
	 *             the text
	 * @param anchor the pivot that stays in place, in font pixels from the centre of the text;
	 *               negative Y is up
	 * @param from the lean at the start of a transition, or one of the two leans a swing goes between
	 * @param to the lean a transition settles on, or the other lean a swing goes between
	 * @param mode whether the text goes from one lean to another, or swings between two leans
	 * @param spring the amplitude of the wobble added to a transition
	 * @param decay the curve that reduces the wobble to nothing as the transition ends
	 * @param frequency how many times the text wobbles or swings while the track lasts
	 * @param phase where in its swing the text starts when the mode is swing, between 0 and 1
	 * @param stretch how much the text stretches along its own axes for every unit of lean, as a
	 *                single number for all three axes or as one number per axis (X right, Y down,
	 *                Z forward); the anchor stays in place
	 */
	public record SixtySevenTrack(
		float start,
		float duration,
		float stagger,
		AnimationOrder order,
		Easing easing,
		Vector direction,
		Vector axis,
		Vector anchor,
		float from,
		float to,
		SixtySevenMode mode,
		float spring,
		Easing decay,
		float frequency,
		float phase,
		Vector stretch,
		Phase animationPhase
	) implements Track {
		@Override
		public TrackType type() {
			return TrackType.SIXTY_SEVEN;
		}
	}
}
