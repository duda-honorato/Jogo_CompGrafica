package entrada;

import static org.lwjgl.glfw.GLFW.*;

/**
 * Guarda quais teclas estão apertadas. A janela chama 'tecla(...)' quando
 * o GLFW avisa que algo mudou; o Jogo só lê os booleanos.
 */
public class Teclado {
	public boolean frente, tras, esquerda, direita, correr;
	private boolean enter = false;
	private int animacaoPedida = 0;   // 1..9 = tecla numérica apertada (0 = nenhuma)

	public void tecla(int key, int action) {
		if (action != GLFW_PRESS && action != GLFW_RELEASE) return;
		boolean apertado = (action == GLFW_PRESS);

		if (key == GLFW_KEY_W || key == GLFW_KEY_UP)    frente = apertado;
		if (key == GLFW_KEY_S || key == GLFW_KEY_DOWN)  tras = apertado;
		if (key == GLFW_KEY_A || key == GLFW_KEY_LEFT)  esquerda = apertado;
		if (key == GLFW_KEY_D || key == GLFW_KEY_RIGHT) direita = apertado;
		if (key == GLFW_KEY_LEFT_SHIFT || key == GLFW_KEY_RIGHT_SHIFT) correr = apertado;
		if ((key == GLFW_KEY_ENTER || key == GLFW_KEY_KP_ENTER) && apertado) enter = true;
		if (apertado && key >= GLFW_KEY_1 && key <= GLFW_KEY_9) animacaoPedida = key - GLFW_KEY_0;
	}

	/** true UMA vez por aperto de ENTER (depois de lido, volta a false). */
	public boolean apertouEnter() {
		boolean e = enter;
		enter = false;
		return e;
	}

	/** Número (1..9) apertado desde a última leitura, ou 0. Depois de lido, volta a 0. */
	public int pegaAnimacaoPedida() {
		int a = animacaoPedida;
		animacaoPedida = 0;
		return a;
	}

	/** usado pelo próprio jogo/testes para simular o ENTER */
	public void simulaEnter() {
		enter = true;
	}
}