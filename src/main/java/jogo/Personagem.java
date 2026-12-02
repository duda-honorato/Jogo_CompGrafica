package jogo;

import entrada.Teclado;
import modelo.AnimacaoMD2;
import modelo.ModeloMD2;
import util.Mat4;

/**
 * A personagem (ogro ou fada): posição no chão (x, z), para onde está virada (angulo),
 * o modelo MD2 e a animação que está tocando.
 *
 * Controle "tanque":  W/S anda para frente/trás,  A/D gira.
 * Parada -> "stand"   andando -> "run"
 */
public class Personagem {
	public ModeloMD2 modelo;
	public AnimacaoMD2 animacao;

	public float x = 0, y = 0, z = 0;
	public float angulo = (float) Math.PI;   // direção do movimento/câmera (começa olhando para -Z)
	public float anguloVisual = (float) Math.PI; // para onde o MODELO está virado (gira suave)
	public boolean controlavel = true;
	public boolean morto = false;

	// Tamanho do mapa: até onde pode andar a partir do centro (em metros).
	// 0 = sem parede invisível (o chão vai "acompanhando" o personagem).
	// Ex.: 95 -> não passa de -95..95 em X e em Z.
	public static final float LIMITE_MAPA = 0;

	float velocidadeAndar = 3.0f;   // unidades por segundo
	float velocidadeGiro = 2.6f;    // radianos por segundo
	boolean andando = false;

	public Personagem(ModeloMD2 modelo) {
		this.modelo = modelo;
		this.animacao = new AnimacaoMD2(modelo);
	}

	/** Vetor "frente" no plano XZ a partir do ângulo. */
	public float frenteX() { return (float) Math.sin(angulo); }
	public float frenteZ() { return (float) Math.cos(angulo); }

	/** Toca a animação da tecla numérica apertada. */
	public void fazAnimacao(int tecla) {
		String nome = Jogo.ANIMACOES_TECLAS[tecla - 1];   // lista fica no Jogo.java
		if (tecla == 1) {
			morto = false;
			animacao.toca("stand");
		} else if (nome.startsWith("death")) {
			morto = true;
			animacao.tocaUmaVez(nome, null);    // null: não volta, fica no último frame
		} else if (!morto) {
			animacao.tocaUmaVez(nome, "stand"); // toca uma vez e volta a ficar parado
		}
	}

	/** Movimento pelo teclado. */
	public void move(Teclado t, float dt) {
		andando = false;
		if (!controlavel || morto) return;   // morto não anda

		if (t.esquerda) angulo += velocidadeGiro * dt;
		if (t.direita)  angulo -= velocidadeGiro * dt;

		float vel = velocidadeAndar * (t.correr ? 2.0f : 1.0f);
		float passo = 0;
		if (t.frente) passo += vel * dt;
		if (t.tras)   passo -= vel * dt;

		if (passo != 0) {
			x += frenteX() * passo;
			z += frenteZ() * passo;
			andando = true;
		}

		// andando para trás: o modelo vira de frente para a câmera (angulo + 180°)
		// e anda "para frente" na direção em que está indo, em vez de andar de costas.
		// A câmera continua usando 'angulo', por isso ela não gira junto.
		float alvo = (passo < 0) ? angulo + (float) Math.PI : angulo;
		viraSuave(alvo, dt);
		// parede invisível (opcional): LIMITE_MAPA = 0 -> mundo sem fim
		if (LIMITE_MAPA > 0) {
			x = Math.max(-LIMITE_MAPA, Math.min(LIMITE_MAPA, x));
			z = Math.max(-LIMITE_MAPA, Math.min(LIMITE_MAPA, z));
		}
	}

	/** Gira o anguloVisual até 'alvo' pelo caminho mais curto (sem dar a volta inteira). */
	void viraSuave(float alvo, float dt) {
		float diferenca = alvo - anguloVisual;
		while (diferenca > Math.PI)  diferenca -= 2 * Math.PI;   // deixa entre -180° e 180°
		while (diferenca < -Math.PI) diferenca += 2 * Math.PI;
		anguloVisual += diferenca * Math.min(1, dt * 10);         // 10 = velocidade do giro
	}

	/** Vira na hora (sem animação), ex.: quando sai do triângulo. */
	public void viraPara(float a) {
		angulo = a;
		anguloVisual = a;
	}

	/** Anda sozinha até um ponto (quando entra no triângulo). */
	public void andaAte(float alvoX, float alvoZ, float dt) {
		andando = false;
		float dx = alvoX - x, dz = alvoZ - z;
		float dist = (float) Math.sqrt(dx * dx + dz * dz);
		if (dist < 0.05f) return;
		angulo = (float) Math.atan2(dx, dz);
		anguloVisual = angulo;
		float passo = Math.min(dist, velocidadeAndar * dt);
		x += dx / dist * passo;
		z += dz / dist * passo;
		andando = true;
	}

	/** Escolhe a animação e avança os frames. */
	public void atualizaAnimacao(float dt) {
		if (andando) animacao.toca("run");
		else if (!animacao.tocandoUmaVez()) animacao.toca("stand");
		animacao.atualiza(dt);
	}

	/**
	 * Matriz model = Translação * RotaçãoY
	 * (o tamanho já foi ajustado quando o MD2 foi carregado)
	 */
	public Mat4 matrizModel() {
		Mat4 m = Mat4.translacao(x, y, z);
		m.mul(Mat4.rotacaoY(anguloVisual));   // o modelo usa o ângulo visual
		return m;
	}
}