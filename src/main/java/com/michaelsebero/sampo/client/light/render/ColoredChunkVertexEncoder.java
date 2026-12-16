package com.michaelsebero.sampo.client.light.render;

import com.michaelsebero.embeddiumlegacy.api.shader.BlockAwareChunkVertexEncoder;
import com.michaelsebero.sampo.client.light.ColoredLightManager;
import com.michaelsebero.sampo.client.light.ColoredLightStorage;
import com.michaelsebero.sampo.client.light.LightColor;
import com.michaelsebero.sampo.config.ColoredLightingConfig;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import org.embeddedt.embeddium.impl.render.chunk.terrain.material.Material;
import org.embeddedt.embeddium.impl.render.chunk.vertex.format.ChunkVertexEncoder;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.taumc.celeritas.lwjgl.LWJGLServiceProvider.LWJGL;

/// Lets the wrapped format's encoder write a primitive into a scratch buffer, then copies each vertex out with the
/// light tint appended.
///
/// The tint is read from [ColoredLightStorage] at the vertex position, nudged half a block along the face normal so
/// it lands in the space the face looks into. The eight blocks around that point are blended trilinearly, skipping
/// blocks without colored light (solid blocks next to the face would otherwise wash the color out at corners), and
/// the result is normalized: only the hue is passed on, the brightness still comes from vanilla light. The alpha
/// carries the colored light's level (always 15 unless [ColoredLightingConfig#desaturate] is on), so the shader can
/// fade the tint where vanilla block light is brighter than the colored light accounts for.
///
/// One instance per chunk builder thread and render pass, never shared.
final class ColoredChunkVertexEncoder implements ChunkVertexEncoder, BlockAwareChunkVertexEncoder {

	/// Alpha 0: the shader uses vanilla light for this vertex. Otherwise alpha is the colored light's level times 17.
	private static final int NO_TINT = 0x00FFFFFF;

	private final ColoredChunkVertexType type;
	private final ChunkVertexEncoder base;

	private final ByteBuffer scratch;
	private final long scratchAddress;

	private boolean hasBlock;
	private int sectionOriginX;
	private int sectionOriginY;
	private int sectionOriginZ;

	private final int[] tints = new int[8];

	ColoredChunkVertexEncoder(final ColoredChunkVertexType type, final ChunkVertexEncoder base) {
		this.type = type;
		this.base = base;
		// Room for the largest primitive Embeddium Legacy writes (a quad), with margin
		this.scratch = ByteBuffer.allocateDirect(type.baseStride() * 8).order(ByteOrder.nativeOrder());
		this.scratchAddress = LWJGL.memAddress(scratch);
	}

	@Override
	public void beginBlock(final IBlockState state, final IBlockAccess world, final BlockPos pos, final boolean fluid) {
		hasBlock = true;
		sectionOriginX = pos.getX() & ~15;
		sectionOriginY = pos.getY() & ~15;
		sectionOriginZ = pos.getZ() & ~15;
	}

	@Override
	public void endBlock() {
		hasBlock = false;
	}

	@Override
	public long writePrimitive(final long ptr, final Material material, final Vertex[] vertices, final int sectionIndex) {
		final int count = vertices.length;
		base.writePrimitive(scratchAddress, material, vertices, sectionIndex);

		computeTints(vertices);

		final int baseStride = type.baseStride();
		final int stride = type.stride();

		for (int i = 0; i < count; i++) {
			final long out = ptr + (long) i * stride;
			LWJGL.memCopy(scratchAddress + (long) i * baseStride, out, baseStride);
			LWJGL.memPutInt(out + baseStride, tints[i]);
		}

		return ptr + (long) count * stride;
	}

	private void computeTints(final Vertex[] vertices) {
		final int count = vertices.length;
		final ColoredLightStorage storage = ColoredLightManager.activeStorage();

		if (!hasBlock || storage == null) {
			for (int i = 0; i < count; i++)
				tints[i] = NO_TINT;

			return;
		}

		// Face normal from the geometry: the diagonals of a quad, or two edges of a triangle
		float nx, ny, nz;

		if (count >= 4) {
			final float ax = vertices[2].x - vertices[0].x, ay = vertices[2].y - vertices[0].y, az = vertices[2].z - vertices[0].z;
			final float bx = vertices[3].x - vertices[1].x, by = vertices[3].y - vertices[1].y, bz = vertices[3].z - vertices[1].z;
			nx = ay * bz - az * by;
			ny = az * bx - ax * bz;
			nz = ax * by - ay * bx;
		} else if (count == 3) {
			final float ax = vertices[1].x - vertices[0].x, ay = vertices[1].y - vertices[0].y, az = vertices[1].z - vertices[0].z;
			final float bx = vertices[2].x - vertices[0].x, by = vertices[2].y - vertices[0].y, bz = vertices[2].z - vertices[0].z;
			nx = ay * bz - az * by;
			ny = az * bx - ax * bz;
			nz = ax * by - ay * bx;
		} else {
			nx = ny = nz = 0;
		}

		final float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);

		if (length > 1.0E-6F) {
			final float scale = 0.5F / length;
			nx *= scale;
			ny *= scale;
			nz *= scale;
		} else {
			nx = ny = nz = 0;
		}

		final float saturation = (float) ColoredLightingConfig.saturation;

		for (int i = 0; i < count; i++) {
			final Vertex vertex = vertices[i];
			tints[i] = sample(storage,
					sectionOriginX + vertex.x + nx,
					sectionOriginY + vertex.y + ny,
					sectionOriginZ + vertex.z + nz,
					saturation);
		}
	}

	/// Trilinear blend of the colored light around a point, block centers being at `n + 0.5`.
	///
	/// Linear storage: the channels are summed as they are and the tint is applied at full strength (alpha 255).
	///
	/// Log-scale storage ([ColoredLightingConfig#desaturate]): each block adds its hue weighted by its light level, so
	/// dim fringes of a light barely affect the color next to a bright one, and the alpha carries the level so the
	/// shader can fade the tint where vanilla light is brighter.
	private static int sample(final ColoredLightStorage storage, final float x, final float y, final float z, final float saturation) {
		final boolean logScale = LightColor.logScale();
		final float fx = x - 0.5F, fy = y - 0.5F, fz = z - 0.5F;
		final int x0 = floor(fx), y0 = floor(fy), z0 = floor(fz);
		final float tx = fx - x0, ty = fy - y0, tz = fz - z0;

		float red = 0, green = 0, blue = 0, levelSum = 0, weightSum = 0;

		for (int corner = 0; corner < 8; corner++) {
			final int dx = corner & 1, dy = corner >> 1 & 1, dz = corner >> 2 & 1;
			final float weight = (dx == 0 ? 1 - tx : tx) * (dy == 0 ? 1 - ty : ty) * (dz == 0 ? 1 - tz : tz);

			if (weight <= 0)
				continue;

			final int light = storage.get(x0 + dx, y0 + dy, z0 + dz);

			if (light == 0)
				continue;

			weightSum += weight;

			if (!logScale) {
				red += LightColor.red(light) * weight;
				green += LightColor.green(light) * weight;
				blue += LightColor.blue(light) * weight;
				continue;
			}

			final int level = LightColor.level(light);
			final float levelWeight = weight * level;

			red += LightColor.relativeIntensity(LightColor.red(light), level) * levelWeight;
			green += LightColor.relativeIntensity(LightColor.green(light), level) * levelWeight;
			blue += LightColor.relativeIntensity(LightColor.blue(light), level) * levelWeight;
			levelSum += levelWeight;
		}

		if (weightSum <= 0)
			return NO_TINT;

		final float max = Math.max(red, Math.max(green, blue));

		if (max <= 0)
			return NO_TINT;

		// Hue only, then pulled towards white by the saturation setting (1 = the hue itself)
		final float r = 1 - (1 - red / max) * saturation;
		final float g = 1 - (1 - green / max) * saturation;
		final float b = 1 - (1 - blue / max) * saturation;

		// Level of the colored light here, 1-15, as 17-255 (0 stays "no tint"); 15 applies the tint in full
		final int level = logScale ? Math.max(1, Math.min(15, Math.round(levelSum / weightSum))) : 15;

		return level * 17 << 24 | toByte(b) << 16 | toByte(g) << 8 | toByte(r);
	}

	private static int toByte(final float value) {
		final int scaled = Math.round(value * 255);
		return scaled < 0 ? 0 : Math.min(scaled, 255);
	}

	private static int floor(final float value) {
		final int truncated = (int) value;
		return value < truncated ? truncated - 1 : truncated;
	}
}
