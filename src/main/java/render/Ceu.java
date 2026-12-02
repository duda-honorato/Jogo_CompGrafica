package render;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL13.*;
import static org.lwjgl.opengl.GL14.GL_MIRRORED_REPEAT;

import modelo.Malha;
import shaders.Shader;
import util.Mat4;
import util.TextureLoader;

/**
 * O céu do mundo novo (imagem res/ceu/ceu.png).
 *
 * Não é um objeto 3D: é um retângulo na tela inteira. Para cada pixel o
 * shader calcula para onde a câmera está olhando (direção no mundo) e
 * transforma essa direção numa coordenada da imagem. Assim, quando a câmera
 * gira, o céu gira junto, como se estivesse infinitamente longe.
 */
public class Ceu {
	Shader shader;
	Malha quad;
	int textura;

	public Ceu(Malha quad) {
		this.quad = quad;
		shader = new Shader("./shaders/ceuVertex.txt", "./shaders/ceuFragment.txt");
		textura = TextureLoader.loadTexture_from_image("./res/ceu/ceu.png", false);

		// repete a imagem espelhada na horizontal: a volta de 360° não tem emenda
		glBindTexture(GL_TEXTURE_2D, textura);
		glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_MIRRORED_REPEAT);
	}

	public void desenha(Mat4 view, float aspect) {
		glDisable(GL_DEPTH_TEST);   // o céu fica atrás de tudo
		glDepthMask(false);

		shader.start();
		// as linhas da parte 3x3 da view são os eixos da câmera no mundo
		float[] m = view.m;
		shader.setVec3("direita", m[0], m[4], m[8]);
		shader.setVec3("cima",    m[1], m[5], m[9]);
		shader.setVec3("frente", -m[2], -m[6], -m[10]);
		float t = (float) Math.tan(Math.toRadians(Camera.FOV) / 2);
		shader.setFloat("tanX", t * aspect);
		shader.setFloat("tanY", t);
		shader.setVec3("corNevoa", 0.40f, 0.39f, 0.37f);   // igual à névoa do Iluminacao
		shader.setInt("tex", 0);
		glActiveTexture(GL_TEXTURE0);
		glBindTexture(GL_TEXTURE_2D, textura);
		quad.desenha();
		shader.stop();

		glDepthMask(true);
		glEnable(GL_DEPTH_TEST);
	}
}
