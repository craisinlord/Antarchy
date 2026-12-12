package com.craisinlord.antarchy.content.client.ground;

import com.craisinlord.antarchy.Antarchy;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import java.lang.reflect.Method;
import java.nio.FloatBuffer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.system.MemoryStack;

final class GroundMarkProgram {
    private static final String VERTEX = """
            #version 150
            in vec3 Position;
            in vec2 UV0;
            uniform mat4 ModelViewMat;
            uniform mat4 ProjMat;
            out vec2 ground;
            void main() {
                gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
                ground = UV0;
            }
            """;

    private static final String FRAGMENT = """
            #version 150
            uniform int Shape;
            uniform vec2 Center;
            uniform vec4 Size;
            in vec2 ground;
            out vec4 fragColor;
            const vec3 PINK = vec3(0.84, 0.086, 0.376);
            const vec3 PALE = vec3(1.0, 0.745, 0.84);
            void main() {
                vec2 snapped = (floor(ground * 8.0) + 0.5) / 8.0;
                vec2 q = snapped - Center;
                float r = length(q);
                if (Shape == 4) {
                    if (r >= Size.x) discard;
                    fragColor = vec4(0.07, 0.04, 0.17, r < Size.x * 0.72 ? 0.8 : 0.5);
                    return;
                }
                if (Shape == 3) {
                    float h = (r - Size.x + 0.8) / 1.6;
                    if (h <= 0.0 || h >= 1.0) discard;
                    vec3 ring = Size.y > 0.5
                            ? (h > 0.86 || h < 0.28 ? vec3(0.184, 0.353, 0.063) : h > 0.5 ? vec3(0.941, 0.973, 0.659) : vec3(0.604, 0.82, 0.227))
                            : (h > 0.86 || h < 0.28 ? vec3(0.13, 0.30, 0.44) : h > 0.5 ? vec3(0.886, 1.0, 0.984) : vec3(0.376, 0.714, 0.749));
                    fragColor = vec4(ring, 1.0);
                    return;
                }
                if (Shape == 5) {
                    if (abs(r - Size.x * 0.95) >= max(0.14, Size.x * 0.06)) discard;
                    fragColor = vec4(1.0, 0.83, 0.37, 0.45 + 0.55 * Size.z);
                    return;
                }
                if (Shape == 6) {
                    float rim = Size.x - r;
                    if (rim <= 0.0) discard;
                    float alpha;
                    if (Size.y > 0.5) {
                        float ahead = q.x * sin(Size.w) + q.y * cos(Size.w);
                        float side = abs(q.x * cos(Size.w) - q.y * sin(Size.w));
                        alpha = ahead > 0.0 && side < 0.55 ? (side < 0.3 ? 1.0 : 0.6) : 0.08;
                    } else {
                        alpha = mod(atan(q.x, q.y) - Size.w, 6.2831853) < Size.z * 6.2831853 ? 0.34 : 0.10;
                    }
                    fragColor = vec4(0.80, 1.0, 0.96, rim < 0.18 ? 0.95 : alpha);
                    if (rim >= 0.18 && rim < 0.34) fragColor = vec4(0.10, 0.26, 0.36, 0.8);
                    return;
                }
                float edge;
                float filled;
                float stripe;
                if (Shape == 0 || Shape == 7) {
                    edge = Size.x - r;
                    filled = Size.x * Size.z - r;
                    stripe = step(fract((snapped.x + snapped.y) * 0.5), 0.42);
                } else if (Shape == 1) {
                    edge = min(r - Size.x, Size.y - r);
                    filled = Size.x + (Size.y - Size.x) * Size.z - r;
                    stripe = step(fract((snapped.x + snapped.y) * 0.5), 0.42);
                } else if (Shape == 9) {
                    float ahead = q.x * sin(Size.w) + q.y * cos(Size.w);
                    float side = abs(q.x * cos(Size.w) - q.y * sin(Size.w));
                    edge = min(Size.x - r, ahead * sin(Size.y) - side * cos(Size.y));
                    filled = Size.x * Size.z - r;
                    stripe = step(fract(r / 3.0 - Size.z * 3.0), 0.34);
                } else {
                    float sn = sin(Size.w);
                    float cs = cos(Size.w);
                    float along = q.x * sn + q.y * cs;
                    float across = abs(q.x * cs - q.y * sn);
                    edge = min(Size.x - across, min(along, Size.y - along));
                    filled = Size.y * Size.z - along;
                    stripe = step(fract((along + across) / 3.0 - Size.z * 3.0), 0.34);
                }
                if (edge <= 0.0) discard;
                if (edge >= 0.4 && (Shape == 7 || Shape == 8)) discard;
                vec4 color = vec4(PINK, filled > 0.0 ? mix(0.62, 0.82, stripe) : mix(0.3, 0.5, stripe));
                if (abs(filled) < 0.13) color = vec4(PALE, 1.0);
                if (edge < 0.4) color = vec4(PINK * 1.05, 1.0);
                if (edge < 0.2) color = vec4(PALE, 1.0);
                fragColor = color;
            }
            """;

    private static int program;
    private static boolean failed;
    private static int modelViewLocation;
    private static int projectionLocation;
    private static int shapeLocation;
    private static int centerLocation;
    private static int sizeLocation;
    @Nullable
    private static Method irisInstance;
    @Nullable
    private static Method irisShaderPackInUse;
    private static boolean irisChecked;

    private GroundMarkProgram() {
    }

    static boolean available() {
        if (failed || shaderPackActive()) {
            return false;
        }
        if (program != 0) {
            return true;
        }
        try {
            program = link();
            modelViewLocation = GL20.glGetUniformLocation(program, "ModelViewMat");
            projectionLocation = GL20.glGetUniformLocation(program, "ProjMat");
            shapeLocation = GL20.glGetUniformLocation(program, "Shape");
            centerLocation = GL20.glGetUniformLocation(program, "Center");
            sizeLocation = GL20.glGetUniformLocation(program, "Size");
            return true;
        } catch (RuntimeException exception) {
            Antarchy.LOGGER.error("Failed to set up the ground mark shader, using plain quads", exception);
            failed = true;
            return false;
        }
    }

    static void begin() {
        GlStateManager._glUseProgram(program);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            upload(modelViewLocation, RenderSystem.getModelViewMatrix(), stack);
            upload(projectionLocation, RenderSystem.getProjectionMatrix(), stack);
        }
    }

    static void shape(int shape, float centerX, float centerZ, float first, float second, float fill, float angle) {
        GL20.glUniform1i(shapeLocation, shape);
        GL20.glUniform2f(centerLocation, centerX, centerZ);
        GL20.glUniform4f(sizeLocation, first, second, fill, angle);
    }

    static void end() {
        GlStateManager._glUseProgram(0);
        ShaderInstance shader = RenderSystem.getShader();
        if (shader == null) {
            shader = GameRenderer.getPositionShader();
        }
        if (shader != null) {
            shader.clear();
        }
        BufferUploader.reset();
    }

    private static void upload(int location, Matrix4f matrix, MemoryStack stack) {
        FloatBuffer values = stack.mallocFloat(16);
        matrix.get(values);
        GL20.glUniformMatrix4fv(location, false, values);
    }

    private static int link() {
        int vertex = compile(GL20.GL_VERTEX_SHADER, VERTEX);
        int fragment = compile(GL20.GL_FRAGMENT_SHADER, FRAGMENT);
        int linked = GL20.glCreateProgram();
        GL20.glAttachShader(linked, vertex);
        GL20.glAttachShader(linked, fragment);
        GL20.glBindAttribLocation(linked, 0, "Position");
        GL20.glBindAttribLocation(linked, 1, "UV0");
        GL20.glLinkProgram(linked);
        GL20.glDeleteShader(vertex);
        GL20.glDeleteShader(fragment);
        if (GL20.glGetProgrami(linked, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            String log = GL20.glGetProgramInfoLog(linked);
            GL20.glDeleteProgram(linked);
            throw new IllegalStateException("Ground mark shader link failed: " + log);
        }
        return linked;
    }

    private static int compile(int type, String source) {
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            String log = GL20.glGetShaderInfoLog(shader);
            GL20.glDeleteShader(shader);
            throw new IllegalStateException("Ground mark shader compile failed: " + log);
        }
        return shader;
    }

    private static boolean shaderPackActive() {
        if (!irisChecked) {
            irisChecked = true;
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                irisInstance = api.getMethod("getInstance");
                irisShaderPackInUse = api.getMethod("isShaderPackInUse");
            } catch (ReflectiveOperationException | LinkageError ignored) {
                irisInstance = null;
                irisShaderPackInUse = null;
            }
        }
        if (irisInstance == null || irisShaderPackInUse == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(irisShaderPackInUse.invoke(irisInstance.invoke(null)));
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return false;
        }
    }
}
