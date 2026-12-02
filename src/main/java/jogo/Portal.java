package jogo;

/**
 * O triângulo gigante (o destino). Só a LÓGICA: onde está, se está aceso e
 * o quanto está aberto. Quem desenha é o render/Renderizador (shader "portal").
 */
public class Portal {
	public float x, z;
	public float altura = 7.0f;
	public float intensidade = 0;   // 0 = invisível, 1 = aceso
	public float abertura = 0;      // 0 = fechado, 1 = totalmente aberto (branco)
	public boolean ativo = false;

	public Portal(float x, float z) {
		this.x = x;
		this.z = z;
	}

	public void atualiza(float dt) {
		float desejado = ativo ? 1 : 0;
		intensidade += (desejado - intensidade) * Math.min(1, dt * 0.8f);
	}

	/** distância no chão até um ponto */
	public float distancia(float px, float pz) {
		float dx = px - x, dz = pz - z;
		return (float) Math.sqrt(dx * dx + dz * dz);
	}
}
