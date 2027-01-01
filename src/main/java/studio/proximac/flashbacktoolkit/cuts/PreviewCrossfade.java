package studio.proximac.flashbacktoolkit.cuts;

import com.mojang.blaze3d.opengl.GlDevice;
import com.mojang.blaze3d.opengl.GlTexture;
import com.mojang.blaze3d.systems.RenderSystem;
import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.state.EditorStateManager;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryStack;
import studio.proximac.flashbacktoolkit.ToolkitClient;

import java.nio.IntBuffer;
import java.util.List;

import static org.lwjgl.opengl.GL32C.*;
import static org.lwjgl.opengl.GL33C.GL_SAMPLER_BINDING;
import static org.lwjgl.opengl.GL33C.glBindSampler;

/** Render-thread preview of the same outgoing-frame dissolve used by export. */
public final class PreviewCrossfade {
    private static int previousTexture, outgoingTexture, program, vao, width, height;
    private static double previousTick = Double.NaN;
    private static long fadeStart;
    private static int fadeMillis;
    private static Object scene;
    private static boolean failed;

    private PreviewCrossfade() {}

    public static void render() {
        var replay = Flashback.getReplayServer();
        var state = EditorStateManager.getCurrent();
        if (replay == null || state == null) {
            if (program != 0) close();
            return;
        }
        if (failed || replay.replayPaused || Flashback.isExporting() || !CutEditor.previewEnabled()) {
            resetHistory();
            return;
        }
        List<CutRange> cuts;
        Object currentScene;
        long stamp = state.acquireRead();
        try {
            var s = state.getCurrentScene(stamp);
            currentScene = s;
            cuts = ((CutSceneAccess) s).toolkit$getCuts();
        } finally {
            state.release(stamp);
        }
        if (cuts.stream().noneMatch(c -> c.mode() == CutMode.CROSSFADE)) {
            if (program != 0) close();
            resetHistory();
            return;
        }
        var device = RenderSystem.getDevice();
        var target = Minecraft.getInstance().getMainRenderTarget();
        if (!(device instanceof GlDevice gl) || !(target.getColorTexture() instanceof GlTexture color)) return;
        try {
            int w = target.width, h = target.height;
            if (w <= 0 || h <= 0) return;
            if (program == 0) initialize();
            if (width != w || height != h) {
                resize(w, h);
                resetHistory();
            }
            if (scene != currentScene) {
                resetHistory();
                scene = currentScene;
            }
            double tick = replay.getReplayTick();
            if (Double.isFinite(previousTick) && tick > previousTick) {
                for (var cut : cuts) {
                    if (previousTick < cut.end() && tick >= cut.end()) {
                        fadeMillis = cut.mode() == CutMode.CROSSFADE ? cut.fadeMillis() : 0;
                        if (fadeMillis > 0) {
                            int swap = outgoingTexture;
                            outgoingTexture = previousTexture;
                            previousTexture = swap;
                            fadeStart = System.nanoTime();
                        }
                    }
                    if (cut.end() > tick) break;
                }
            } else if (Double.isFinite(previousTick) && tick < previousTick) {
                fadeMillis = 0;
            }
            previousTick = tick;
            int fbo = color.getFbo(gl.directStateAccess(), target.getDepthTexture());
            capture(fbo, w, h);
            if (fadeMillis > 0) {
                double progress = (System.nanoTime() - fadeStart) / (fadeMillis * 1_000_000.0);
                if (progress < 1) overlay(fbo, w, h, (float) Math.max(0, 1 - progress));
                else fadeMillis = 0;
            }
        } catch (RuntimeException | LinkageError e) {
            failed = true;
            ToolkitClient.LOGGER.warn("Crossfade preview unavailable; export crossfades remain enabled", e);
            resetHistory();
        }
    }

    private static void resetHistory() {
        previousTick = Double.NaN;
        fadeMillis = 0;
        scene = null;
    }

    private static void initialize() {
        int vertex = shader(GL_VERTEX_SHADER, """
                #version 150
                out vec2 uv;
                void main() {
                    vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
                    uv = p;
                    gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
                }
                """);
        int fragment = shader(GL_FRAGMENT_SHADER, """
                #version 150
                uniform sampler2D frame;
                uniform float opacity;
                in vec2 uv;
                out vec4 result;
                void main() { result = vec4(texture(frame, uv).rgb, opacity); }
                """);
        int p = glCreateProgram();
        glAttachShader(p, vertex);
        glAttachShader(p, fragment);
        glBindFragDataLocation(p, 0, "result");
        glLinkProgram(p);
        glDeleteShader(vertex);
        glDeleteShader(fragment);
        if (glGetProgrami(p, GL_LINK_STATUS) == GL_FALSE) {
            String error = glGetProgramInfoLog(p);
            glDeleteProgram(p);
            throw new IllegalStateException(error);
        }
        program = p;
        vao = glGenVertexArrays();
        previousTexture = glGenTextures();
        outgoingTexture = glGenTextures();
    }

    private static int shader(int type, String source) {
        int shader = glCreateShader(type);
        glShaderSource(shader, source);
        glCompileShader(shader);
        if (glGetShaderi(shader, GL_COMPILE_STATUS) == GL_FALSE) {
            String error = glGetShaderInfoLog(shader);
            glDeleteShader(shader);
            throw new IllegalStateException(error);
        }
        return shader;
    }

    private static void resize(int w, int h) {
        int binding = glGetInteger(GL_TEXTURE_BINDING_2D);
        try {
            for (int texture : new int[]{previousTexture, outgoingTexture}) {
                glBindTexture(GL_TEXTURE_2D, texture);
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
                glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, 0L);
            }
            width = w;
            height = h;
        } finally {
            glBindTexture(GL_TEXTURE_2D, binding);
        }
    }

    private static void capture(int fbo, int w, int h) {
        int read = glGetInteger(GL_READ_FRAMEBUFFER_BINDING);
        int binding = glGetInteger(GL_TEXTURE_BINDING_2D);
        try {
            glBindFramebuffer(GL_READ_FRAMEBUFFER, fbo);
            glBindTexture(GL_TEXTURE_2D, previousTexture);
            glCopyTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, 0, 0, w, h);
        } finally {
            glBindTexture(GL_TEXTURE_2D, binding);
            glBindFramebuffer(GL_READ_FRAMEBUFFER, read);
        }
    }

    private static void overlay(int fbo, int w, int h, float opacity) {
        int draw = glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING);
        int oldProgram = glGetInteger(GL_CURRENT_PROGRAM), oldVao = glGetInteger(GL_VERTEX_ARRAY_BINDING);
        int active = glGetInteger(GL_ACTIVE_TEXTURE);
        glActiveTexture(GL_TEXTURE0);
        int texture = glGetInteger(GL_TEXTURE_BINDING_2D), sampler = glGetInteger(GL_SAMPLER_BINDING);
        boolean blend = glIsEnabled(GL_BLEND), depth = glIsEnabled(GL_DEPTH_TEST);
        boolean cull = glIsEnabled(GL_CULL_FACE), scissor = glIsEnabled(GL_SCISSOR_TEST);
        int srcRgb = glGetInteger(GL_BLEND_SRC_RGB), dstRgb = glGetInteger(GL_BLEND_DST_RGB);
        int srcA = glGetInteger(GL_BLEND_SRC_ALPHA), dstA = glGetInteger(GL_BLEND_DST_ALPHA);
        int eqRgb = glGetInteger(GL_BLEND_EQUATION_RGB), eqA = glGetInteger(GL_BLEND_EQUATION_ALPHA);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer viewport = stack.mallocInt(4);
            glGetIntegerv(GL_VIEWPORT, viewport);
            try {
                glBindFramebuffer(GL_DRAW_FRAMEBUFFER, fbo);
                glViewport(0, 0, w, h);
                glDisable(GL_DEPTH_TEST);
                glDisable(GL_CULL_FACE);
                glDisable(GL_SCISSOR_TEST);
                glEnable(GL_BLEND);
                glBlendEquationSeparate(GL_FUNC_ADD, GL_FUNC_ADD);
                glBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
                glUseProgram(program);
                glUniform1i(glGetUniformLocation(program, "frame"), 0);
                glUniform1f(glGetUniformLocation(program, "opacity"), opacity);
                glBindVertexArray(vao);
                glBindSampler(0, 0);
                glBindTexture(GL_TEXTURE_2D, outgoingTexture);
                glDrawArrays(GL_TRIANGLES, 0, 3);
            } finally {
                glBindTexture(GL_TEXTURE_2D, texture);
                glBindSampler(0, sampler);
                glActiveTexture(active);
                glBindVertexArray(oldVao);
                glUseProgram(oldProgram);
                glBlendFuncSeparate(srcRgb, dstRgb, srcA, dstA);
                glBlendEquationSeparate(eqRgb, eqA);
                if (!blend) glDisable(GL_BLEND);
                if (depth) glEnable(GL_DEPTH_TEST);
                if (cull) glEnable(GL_CULL_FACE);
                if (scissor) glEnable(GL_SCISSOR_TEST);
                glViewport(viewport.get(0), viewport.get(1), viewport.get(2), viewport.get(3));
                glBindFramebuffer(GL_DRAW_FRAMEBUFFER, draw);
            }
        }
    }

    public static void close() {
        resetHistory();
        if (program != 0) glDeleteProgram(program);
        if (vao != 0) glDeleteVertexArrays(vao);
        if (previousTexture != 0) glDeleteTextures(previousTexture);
        if (outgoingTexture != 0) glDeleteTextures(outgoingTexture);
        program = vao = previousTexture = outgoingTexture = width = height = 0;
    }
}
