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
}
