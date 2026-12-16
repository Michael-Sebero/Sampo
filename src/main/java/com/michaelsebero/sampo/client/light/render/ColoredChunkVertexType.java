package com.michaelsebero.sampo.client.light.render;

import org.embeddedt.embeddium.impl.gl.attribute.GlVertexAttributeFormat;
import org.embeddedt.embeddium.impl.gl.attribute.GlVertexFormat;
import org.embeddedt.embeddium.impl.render.chunk.vertex.format.ChunkVertexEncoder;
import org.embeddedt.embeddium.impl.render.chunk.vertex.format.ChunkVertexLayout;
import org.embeddedt.embeddium.impl.render.chunk.vertex.format.ChunkVertexType;

import java.util.Map;

/// One of Embeddium Legacy's terrain vertex formats with four bytes appended: the hue of the block light reaching
/// the vertex (`a_SampoLightTint`, RGB, with alpha the colored light's level times 17, 0 meaning "no colored light
/// here, render as vanilla").
///
/// Everything else is delegated to the wrapped format, including its shader library, so the vertex shader decodes
/// the vertex exactly as Embeddium Legacy would and only reads the extra attribute on top.
public final class ColoredChunkVertexType implements ChunkVertexType {

	public static final String TINT_ATTRIBUTE = "a_SampoLightTint";
	public static final String DEFINE = "SAMPO_COLORED_LIGHT";

	private static final int TINT_BYTES = 4;

	private final ChunkVertexType base;
	private final ChunkVertexLayout layout;
	private final int baseStride;

	public ColoredChunkVertexType(final ChunkVertexType base) {
		this.base = base;

		final GlVertexFormat baseFormat = ChunkVertexLayout.requireAttributes(base.getLayout());

		this.baseStride = baseFormat.getStride();
		this.layout = ChunkVertexLayout.of(GlVertexFormat.builder(baseStride + TINT_BYTES)
				.addAllElements(baseFormat)
				.addElement(TINT_ATTRIBUTE, baseStride, GlVertexAttributeFormat.UNSIGNED_BYTE, 4, true, false)
				.build());
	}

	/// Only formats that store one vertex after another can be extended by appending to each vertex.
	public static boolean canWrap(final ChunkVertexType base) {
		return base.getLayout().supportsAttributeFetch() && !(base instanceof ColoredChunkVertexType);
	}

	public ChunkVertexType base() {
		return base;
	}

	int baseStride() {
		return baseStride;
	}

	int stride() {
		return baseStride + TINT_BYTES;
	}

	@Override
	public ChunkVertexLayout getLayout() {
		return layout;
	}

	@Override
	public String getShaderLibrary() {
		return base.getShaderLibrary();
	}

	@Override
	public ChunkVertexEncoder createEncoder() {
		return new ColoredChunkVertexEncoder(this, base.createEncoder());
	}

	@Override
	public Map<String, String> getDefines() {
		final Map<String, String> defines = ChunkVertexType.super.getDefines();
		defines.putAll(base.getDefines());
		defines.put(DEFINE, "1");
		return defines;
	}

	@Override
	public boolean usesBlockContext() {
		return true;
	}

	@Override
	public String toString() {
		return "Sampo colored light(" + base + ")";
	}
}
