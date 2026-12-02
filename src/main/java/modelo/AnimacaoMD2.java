package modelo;

import java.util.HashMap;

/**
 * Controla QUAL parte do MD2 está tocando e calcula, a cada frame do jogo:
 *   frameA, frameB  -> os dois keyframes vizinhos
 *   interp          -> quanto já andou de A para B (0..1), vai para o shader
 *
 * Exemplo: "run" vai do frame 40 ao 45, a 10 frames por segundo.
 * Depois de 0,25 s: posição = 2,5 -> frameA = 42, frameB = 43, interp = 0,5
 */
public class AnimacaoMD2 {

	static class Clipe {
		String nome;
		int inicio, fim;
		float fps;
	}

	HashMap<String, Clipe> clipes = new HashMap<>();
	Clipe atual;
	float posicao = 0;           // em frames, contando a partir do início do clipe
	boolean umaVez = false;      // toca só uma vez (ex.: acenar) e depois volta
	String depois = null;        // qual clipe tocar quando o "uma vez" acabar

	public int frameA = 0, frameB = 0;
	public float interp = 0;

	public AnimacaoMD2(ModeloMD2 modelo) {
		for (Object[] a : modelo.listaAnimacoes()) {
			Clipe c = new Clipe();
			c.nome = (String) a[0];
			c.inicio = (Integer) a[1];
			c.fim = (Integer) a[2];
			c.fps = 9;           // velocidade padrão dos modelos do Quake 2
			clipes.put(c.nome, c);
		}
		if (clipes.containsKey("run")) clipes.get("run").fps = 12;
		toca("stand");
	}

	/** Troca para outra animação em loop (se já estiver tocando, não faz nada). */
	public void toca(String nome) {
		Clipe c = clipes.get(nome);
		if (c == null || (c == atual && !umaVez)) return;
		atual = c;
		posicao = 0;
		umaVez = false;
	}

	/** Toca uma vez e depois volta para 'depois' (null = fica parado no último frame). */
	public void tocaUmaVez(String nome, String depois) {
		Clipe c = clipes.get(nome);
		if (c == null) return;
		atual = c;
		posicao = 0;
		umaVez = true;
		this.depois = depois;
	}

	public boolean tocandoUmaVez() {
		return umaVez;
	}

	public void atualiza(float dt) {
		int total = atual.fim - atual.inicio + 1;
		posicao += dt * atual.fps;

		if (umaVez && posicao >= total - 1) {    // acabou
			if (depois == null) {
				posicao = total - 1;             // sem "depois": congela no último frame (ex.: morte)
			} else {
				umaVez = false;
				toca(depois);
				total = atual.fim - atual.inicio + 1;
			}
		}
		if (!umaVez) posicao = posicao % total; // loop

		int i = (int) Math.floor(posicao);
		frameA = atual.inicio + i;
		frameB = atual.inicio + (umaVez ? Math.min(i + 1, total - 1) : (i + 1) % total);
		interp = posicao - i;                    // parte "quebrada" = 0..1
	}
}
