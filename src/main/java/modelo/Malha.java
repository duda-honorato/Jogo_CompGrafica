package modelo;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

import java.nio.FloatBuffer;

import org.lwjgl.BufferUtils;

/**
 * Uma malha de triângulos na GPU (VAO + VBO).
 *
 * Cada vértice tem 11 floats, "intercalados" no mesmo VBO:
 *   posição(3) | cor(3) | normal(3) | uv(2)
 *     attr 0      attr 1    attr 2    attr 3
 *
 * No triângulo do portal o atributo "cor" guarda a coordenada baricêntrica
 * (1,0,0) (0,1,0) (0,0,1) — o fragment shader usa isso para saber o quão
 * perto da borda o pixel está.
 */
public class Malha {
	public static final int FLOATS_POR_VERTICE = 11;

	int vao;
	int vbo;
	public int numVertices;

	public Malha(float[] dados) {
		numVertices = dados.length / FLOATS_POR_VERTICE;

		FloatBuffer buffer = BufferUtils.createFloatBuffer(dados.length);
		buffer.put(dados);
		buffer.flip();

		vao = glGenVertexArrays();
		glBindVertexArray(vao);

		vbo = glGenBuffers();
		glBindBuffer(GL_ARRAY_BUFFER, vbo);
		glBufferData(GL_ARRAY_BUFFER, buffer, GL_STATIC_DRAW);

		int stride = FLOATS_POR_VERTICE * 4; // bytes por vértice
		glEnableVertexAttribArray(0);
		glVertexAttribPointer(0, 3, GL_FLOAT, false, stride, 0);
		glEnableVertexAttribArray(1);
		glVertexAttribPointer(1, 3, GL_FLOAT, false, stride, 3 * 4);
		glEnableVertexAttribArray(2);
		glVertexAttribPointer(2, 3, GL_FLOAT, false, stride, 6 * 4);
		glEnableVertexAttribArray(3);
		glVertexAttribPointer(3, 2, GL_FLOAT, false, stride, 9 * 4);

		glBindBuffer(GL_ARRAY_BUFFER, 0);
		glBindVertexArray(0);
	}

	public void desenha() {
		desenhaParte(0, numVertices);
	}

	public void desenhaParte(int primeiro, int quantidade) {
		glBindVertexArray(vao);
		glDrawArrays(GL_TRIANGLES, primeiro, quantidade);
		glBindVertexArray(0);
	}

	// --------------------------------------------------------------
	// Malhas simples usadas no jogo
	// --------------------------------------------------------------

	/** Chão: um quadrado grande no plano XZ (y = 0), normal para cima. */
	public static Malha criaChao(float tamanho) {
		float t = tamanho / 2;
		float[] d = {
			// x   y   z      cor        normal     uv
			-t, 0, -t,   1, 1, 1,   0, 1, 0,   0, 0,
			-t, 0,  t,   1, 1, 1,   0, 1, 0,   0, 1,
			 t, 0,  t,   1, 1, 1,   0, 1, 0,   1, 1,

			 t, 0,  t,   1, 1, 1,   0, 1, 0,   1, 1,
			 t, 0, -t,   1, 1, 1,   0, 1, 0,   1, 0,
			-t, 0, -t,   1, 1, 1,   0, 1, 0,   0, 0,
		};
		return new Malha(d);
	}

	/** Quadrado de -0.5 a 0.5 no plano XY (usado nos billboards e no HUD). */
	public static Malha criaQuad() {
		float[] d = {
			-0.5f, -0.5f, 0,   1, 1, 1,   0, 0, 1,   0, 1,
			 0.5f, -0.5f, 0,   1, 1, 1,   0, 0, 1,   1, 1,
			 0.5f,  0.5f, 0,   1, 1, 1,   0, 0, 1,   1, 0,

			 0.5f,  0.5f, 0,   1, 1, 1,   0, 0, 1,   1, 0,
			-0.5f,  0.5f, 0,   1, 1, 1,   0, 0, 1,   0, 0,
			-0.5f, -0.5f, 0,   1, 1, 1,   0, 0, 1,   0, 1,
		};
		return new Malha(d);
	}

	/**
	 * Triângulo equilátero em pé (plano XY), base em y = 0 e altura 1.
	 * O atributo "cor" leva a coordenada baricêntrica de cada vértice.
	 */
	public static Malha criaTriangulo() {
		float lado = (float) (2.0 / Math.sqrt(3.0)); // lado de um equilátero de altura 1
		float m = lado / 2;
		float[] d = {
			-m, 0, 0,   1, 0, 0,   0, 0, 1,   0, 1,
			 m, 0, 0,   0, 1, 0,   0, 0, 1,   1, 1,
			 0, 1, 0,   0, 0, 1,   0, 0, 1,   0.5f, 0,
		};
		return new Malha(d);
	}
}
