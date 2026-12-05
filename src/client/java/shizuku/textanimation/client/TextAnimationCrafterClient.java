package shizuku.textanimation.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.server.packs.PackType;

import shizuku.textanimation.TextAnimationCrafter;
import shizuku.textanimation.client.animation.TextAnimationReloadListener;

public class TextAnimationCrafterClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(
			TextAnimationCrafter.id("text_animations"),
			new TextAnimationReloadListener()
		);
	}
}
