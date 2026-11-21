package com.voxelgame.engine;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;

public class ShaderProgram implements Disposable {

    private final com.badlogic.gdx.graphics.glutils.ShaderProgram gdxShader;
    private final Matrix4 identityMatrix = new Matrix4();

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
        // Tắt chuỗi tiền tố mặc định của libGDX để giữ nguyên #version 330 core ở dòng 1
        com.badlogic.gdx.graphics.glutils.ShaderProgram.prependVertexCode = "";
        com.badlogic.gdx.graphics.glutils.ShaderProgram.prependFragmentCode = "";

        gdxShader = new com.badlogic.gdx.graphics.glutils.ShaderProgram(
                VERTEX_SHADER_SOURCE,
                FRAGMENT_SHADER_SOURCE
        );

        if (!gdxShader.isCompiled()) {
            throw new RuntimeException("Lỗi biên dịch GLSL Shader:\n" + gdxShader.getLog());
        }

        bind();
        setUniform1i("uTexture", 0);
        setUniform1i("uUseTexture", 1);
        setUniform1i("uUseFog", 1);
        setUniformVec4("uTintColor", 1.0f, 1.0f, 1.0f, 1.0f);
        unbind();
    }

    public void setUniformMatrix4f(String name, Matrix4 matrix) {
        gdxShader.setUniformMatrix(name, matrix);
    }

    public void setUniformVec3(String name, Vector3 vec) {
        gdxShader.setUniformf(name, vec);
    }

    public void setUniformVec3(String name, float x, float y, float z) {
        gdxShader.setUniformf(name, x, y, z);
    }

    public void setUniformVec4(String name, float r, float g, float b, float a) {
        gdxShader.setUniformf(name, r, g, b, a);
    }

    public void setUniform1f(String name, float value) {
        gdxShader.setUniformf(name, value);
    }

    public void setUniform1i(String name, int value) {
        gdxShader.setUniformi(name, value);
    }

    public void enable3DWorldMode() {
        setUniform1i("uUseTexture", 1);
        setUniform1i("uUseFog", 1);
        setUniformVec4("uTintColor", 1.0f, 1.0f, 1.0f, 1.0f);
    }

    public void enable2DUIMode(Matrix4 orthoProjectionMatrix) {
        setUniformMatrix4f("uProjection", orthoProjectionMatrix);
        setUniformMatrix4f("uView", identityMatrix);
        setUniformMatrix4f("uModel", identityMatrix);
        setUniform1i("uUseFog", 0);
    }

    public void bind() {
        gdxShader.bind();
    }

    public void unbind() {
        Gdx.gl.glUseProgram(0);
    }

    public com.badlogic.gdx.graphics.glutils.ShaderProgram getGdxShader() {
        return gdxShader;
    }

    @Override
    public void dispose() {
        if (gdxShader != null) {
            gdxShader.dispose();
        }
    }
}
