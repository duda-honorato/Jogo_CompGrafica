package util;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Transforma um texto em textura: desenha a frase numa BufferedImage com Java2D
 * e manda para a GPU com o TextureLoader. Depois é só desenhar um retângulo na
 * tela com essa textura (shader hud).
 */
public class TextoHUD {
	public int textura;
	public int largura;  // em pixels
	public int altura;   // em pixels

	public TextoHUD(String texto, int tamanhoFonte, Color cor) {
		Font fonte = new Font("SansSerif", Font.BOLD, tamanhoFonte);

		// 1) mede o texto
		BufferedImage tmp = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g0 = tmp.createGraphics();
		g0.setFont(fonte);
		FontMetrics fm = g0.getFontMetrics();
		largura = fm.stringWidth(texto) + 20;
		altura = fm.getHeight() + 10;
		g0.dispose();

		// 2) desenha o texto (com uma sombra para ler em qualquer fundo)
		BufferedImage img = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setFont(fonte);
		int base = 5 + fm.getAscent();
		g.setColor(new Color(0, 0, 0, 160));
		g.drawString(texto, 12, base + 2);
		g.setColor(cor);
		g.drawString(texto, 10, base);
		g.dispose();

		textura = TextureLoader.loadTexture(img, false);
	}
}
