package shizuku.textanimation.client.animation;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.TextDisplayEntityRenderState;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;
import net.minecraft.world.entity.Display;
import net.minecraft.world.phys.Vec3;

import shizuku.textanimation.animation.AnimationDefinition;
import shizuku.textanimation.animation.AnimationEvaluator;
import shizuku.textanimation.animation.GlyphTransform;
import shizuku.textanimation.animation.PhysicsFallTrack;

public final class AnimatedTextRenderer {
	private static final float LINE_HEIGHT = 10.0F;
	private static final float SPAWN_HEIGHT_OFFSET = 0.125F;
	private static final float GLYPH_HALF_HEIGHT = 2.5F;
	private static final float DETACH_TILT_DEGREES = 12.0F;
	private static final float DETACH_SAG = 1.5F;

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
		Matrix4f textPose = new Matrix4f(pose);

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

		AnimationDefinition animation = definition.get();
		float elapsedTicks = animatedState.textAnimationCrafter$elapsedTicks();
		PhysicsFallTrack physicsTrack = firstPhysicsFall(animation);
		float animationTime = physicsTrack == null
			? animation.timeAt(elapsedTicks)
			: animation.timeAt(elapsedTicks, physicsTrack.endTime(glyphCount));
		if (backgroundColor != 0) {
			submitBackground(font, poseStack, submitNodeCollector, -1.0F, -1.0F, width, height, backgroundColor, displayMode, lightCoords);
		}

		if (physicsTrack != null) {
			submitFallingGlyphs(
				animatedState, animation, physicsTrack, animationTime, lines, alignment, width, glyphCount,
				textPose, minecraft, font, textOpacity & 0xFF, shadow, displayMode, poseStack, submitNodeCollector, lightCoords
			);
			return true;
		}

		int glyphIndex = 0;
		for (GlyphLine line : lines) {
			float offset = lineOffset(alignment, width, line);
			if (line.obfuscated() || line.atoms().isEmpty()) {
				submitNodeCollector.submitText(
					poseStack, offset, line.y(), line.source().contents(), shadow, displayMode, lightCoords,
					textOpacity << 24 | 0xFFFFFF, 0, 0
				);
				glyphIndex += line.atoms().size();
				continue;
			}

			for (GlyphAtom atom : line.atoms()) {
				float glyphX = offset + atom.x();
				float centerX = glyphX + atom.advance() / 2.0F;
				float centerY = line.y() - 2.5F;
				GlyphTransform transform = AnimationEvaluator.evaluateAtTime(animation, animationTime, glyphIndex++, glyphCount);
				float opacity = transform.opacity();
				if (opacity <= 0.0F) {
					continue;
				}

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

	/**
	 * Draws every grapheme as text while it materializes and comes loose, then hands it to a real
	 * item entity at the moment it is released.
	 */
	private static void submitFallingGlyphs(
		AnimatedTextRenderState animatedState,
		AnimationDefinition animation,
		PhysicsFallTrack track,
		float animationTime,
		List<GlyphLine> lines,
		Display.TextDisplay.Align alignment,
		int width,
		int glyphCount,
		Matrix4f textPose,
		Minecraft minecraft,
		Font font,
		int baseAlpha,
		boolean shadow,
		Font.DisplayMode displayMode,
		PoseStack poseStack,
		SubmitNodeCollector submitNodeCollector,
		int lightCoords
	) {
		if (!(animatedState.textAnimationCrafter$getClientState() instanceof GlyphSpawnTracker tracker)) {
			return;
		}
		if (tracker.sync(animation, animationTime)) {
			GlyphItemSpawner.enqueueDiscardGroup(tracker.groupId());
		}
		if (minecraft.level == null || !Float.isFinite(textPose.determinant()) || Math.abs(textPose.determinant()) < 1.0E-12F) {
			return;
		}

		Vec3 cameraPosition = minecraft.gameRenderer.mainCamera().position();
		float displayScale = displayScale(textPose);
		if (!Float.isFinite(displayScale) || displayScale <= 0.0F) {
			return;
		}
		float yawDegrees = yawDegrees(textPose);
		if (!Float.isFinite(yawDegrees)) {
			return;
		}
		double yawRadians = Math.toRadians(yawDegrees);
		double driftX = track.drift().x() * Math.cos(yawRadians) + track.drift().z() * Math.sin(yawRadians);
		double driftZ = -track.drift().x() * Math.sin(yawRadians) + track.drift().z() * Math.cos(yawRadians);

		int glyphIndex = 0;
		for (GlyphLine line : lines) {
			float offset = lineOffset(alignment, width, line);
			for (GlyphAtom atom : line.atoms()) {
				int currentGlyphIndex = glyphIndex++;
				if (line.obfuscated()) {
					continue;
				}
				float appear = track.spawnTime(currentGlyphIndex, glyphCount);
				if (animationTime < appear) {
					continue;
				}

				float glyphX = offset + atom.x();
				float centerX = glyphX + atom.advance() / 2.0F;
				float pivotY = line.y();
				if (animationTime >= track.releaseTime(currentGlyphIndex, glyphCount)) {
					if (tracker.needsSpawn(currentGlyphIndex)
						&& spawnGlyphItem(
							track, atom, centerX, pivotY, baseAlpha, shadow, displayMode, tracker, currentGlyphIndex,
							textPose, cameraPosition, displayScale, yawDegrees, driftX, driftZ
						)) {
						tracker.markPending(currentGlyphIndex);
					}
					if (tracker.isSpawned(currentGlyphIndex)) {
						continue;
					}
					// The entity only exists after the next client tick, so keep drawing the text until then.
				}

				submitHeldGlyph(
					track, atom, currentGlyphIndex, glyphCount, animationTime, appear, glyphX, centerX, pivotY,
					baseAlpha, shadow, displayMode, poseStack, submitNodeCollector, lightCoords
				);
			}
		}
	}

	/** Draws one grapheme as text: it materializes, waits, then tilts and sags as it comes loose. */
	private static void submitHeldGlyph(
		PhysicsFallTrack track,
		GlyphAtom atom,
		int glyphIndex,
		int glyphCount,
		float animationTime,
		float appear,
		float glyphX,
		float centerX,
		float pivotY,
		int baseAlpha,
		boolean shadow,
		Font.DisplayMode displayMode,
		PoseStack poseStack,
		SubmitNodeCollector submitNodeCollector,
		int lightCoords
	) {
		PhysicsFallTrack.Materialize materialize = track.materialize();
		float materializeProgress = materialize.duration() <= 0.0F
			? 1.0F
			: clamp((animationTime - appear) / materialize.duration(), 0.0F, 1.0F);
		float eased = track.easing().apply(materializeProgress);
		float scale = lerp(materialize.fromScale(), materialize.toScale(), eased);
		float opacity = lerp(materialize.fromOpacity(), materialize.toOpacity(), eased);
		if (scale <= 0.0F || opacity <= 0.0F) {
			return;
		}

		float detachProgress = track.detach() <= 0.0F
			? 0.0F
			: clamp((animationTime - track.detachTime(glyphIndex, glyphCount)) / track.detach(), 0.0F, 1.0F);
		float sag = DETACH_SAG * detachProgress * detachProgress;
		float tilt = detachTilt(detachProgress);

		Matrix4f localPose = new Matrix4f()
			.translate(centerX, pivotY + sag, 0.0F)
			.rotateZ((float)Math.toRadians(tilt))
			.scale(scale, scale, scale)
			.translate(-centerX, -pivotY, 0.0F);
		poseStack.pushPose();
		poseStack.mulPose(localPose);
		int color = ((int)(baseAlpha * opacity) << 24) | 0xFFFFFF;
		submitNodeCollector.submitText(poseStack, glyphX, pivotY, atom.sequence(), shadow, displayMode, lightCoords, color, 0, 0);
		poseStack.popPose();
	}

	private static boolean spawnGlyphItem(
		PhysicsFallTrack track,
		GlyphAtom atom,
		float centerX,
		float pivotY,
		int baseAlpha,
		boolean shadow,
		Font.DisplayMode displayMode,
		GlyphSpawnTracker tracker,
		int glyphIndex,
		Matrix4f textPose,
		Vec3 cameraPosition,
		float displayScale,
		float yawDegrees,
		double driftX,
		double driftZ
	) {
		float tiltRadians = (float)Math.toRadians(DETACH_TILT_DEGREES);
		// The glyph centre swings around the bottom edge while it comes loose.
		Vector3f center = toWorld(
			textPose,
			centerX + GLYPH_HALF_HEIGHT * (float)Math.sin(tiltRadians),
			pivotY - GLYPH_HALF_HEIGHT * (float)Math.cos(tiltRadians) + DETACH_SAG,
			0.0F,
			cameraPosition
		);
		if (!isFinite(center)) {
			return false;
		}

		GlyphItemInfo info = new GlyphItemInfo(
			atom.sequence(),
			atom.advance(),
			baseAlpha,
			shadow,
			displayMode,
			track,
			yawDegrees,
			displayScale,
			tracker.groupId(),
			tracker.ownerEntityId(),
			DETACH_TILT_DEGREES,
			track.hold() + track.detach() > 0.0F
		);
		GlyphItemSpawner.enqueueSpawn(
			info,
			tracker,
			glyphIndex,
			center.x,
			center.y - SPAWN_HEIGHT_OFFSET * displayScale,
			center.z,
			driftX,
			-track.initialVelocity(),
			driftZ
		);
		return true;
	}

	private static float detachTilt(float detachProgress) {
		float inverse = 1.0F - detachProgress;
		return DETACH_TILT_DEGREES * (1.0F - inverse * inverse * inverse);
	}

	private static PhysicsFallTrack firstPhysicsFall(AnimationDefinition definition) {
		for (AnimationDefinition.Track track : definition.tracks()) {
			if (track instanceof PhysicsFallTrack physicsFall) {
				return physicsFall;
			}
		}
		return null;
	}

	private static void submitBackground(
		Font font,
		PoseStack poseStack,
		SubmitNodeCollector collector,
		float x0,
		float y0,
		float x1,
		float y1,
		int color,
		Font.DisplayMode displayMode,
		int lightCoords
	) {
		TextRenderable background = font.prepareBackground(x0, y0, x1, y1, color);
		collector.order(-2).submitCustomGeometry(poseStack, background.renderType(displayMode), (pose, buffer) ->
			background.render(pose.pose(), buffer, lightCoords, false)
		);
	}

	private static float lineOffset(Display.TextDisplay.Align alignment, int width, GlyphLine line) {
		return switch (alignment) {
			case LEFT -> 0.0F;
			case RIGHT -> width - line.source().width();
			case CENTER -> width / 2.0F - line.source().width() / 2.0F;
		};
	}

	private static float lerp(float from, float to, float progress) {
		return from + (to - from) * progress;
	}

	private static float clamp(float value, float min, float max) {
		return Math.max(min, Math.min(max, value));
	}

	private static boolean isFinite(Vector3f vector) {
		return Float.isFinite(vector.x) && Float.isFinite(vector.y) && Float.isFinite(vector.z);
	}

	/**
	 * Entity poses are submitted in world axes and only translated by the camera position, so the
	 * font basis of the text pose already points along world axes.
	 */
	private static float displayScale(Matrix4f textPose) {
		return new Matrix4f(textPose).transformDirection(new Vector3f(1.0F, 0.0F, 0.0F), new Vector3f()).length() / 0.025F;
	}

	private static float yawDegrees(Matrix4f textPose) {
		Vector3f right = new Matrix4f(textPose).transformDirection(new Vector3f(1.0F, 0.0F, 0.0F), new Vector3f());
		right.y = 0.0F;
		if (right.lengthSquared() < 1.0E-10F) {
			return 0.0F;
		}
		right.normalize();
		return (float)Math.toDegrees(Math.atan2(-right.z, right.x));
	}

	private static Vector3f toWorld(Matrix4f textPose, float x, float y, float z, Vec3 cameraPosition) {
		Vector4f point = new Matrix4f(textPose).transform(new Vector4f(x, y, z, 1.0F));
		return new Vector3f(point.x, point.y, point.z)
			.add((float)cameraPosition.x, (float)cameraPosition.y, (float)cameraPosition.z);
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
