package render;

import static org.lwjgl.opengl.GL11.*;

import jogo.Jogo;
import modelo.Malha;
import shaders.Shader;

/**
 * Desenhado "por cima" da tela, sem câmera: a tela branca da transição.
 */
public class Hud {
	Shader shader;
	Malha quad;

	public Hud(Malha quad) {
		this.quad = quad;
		shader = new Shader("./shaders/hudVertex.txt", "./shaders/hudFragment.txt");
	}

	public void desenha(Jogo jogo) {
		if (jogo.flash <= 0.001f) return;

		glDisable(GL_DEPTH_TEST);
		glEnable(GL_BLEND);
		glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);   // transparência normal

		// um retângulo branco do tamanho da tela inteira
		shader.start();
		shader.setInt("temTextura", 0);
		shader.setVec3("corHud", 1, 1, 1);
		shader.setFloat("alpha", jogo.flash);
		shader.setVec2("centro", 0, 0);
		shader.setVec2("tamanho", 2, 2);
		quad.desenha();
		shader.stop();

		glDisable(GL_BLEND);
		glEnable(GL_DEPTH_TEST);
	}
}