package com.michaelsebero.sampo.client.light;

import com.michaelsebero.sampo.SampoConstants;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.LinkedHashSet;
import java.util.Set;

/// Works out the color of a block's light from what the block looks like.
///
/// Every texture of the block's model is read and its pixels are sorted into 24 hue buckets. A pixel counts for
/// more the more saturated and the brighter it is, so the glowing part of a lamp outweighs its casing and the
/// flame of a torch outweighs its stick. The bucket (together with its two neighbours) that collects the most weight
/// is the dominant color, and the result is the average of the pixels in it. If gray, white and black pixels
/// clearly outweigh every hue, the block is taken to glow white.
///
/// Main thread only (it reads models and resources). [EmitterColors] caches the results per block state.
public final class TextureColorSampler {

	private TextureColorSampler() {
	}

	private static final int HUE_BUCKETS = 24;

	/// A pixel needs at least this much saturation (0-1) to have a hue at all.
	private static final float MIN_SATURATION = 0.22F;
	/// Pixels darker than this (0-1) are shadows and outlines and are skipped.
	private static final float MIN_VALUE = 0.18F;

	/// @return the dominant `0xRRGGBB` of the block's textures, normalized to full brightness, or -1 if the block has
	/// no readable texture or no dominant hue
	public static int sample(final IBlockState state) {
		final Set<TextureAtlasSprite> sprites = spritesOf(state);

		if (sprites.isEmpty())
			return -1;

		final Accumulator total = new Accumulator();

		for (final TextureAtlasSprite sprite : sprites) {
			final int[] pixels = pixelsOf(sprite);

			if (pixels != null)
				total.addAll(pixels);
		}

		return total.dominant();
	}

	private static Set<TextureAtlasSprite> spritesOf(final IBlockState state) {
		final Set<TextureAtlasSprite> sprites = new LinkedHashSet<>();

		try {
			final IBakedModel model = Minecraft.getMinecraft().getBlockRendererDispatcher().getModelForState(state);

			for (final EnumFacing facing : EnumFacing.VALUES)
				for (final BakedQuad quad : model.getQuads(state, facing, 0))
					sprites.add(quad.getSprite());

			for (final BakedQuad quad : model.getQuads(state, null, 0))
				sprites.add(quad.getSprite());

			if (sprites.isEmpty())
				sprites.add(model.getParticleTexture());
		} catch (final RuntimeException exception) {
			// Models with world-dependent quads can throw without a world; whatever was collected is still usable
			SampoConstants.LOGGER.debug("Could not read the model of {} to sample its light color", state, exception);
		}

		sprites.remove(null);
		sprites.remove(Minecraft.getMinecraft().getTextureMapBlocks().getMissingSprite());
		return sprites;
	}

	private static int @Nullable [] pixelsOf(final TextureAtlasSprite sprite) {
		final ResourceLocation name = new ResourceLocation(sprite.getIconName());

		// The atlas keeps pixel data for animated sprites, read it from there when it is present
		if (sprite.getFrameCount() > 0) {
			try {
				final int[][] frame = sprite.getFrameTextureData(0);

				if (frame != null && frame.length > 0 && frame[0] != null)
					return frame[0];
			} catch (final RuntimeException ignored) {
				// fall back to the texture file
			}
		}

		final ResourceLocation file = new ResourceLocation(name.getNamespace(), "textures/" + name.getPath() + ".png");

		try (IResource resource = Minecraft.getMinecraft().getResourceManager().getResource(file);
			 InputStream stream = resource.getInputStream()) {
			final BufferedImage image = TextureUtil.readBufferedImage(stream);
			final int width = image.getWidth();
			// Animated textures are a vertical strip of square frames; the first frame is enough
			final int height = Math.min(image.getHeight(), width);

			return image.getRGB(0, 0, width, height, null, 0, width);
		} catch (final Exception exception) {
			return null;
		}
	}

	private static final class Accumulator {

		private final double[] weight = new double[HUE_BUCKETS];
		private final double[] red = new double[HUE_BUCKETS];
		private final double[] green = new double[HUE_BUCKETS];
		private final double[] blue = new double[HUE_BUCKETS];

		private double neutralWeight;
		private double neutralRed;
		private double neutralGreen;
		private double neutralBlue;

		void addAll(final int[] argbPixels) {
			final float[] hsb = new float[3];

			for (final int argb : argbPixels) {
				final int alpha = argb >>> 24;

				if (alpha < 128)
					continue;

				final int r = argb >> 16 & 0xFF;
				final int g = argb >> 8 & 0xFF;
				final int b = argb & 0xFF;

				java.awt.Color.RGBtoHSB(r, g, b, hsb);

				final float saturation = hsb[1];
				final float value = hsb[2];

				if (value < MIN_VALUE)
					continue;

				if (saturation < MIN_SATURATION) {
					// Bright neutral pixels: white or gray parts of the texture
					final double w = value * value;
					neutralWeight += w;
					neutralRed += r * w;
					neutralGreen += g * w;
					neutralBlue += b * w;
					continue;
				}

				// Bright, saturated pixels define the color, dull ones barely count
				final double w = saturation * value * value;
				final int bucket = Math.min(HUE_BUCKETS - 1, (int) (hsb[0] * HUE_BUCKETS));

				weight[bucket] += w;
				red[bucket] += r * w;
				green[bucket] += g * w;
				blue[bucket] += b * w;
			}
		}

		int dominant() {
			int best = -1;
			double bestWeight = 0;

			for (int i = 0; i < HUE_BUCKETS; i++) {
				final double w = weight[i] + weight[(i + 1) % HUE_BUCKETS] + weight[(i + HUE_BUCKETS - 1) % HUE_BUCKETS];

				if (w > bestWeight) {
					bestWeight = w;
					best = i;
				}
			}

			if (best == -1 || neutralWeight > bestWeight * 2.5) {
				if (neutralWeight <= 0)
					return -1;

				return LightColor.WHITE_RGB;
			}

			double r = 0, g = 0, b = 0, w = 0;

			for (int offset = -1; offset <= 1; offset++) {
				final int i = (best + offset + HUE_BUCKETS) % HUE_BUCKETS;
				r += red[i];
				g += green[i];
				b += blue[i];
				w += weight[i];
			}

			return LightColor.normalize(LightColor.rgb((int) (r / w), (int) (g / w), (int) (b / w)));
		}
	}
}
