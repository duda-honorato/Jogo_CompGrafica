package render;

import java.util.ArrayList;

import jogo.Jogo;
import jogo.RastroDeLuz;
import shaders.Shader;

/**
 * Escolhe as luzes de cada frame e manda para o shader da cena.
 *
 *  Mundo escuro: ambiente = 0 (tudo preto), cada ORBE é uma luz pontual,
 *                + uma luz fraquinha em volta do ogro e a luz roxa do triângulo.
 *  Mundo novo:   ambiente + sol (luz direcional) + névoa azul do céu.
 */
public class Iluminacao {
	static final int MAX = 12;   // tem que bater com MAX_LUZES do cenaFragment.txt

	float[] pos = new float[MAX * 3];
	float[] cor = new float[MAX * 3];
	float[] raio = new float[MAX];
	int n;

	public void aplica(Shader shader, Jogo jogo) {
		n = 0;
		float px = jogo.personagem.x, pz = jogo.personagem.z;

		if (jogo.mundoNovo()) {
			shader.setVec3("luzAmbiente", 0.42f, 0.42f, 0.46f);
			shader.setVec3("solCor", 0.72f, 0.70f, 0.64f);   // sol mais fraco: céu nublado
			shader.setVec3("solDir", -0.4f, -1.0f, -0.3f);
			shader.setVec3("corNevoa", 0.40f, 0.39f, 0.37f);   // cor do horizonte da imagem do céu
			shader.setFloat("densidadeNevoa", 0.012f);
		} else {
			shader.setVec3("luzAmbiente", 0, 0, 0);
			shader.setVec3("solCor", 0, 0, 0);
			shader.setVec3("solDir", 0, -1, 0);
			shader.setVec3("corNevoa", 0, 0, 0);
			shader.setFloat("densidadeNevoa", 0.05f);

			// luzinha em volta dela, só para não sumir no escuro
			poe(px, 1.4f, pz, 0.22f, 0.26f, 0.40f, 3.0f);

			// as orbes mais próximas viram luzes pontuais
			ArrayList<RastroDeLuz.Orbe> acesas = new ArrayList<>();
			for (RastroDeLuz.Orbe o : jogo.rastro.orbes) if (o.brilho > 0.02f) acesas.add(o);
			acesas.sort((a, b) -> Float.compare(dist2(a, px, pz), dist2(b, px, pz)));
			for (RastroDeLuz.Orbe o : acesas) {
				if (n >= MAX - 1) break;
				float b = o.brilho * 1.6f;
				poe(o.x, o.y, o.z, 1.0f * b, 0.78f * b, 0.45f * b, 6.5f);
			}
		}

		// luz roxa do triângulo
		if (jogo.portal.intensidade > 0.01f && n < MAX) {
			float b = jogo.portal.intensidade * (jogo.mundoNovo() ? 0.6f : 2.0f) + jogo.portal.abertura * 2f;
			poe(jogo.portal.x, 3.0f, jogo.portal.z + 1.0f, 0.65f * b, 0.45f * b, 1.0f * b, 18f);
		}

		shader.setInt("numLuzes", n);
		shader.setVec3Array("luzPos", pos);
		shader.setVec3Array("luzCor", cor);
		shader.setFloatArray("luzRaio", raio);
	}

	void poe(float x, float y, float z, float r, float g, float b, float alcance) {
		pos[n * 3] = x;  pos[n * 3 + 1] = y;  pos[n * 3 + 2] = z;
		cor[n * 3] = r;  cor[n * 3 + 1] = g;  cor[n * 3 + 2] = b;
		raio[n] = alcance;
		n++;
	}

	static float dist2(RastroDeLuz.Orbe o, float px, float pz) {
		float dx = o.x - px, dz = o.z - pz;
		return dx * dx + dz * dz;
	}
}
