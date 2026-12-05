package shizuku.textanimation.client.animation;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.TextDisplayEntityRenderState;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;
import net.minecraft.world.entity.Display;

import shizuku.textanimation.animation.AnimationDefinition;
import shizuku.textanimation.animation.AnimationEvaluator;
import shizuku.textanimation.animation.GlyphTransform;

public final class AnimatedTextRenderer {
	private static final float LINE_HEIGHT = 10.0F;

	private AnimatedTextRenderer() {
	}

	public static boolean submit(
		TextDisplayEntityRenderState state,
		PoseStack poseStack,
		SubmitNodeCollector submitNodeCollector,
		int lightCoords,
		float interpolationProgress
	) {
		AnimatedTextRenderState animatedState = (AnimatedTextRenderState)state;
		Optional<AnimationDefinition> definition = animatedState.textAnimationCrafter$getDefinition();
		if (definition.isEmpty() || state.textRenderState == null || state.cachedInfo == null) {
			return false;
		}

		Minecraft minecraft = Minecraft.getInstance();
		Font font = minecraft.font;
		Display.TextDisplay.TextRenderState renderState = state.textRenderState;
		byte flags = renderState.flags();
		boolean seeThrough = (flags & 2) != 0;
		Font.DisplayMode displayMode = seeThrough ? Font.DisplayMode.SEE_THROUGH : Font.DisplayMode.POLYGON_OFFSET;
		boolean useDefaultBackground = (flags & 4) != 0;
		boolean shadow = (flags & 1) != 0;
		Display.TextDisplay.Align alignment = Display.TextDisplay.getAlign(flags);
		byte textOpacity = (byte)renderState.textOpacity().get(interpolationProgress);
		int backgroundColor;
		if (useDefaultBackground) {
			float backgroundAlpha = minecraft.gameRenderer.gameRenderState().optionsRenderState.getBackgroundOpacity(0.25F);
			backgroundColor = (int)(backgroundAlpha * 255.0F) << 24;
		} else {
			backgroundColor = renderState.backgroundColor().get(interpolationProgress);
		}

		Matrix4f pose = poseStack.last().pose();
		pose.rotate((float)Math.PI, 0.0F, 1.0F, 0.0F);
		pose.scale(-0.025F, -0.025F, -0.025F);
		Display.TextDisplay.CachedInfo cachedInfo = state.cachedInfo;
		int width = cachedInfo.width();
		int height = cachedInfo.lines().size() * 10 - 1;
		pose.translate(1.0F - width / 2.0F, -height, 0.0F);
		if (backgroundColor != 0) {
			submitNodeCollector.submitTextBackground(poseStack, -1.0F, -1.0F, width, height, backgroundColor, displayMode, lightCoords);
		}

		List<GlyphLine> lines = new ArrayList<>(cachedInfo.lines().size());
		int glyphCount = 0;
		float y = 0.0F;
		for (Display.TextDisplay.CachedLine source : cachedInfo.lines()) {
			GlyphBuilder builder = new GlyphBuilder(font);
			source.contents().accept(builder);
			List<GlyphAtom> atoms = builder.build();
			lines.add(new GlyphLine(source, atoms, builder.obfuscated, y));
			glyphCount += atoms.size();
			y += LINE_HEIGHT;
		}

		float elapsedTicks = animatedState.textAnimationCrafter$elapsedTicks();
		int glyphIndex = 0;
		for (GlyphLine line : lines) {
			float offset = switch (alignment) {
				case LEFT -> 0.0F;
				case RIGHT -> width - line.source().width();
				case CENTER -> width / 2.0F - line.source().width() / 2.0F;
			};
			if (line.obfuscated() || line.atoms().isEmpty()) {
				submitNodeCollector.submitText(
					poseStack, offset, line.y(), line.source().contents(), shadow, displayMode, lightCoords,
					textOpacity << 24 | 0xFFFFFF, 0, 0
				);
				glyphIndex += line.atoms().size();
				continue;
			}

			for (GlyphAtom atom : line.atoms()) {
				GlyphTransform transform = AnimationEvaluator.evaluate(definition.get(), elapsedTicks, glyphIndex, glyphCount);
				glyphIndex++;
				float opacity = transform.opacity();
				if (opacity <= 0.0F) {
					continue;
				}
				float glyphX = offset + atom.x();
				float centerX = glyphX + atom.advance() / 2.0F;
				float centerY = line.y() - 2.5F;
				Matrix4f localPose = new Matrix4f()
					.translate(centerX + transform.offsetX(), centerY + transform.offsetY(), transform.offsetZ())
					.rotateX((float)Math.toRadians(transform.rotationX()))
					.rotateY((float)Math.toRadians(transform.rotationY()))
					.rotateZ((float)Math.toRadians(transform.rotationZ()))
					.scale(transform.scaleX(), transform.scaleY(), transform.scaleZ())
					.translate(-centerX, -centerY, 0.0F);
				poseStack.pushPose();
				poseStack.mulPose(localPose);
				int color = ((int)((textOpacity & 0xFF) * opacity) << 24) | 0xFFFFFF;
				submitNodeCollector.submitText(
					poseStack, glyphX, line.y(), atom.sequence(), shadow, displayMode, lightCoords, color, 0, 0
				);
				poseStack.popPose();
			}
		}
		return true;
	}

	private static final class GlyphBuilder implements FormattedCharSink {
		private final Font font;
		private final List<GlyphPart> parts = new ArrayList<>();
		private final List<GlyphAtom> atoms = new ArrayList<>();
		private boolean obfuscated;

		private GlyphBuilder(Font font) {
			this.font = font;
		}

		@Override
		public boolean accept(int position, Style style, int codepoint) {
			this.parts.add(new GlyphPart(position, style, codepoint));
			this.obfuscated |= style.isObfuscated();
			return true;
		}

		private List<GlyphAtom> build() {
			if (this.parts.isEmpty()) {
				return List.of();
			}

			StringBuilder text = new StringBuilder();
			for (GlyphPart part : this.parts) {
				text.appendCodePoint(part.codepoint());
			}
			// Keep combining marks and ZWJ sequences in one animation unit.
			BreakIterator iterator = BreakIterator.getCharacterInstance(Locale.ROOT);
			iterator.setText(text.toString());

			List<GlyphPart> parts = List.copyOf(this.parts);
			float x = 0.0F;
			int partIndex = 0;
			int utf16Offset = 0;
			iterator.first();
			int end;
			while ((end = iterator.next()) != BreakIterator.DONE) {
				int clusterStart = partIndex;
				while (partIndex < parts.size() && utf16Offset < end) {
					utf16Offset += Character.charCount(parts.get(partIndex).codepoint());
					partIndex++;
				}
				if (clusterStart == partIndex) {
					continue;
				}

				List<GlyphPart> cluster = parts.subList(clusterStart, partIndex);
				FormattedCharSequence sequence = sink -> {
					for (GlyphPart part : cluster) {
						if (!sink.accept(part.position(), part.style(), part.codepoint())) {
							return false;
						}
					}
					return true;
				};
				float advance = this.font.getSplitter().stringWidth(sequence);
				this.atoms.add(new GlyphAtom(sequence, x, advance));
				x += advance;
			}
			return List.copyOf(this.atoms);
		}
	}

	private record GlyphPart(int position, Style style, int codepoint) {
	}

	private record GlyphAtom(FormattedCharSequence sequence, float x, float advance) {
	}

	private record GlyphLine(Display.TextDisplay.CachedLine source, List<GlyphAtom> atoms, boolean obfuscated, float y) {
	}
}
