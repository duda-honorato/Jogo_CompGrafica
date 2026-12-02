package janela;

import static org.lwjgl.glfw.Callbacks.glfwFreeCallbacks;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.glViewport;
import static org.lwjgl.system.MemoryUtil.NULL;

import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.glfw.GLFWVidMode;
import org.lwjgl.opengl.GL;

import entrada.Teclado;

/**
 * Cria a janela GLFW e o contexto OpenGL (mesmo código de init() das aulas).
 */
public class Janela {
	public long id;
	public int largura, altura;

	public Janela(int largura, int altura, String titulo, Teclado teclado) {
		this.largura = largura;
		this.altura = altura;

		GLFWErrorCallback.createPrint(System.err).set();
		if (!glfwInit()) throw new IllegalStateException("Nao iniciou o GLFW");

		glfwDefaultWindowHints();
		glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
		glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE);
		glfwWindowHint(GLFW_SAMPLES, 4); // antialiasing

		id = glfwCreateWindow(largura, altura, titulo, NULL, NULL);
		if (id == NULL) throw new RuntimeException("Nao criou a janela");

		glfwSetKeyCallback(id, (w, key, scancode, action, mods) -> {
			if (key == GLFW_KEY_ESCAPE && action == GLFW_RELEASE) glfwSetWindowShouldClose(id, true);
			teclado.tecla(key, action);
		});
		glfwSetFramebufferSizeCallback(id, (w, lw, lh) -> {
			this.largura = Math.max(1, lw);
			this.altura = Math.max(1, lh);
			glViewport(0, 0, this.largura, this.altura);
		});

		GLFWVidMode vid = glfwGetVideoMode(glfwGetPrimaryMonitor());
		if (vid != null) glfwSetWindowPos(id, (vid.width() - largura) / 2, (vid.height() - altura) / 2);

		glfwMakeContextCurrent(id);
		glfwSwapInterval(1);   // v-sync
		glfwShowWindow(id);
		GL.createCapabilities();

		int[] w = new int[1], h = new int[1];
		glfwGetFramebufferSize(id, w, h);
		this.largura = w[0];
		this.altura = h[0];
		glViewport(0, 0, this.largura, this.altura);
	}

	public boolean deveFechar() {
		return glfwWindowShouldClose(id);
	}

	public void trocaBuffers() {
		glfwSwapBuffers(id);
		glfwPollEvents();
	}

	public void destroi() {
		glfwFreeCallbacks(id);
		glfwDestroyWindow(id);
		glfwTerminate();
		glfwSetErrorCallback(null).free();
	}
}
