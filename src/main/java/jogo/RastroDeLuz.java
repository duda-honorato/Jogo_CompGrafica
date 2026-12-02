package jogo;

import java.util.ArrayList;

/**
 * O rastro de luz: uma fila de esferas de luz (orbes) no chão, do início até o triângulo.
 *
 * Só as próximas orbes aparecem. Quando a personagem chega perto da orbe da vez,
 * ela é "coletada" (fica fraquinha, como migalhas de luz) e a seguinte acende.
 * Cada orbe também é uma LUZ PONTUAL que ilumina o chão e a personagem.
 */
public class RastroDeLuz {

	public static class Orbe {
		public float x, y, z;
		public int estado = 0;        // 0 = apagada, 1 = acesa (a seguir), 2 = coletada
		public float brilho = 0;      // 0..1, animado (fade)
		public float fase;            // para cada orbe flutuar num ritmo diferente
	}

	public ArrayList<Orbe> orbes = new ArrayList<>();
	public int proxima = 0;           // índice da orbe que ela tem que alcançar
	public int quantasVisiveis = 4;   // quantas orbes à frente ficam acesas
	public float raioColeta = 1.4f;

	float tempo = 0;

	/**
	 * Cria um caminho em curva (seno) do ponto inicial até o destino.
	 * O seno é multiplicado por (1 - t) para o caminho terminar bem na frente do triângulo.
	 */
	public RastroDeLuz(float inicioZ, float fimZ, int quantidade) {
		for (int i = 0; i < quantidade; i++) {
			float t = i / (float) (quantidade - 1);
			Orbe o = new Orbe();
			o.z = inicioZ + (fimZ - inicioZ) * t;
			o.x = (float) (Math.sin(t * Math.PI * 2.5) * 9.0 * (1 - t));
			o.y = 0.5f;
			o.fase = i * 0.7f;
			orbes.add(o);
		}
		atualizaEstados();
	}

	public boolean terminou() {
		return proxima >= orbes.size();
	}

	/** 0..1 : quanto do caminho já foi percorrido */
	public float progresso() {
		return proxima / (float) orbes.size();
	}

	public void atualiza(float dt, float px, float pz) {
		tempo += dt;

		// chegou perto da orbe da vez?
		if (!terminou()) {
			Orbe alvo = orbes.get(proxima);
			float dx = alvo.x - px, dz = alvo.z - pz;
			if (dx * dx + dz * dz < raioColeta * raioColeta) {
				alvo.estado = 2;
				proxima++;
				atualizaEstados();
			}
		}

		// anima o brilho de cada orbe até o valor desejado
		for (Orbe o : orbes) {
			float desejado = o.estado == 1 ? 1.0f : (o.estado == 2 ? 0.18f : 0.0f);
			o.brilho += (desejado - o.brilho) * Math.min(1, dt * 2.5f);
			o.y = 0.5f + (float) Math.sin(tempo * 2 + o.fase) * 0.12f; // flutua
		}
	}

	void atualizaEstados() {
		for (int i = proxima; i < orbes.size(); i++) {
			orbes.get(i).estado = (i < proxima + quantasVisiveis) ? 1 : 0;
		}
	}
}
