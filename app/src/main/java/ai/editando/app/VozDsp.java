package ai.editando.app;

/**
 * Todo o tratamento da voz feito "na mão", em cima das amostras:
 * junta os trechos com transição suave, limpa a voz, acelera sem mudar o tom (WSOLA)
 * e segura os picos com um limitador que olha à frente (sem distorcer).
 * Java puro, sem Android, para dar para testar no computador.
 */
public final class VozDsp {
    private VozDsp() {}

    /** Junta os trechos mantidos com uma transição de ~10 ms entre eles (sem estalo, sem mudar a duração). */
    public static float[] juntar(float[] src, int taxa, double[] ini, double[] fim) {
        int h = Math.max(1, (int) (0.005 * taxa));
        int total = 0;
        int k = ini.length;
        int[] a = new int[k];
        int[] b = new int[k];
        for (int i = 0; i < k; i++) {
            a[i] = clamp((int) Math.round(ini[i] * taxa), 0, src.length);
            b[i] = clamp((int) Math.round(fim[i] * taxa), a[i], src.length);
            total += b[i] - a[i];
        }
        float[] out = new float[Math.max(total, 1)];
        int pos = 0;
        for (int i = 0; i < k; i++) {
            int len = b[i] - a[i];
            // Cada trecho pega h amostras a mais de cada lado e se sobrepõe ao vizinho.
            for (int j = -h; j < len + h; j++) {
                int o = pos + j;
                if (o < 0 || o >= out.length) continue;
                int s = a[i] + j;
                float v = (s >= 0 && s < src.length) ? src[s] : 0f;
                float w = 1f;
                if (i > 0 && j < h) w = peso((j + h) / (float) (2 * h));
                else if (i == 0 && j < 0) w = 0f;
                if (i < k - 1 && j >= len - h) w *= peso((len + h - j) / (float) (2 * h));
                else if (i == k - 1 && j >= len) w = 0f;
                out[o] += v * w;
            }
            pos += len;
        }
        return out;
    }

    private static float peso(float t) {
        // Sobe de 0 a 1 em forma de seno: soma constante de energia no cruzamento.
        t = Math.max(0f, Math.min(1f, t));
        return (float) Math.sin(t * Math.PI / 2);
    }

    /** Filtro passa-alta, presença, redutor de chiado nas pausas e ganho. Muda o array no lugar. */
    public static void processar(float[] x, int taxa, float ganho, float piso,
                                 boolean melhorar, boolean reduzir, boolean eco) {
        boolean filtrar = melhorar || reduzir;
        double[] hp = passaAlta(taxa, 80.0, 0.707);
        double[] pk = pico(taxa, 3000.0, 0.9, 2.5);
        double hx1 = 0, hx2 = 0, hy1 = 0, hy2 = 0, px1 = 0, px2 = 0, py1 = 0, py2 = 0;
        float ataque = (float) (1 - Math.exp(-1.0 / (0.005 * taxa)));
        float solta = (float) (1 - Math.exp(-1.0 / ((eco ? 0.08 : 0.15) * taxa)));
        float abre = (float) (1 - Math.exp(-1.0 / (0.010 * taxa)));
        float fecha = (float) (1 - Math.exp(-1.0 / ((eco ? 0.10 : 0.25) * taxa)));
        float limiar = Math.max(0.003f, Math.min(0.06f, piso * (eco ? 3f : 2f)));
        float minimo = eco ? 0.25f : 0.45f;
        float env = 0f, g = 1f;
        boolean portao = reduzir || eco;
        float gg = Math.max(0.6f, Math.min(2.6f, ganho));
        for (int i = 0; i < x.length; i++) {
            double v = x[i];
            if (filtrar) {
                double y = hp[0] * v + hp[1] * hx1 + hp[2] * hx2 - hp[3] * hy1 - hp[4] * hy2;
                hx2 = hx1; hx1 = v; hy2 = hy1; hy1 = y; v = y;
            }
            if (melhorar) {
                double y = pk[0] * v + pk[1] * px1 + pk[2] * px2 - pk[3] * py1 - pk[4] * py2;
                px2 = px1; px1 = v; py2 = py1; py1 = y; v = y;
            }
            float a = (float) Math.abs(v);
            env += (a - env) * (a > env ? ataque : solta);
            float alvo = 1f;
            if (portao && env < limiar) {
                float r = env / limiar;
                alvo = Math.max(minimo, r * r);
            }
            g += (alvo - g) * (alvo > g ? abre : fecha);
            x[i] = (float) (v * g * gg);
        }
    }

    /** Muda a velocidade sem mudar o tom da voz (WSOLA). velocidade > 1 = mais rápido. */
    public static float[] esticar(float[] x, int taxa, float velocidade) {
        if (Math.abs(velocidade - 1f) < 0.01f || x.length < taxa / 10) return x;
        int n = Math.max(256, (int) (0.030 * taxa));
        int hs = n / 2;
        double ha = hs * velocidade;
        int tol = (int) (0.010 * taxa);
        int saidaLen = (int) Math.round(x.length / (double) velocidade);
        float[] out = new float[saidaLen + n];
        float[] soma = new float[saidaLen + n];
        float[] jan = new float[n];
        for (int i = 0; i < n; i++) jan[i] = (float) (0.5 - 0.5 * Math.cos(2 * Math.PI * i / n));
        int anterior = 0;
        for (int f = 0; ; f++) {
            int oPos = f * hs;
            if (oPos >= saidaLen) break;
            int nominal = (int) Math.round(f * ha);
            int melhor = nominal;
            if (f > 0) {
                // Procura o trecho que continua melhor a onda do quadro anterior.
                int alvo = anterior + hs;
                int lo = Math.max(0, nominal - tol);
                int hi = Math.min(x.length - n, nominal + tol);
                if (hi >= lo) {
                    double best = -Double.MAX_VALUE;
                    for (int d = lo; d <= hi; d += 4) {
                        double c = corr(x, alvo, d, n, 4);
                        if (c > best) { best = c; melhor = d; }
                    }
                    int c0 = melhor;
                    for (int d = Math.max(lo, c0 - 3); d <= Math.min(hi, c0 + 3); d++) {
                        double c = corr(x, alvo, d, n, 2);
                        if (c > best) { best = c; melhor = d; }
                    }
                }
            }
            melhor = clamp(melhor, 0, Math.max(0, x.length - 1));
            for (int i = 0; i < n; i++) {
                int s = melhor + i;
                if (s >= x.length) break;
                out[oPos + i] += x[s] * jan[i];
                soma[oPos + i] += jan[i];
            }
            anterior = melhor;
        }
        float[] r = new float[saidaLen];
        for (int i = 0; i < saidaLen; i++) r[i] = soma[i] > 1e-3f ? out[i] / soma[i] : 0f;
        return r;
    }

    private static double corr(float[] x, int a, int b, int n, int passo) {
        double c = 0, ea = 1e-9, eb = 1e-9;
        int lim = Math.min(n, Math.min(x.length - a, x.length - b));
        for (int i = 0; i < lim; i += passo) {
            float u = x[a + i];
            float v = x[b + i];
            c += u * v;
            ea += u * u;
            eb += v * v;
        }
        return c / Math.sqrt(ea * eb);
    }

    /** Limitador que olha 5 ms à frente: abaixa o volume antes do pico chegar, nunca passa do teto. */
    public static void limitar(float[] x, int taxa, float teto) {
        int n = x.length;
        if (n == 0) return;
        int l = Math.max(1, (int) (0.005 * taxa));
        float[] req = new float[n];
        for (int i = 0; i < n; i++) {
            float a = Math.abs(x[i]);
            req[i] = a > teto ? teto / a : 1f;
        }
        // Mínimo numa janela [i, i+l] (fila monotônica).
        float[] gmin = new float[n];
        int[] fila = new int[n + 1];
        int ini = 0, fimF = 0;
        int prox = 0;
        for (int i = 0; i < n; i++) {
            int lim = Math.min(n - 1, i + l);
            while (prox <= lim) {
                while (fimF > ini && req[fila[fimF - 1]] >= req[prox]) fimF--;
                fila[fimF++] = prox;
                prox++;
            }
            while (fila[ini] < i) ini++;
            gmin[i] = req[fila[ini]];
        }
        // Volta devagar (150 ms) depois do pico.
        float volta = (float) (1 - Math.exp(-1.0 / (0.15 * taxa)));
        float g = 1f;
        for (int i = 0; i < n; i++) {
            g = gmin[i] < g ? gmin[i] : g + (1f - g) * volta;
            gmin[i] = g;
        }
        // Média móvel de l amostras (para trás): rampa suave, ainda sem passar do teto.
        double s = 0;
        for (int i = 0; i < n; i++) {
            s += gmin[i];
            if (i >= l) s -= gmin[i - l];
            float m = (float) (s / Math.min(i + 1, l));
            x[i] *= m;
        }
        for (int i = 0; i < n; i++) x[i] = Math.max(-1f, Math.min(1f, x[i]));
    }

    private static double[] passaAlta(double taxa, double f, double q) {
        double w = 2 * Math.PI * f / taxa, al = Math.sin(w) / (2 * q), cw = Math.cos(w), a0 = 1 + al;
        return new double[]{(1 + cw) / 2 / a0, -(1 + cw) / a0, (1 + cw) / 2 / a0, -2 * cw / a0, (1 - al) / a0};
    }

    private static double[] pico(double taxa, double f, double q, double db) {
        double a = Math.pow(10, db / 40), w = 2 * Math.PI * f / taxa, al = Math.sin(w) / (2 * q), cw = Math.cos(w);
        double a0 = 1 + al / a;
        return new double[]{(1 + al * a) / a0, -2 * cw / a0, (1 - al * a) / a0, -2 * cw / a0, (1 - al / a) / a0};
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
