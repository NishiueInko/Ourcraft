package com.voxelgame.engine;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.Map;

import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.system.MemoryStack.stackPush;

public class ShaderProgram implements Cleanable {

    private final int programId;
    private final Map<String, Integer> uniformLocations = new HashMap<>();

    private static final String VERTEX_SHADER_SOURCE = """
            #version 330 core
            layout (location = 0) in vec3 aPos;
            layout (location = 1) in vec2 aTexCoord;
            layout (location = 2) in float aShade;

            out vec2 vTexCoord;
            out float vShade;
            out float vFogDist;

            uniform mat4 uModel;
            uniform mat4 uView;
            uniform mat4 uProjection;

            void main() {
                vec4 worldPos = uModel * vec4(aPos, 1.0);
                vec4 viewPos = uView * worldPos;

                gl_Position = uProjection * viewPos;

                vTexCoord = aTexCoord;
                vShade = aShade;
                // Khoảng cách Euclid từ mắt Camera (gốc tọa độ trong View Space) tới điểm hiện tại
                vFogDist = length(viewPos.xyz);
            }
            """;

    private static final String FRAGMENT_SHADER_SOURCE = """
            #version 330 core
            in vec2 vTexCoord;
            in float vShade;
            in float vFogDist;

            out vec4 FragColor;

            uniform sampler2D uTexture;
            uniform int uUseTexture;
            uniform int uUseFog;
            uniform vec4 uTintColor;

            uniform vec3 uFogColor;
            uniform float uFogStart;
            uniform float uFogEnd;

            void main() {
                vec4 baseColor;
                if (uUseTexture == 1) {
                    baseColor = texture(uTexture, vTexCoord) * uTintColor;
                } else {
                    baseColor = uTintColor;
                }

                // Loại bỏ các điểm ảnh hoàn toàn trong suốt (Alpha Testing cơ bản)
                if (baseColor.a < 0.05) {
                    discard;
                }

                vec3 litColor = baseColor.rgb * vShade;

                vec3 finalRgb = litColor;
                if (uUseFog == 1) {
                    float denom = max(0.0001, uFogEnd - uFogStart);
                    float fogFactor = clamp((uFogEnd - vFogDist) / denom, 0.0, 1.0);
                    finalRgb = mix(uFogColor, litColor, fogFactor);
                }

                FragColor = vec4(finalRgb, baseColor.a);
            }
            """;

    public ShaderProgram() {
        programId = glCreateProgram();
        if (programId == 0) {
            throw new RuntimeException("Không thể khởi tạo chương trình OpenGL Shader!");
        }

        int vertexShaderId = compileShader(VERTEX_SHADER_SOURCE, GL_VERTEX_SHADER);
        int fragmentShaderId = compileShader(FRAGMENT_SHADER_SOURCE, GL_FRAGMENT_SHADER);

        glAttachShader(programId, vertexShaderId);
        glAttachShader(programId, fragmentShaderId);
        glLinkProgram(programId);

        if (glGetProgrami(programId, GL_LINK_STATUS) == GL_FALSE) {
            throw new RuntimeException("Lỗi khi liên kết Shader Program: " + glGetProgramInfoLog(programId, 1024));
        }

        glValidateProgram(programId);
        glDetachShader(programId, vertexShaderId);
        glDetachShader(programId, fragmentShaderId);
        glDeleteShader(vertexShaderId);
        glDeleteShader(fragmentShaderId);

        bind();
        setUniform1i("uTexture", 0);
        setUniform1i("uUseTexture", 1);
        setUniform1i("uUseFog", 1);
        setUniformVec4("uTintColor", 1.0f, 1.0f, 1.0f, 1.0f);
        unbind();
    }

    private int compileShader(String shaderCode, int shaderType) {
        int shaderId = glCreateShader(shaderType);
        if (shaderId == 0) {
            throw new RuntimeException("Lỗi khi tạo đối tượng Shader kiểu: " + shaderType);
        }

        glShaderSource(shaderId, shaderCode);
        glCompileShader(shaderId);

        if (glGetShaderi(shaderId, GL_COMPILE_STATUS) == GL_FALSE) {
            throw new RuntimeException("Lỗi biên dịch mã GLSL: " + glGetShaderInfoLog(shaderId, 1024));
        }

        return shaderId;
    }

    private int getUniformLocation(String uniformName) {
        return uniformLocations.computeIfAbsent(uniformName, name -> {
            int location = glGetUniformLocation(programId, name);
            if (location < 0) {
                System.err.println("Cảnh báo: Không tìm thấy biến Uniform '" + name + "' trong Shader.");
            }
            return location;
        });
    }

    public void setUniformMatrix4f(String name, Matrix4f matrix) {
        try (MemoryStack stack = stackPush()) {
            FloatBuffer fb = stack.mallocFloat(16);
            matrix.get(fb);
            glUniformMatrix4fv(getUniformLocation(name), false, fb);
        }
    }

    public void setUniformVec3(String name, Vector3f vec) {
        glUniform3f(getUniformLocation(name), vec.x, vec.y, vec.z);
    }

    public void setUniformVec4(String name, Vector4f vec) {
        glUniform4f(getUniformLocation(name), vec.x, vec.y, vec.z, vec.w);
    }

    public void setUniformVec4(String name, float r, float g, float b, float a) {
        glUniform4f(getUniformLocation(name), r, g, b, a);
    }

    public void setUniform1f(String name, float value) {
        glUniform1f(getUniformLocation(name), value);
    }

    public void setUniform1i(String name, int value) {
        glUniform1i(getUniformLocation(name), value);
    }

    public void enable3DWorldMode() {
        setUniform1i("uUseTexture", 1);
        setUniform1i("uUseFog", 1);
        setUniformVec4("uTintColor", 1.0f, 1.0f, 1.0f, 1.0f);
    }

    public void enable2DUIMode(Matrix4f orthoProjectionMatrix) {
        Matrix4f identity = new Matrix4f().identity();
        setUniformMatrix4f("uProjection", orthoProjectionMatrix);
        setUniformMatrix4f("uView", identity);
        setUniformMatrix4f("uModel", identity);
        setUniform1i("uUseFog", 0);
    }

    public void bind() {
        glUseProgram(programId);
    }

    public void unbind() {
        glUseProgram(0);
    }

    @Override
    public void cleanup() {
        unbind();
        if (programId != 0) {
            glDeleteProgram(programId);
        }
    }
}
