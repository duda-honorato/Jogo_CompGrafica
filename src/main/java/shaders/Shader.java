package shaders;

import static org.lwjgl.opengl.GL20.*;

import java.util.HashMap;

import util.Mat4;

/**
 * Usa o ShaderProgram da aula (lê os .txt, compila e linka) e acrescenta
 * funções curtas para mandar uniforms.
 *
 * Atributos (iguais aos do StaticShader da aula + 2 para o MD2):
 *   0 = position   1 = cor   2 = normal   3 = textuv
 *   4 = position2  5 = normal2   (o PRÓXIMO frame da animação MD2)
 */
public class Shader extends ShaderProgram {

	private HashMap<String, Integer> locais = new HashMap<>();

	public Shader(String arquivoVertex, String arquivoFragment) {
		super(arquivoVertex, arquivoFragment);
	}

	@Override
	protected void bindAttributes() {
		super.bindAttribute(0, "position");
		super.bindAttribute(1, "cor");
		super.bindAttribute(2, "normal");
		super.bindAttribute(3, "textuv");
		super.bindAttribute(4, "position2");
		super.bindAttribute(5, "normal2");
	}

	private int local(String nome) {
		Integer l = locais.get(nome);
		if (l == null) {
			l = glGetUniformLocation(programID, nome);
			locais.put(nome, l);
		}
		return l;
	}

	public void setMat4(String nome, Mat4 mat) {
		glUniformMatrix4fv(local(nome), false, mat.m); // false: já está em coluna-maior
	}

	public void setVec3(String nome, float x, float y, float z) {
		glUniform3f(local(nome), x, y, z);
	}

	public void setVec2(String nome, float x, float y) {
		glUniform2f(local(nome), x, y);
	}

	public void setFloat(String nome, float v) {
		glUniform1f(local(nome), v);
	}

	public void setInt(String nome, int v) {
		glUniform1i(local(nome), v);
	}

	public void setVec3Array(String nome, float[] valores) {
		glUniform3fv(local(nome), valores);
	}

	public void setFloatArray(String nome, float[] valores) {
		glUniform1fv(local(nome), valores);
	}
}
