package modelo;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;

import org.lwjgl.BufferUtils;

import util.TextureLoader;

/**
 * Leitor de modelo MD2 (Quake 2) — animação por KEYFRAMES.
 *
 * O MD2 não tem esqueleto: ele guarda a malha inteira várias vezes, uma por
 * frame (199 frames no ogro). Para animar, escolhemos 2 frames vizinhos e o
 * vertex shader mistura as posições: p = A + (B - A) * interp.
 *
 * Estrutura do arquivo:
 *   cabeçalho (17 ints) -> onde está cada bloco
 *   st[]        coordenadas de textura em PIXELS (short s, short t)
 *   triangulos  3 índices de vértice + 3 índices de st
 *   frames      escala(3f) + translação(3f) + nome(16 chars) +
 *               vértices comprimidos em 1 byte por eixo: real = byte * escala + translação
 *
 * Na GPU: TODOS os frames ficam num VBO só, um atrás do outro. Para desenhar
 * o frame A misturado com o B basta apontar o atributo 0/2 para o frame A e
 * o atributo 4/5 para o frame B (glVertexAttribPointer com deslocamento).
 */
public class ModeloMD2 {

	public int numFrames;
	public int numVertices;             // vértices desenhados (3 por triângulo)
	public String[] nomesFrames;

	// altura do modelo (pés em y = 0) — usada no efeito de revelação
	public float alturaMin, alturaMax;

	public int textura;                 // id da textura na GPU

	int vao, vboFrames, vboUV;
	static final int FLOATS_POR_VERTICE = 6;  // posição(3) + normal(3)

	/**
	 * @param arquivo  caminho do .md2
	 * @param textura  imagem da pele (o MD2 só guarda nomes .pcx do Quake, então passamos a imagem aqui)
	 * @param altura   altura desejada da personagem em unidades do mundo (metros)
	 */
	public ModeloMD2(String arquivo, String textura, float altura) {
		ByteBuffer d;
		try {
			d = ByteBuffer.wrap(Files.readAllBytes(Paths.get(arquivo))).order(ByteOrder.LITTLE_ENDIAN);
		} catch (IOException e) {
			throw new RuntimeException("Nao achei o MD2: " + arquivo, e);
		}

		// ---------------- 1) cabeçalho ----------------
		int ident = d.getInt(0);              // "IDP2"
		if (ident != 0x32504449) throw new RuntimeException("Nao e um MD2: " + arquivo);
		int larguraSkin  = d.getInt(8);
		int alturaSkin   = d.getInt(12);
		int tamanhoFrame = d.getInt(16);
		int nVert        = d.getInt(24);
		int nST          = d.getInt(28);
		int nTri         = d.getInt(32);
		numFrames        = d.getInt(40);
		int ofsST        = d.getInt(48);
		int ofsTri       = d.getInt(52);
		int ofsFrames    = d.getInt(56);

		// ---------------- 2) coordenadas de textura ----------------
		float[][] st = new float[nST][2];
		for (int i = 0; i < nST; i++) {
			st[i][0] = d.getShort(ofsST + i * 4) / (float) larguraSkin;
			st[i][1] = d.getShort(ofsST + i * 4 + 2) / (float) alturaSkin;
		}

		// ---------------- 3) triângulos ----------------
		int[][] tri = new int[nTri][6];
		for (int i = 0; i < nTri; i++) {
			for (int k = 0; k < 6; k++) tri[i][k] = d.getShort(ofsTri + i * 12 + k * 2) & 0xFFFF;
		}

		// ---------------- 4) frames (descomprime os vértices) ----------------
		float[][][] pos = new float[numFrames][nVert][3];
		nomesFrames = new String[numFrames];
		for (int f = 0; f < numFrames; f++) {
			int o = ofsFrames + f * tamanhoFrame;
			float sx = d.getFloat(o), sy = d.getFloat(o + 4), sz = d.getFloat(o + 8);
			float tx = d.getFloat(o + 12), ty = d.getFloat(o + 16), tz = d.getFloat(o + 20);
			nomesFrames[f] = leNome(d, o + 24);
			for (int v = 0; v < nVert; v++) {
				int b = o + 40 + v * 4;
				float qx = (d.get(b) & 0xFF) * sx + tx;      // Quake: x = frente
				float qy = (d.get(b + 1) & 0xFF) * sy + ty;  //        y = esquerda
				float qz = (d.get(b + 2) & 0xFF) * sz + tz;  //        z = cima
				// converte para o nosso sistema (Y para cima, frente = +Z, esquerda = +X)
				pos[f][v][0] = qy;
				pos[f][v][1] = qz;
				pos[f][v][2] = qx;
			}
		}

		// ---------------- 5) normaliza o tamanho pelo frame 0 ----------------
		float minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE, cx = 0, cz = 0;
		for (float[] p : pos[0]) {
			minY = Math.min(minY, p[1]);
			maxY = Math.max(maxY, p[1]);
			cx += p[0];
			cz += p[2];
		}
		cx /= nVert;
		cz /= nVert;
		float escala = altura / (maxY - minY);
		for (float[][] frame : pos) {
			for (float[] p : frame) {
				p[0] = (p[0] - cx) * escala;
				p[1] = (p[1] - minY) * escala;   // pés no y = 0
				p[2] = (p[2] - cz) * escala;
			}
		}
		// altura máxima olhando TODOS os frames (na animação a cabeça sobe mais que no frame 0)
		alturaMin = 0;
		alturaMax = altura;
		for (float[][] frame : pos)
			for (float[] p : frame)
				alturaMax = Math.max(alturaMax, p[1]);

		// ---------------- 6) monta os buffers ----------------
		// O MD2 guarda os triângulos no sentido horário; trocamos a ordem (0, 2, 1)
		// para ficarem anti-horários (padrão do OpenGL) e as normais apontarem para fora.
		int[] ordem = { 0, 2, 1 };
		numVertices = nTri * 3;

		FloatBuffer frames = BufferUtils.createFloatBuffer(numFrames * numVertices * FLOATS_POR_VERTICE);
		for (int f = 0; f < numFrames; f++) {
			float[][] normais = calculaNormais(pos[f], tri);
			for (int[] t : tri) {
				for (int c : ordem) {
					float[] p = pos[f][t[c]];
					float[] n = normais[t[c]];
					frames.put(p[0]).put(p[1]).put(p[2]);
					frames.put(n[0]).put(n[1]).put(n[2]);
				}
			}
		}
		frames.flip();

		FloatBuffer uv = BufferUtils.createFloatBuffer(numVertices * 2);
		for (int[] t : tri) {
			for (int c : ordem) {
				float[] s = st[t[3 + c]];
				uv.put(s[0]).put(1 - s[1]);   // imagem é lida de cima p/ baixo
			}
		}
		uv.flip();

		// ---------------- 7) manda para a GPU ----------------
		vao = glGenVertexArrays();
		glBindVertexArray(vao);

		vboFrames = glGenBuffers();
		glBindBuffer(GL_ARRAY_BUFFER, vboFrames);
		glBufferData(GL_ARRAY_BUFFER, frames, GL_STATIC_DRAW);

		vboUV = glGenBuffers();
		glBindBuffer(GL_ARRAY_BUFFER, vboUV);
		glBufferData(GL_ARRAY_BUFFER, uv, GL_STATIC_DRAW);
		glEnableVertexAttribArray(3);
		glVertexAttribPointer(3, 2, GL_FLOAT, false, 0, 0);

		glEnableVertexAttribArray(0);
		glEnableVertexAttribArray(2);
		glEnableVertexAttribArray(4);
		glEnableVertexAttribArray(5);

		glBindBuffer(GL_ARRAY_BUFFER, 0);
		glBindVertexArray(0);

		this.textura = TextureLoader.loadTexture_from_image(textura, false);

		System.out.println("MD2 carregado: " + arquivo + "  frames=" + numFrames + "  triangulos=" + nTri);
	}

	/**
	 * Normal de cada vértice = média das normais dos triângulos que usam esse vértice.
	 * (o MD2 guarda um índice para uma tabela de normais do Quake; calcular aqui
	 * dá o mesmo resultado e dispensa a tabela)
	 */
	float[][] calculaNormais(float[][] p, int[][] tri) {
		float[][] n = new float[p.length][3];
		for (int[] t : tri) {
			float[] a = p[t[0]], b = p[t[2]], c = p[t[1]];  // mesma ordem anti-horária
			float ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2];
			float vx = c[0] - a[0], vy = c[1] - a[1], vz = c[2] - a[2];
			float nx = uy * vz - uz * vy;                   // produto vetorial u x v
			float ny = uz * vx - ux * vz;
			float nz = ux * vy - uy * vx;
			for (int k = 0; k < 3; k++) {
				n[t[k]][0] += nx;
				n[t[k]][1] += ny;
				n[t[k]][2] += nz;
			}
		}
		for (float[] v : n) {
			float l = (float) Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
			if (l > 0) { v[0] /= l; v[1] /= l; v[2] /= l; }
		}
		return n;
	}

	String leNome(ByteBuffer d, int ofs) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < 16; i++) {
			byte b = d.get(ofs + i);
			if (b == 0) break;
			sb.append((char) b);
		}
		return sb.toString();
	}

	/**
	 * Agrupa os frames pelo nome: "stand01..stand40" vira a animação "stand".
	 * Retorna {nome, inicio, fim} de cada animação.
	 */
	public ArrayList<Object[]> listaAnimacoes() {
		ArrayList<Object[]> lista = new ArrayList<>();
		String anterior = null;
		for (int f = 0; f < numFrames; f++) {
			String nome = nomesFrames[f].replaceAll("[0-9]+$", "");
			if (!nome.equals(anterior)) {
				lista.add(new Object[] { nome, f, f });
				anterior = nome;
			} else {
				lista.get(lista.size() - 1)[2] = f;
			}
		}
		return lista;
	}

	/**
	 * Desenha misturando o frame A com o frame B.
	 * (o uniform "interp" já foi enviado ao shader por quem chamou)
	 */
	public void desenha(int frameA, int frameB) {
		int stride = FLOATS_POR_VERTICE * 4;              // bytes por vértice
		long bytesPorFrame = (long) numVertices * stride;

		glBindVertexArray(vao);
		glBindBuffer(GL_ARRAY_BUFFER, vboFrames);
		// frame A -> atributos 0 (position) e 2 (normal)
		glVertexAttribPointer(0, 3, GL_FLOAT, false, stride, frameA * bytesPorFrame);
		glVertexAttribPointer(2, 3, GL_FLOAT, false, stride, frameA * bytesPorFrame + 12);
		// frame B -> atributos 4 (position2) e 5 (normal2)
		glVertexAttribPointer(4, 3, GL_FLOAT, false, stride, frameB * bytesPorFrame);
		glVertexAttribPointer(5, 3, GL_FLOAT, false, stride, frameB * bytesPorFrame + 12);
		glBindBuffer(GL_ARRAY_BUFFER, 0);

		glDrawArrays(GL_TRIANGLES, 0, numVertices);
		glBindVertexArray(0);
	}
}