package com.vinixy.vista.fabric.gl;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.preprocessor.GlslPreprocessor;
import com.mojang.blaze3d.shaders.CompiledShader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.CompiledShaderProgram;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.client.renderer.ShaderProgram;
import net.minecraft.client.renderer.ShaderProgramConfig;
import net.minecraft.resources.ResourceLocation;
import org.apache.commons.io.IOUtils;
import org.slf4j.LoggerFactory;

/**
 * A shader together with everything the graphics card has to know before it draws. The game has this since 1.21.5, and the
 * classes in this folder do the same with what there is before.
 */
public final class RenderPipeline {
    private final Builder how;
    private CompiledShaderProgram program;
    private boolean tried;

    /** What several of them have in common. game is a shader of the game's own, or null. */
    public record Snippet(ResourceLocation game, VertexFormat format, List<ShaderProgramConfig.Uniform> uniforms) {
    }

    private RenderPipeline(Builder how) {
        this.how = how;
    }

    public static Builder builder(Snippet... parts) {
        return new Builder(parts);
    }

    public ResourceLocation getLocation() {
        return how.location;
    }

    public VertexFormat format() {
        return how.format;
    }

    public VertexFormat.Mode mode() {
        return how.mode;
    }

    public boolean depthWrite() {
        return how.depthWrite;
    }

    public boolean cull() {
        return how.cull;
    }

    /** For things the game draws itself. */
    public ShaderProgram game() {
        return new ShaderProgram(how.game, how.format, ShaderDefines.EMPTY);
    }

    public void blend() {
        if (how.blend == null) {
            GlStateManager._disableBlend();
        } else {
            GlStateManager._enableBlend();
            GlStateManager._blendFuncSeparate(how.blend.from().value, how.blend.into().value, how.blend.fromAlpha().value,
                    how.blend.intoAlpha().value);
        }
    }

    void prepare() {
        blend();
        if (how.depth == DepthTestFunction.NO_DEPTH_TEST) {
            GlStateManager._disableDepthTest();
        } else {
            GlStateManager._enableDepthTest();
            GlStateManager._depthFunc(515);
        }
        GlStateManager._depthMask(how.depthWrite);
        if (how.cull) {
            GlStateManager._enableCull();
        } else {
            GlStateManager._disableCull();
        }
    }

    public boolean isValid() {
        return program() != null;
    }

    CompiledShaderProgram program() {
        if (!tried) {
            tried = true;
            ShaderDefines defines = how.defines.build();
            try (CompiledShader corners = shader(how.vertex, CompiledShader.Type.VERTEX, defines);
                    CompiledShader colors = shader(how.fragment, CompiledShader.Type.FRAGMENT, defines)) {
                program = CompiledShaderProgram.link(corners, colors, how.format);
                program.setupUniforms(how.uniforms, how.samplers);
            } catch (IOException | ShaderManager.CompilationException e) {
                LoggerFactory.getLogger("Vista").error("Could not make the shader {}", how.location, e);
            }
        }
        return program;
    }

    private static CompiledShader shader(ResourceLocation id, CompiledShader.Type type, ShaderDefines defines)
            throws IOException, ShaderManager.CompilationException {
        Set<String> known = new HashSet<>();
        String text = String.join("", new GlslPreprocessor() {
            @Override
            public String applyImport(boolean near, String name) {
                try {
                    return known.add(name) ? read(ResourceLocation.parse(name).withPrefix("shaders/include/")) : null;
                } catch (IOException e) {
                    return "#error " + e.getMessage();
                }
            }
        }.process(read(type.idConverter().idToFile(id))));
        return CompiledShader.compile(id, type, GlslPreprocessor.injectDefines(text, defines));
    }

    private static String read(ResourceLocation file) throws IOException {
        try (Reader reader = Minecraft.getInstance().getResourceManager().openAsReader(file)) {
            return IOUtils.toString(reader);
        }
    }

    public static final class Builder {
        private final List<ShaderProgramConfig.Uniform> uniforms = new ArrayList<>();
        private final List<ShaderProgramConfig.Sampler> samplers = new ArrayList<>();
        private final ShaderDefines.Builder defines = ShaderDefines.builder();
        private ResourceLocation game;
        private ResourceLocation location;
        private ResourceLocation vertex;
        private ResourceLocation fragment;
        private BlendFunction blend;
        private DepthTestFunction depth = DepthTestFunction.LEQUAL_DEPTH_TEST;
        private boolean depthWrite = true;
        private boolean cull = true;
        private VertexFormat format = DefaultVertexFormat.POSITION;
        private VertexFormat.Mode mode = VertexFormat.Mode.QUADS;

        private Builder(Snippet... parts) {
            for (Snippet part : parts) {
                game = part.game;
                format = part.format;
                uniforms.addAll(part.uniforms);
            }
        }

        public Builder withLocation(ResourceLocation id) {
            location = id;
            return this;
        }

        public Builder withVertexShader(ResourceLocation id) {
            vertex = id;
            return this;
        }

        public Builder withFragmentShader(ResourceLocation id) {
            fragment = id;
            return this;
        }

        public Builder withVertexShader(String name) {
            return withVertexShader(ResourceLocation.withDefaultNamespace(name));
        }

        public Builder withFragmentShader(String name) {
            return withFragmentShader(ResourceLocation.withDefaultNamespace(name));
        }

        public Builder withShaderDefine(String name) {
            defines.define(name);
            return this;
        }

        public Builder withShaderDefine(String name, float value) {
            defines.define(name, value);
            return this;
        }

        public Builder withSampler(String name) {
            samplers.add(new ShaderProgramConfig.Sampler(name));
            return this;
        }

        public Builder withUniform(String name, UniformType type) {
            uniforms.add(new ShaderProgramConfig.Uniform(name, type.name, type.count, Collections.nCopies(type.count, 0F)));
            return this;
        }

        public Builder withBlend(BlendFunction how) {
            blend = how;
            return this;
        }

        public Builder withoutBlend() {
            blend = null;
            return this;
        }

        public Builder withDepthTestFunction(DepthTestFunction how) {
            depth = how;
            return this;
        }

        public Builder withDepthWrite(boolean on) {
            depthWrite = on;
            return this;
        }

        public Builder withCull(boolean on) {
            cull = on;
            return this;
        }

        public Builder withVertexFormat(VertexFormat points, VertexFormat.Mode shape) {
            format = points;
            mode = shape;
            return this;
        }

        public Snippet buildSnippet() {
            return new Snippet(game, format, List.copyOf(uniforms));
        }

        public RenderPipeline build() {
            return new RenderPipeline(this);
        }
    }
}
