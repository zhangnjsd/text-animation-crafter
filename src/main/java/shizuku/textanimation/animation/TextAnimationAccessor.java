package shizuku.textanimation.animation;

import org.jspecify.annotations.NonNull;

public interface TextAnimationAccessor {
	@NonNull String textAnimationCrafter$getAnimationData();

	void textAnimationCrafter$setAnimationData(String data);

	@NonNull String textAnimationCrafter$getExitAnimationData();

	void textAnimationCrafter$setExitAnimationData(String data);

	TextAnimationPlayback textAnimationCrafter$getPlayback();

	Object textAnimationCrafter$getClientState();

	void textAnimationCrafter$setClientState(Object state);
}
