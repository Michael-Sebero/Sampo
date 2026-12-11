package com.michaelsebero.sampo.client.light.render;

import com.michaelsebero.embeddiumlegacy.api.shader.ShaderModApi;
import com.michaelsebero.embeddiumlegacy.api.shader.TerrainProgramProvider;
import com.michaelsebero.sampo.SampoConstants;
import org.embeddedt.embeddium.impl.gl.attribute.GlVertexAttribute;
import org.embeddedt.embeddium.impl.gl.shader.GlProgram;
import org.embeddedt.embeddium.impl.gl.shader.GlShader;
import org.embeddedt.embeddium.impl.gl.shader.ShaderConstants;
import org.embeddedt.embeddium.impl.gl.shader.ShaderParser;
import org.embeddedt.embeddium.impl.gl.shader.ShaderType;
import org.embeddedt.embeddium.impl.render.chunk.ShaderChunkRenderer;
import org.embeddedt.embeddium.impl.render.chunk.shader.ChunkShaderBindingPoints;
import org.embeddedt.embeddium.impl.render.chunk.shader.ChunkShaderInterface;
import org.embeddedt.embeddium.impl.render.chunk.shader.ChunkShaderOptions;
import org.embeddedt.embeddium.impl.render.chunk.shader.DefaultChunkShaderInterface;
import org.embeddedt.embeddium.impl.render.chunk.terrain.TerrainRenderPass;
import org.embeddedt.embeddium.impl.render.chunk.vertex.format.ChunkVertexLayout;
import org.embeddedt.embeddium.impl.render.chunk.vertex.format.VertexFetchGenerator;
import org.embeddedt.embeddium.impl.render.chunk.vertex.format.VertexFetchMode;
import org.embeddedt.embeddium.impl.render.shader.ShaderLoader;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/// Draws terrain in [ColoredChunkVertexType] with Embeddium Legacy's own terrain program, changed in one place: the
/// lightmap color of each vertex is passed through `_sampo_light_color`, which tints the block-light part of it.
///
/// Embeddium Legacy's vertex shader is not copied into Sampo. It is loaded from Embeddium Legacy at runtime and
/// patched, so Sampo follows its shader as it changes. If the shader no longer contains what the patch looks for,
/// Sampo logs it once and draws with Embeddium Legacy's unpatched program, without color.
public final class ColoredTerrainPrograms implements TerrainProgramProvider {

	private static final String VERTEX_SHADER = "sodium:blocks/block_layer_opaque.vsh";
	private static final String FRAGMENT_SHADER = "sodium:blocks/block_layer_opaque.fsh";
	private static final String INCLUDE = "sampo:include/colored_light.glsl";

	private static final String LIGHTING_IMPORT = "#import <sodium:include/terrain_lighting.glsl>";
	private static final String LIGHT_CALL = "_light_color(_vert_tex_light_coord)";

	/// Programs compiled for the renderer currently in use. A new renderer means the old one was deleted together
	/// with the GL objects it knew about, but not ours, so they are deleted when the renderer changes.
	private @Nullable ShaderChunkRenderer owner;
	private final Map<ChunkShaderOptions, GlProgram<ChunkShaderInterface>> programs = new HashMap<>();

	private boolean patchFailed;

	@Override
	public @Nullable GlProgram<ChunkShaderInterface> getProgram(final ChunkShaderOptions options, final ShaderChunkRenderer renderer) {
		final TerrainRenderPass pass = options.pass();

		if (!(pass.vertexType() instanceof ColoredChunkVertexType) || patchFailed || ShaderModApi.isShaderPackActive())
			return null;

		if (renderer != owner) {
			deleteAll();
			owner = renderer;
		}

		if (programs.containsKey(options))
			return programs.get(options);

		GlProgram<ChunkShaderInterface> program = null;

		try {
			program = compile(options, renderer);
			SampoConstants.LOGGER.info("Compiled the colored-light terrain program for the {} pass", pass);
		} catch (final RuntimeException exception) {
			SampoConstants.LOGGER.error("Could not compile the colored-light terrain program, terrain will render without colored light", exception);
		}

		// A failed compile is remembered as null so it is not retried every frame; Embeddium Legacy's program is used
		programs.put(options, program);
		return program;
	}

	private void deleteAll() {
		for (final GlProgram<ChunkShaderInterface> program : programs.values())
			if (program != null)
				program.delete();

		programs.clear();
	}

	private @Nullable GlProgram<ChunkShaderInterface> compile(final ChunkShaderOptions options, final ShaderChunkRenderer renderer) {
		final String patched = patch(ShaderLoader.getShaderSource(VERTEX_SHADER));

		if (patched == null) {
			patchFailed = true;
			SampoConstants.LOGGER.warn("Embeddium Legacy's terrain shader no longer contains \"{}\" and \"{}\"; colored light is disabled. Please report this with your Embeddium Legacy version.", LIGHTING_IMPORT, LIGHT_CALL);
			return null;
		}

		final TerrainRenderPass pass = options.pass();
		final boolean legacyGlsl = ShaderLoader.useLegacyGlsl();
		final ShaderConstants constants = options.constants();
		final Map<String, String> generated = VertexFetchGenerator.sources(pass.vertexType(),
				pass.primitiveType().getVerticesPerPrimitive(), pass.vertexFetchMode(), legacyGlsl);
		final Function<String, String> sources = ShaderLoader.sourceProvider(generated);

		final List<GlShader> shaders = new ArrayList<>(2);

		try {
			shaders.add(new GlShader(ShaderType.VERTEX, "sampo:blocks/block_layer_opaque.vsh",
					ShaderLoader.downgradeIfNeeded(ShaderType.VERTEX, ShaderParser.parseShader(patched, sources, constants.with(ShaderType.VERTEX.stageDefine)))));
			shaders.add(ShaderLoader.loadShader(ShaderType.FRAGMENT, FRAGMENT_SHADER, constants, generated));

			final GlProgram.Builder builder = GlProgram.builder("sampo:colored_chunk_shader");
			shaders.forEach(builder::attachShader);

			if (pass.vertexFetchMode() == VertexFetchMode.ATTRIBUTES) {
				int index = 0;

				for (final GlVertexAttribute attribute : ChunkVertexLayout.requireAttributes(pass.vertexType().getLayout()).getAttributes())
					builder.bindAttribute(attribute.getName(), index++);
			}

			if (!legacyGlsl)
				builder.bindFragmentData("fragColor", ChunkShaderBindingPoints.FRAG_COLOR);

			return builder.link(context -> new DefaultChunkShaderInterface(context, options, renderer.getEnvironment()));
		} finally {
			shaders.forEach(GlShader::delete);
		}
	}

	/// @return the vertex shader with Sampo's include added and the light lookup replaced, or null if either anchor
	/// is missing
	static @Nullable String patch(final String source) {
		if (!source.contains(LIGHTING_IMPORT) || !source.contains(LIGHT_CALL))
			return null;

		return source
				.replace(LIGHTING_IMPORT, LIGHTING_IMPORT + "\n#import <" + INCLUDE + ">")
				.replace(LIGHT_CALL, "_sampo_light_color(_vert_tex_light_coord)");
	}
}
