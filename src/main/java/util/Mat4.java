package util;

/**
 * Matriz 4x4 feita "na mão" (sem biblioteca escondendo a matemática).
 *
 * Guardada em COLUNA-MAIOR, que é o formato que o OpenGL/GLSL espera:
 *   m[coluna*4 + linha]
 *
 *   | m[0]  m[4]  m[8]   m[12] |     m[12], m[13], m[14] = translação
 *   | m[1]  m[5]  m[9]   m[13] |
 *   | m[2]  m[6]  m[10]  m[14] |
 *   | m[3]  m[7]  m[11]  m[15] |
 *
 * No shader usamos a convenção de vetor-coluna:
 *   gl_Position = projection * view * model * vec4(posicao, 1)
 * (lê-se da direita para a esquerda: primeiro o model, depois a view, depois a projeção)
 */
public class Mat4 {

	public float[] m = new float[16];

	public Mat4() {
		identidade();
	}

	public Mat4 identidade() {
		for (int i = 0; i < 16; i++) m[i] = 0;
		m[0] = m[5] = m[10] = m[15] = 1;
		return this;
	}

	/** resultado = a * b  (multiplicação manual linha x coluna) */
	public static Mat4 multiplica(Mat4 a, Mat4 b) {
		Mat4 r = new Mat4();
		for (int col = 0; col < 4; col++) {
			for (int lin = 0; lin < 4; lin++) {
				float soma = 0;
				for (int k = 0; k < 4; k++) {
					soma += a.m[k * 4 + lin] * b.m[col * 4 + k];
				}
				r.m[col * 4 + lin] = soma;
			}
		}
		return r;
	}

	/** Atalho: this = this * outra (aplica 'outra' ANTES do que já está em this) */
	public Mat4 mul(Mat4 outra) {
		this.m = multiplica(this, outra).m;
		return this;
	}

	// ---------------- matrizes básicas ----------------

	public static Mat4 translacao(float x, float y, float z) {
		Mat4 r = new Mat4();
		r.m[12] = x;
		r.m[13] = y;
		r.m[14] = z;
		return r;
	}

	public static Mat4 escala(float sx, float sy, float sz) {
		Mat4 r = new Mat4();
		r.m[0] = sx;
		r.m[5] = sy;
		r.m[10] = sz;
		return r;
	}

	/** Rotação em torno do eixo Y (ângulo em radianos) */
	public static Mat4 rotacaoY(float ang) {
		Mat4 r = new Mat4();
		float c = (float) Math.cos(ang);
		float s = (float) Math.sin(ang);
		r.m[0] = c;   r.m[8]  = s;
		r.m[2] = -s;  r.m[10] = c;
		return r;
	}

	/** Rotação em torno do eixo Z (ângulo em radianos) */
	public static Mat4 rotacaoZ(float ang) {
		Mat4 r = new Mat4();
		float c = (float) Math.cos(ang);
		float s = (float) Math.sin(ang);
		r.m[0] = c;  r.m[4] = -s;
		r.m[1] = s;  r.m[5] = c;
		return r;
	}

	/**
	 * Projeção perspectiva (igual ao gluPerspective).
	 * fovY em radianos, aspect = largura/altura.
	 */
	public static Mat4 perspectiva(float fovY, float aspect, float near, float far) {
		Mat4 r = new Mat4();
		float f = (float) (1.0 / Math.tan(fovY / 2.0));
		for (int i = 0; i < 16; i++) r.m[i] = 0;
		r.m[0] = f / aspect;
		r.m[5] = f;
		r.m[10] = (far + near) / (near - far);
		r.m[11] = -1;                              // copia -z para w (divisão perspectiva)
		r.m[14] = (2 * far * near) / (near - far);
		return r;
	}

	/**
	 * Matriz de câmera (view): coloca a câmera em 'olho' olhando para 'alvo'.
	 * Monta a base da câmera (direita, cima, frente) e depois translada o mundo
	 * ao contrário da posição da câmera.
	 */
	public static Mat4 lookAt(float ex, float ey, float ez,
							  float ax, float ay, float az,
							  float upx, float upy, float upz) {
		// f = direção para onde a câmera olha
		float fx = ax - ex, fy = ay - ey, fz = az - ez;
		float lf = (float) Math.sqrt(fx * fx + fy * fy + fz * fz);
		fx /= lf; fy /= lf; fz /= lf;

		// s = f x up  (vetor "direita")
		float sx = fy * upz - fz * upy;
		float sy = fz * upx - fx * upz;
		float sz = fx * upy - fy * upx;
		float ls = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
		sx /= ls; sy /= ls; sz /= ls;

		// u = s x f  (vetor "cima" corrigido)
		float ux = sy * fz - sz * fy;
		float uy = sz * fx - sx * fz;
		float uz = sx * fy - sy * fx;

		Mat4 r = new Mat4();
		r.m[0] = sx;  r.m[4] = sy;  r.m[8]  = sz;
		r.m[1] = ux;  r.m[5] = uy;  r.m[9]  = uz;
		r.m[2] = -fx; r.m[6] = -fy; r.m[10] = -fz;
		r.m[12] = -(sx * ex + sy * ey + sz * ez);
		r.m[13] = -(ux * ex + uy * ey + uz * ez);
		r.m[14] = (fx * ex + fy * ey + fz * ez);
		return r;
	}
}
