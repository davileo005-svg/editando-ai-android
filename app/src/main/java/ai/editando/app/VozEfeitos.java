package ai.editando.app;

/**
 * Limpeza de ruído de verdade e vozes diferentes. Java puro, sem Android, para dar para testar no computador.
 */
public final class VozEfeitos {
    private VozEfeitos() {}

    // ------------------------------------------------------------------ ruído

    /**
     * Tira o barulho constante de fundo (ventilador, ar-condicionado, chiado) sem mexer na voz: aprende o "desenho"
     * do ruído nos momentos mais quietos e abaixa só as frequências que não passam dele.
     * forca: 0 = não faz nada, 1 = máximo.
     */
    public static void limparRuido(float[] x, int taxa, float forca) {
        int n = taxa > 30000 ? 2048 : 1024;
        if (forca <= 0f || x.length < n * 8) return;
        int h = n / 2, bins = n / 2 + 1;
        float[] jan = new float[n];
        for (int i = 0; i < n; i++) jan[i] = (float) Math.sqrt(0.5 - 0.5 * Math.cos(2 * Math.PI * i / n));
        int quadros = (x.length - n) / h + 1;

        // 1) aprende o ruído: em cada frequência, o nível dos 12% de quadros mais quietos
        int amostras = Math.min(500, quadros);
        float[][] mags = new float[bins][amostras];
        double[] re = new double[n], im = new double[n];
        for (int k = 0; k < amostras; k++) {
            int q = (int) ((long) k * (quadros - 1) / Math.max(1, amostras - 1));
            for (int i = 0; i < n; i++) { re[i] = x[q * h + i] * jan[i]; im[i] = 0; }
            fft(re, im, false);
            for (int b = 0; b < bins; b++) mags[b][k] = (float) Math.sqrt(re[b] * re[b] + im[b] * im[b]);
        }
        float[] ruido = new float[bins];
        for (int b = 0; b < bins; b++) {
            java.util.Arrays.sort(mags[b]);
            ruido[b] = mags[b][(int) (amostras * 0.12)] * 1.5f;
        }
        // suaviza entre frequências vizinhas
        float[] r2 = new float[bins];
        for (int b = 0; b < bins; b++) {
            float s = 0; int c = 0;
            for (int j = Math.max(0, b - 2); j <= Math.min(bins - 1, b + 2); j++) { s += ruido[j]; c++; }
            r2[b] = s / c;
        }

        // 2) passa o vídeo todo abaixando o que é só ruído
        float piso = (float) Math.pow(10, -(6 + 16 * forca) / 20);
        float corte = 1.4f + 1.4f * forca;
        float[] ganho = new float[bins], g = new float[bins];
        java.util.Arrays.fill(ganho, 1f);
        float[] saida = new float[x.length];
        float[] soma = new float[x.length];
        for (int q = 0; q < quadros; q++) {
            int o = q * h;
            for (int i = 0; i < n; i++) { re[i] = x[o + i] * jan[i]; im[i] = 0; }
            fft(re, im, false);
            for (int b = 0; b < bins; b++) {
                double m = Math.sqrt(re[b] * re[b] + im[b] * im[b]);
                double d = r2[b] * corte;
                // curva suave: 0 quando está no nível do ruído, 1 quando passa bem dele
                double v = m <= 1e-9 ? 0 : 1 - Math.min(1, (d * d) / (m * m));
                g[b] = (float) Math.max(piso, v);
            }
            for (int b = 0; b < bins; b++) {
                float viz = (g[Math.max(0, b - 1)] + 2 * g[b] + g[Math.min(bins - 1, b + 1)]) / 4;
                // abre na hora (não come o começo da palavra) e fecha devagar (não borbulha)
                ganho[b] = viz > ganho[b] ? viz * 0.9f + ganho[b] * 0.1f : ganho[b] * 0.6f + viz * 0.4f;
                re[b] *= ganho[b]; im[b] *= ganho[b];
                if (b > 0 && b < n / 2) { re[n - b] = re[b]; im[n - b] = -im[b]; }
            }
            fft(re, im, true);
            for (int i = 0; i < n; i++) {
                saida[o + i] += (float) re[i] * jan[i];
                soma[o + i] += jan[i] * jan[i];
            }
        }
        int fim = (quadros - 1) * h + n;
        for (int i = 0; i < fim; i++) if (soma[i] > 0.4f) x[i] = saida[i] / soma[i];
    }

    /**
     * Tira o eco de sala: o que soa agora e ainda é resto do que soou há pouco (o "rabo" da voz batendo nas paredes)
     * é calculado em cada frequência e abaixado. A voz direta, que é bem mais forte que o resto, passa quase inteira.
     */
    public static void tirarEco(float[] x, int taxa) {
        int n = taxa > 30000 ? 2048 : 1024;
        if (x.length < n * 8) return;
        int h = n / 4, bins = n / 2 + 1;
        float[] jan = new float[n];
        for (int i = 0; i < n; i++) jan[i] = (float) Math.sqrt(0.5 - 0.5 * Math.cos(2 * Math.PI * i / n));
        int quadros = (x.length - n) / h + 1;
        double passo = h / (double) taxa;
        // o eco começa a atrapalhar uns 50 ms depois do som; uma sala vazia comum leva uns 0,6 s para calar
        int atraso = Math.max(1, (int) Math.round(0.048 / passo));
        double cai = Math.exp(-2 * 6.9 * passo / 0.60);
        double[][] pot = new double[atraso][bins];
        double[] rabo = new double[bins], liso = new double[bins];
        float[] ganho = new float[bins];
        java.util.Arrays.fill(ganho, 1f);
        double[] re = new double[n], im = new double[n];
        float[] saida = new float[x.length], soma = new float[x.length];
        for (int q = 0; q < quadros; q++) {
            int o = q * h;
            for (int i = 0; i < n; i++) { re[i] = x[o + i] * jan[i]; im[i] = 0; }
            fft(re, im, false);
            double[] antiga = pot[q % atraso];
            for (int b = 0; b < bins; b++) {
                double p = re[b] * re[b] + im[b] * im[b];
                // resto do que soou até [atraso] atrás, já enfraquecido
                rabo[b] = Math.max(rabo[b] * cai, antiga[b] * Math.pow(cai, atraso));
                liso[b] = liso[b] * 0.5 + p * 0.5;
                antiga[b] = p;
                double v = p <= 1e-14 ? 0 : 1 - Math.sqrt(Math.min(1, 0.9 * rabo[b] / Math.max(p, liso[b] * 0.5)));
                float g = (float) Math.max(0.12, v);
                ganho[b] = g > ganho[b] ? g * 0.8f + ganho[b] * 0.2f : ganho[b] * 0.55f + g * 0.45f;
            }
            for (int b = 0; b < bins; b++) {
                float g = (ganho[Math.max(0, b - 1)] + 2 * ganho[b] + ganho[Math.min(bins - 1, b + 1)]) / 4;
                re[b] *= g; im[b] *= g;
                if (b > 0 && b < n / 2) { re[n - b] = re[b]; im[n - b] = -im[b]; }
            }
            fft(re, im, true);
            for (int i = 0; i < n; i++) { saida[o + i] += (float) re[i] * jan[i]; soma[o + i] += jan[i] * jan[i]; }
        }
        // devolve à voz o volume que ela tinha
        int fim = (quadros - 1) * h + n;
        double antes = 0, depois = 0;
        for (int i = 0; i < fim; i++) if (soma[i] > 0.4f) { float y = saida[i] / soma[i]; antes += x[i] * x[i]; depois += y * y; saida[i] = y; } else saida[i] = x[i];
        float g = depois <= 0 ? 1f : (float) Math.min(1.8, Math.sqrt(antes / depois));
        for (int i = 0; i < fim; i++) x[i] = saida[i] * g;
    }

    private static double[] tabCos, tabSen;

    /** FFT comum (tamanho potência de 2), no lugar. Os senos ficam prontos numa tabela, para ser rápida no celular. */
    static synchronized void fft(double[] re, double[] im, boolean volta) {
        int n = re.length;
        if (tabCos == null || tabCos.length != n / 2) {
            tabCos = new double[n / 2]; tabSen = new double[n / 2];
            for (int i = 0; i < n / 2; i++) { tabCos[i] = Math.cos(2 * Math.PI * i / n); tabSen[i] = Math.sin(2 * Math.PI * i / n); }
        }
        final double[] tc = tabCos, ts = tabSen;
        for (int i = 1, j = 0; i < n; i++) {
            int bit = n >> 1;
            for (; (j & bit) != 0; bit >>= 1) j ^= bit;
            j ^= bit;
            if (i < j) { double t = re[i]; re[i] = re[j]; re[j] = t; t = im[i]; im[i] = im[j]; im[j] = t; }
        }
        double sinal = volta ? 1 : -1;
        for (int l = 2; l <= n; l <<= 1) {
            int m = l / 2, passo = n / l;
            for (int k = 0; k < m; k++) {
                double wr = tc[k * passo], wi = sinal * ts[k * passo];
                for (int p = k; p < n; p += l) {
                    int q = p + m;
                    double tr = re[q] * wr - im[q] * wi, ti = re[q] * wi + im[q] * wr;
                    re[q] = re[p] - tr; im[q] = im[p] - ti; re[p] += tr; im[p] += ti;
                }
            }
        }
        if (volta) { double k = 1.0 / n; for (int i = 0; i < n; i++) { re[i] *= k; im[i] *= k; } }
    }

    // ------------------------------------------------------------------ vozes

    /** Aplica a voz escolhida. A duração não muda (a legenda continua no tempo certo). */
    public static float[] voz(float[] x, int taxa, String id) {
        switch (id) {
            case "locutor": { // encorpada e perto do microfone
                float[] y = tom(x, taxa, 0.955f);
                filtro(y, prateleira(taxa, 160, 5.5));
                filtro(y, sino(taxa, 420, 1.0, -2.5));
                filtro(y, sino(taxa, 3400, 0.9, 3.5));
                comprimir(y, taxa, 0.16f, 3.2f, 1.5f);
                return y;
            }
            case "grossa": return tom(x, taxa, 0.84f);
            case "monstro": { float[] y = tom(x, taxa, 0.68f); filtro(y, prateleira(taxa, 180, 5)); return y; }
            case "fina": return tom(x, taxa, 1.24f);
            case "esquilo": return tom(x, taxa, 1.55f);
            case "robo": {
                float[] y = new float[x.length];
                int d = taxa / 95; // eco curtíssimo deixa a voz metálica
                for (int i = 0; i < x.length; i++) {
                    double m = Math.sin(2 * Math.PI * 58 * i / taxa);
                    float s = (float) (x[i] * (0.35 + 0.65 * m));
                    y[i] = s + (i >= d ? y[i - d] * 0.55f : 0f);
                }
                for (int i = 0; i < y.length; i++) y[i] *= 0.9f;
                return y;
            }
            case "telefone": {
                float[] y = x.clone();
                for (int k = 0; k < 2; k++) { filtro(y, alta(taxa, 420)); filtro(y, baixa(taxa, 3000)); }
                for (int i = 0; i < y.length; i++) y[i] = (float) Math.tanh(y[i] * 3.2) * 0.55f;
                return y;
            }
            case "megafone": {
                float[] y = x.clone();
                filtro(y, alta(taxa, 500)); filtro(y, baixa(taxa, 3800)); filtro(y, sino(taxa, 1700, 1.2, 8));
                for (int i = 0; i < y.length; i++) y[i] = (float) Math.tanh(y[i] * 7) * 0.42f;
                eco(y, taxa, 0.085, 0.28f, 2);
                return y;
            }
            case "eco": { float[] y = x.clone(); eco(y, taxa, 0.27, 0.42f, 5); return y; }
            case "sala": { float[] y = x.clone(); reverberar(y, taxa, 0.80f, 0.24f); return y; }
            case "igreja": { float[] y = x.clone(); reverberar(y, taxa, 0.90f, 0.40f); return y; }
            case "agua": {
                float[] y = x.clone();
                filtro(y, baixa(taxa, 620)); filtro(y, baixa(taxa, 900));
                for (int i = 0; i < y.length; i++) y[i] *= (float) (1.5 + 0.35 * Math.sin(2 * Math.PI * 3.1 * i / taxa));
                return y;
            }
            default: return x;
        }
    }

    /** Muda o tom sem mudar a duração: estica o tempo e depois toca mais rápido ou mais devagar. */
    static float[] tom(float[] x, int taxa, float f) {
        if (Math.abs(f - 1f) < 0.01f || x.length < taxa / 10) return x;
        float[] e = VozDsp.esticar(x, taxa, 1f / f);
        return caber(acelerar(e, f), x.length);
    }

    /** Toca mais rápido (ou devagar) mudando o tom junto, como fita acelerada. */
    public static float[] acelerar(float[] x, float v) {
        if (Math.abs(v - 1f) < 0.005f) return x;
        // acelerando, tira antes os agudos que não caberiam (senão apitam)
        float[] s = x;
        if (v > 1.05f) { s = x.clone(); double[] c = baixa(1000, 460 / v); filtro(s, c); filtro(s, c); }
        int n = Math.max(1, Math.round(x.length / v));
        float[] y = new float[n];
        for (int i = 0; i < n; i++) {
            double p = i * (double) v;
            int k = (int) p;
            float t = (float) (p - k);
            float a = pega(s, k - 1), b = pega(s, k), c = pega(s, k + 1), d = pega(s, k + 2);
            // curva por 4 pontos: bem mais limpa que ligar dois pontos com uma reta
            y[i] = b + 0.5f * t * (c - a + t * (2 * a - 5 * b + 4 * c - d + t * (3 * (b - c) + d - a)));
        }
        return y;
    }

    private static float pega(float[] x, int i) { return x[Math.max(0, Math.min(x.length - 1, i))]; }

    private static float[] caber(float[] x, int n) { return x.length == n ? x : java.util.Arrays.copyOf(x, n); }

    static void eco(float[] y, int taxa, double seg, float volta, int vezes) {
        int d = (int) (seg * taxa);
        float[] seco = y.clone();
        float g = volta;
        for (int k = 1; k <= vezes; k++, g *= volta) for (int i = d * k; i < y.length; i++) y[i] += seco[i - d * k] * g;
    }

    /** Sala: 6 ecos curtos em círculo e 2 que espalham (Schroeder). */
    static void reverberar(float[] y, int taxa, float dura, float mistura) {
        double[] ms = {29.7, 37.1, 41.1, 43.7, 50.3, 56.9};
        float[] m = new float[y.length];
        for (double t : ms) {
            int d = (int) (t * taxa / 1000);
            float[] b = new float[d];
            float lp = 0;
            for (int i = 0, j = 0; i < y.length; i++) {
                float v = b[j];
                lp = v * 0.65f + lp * 0.35f;       // os agudos somem primeiro, como numa sala de verdade
                b[j] = y[i] + lp * dura;
                m[i] += v / ms.length;
                if (++j == d) j = 0;
            }
        }
        for (double t : new double[]{5.0, 1.7}) {
            int d = Math.max(1, (int) (t * taxa / 1000));
            float[] b = new float[d];
            for (int i = 0, j = 0; i < m.length; i++) {
                float v = b[j], e = m[i] + v * 0.7f;
                b[j] = e;
                m[i] = v - e * 0.7f;
                if (++j == d) j = 0;
            }
        }
        for (int i = 0; i < y.length; i++) y[i] = y[i] * (1 - mistura * 0.35f) + m[i] * mistura * 2f;
    }

    static void comprimir(float[] x, int taxa, float limiar, float razao, float ganho) {
        float sobe = (float) (1 - Math.exp(-1.0 / (0.006 * taxa))), desce = (float) (1 - Math.exp(-1.0 / (0.14 * taxa)));
        float env = 0;
        for (int i = 0; i < x.length; i++) {
            float a = Math.abs(x[i]);
            env += (a - env) * (a > env ? sobe : desce);
            float g = env > limiar ? (float) Math.pow(env / limiar, 1 / razao - 1) : 1f;
            x[i] *= g * ganho;
        }
    }

    // ------------------------------------------------------------------ filtros

    static void filtro(float[] x, double[] c) {
        double x1 = 0, x2 = 0, y1 = 0, y2 = 0;
        for (int i = 0; i < x.length; i++) {
            double v = x[i], y = c[0] * v + c[1] * x1 + c[2] * x2 - c[3] * y1 - c[4] * y2;
            x2 = x1; x1 = v; y2 = y1; y1 = y;
            x[i] = (float) y;
        }
    }

    private static double w(double taxa, double f) { return 2 * Math.PI * Math.min(f, taxa * 0.46) / taxa; }

    static double[] alta(double taxa, double f) {
        double w = w(taxa, f), al = Math.sin(w) / 1.414, c = Math.cos(w), a0 = 1 + al;
        return new double[]{(1 + c) / 2 / a0, -(1 + c) / a0, (1 + c) / 2 / a0, -2 * c / a0, (1 - al) / a0};
    }

    static double[] baixa(double taxa, double f) {
        double w = w(taxa, f), al = Math.sin(w) / 1.414, c = Math.cos(w), a0 = 1 + al;
        return new double[]{(1 - c) / 2 / a0, (1 - c) / a0, (1 - c) / 2 / a0, -2 * c / a0, (1 - al) / a0};
    }

    static double[] sino(double taxa, double f, double q, double db) {
        double a = Math.pow(10, db / 40), w = w(taxa, f), al = Math.sin(w) / (2 * q), c = Math.cos(w), a0 = 1 + al / a;
        return new double[]{(1 + al * a) / a0, -2 * c / a0, (1 - al * a) / a0, -2 * c / a0, (1 - al / a) / a0};
    }

    /** Aumenta tudo o que está abaixo de f. */
    static double[] prateleira(double taxa, double f, double db) {
        double a = Math.pow(10, db / 40), w = w(taxa, f), c = Math.cos(w), al = Math.sin(w) / 2 * Math.sqrt(2), r = 2 * Math.sqrt(a) * al;
        double a0 = (a + 1) + (a - 1) * c + r;
        return new double[]{a * ((a + 1) - (a - 1) * c + r) / a0, 2 * a * ((a - 1) - (a + 1) * c) / a0, a * ((a + 1) - (a - 1) * c - r) / a0,
            -2 * ((a - 1) + (a + 1) * c) / a0, ((a + 1) + (a - 1) * c - r) / a0};
    }
}
