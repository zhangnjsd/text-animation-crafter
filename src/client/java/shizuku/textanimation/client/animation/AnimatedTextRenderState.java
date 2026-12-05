package shizuku.textanimation.client.animation;

import java.util.Optional;

import shizuku.textanimation.animation.AnimationDefinition;
import shizuku.textanimation.animation.TextAnimationPlayback;

public interface AnimatedTextRenderState {
	void textAnimationCrafter$setPlayback(TextAnimationPlayback playback, float partialTick);

	Optional<AnimationDefinition> textAnimationCrafter$getDefinition();

	float textAnimationCrafter$elapsedTicks();

	void textAnimationCrafter$setClientState(Object clientState);

	Object textAnimationCrafter$getClientState();
}
