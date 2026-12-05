package shizuku.textanimation.animation;

public interface TextAnimationAccessor {
	String textAnimationCrafter$getAnimationData();

	void textAnimationCrafter$setAnimationData(String data);

	TextAnimationPlayback textAnimationCrafter$getPlayback();

	Object textAnimationCrafter$getClientState();

	void textAnimationCrafter$setClientState(Object state);
}
