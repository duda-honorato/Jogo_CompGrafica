package render;

import jogo.Jogo;
import jogo.Personagem;
import util.Mat4;

/**
 * Câmera em 3ª pessoa: fica atrás e acima do ogro e a persegue suavemente.
 * Gera as matrizes VIEW (lookAt) e PROJECTION (perspectiva).
 */
public class Camera {
	public static final float FOV = 60;   // abertura vertical da lente (graus)

	public float x, y, z;
	boolean inicializada = false;
	Jogo.Estado ultimoEstado = null;

	public void atualiza(Jogo jogo, float dt) {
		Personagem p = jogo.personagem;
		float alvoX = p.x - p.frenteX() * 4.5f;   // 4,5 unidades atrás dela
		float alvoY = 2.3f;                       // um pouco acima
		float alvoZ = p.z - p.frenteZ() * 4.5f;

		// quando troca para o mundo novo, a câmera pula direto (sem suavizar)
		if (!inicializada || (jogo.estado != ultimoEstado && jogo.mundoNovo())) {
			x = alvoX; y = alvoY; z = alvoZ;
			inicializada = true;
		}
		ultimoEstado = jogo.estado;

		float k = Math.min(1, dt * 4f);           // suavização: anda 4x a distância por segundo
		x += (alvoX - x) * k;
		y += (alvoY - y) * k;
		z += (alvoZ - z) * k;
	}

	public Mat4 view(Personagem p) {
		return Mat4.lookAt(x, y, z,
				p.x + p.frenteX(), 1.2f, p.z + p.frenteZ(),   // olha um pouco à frente dela
				0, 1, 0);
	}

	public Mat4 projection(int largura, int altura) {
		return Mat4.perspectiva((float) Math.toRadians(FOV), largura / (float) altura, 0.1f, 300f);
	}
}
