package shizuku.textanimation.animation;

import java.util.Objects;
import java.util.Optional;

public final class TextAnimationPlayback {
	private String data = "";
	private String resolvedData;
	private long resolvedGeneration = Long.MIN_VALUE;
	private AnimationDefinition definition;
	private double startTime = Double.NaN;

	public void update(String animationData) {
		String normalized = animationData == null ? "" : animationData;
		if (!Objects.equals(this.data, normalized)) {
			this.data = normalized;
			this.resolvedData = null;
			this.definition = null;
			this.resolvedGeneration = Long.MIN_VALUE;
			this.startTime = Double.NaN;
		}
	}

	public Optional<AnimationDefinition> getDefinition() {
		if (this.data.isBlank()) {
			return Optional.empty();
		}
		long generation = TextAnimationProfiles.generation();
		if (!Objects.equals(this.resolvedData, this.data) || this.resolvedGeneration != generation) {
			boolean dataChanged = !Objects.equals(this.resolvedData, this.data);
			this.resolvedData = this.data;
			this.resolvedGeneration = generation;
			AnimationDefinition resolved = TextAnimationProfiles.resolve(this.data).orElse(null);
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
}
