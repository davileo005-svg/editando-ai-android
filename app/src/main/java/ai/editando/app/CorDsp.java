package ai.editando.app;

/** Balanço de branco automático: descobre o tom que a luz deu ao vídeo (ex.: lilás de LED) e neutraliza. */
public final class CorDsp {
    private CorDsp() {}

    /**
     * Recebe pixels ARGB de alguns quadros e devolve a escala de R, G e B que deixa
     * branco e cinza neutros. Só olha para pixels quase sem cor (paredes, teto, roupa clara),
     * e corrige no máximo 8% por canal, para não estragar vídeos com cor de propósito.
     */
    public static float[] balanco(int[] px) {
        double sr = 0, sg = 0, sb = 0;
        long n = 0;
        for (int p : px) {
            int r = (p >> 16) & 255, g = (p >> 8) & 255, b = p & 255;
            int mx = Math.max(r, Math.max(g, b));
            int mn = Math.min(r, Math.min(g, b));
            if (mx < 50 || mx > 245) continue;
            if (mx - mn > mx * 0.22) continue;
            sr += r; sg += g; sb += b; n++;
        }
        if (n < px.length * 0.04 || n < 50) return new float[]{1f, 1f, 1f};
        double mr = sr / n, mg = sg / n, mb = sb / n;
        double cinza = (mr + mg + mb) / 3;
        float[] e = new float[3];
        double[] m = {mr, mg, mb};
        for (int i = 0; i < 3; i++) {
            double s = 1 + (cinza / m[i] - 1) * 0.85;
            e[i] = (float) Math.max(0.92, Math.min(1.08, s));
        }
        return e;
    }

    /**
     * Tom da luz e claridade juntos: escala de R, G e B e quanto somar em todos. Puxa o ponto mais claro para perto do
     * branco e o mais escuro para perto do preto; se o vídeo já está bom, quase não mexe.
     */
    public static float[] luz(int[] px) {
        float[] tom = balanco(px);
        int[] h = new int[256];
        for (int p : px) h[(((p >> 16) & 255) * 30 + ((p >> 8) & 255) * 59 + (p & 255) * 11) / 100]++;
        double p1 = parte(h, px.length, 0.01), meio = parte(h, px.length, 0.50), p99 = parte(h, px.length, 0.985);
        double preto = Math.max(0, Math.min(0.10, p1 - 0.02));
        double escala = Math.max(0.94, Math.min(1.45, 0.95 / Math.max(0.2, p99 - preto)));
        // rosto no escuro com uma janela clara atrás: clareia um pouco mesmo com o branco no lugar
        if (meio < 0.30) escala *= 1 + Math.min(0.14, (0.30 - meio) * 0.7);
        else if (meio > 0.68) escala *= 0.96;
        escala = 1 + (escala - 1) * 0.85;
        float some = (float) (-preto * 0.85 * escala);
        return new float[]{(float) (tom[0] * escala), (float) (tom[1] * escala), (float) (tom[2] * escala), some};
    }

    private static double parte(int[] h, int total, double q) {
        long alvo = (long) (total * q), s = 0;
        for (int i = 0; i < 256; i++) { s += h[i]; if (s > alvo) return i / 255.0; }
        return 1;
    }
}
