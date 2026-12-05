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

	private static Track parseTrack(JsonObject object, float defaultDuration, int index) {
		String path = "tracks[" + index + "]";
		String typeId = requiredString(object, "type").toLowerCase(Locale.ROOT);
		float start = number(object, "start", 0.0F);
		float duration = number(object, "duration", defaultDuration);
		positive(duration, path + ".duration");
		float stagger = number(object, "stagger", 0.0F);
		AnimationOrder order = AnimationOrder.fromId(string(object, "order", "forward"));
		Easing easing = Easing.fromId(string(object, "easing", "linear"));

		return switch (typeId) {
			case "fade" -> new FadeTrack(
				start, duration, stagger, order, easing,
				alpha(number(object, "from", 0.0F), path + ".from"),
				alpha(number(object, "to", 1.0F), path + ".to")
			);
			case "translate" -> new TranslateTrack(
				start, duration, stagger, order, easing,
				vector(object, "from", Vector.ZERO, false),
				vector(object, "to", Vector.ZERO, false)
			);
			case "scale" -> new ScaleTrack(
				start, duration, stagger, order, easing,
				vector(object, "from", Vector.ONE, true),
				vector(object, "to", Vector.ONE, true)
			);
			case "rotate" -> new RotateTrack(
				start, duration, stagger, order, easing,
				vector(object, "from", Vector.ZERO, false),
				vector(object, "to", Vector.ZERO, false)
			);
			case "wave" -> {
				WaveProperty property = WaveProperty.fromId(string(object, "property", "translate"));
				Vector amplitude = vector(object, "amplitude", null, true);
				if (amplitude == null) {
					throw new IllegalArgumentException(path + ".amplitude is required");
				}
				float frequency = number(object, "frequency", 1.0F);
				positive(frequency, path + ".frequency");
				float phase = alpha(number(object, "phase", 0.0F), path + ".phase");
				yield new WaveTrack(start, duration, stagger, order, easing, property, amplitude, frequency, phase);
			}
			case "physics_fall" -> parsePhysicsFall(object, path, start, defaultDuration, stagger, order, easing);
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
		Easing easing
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
			fade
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

	public sealed interface Track permits FadeTrack, TranslateTrack, ScaleTrack, RotateTrack, WaveTrack, PhysicsFallTrack {
		TrackType type();

		float start();

		float duration();

		float stagger();

		AnimationOrder order();

		Easing easing();

		default float characterDelay(int index, int count) {
			return stagger() * order().weight(index, count);
		}
	}

	public enum TrackType {
		FADE,
		TRANSLATE,
		SCALE,
		ROTATE,
		WAVE,
		PHYSICS_FALL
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
		float start, float duration, float stagger, AnimationOrder order, Easing easing, float from, float to
	) implements Track {
		@Override
		public TrackType type() {
			return TrackType.FADE;
		}
	}

	public record TranslateTrack(
		float start, float duration, float stagger, AnimationOrder order, Easing easing, Vector from, Vector to
	) implements Track {
		@Override
		public TrackType type() {
			return TrackType.TRANSLATE;
		}
	}

	public record ScaleTrack(
		float start, float duration, float stagger, AnimationOrder order, Easing easing, Vector from, Vector to
	) implements Track {
		@Override
		public TrackType type() {
			return TrackType.SCALE;
		}
	}

	public record RotateTrack(
		float start, float duration, float stagger, AnimationOrder order, Easing easing, Vector from, Vector to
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
		float phase
	) implements Track {
		@Override
		public TrackType type() {
			return TrackType.WAVE;
		}
	}
}
