package util;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;

import javax.imageio.ImageIO;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;

import static org.lwjgl.opengl.GL11.*;

/**
 * Mesmo TextureLoader da aula (BufferedImage -> buffer RGBA -> glTexImage2D),
 * com a opção de REPETIR a textura (GL_REPEAT), necessária porque o .mtl da
 * personagem usa "-s 5 5 5" (a textura se repete 5 vezes) na roupa.
 */
public class TextureLoader {
	private static final int BYTES_PER_PIXEL = 4;

	public static int loadTexture_from_image(String filename, boolean repetir) {
		BufferedImage img = loadImage(filename);
		if (img == null) {
			System.out.println("Textura nao encontrada: " + filename);
			return 0;
		}
		return loadTexture(img, repetir);
	}

	public static int loadTexture(BufferedImage image, boolean repetir) {
		int w = image.getWidth();
		int h = image.getHeight();
		int[] pixels = new int[w * h];
		image.getRGB(0, 0, w, h, pixels, 0, w);

		ByteBuffer buffer = BufferUtils.createByteBuffer(w * h * BYTES_PER_PIXEL);
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				int pixel = pixels[y * w + x];
				buffer.put((byte) ((pixel >> 16) & 0xFF)); // R
				buffer.put((byte) ((pixel >> 8) & 0xFF));  // G
				buffer.put((byte) (pixel & 0xFF));         // B
				buffer.put((byte) ((pixel >> 24) & 0xFF)); // A
			}
		}
		buffer.flip();

		int textureID = glGenTextures();
		glBindTexture(GL_TEXTURE_2D, textureID);

		int wrap = repetir ? GL_REPEAT : GL12.GL_CLAMP_TO_EDGE;
		glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, wrap);
		glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, wrap);
		glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR);
		glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);

		glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, buffer);
		GL30.glGenerateMipmap(GL_TEXTURE_2D);

		return textureID;
	}

	public static BufferedImage loadImage(String loc) {
		try {
			return ImageIO.read(new File(loc));
		} catch (IOException e) {
			return null;
		}
	}
}
