package shizuku.textanimation.animation;

import java.util.Objects;
import java.util.Optional;

import shizuku.textanimation.TextAnimationCrafter;

public final class TextAnimationPlayback {
	private String data = "";
	private String exitData = "";
	private String resolvedData;
	private String resolvedExitData;
	private long resolvedGeneration = Long.MIN_VALUE;
	private AnimationDefinition definition;
	private double startTime = Double.NaN;

	/**
	 * Stores the entrance and the exit animation of a display. Changing either restarts the
	 * timeline.
	 */
	public void update(String animationData, String exitAnimationData) {
		String normalized = animationData == null ? "" : animationData;
		String normalizedExit = exitAnimationData == null ? "" : exitAnimationData;
		if (Objects.equals(this.data, normalized) && Objects.equals(this.exitData, normalizedExit)) {
			return;
		}
		this.data = normalized;
		this.exitData = normalizedExit;
		this.resolvedData = null;
		this.resolvedExitData = null;
		this.definition = null;
		this.resolvedGeneration = Long.MIN_VALUE;
		this.startTime = Double.NaN;
	}

	public Optional<AnimationDefinition> getDefinition() {
		if (this.data.isBlank() && this.exitData.isBlank()) {
			return Optional.empty();
		}
		long generation = TextAnimationProfiles.generation();
		boolean dataChanged = !Objects.equals(this.resolvedData, this.data)
			|| !Objects.equals(this.resolvedExitData, this.exitData);
		if (dataChanged || this.resolvedGeneration != generation) {
			this.resolvedData = this.data;
			this.resolvedExitData = this.exitData;
			this.resolvedGeneration = generation;
			AnimationDefinition resolved = resolve(this.data, this.exitData);
			if (dataChanged || !Objects.equals(this.definition, resolved)) {
				this.definition = resolved;
				this.startTime = Double.NaN;
			}
		}
		return Optional.ofNullable(this.definition);
	}

	public float elapsedTicks(long currentTick, float partialTick) {
		double currentTime = currentTick + (double)partialTick;
		if (!Double.isFinite(this.startTime) || currentTime < this.startTime) {
			this.startTime = currentTime;
			return 0.0F;
		}
		return (float)(currentTime - this.startTime);
	}

	private static AnimationDefinition resolve(String data, String exitData) {
		AnimationDefinition entrance = data.isBlank() ? null : TextAnimationProfiles.resolve(data).orElse(null);
		AnimationDefinition exit = exitData.isBlank() ? null : TextAnimationProfiles.resolve(exitData).orElse(null);
		try {
			return AnimationDefinition.compose(entrance, exit);
		} catch (IllegalArgumentException exception) {
			TextAnimationCrafter.LOGGER.warn("Cannot combine the entrance and the exit animation: {}", exception.getMessage());
			return null;
		}
	}
}
