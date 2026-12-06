package shizuku.textanimation.animation;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import shizuku.textanimation.TextAnimationCrafter;

public final class TextAnimationProfiles {
	private static final String DIRECTORY = "text_animation";
	private static final int MAX_INLINE_CACHE = 256;
	private static volatile Map<Identifier, AnimationDefinition> profiles = Map.of();
	private static volatile long generation;
	private static final Map<String, Optional<AnimationDefinition>> inlineCache = new ConcurrentHashMap<>();

	private TextAnimationProfiles() {
	}

	public static void replaceProfiles(Map<Identifier, AnimationDefinition> loaded) {
		profiles = Map.copyOf(loaded);
		generation++;
	}

	public static long generation() {
		return generation;
	}

	public static Optional<AnimationDefinition> resolve(String rawData) {
		if (rawData == null) {
			return Optional.empty();
		}
		String data = rawData.strip();
		if (data.isEmpty()) {
			return Optional.empty();
		}
		if (data.startsWith("{")) {
			if (inlineCache.size() >= MAX_INLINE_CACHE) {
				inlineCache.clear();
			}
			return inlineCache.computeIfAbsent(data, TextAnimationProfiles::parseInline);
		}
		if (data.startsWith("profile:")) {
			data = data.substring("profile:".length());
		}
		String normalized = data.contains(":") ? data : TextAnimationCrafter.MOD_ID + ":" + data;
		Identifier identifier = Identifier.tryParse(normalized);
		if (identifier == null) {
			TextAnimationCrafter.LOGGER.warn("Invalid text animation profile identifier: {}", rawData);
			return Optional.empty();
		}
		AnimationDefinition definition = profiles.get(identifier);
		if (definition == null) {
			TextAnimationCrafter.LOGGER.warn("Unknown text animation profile: {}", identifier);
		}
		return Optional.ofNullable(definition);
	}

	public static Map<Identifier, AnimationDefinition> load(ResourceManager resourceManager) {
		Map<Identifier, AnimationDefinition> result = new HashMap<>();
		for (Map.Entry<Identifier, Resource> entry : resourceManager.listResources(DIRECTORY, identifier -> identifier.getPath().endsWith(".json")).entrySet()) {
			Identifier resourceIdentifier = entry.getKey();
			try (InputStream inputStream = entry.getValue().open()) {
				String json = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
				String path = resourceIdentifier.getPath();
				String profilePath = Objects.requireNonNull(path.substring(DIRECTORY.length() + 1, path.length() - ".json".length()));
				Identifier profileIdentifier = Identifier.fromNamespaceAndPath(
					Objects.requireNonNull(resourceIdentifier.getNamespace()),
					profilePath
				);
				result.put(profileIdentifier, AnimationDefinition.parse(json));
			} catch (IOException | RuntimeException exception) {
				TextAnimationCrafter.LOGGER.error("Failed to load text animation profile {}", resourceIdentifier, exception);
			}
		}
		return Map.copyOf(result);
	}

	private static Optional<AnimationDefinition> parseInline(String json) {
		try {
			return Optional.of(AnimationDefinition.parse(json));
		} catch (RuntimeException exception) {
			TextAnimationCrafter.LOGGER.warn("Failed to parse inline text animation", exception);
			return Optional.empty();
		}
	}
}
