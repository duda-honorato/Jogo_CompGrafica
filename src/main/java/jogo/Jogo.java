package jogo;

import entrada.Teclado;
import modelo.ModeloMD2;

/**
 * As REGRAS e as FASES do jogo. Esta classe não desenha nada, só atualiza.
 *
 *  ESCURO      -> tela preta, ogro sem textura, segue as orbes de luz
 *  ENTRANDO    -> apertou ENTER perto do triângulo: ele entra, a tela fica branca
 *  MUNDO_NOVO  -> mundo com luz e cor; a textura dele aparece dos pés à cabeça
 */
public class Jogo {

	public enum Estado { ESCURO, ENTRANDO, MUNDO_NOVO }

	public static final float PORTAL_Z = -72f;

	// =====================================================================
	// PERSONAGEM — para trocar, comente um bloco e descomente o outro
	// (os nomes das animações mudam de um MD2 para outro)
	// =====================================================================

	// ---------------- OGRO ----------------
	// public static final String ARQUIVO_MD2     = "./res/ogro/ogro.md2";
	// public static final String ARQUIVO_TEXTURA = "./res/ogro/ogro.jpg";
	// public static final float  ALTURA          = 1.9f;       // em metros (unidades do mundo)
	// public static final String ANIM_FINAL      = "wavealt";  // quando ganha a forma completa
	// public static final String[] ANIMACOES_TECLAS = {        // teclas 1..9
	// 	"stand",      // 1 - parado (também "revive")
	// 	"run",        // 2 - correr
	// 	"attack",     // 3 - atacar
	// 	"paina",      // 4 - dor
	// 	"jump",       // 5 - pular
	// 	"flip",       // 6 - cambalhota
	// 	"salute_alt", // 7 - continência
	// 	"wavealt",    // 8 - acenar
	// 	"deatha",     // 9 - morrer (fica caído até apertar 1)
	// };

	// ---------------- FADA ----------------
	public static final String ARQUIVO_MD2     = "./res/fada/faerie.md2";
	public static final String ARQUIVO_TEXTURA = "./res/fada/faerie2.png";
	public static final float  ALTURA          = 1.7f;
	public static final String ANIM_FINAL      = "wave";
	public static final String[] ANIMACOES_TECLAS = {
			"stand",   // 1 - parado (também "revive")
			"run",     // 2 - correr
			"attack",  // 3 - atacar
			"pain",    // 4 - dor
			"jump",    // 5 - pular
			"flip",    // 6 - cambalhota
			"salute",  // 7 - continência
			"wave",    // 8 - acenar
			"death",   // 9 - morrer (fica caída até apertar 1)
	};

	public Estado estado = Estado.ESCURO;
	public float tempoTotal = 0;    // segundos desde o início
	public float tempoEstado = 0;   // segundos desde que entrou no estado atual
	public float flash = 0;         // tela branca (0..1)
	public float revelacao = 0;     // 0 = forma incompleta, 1 = forma completa
	boolean acenou = false;

	public Teclado teclado;
	public Personagem personagem;
	public RastroDeLuz rastro;
	public Portal portal;

	public Jogo(Teclado teclado) {
		this.teclado = teclado;
		ModeloMD2 modelo = new ModeloMD2(ARQUIVO_MD2, ARQUIVO_TEXTURA, ALTURA);
		personagem = new Personagem(modelo);
		rastro = new RastroDeLuz(-4f, PORTAL_Z + 5f, 28);
		portal = new Portal(0, PORTAL_Z);
	}

	public boolean mundoNovo() {
		return estado == Estado.MUNDO_NOVO;
	}

	/** Está perto o bastante do triângulo para apertar ENTER? */
	public boolean pertoDoPortal() {
		return estado == Estado.ESCURO && portal.intensidade > 0.5f
				&& portal.distancia(personagem.x, personagem.z) < 5.0f;
	}

	public void atualiza(float dt) {
		tempoTotal += dt;
		tempoEstado += dt;
		boolean enter = teclado.apertouEnter();

		int tecla = teclado.pegaAnimacaoPedida();          // 1..9 = animações
		if (tecla > 0 && personagem.controlavel) personagem.fazAnimacao(tecla);

		switch (estado) {
			case ESCURO:
				personagem.move(teclado, dt);
				rastro.atualiza(dt, personagem.x, personagem.z);
				portal.ativo = rastro.proxima >= rastro.orbes.size() - 3; // acende no fim do rastro
				if (enter && pertoDoPortal()) {
					mudaEstado(Estado.ENTRANDO);
					personagem.controlavel = false;
				}
				break;

			case ENTRANDO:
				personagem.andaAte(portal.x, portal.z, dt);   // entra sozinho(a)
				portal.abertura = Math.min(1, tempoEstado / 1.5f);
				flash = clamp((tempoEstado - 1.0f) / 1.2f);
				if (tempoEstado > 2.4f) entraNoMundoNovo();
				break;

			case MUNDO_NOVO:
				personagem.move(teclado, dt);
				flash = clamp(1 - tempoEstado / 1.5f);
				revelacao = clamp((tempoEstado - 1.0f) / 2.5f); // dos pés à cabeça
				portal.abertura = Math.max(0, portal.abertura - dt);
				if (revelacao >= 1 && !acenou) {                // forma completa: ele acena!
					personagem.animacao.tocaUmaVez(ANIM_FINAL, "stand");
					acenou = true;
				}
				break;
		}

		personagem.atualizaAnimacao(dt);
		portal.atualiza(dt);
	}

	void entraNoMundoNovo() {
		mudaEstado(Estado.MUNDO_NOVO);
		flash = 1;
		personagem.x = portal.x;          // sai do outro lado do triângulo
		personagem.z = portal.z - 6;
		personagem.viraPara((float) Math.PI);
		personagem.controlavel = true;
		portal.ativo = true;
	}

	void mudaEstado(Estado novo) {
		estado = novo;
		tempoEstado = 0;
	}

	public static float clamp(float v) {
		return Math.max(0, Math.min(1, v));
	}
}