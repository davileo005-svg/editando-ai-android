// Ponte entre o app (Kotlin) e o Whisper, que reconhece a fala dentro do celular.
#include <jni.h>
#include <atomic>
#include <string>
#include <vector>
#include "whisper.h"

static std::atomic<int> g_progresso{0};
static std::atomic<bool> g_parar{false};

extern "C" {

JNIEXPORT jlong JNICALL
Java_ai_editando_app_Whisper_carregar(JNIEnv *env, jobject, jstring caminho) {
    const char *p = env->GetStringUTFChars(caminho, nullptr);
    // Só aqui o pedido de parar é esquecido: se zerasse a cada vídeo, um "parar" dado na troca de um para o outro se perdia.
    g_parar.store(false);
    whisper_context_params cp = whisper_context_default_params();
    cp.use_gpu = false;
    // Alinhamento DTW: acha o momento exato de cada palavra (a legenda acompanha a fala).
    std::string arquivo(p);
    cp.dtw_token_timestamps = true;
    cp.dtw_aheads_preset = arquivo.find("small") != std::string::npos ? WHISPER_AHEADS_SMALL : WHISPER_AHEADS_BASE;
    whisper_context *ctx = whisper_init_from_file_with_params(p, cp);
    if (ctx == nullptr) {
        // Se o celular não aguentar o alinhamento, carrega do jeito antigo.
        cp.dtw_token_timestamps = false;
        ctx = whisper_init_from_file_with_params(p, cp);
    }
    env->ReleaseStringUTFChars(caminho, p);
    return reinterpret_cast<jlong>(ctx);
}

JNIEXPORT void JNICALL
Java_ai_editando_app_Whisper_liberar(JNIEnv *, jobject, jlong ctx) {
    if (ctx != 0) whisper_free(reinterpret_cast<whisper_context *>(ctx));
}

JNIEXPORT jint JNICALL
Java_ai_editando_app_Whisper_progresso(JNIEnv *, jobject) {
    return g_progresso.load();
}

JNIEXPORT void JNICALL
Java_ai_editando_app_Whisper_cancelar(JNIEnv *, jobject) {
    g_parar.store(true);
}

// Devolve uma linha por palavra: inicio<TAB>fim<TAB>texto<TAB>certeza<TAB>chance de não ter fala (tempos em centésimos de segundo).
JNIEXPORT jbyteArray JNICALL
Java_ai_editando_app_Whisper_transcrever(JNIEnv *env, jobject, jlong ptr, jfloatArray audio,
                                         jstring idioma, jstring prompt, jint threads, jboolean caprichar) {
    auto *ctx = reinterpret_cast<whisper_context *>(ptr);
    const char *lang = env->GetStringUTFChars(idioma, nullptr);
    const char *pr = env->GetStringUTFChars(prompt, nullptr);
    jsize n = env->GetArrayLength(audio);
    jfloat *dados = env->GetFloatArrayElements(audio, nullptr);

    g_progresso.store(0);

    // "Corrigir automaticamente": busca mais cuidadosa (mais lenta, menos erros).
    whisper_full_params wp = whisper_full_default_params(caprichar ? WHISPER_SAMPLING_BEAM_SEARCH : WHISPER_SAMPLING_GREEDY);
    if (caprichar) wp.beam_search.beam_size = 4;
    wp.n_threads = threads;
    wp.language = lang;
    wp.translate = false;
    wp.print_progress = false;
    wp.print_realtime = false;
    wp.print_special = false;
    wp.print_timestamps = false;
    wp.token_timestamps = true;
    wp.max_len = 1;
    wp.split_on_word = true;
    wp.no_context = true;
    wp.suppress_blank = true;
    if (pr[0] != 0) wp.initial_prompt = pr;
    wp.progress_callback = [](whisper_context *, whisper_state *, int p, void *) { g_progresso.store(p); };
    wp.abort_callback = [](void *) -> bool { return g_parar.load(); };

    std::string saida;
    if (whisper_full(ctx, wp, dados, n) == 0) {
        const int segs = whisper_full_n_segments(ctx);
        const whisper_token fimTexto = whisper_token_eot(ctx);
        // Início de cada palavra pelo DTW (mais preciso); se não tiver, usa o tempo do segmento.
        std::vector<int64_t> ini(segs), fim(segs);
        for (int i = 0; i < segs; i++) {
            int64_t t0 = whisper_full_get_segment_t0(ctx, i);
            int64_t t1 = whisper_full_get_segment_t1(ctx, i);
            int64_t dtw = -1;
            const int nt = whisper_full_n_tokens(ctx, i);
            for (int k = 0; k < nt; k++) {
                whisper_token_data td = whisper_full_get_token_data(ctx, i, k);
                if (td.id >= fimTexto) continue; // tokens especiais
                if (td.t_dtw >= 0) { dtw = td.t_dtw; break; }
            }
            // só confia no DTW se ele não fugir muito do segmento
            if (dtw >= 0 && dtw >= t0 - 60 && dtw <= t1 + 60) t0 = dtw;
            ini[i] = t0;
            fim[i] = t1;
        }
        float semFala = 0.0f;
        for (int i = 0; i < segs; i++) {
            int64_t a = ini[i];
            int64_t b = fim[i];
            if (i + 1 < segs && ini[i + 1] > a && b > ini[i + 1]) b = ini[i + 1];
            if (b <= a) b = a + 10;
            saida += std::to_string(a);
            saida += '\t';
            saida += std::to_string(b);
            saida += '\t';
            std::string texto = whisper_full_get_segment_text(ctx, i);
            for (char &ch : texto) if (ch == '\t' || ch == '\n') ch = ' ';
            saida += texto;
            // quanta certeza ele tem desta palavra
            float soma = 0.0f;
            int quantos = 0;
            const int nt = whisper_full_n_tokens(ctx, i);
            for (int k = 0; k < nt; k++) {
                if (whisper_full_get_token_id(ctx, i, k) >= fimTexto) continue;
                soma += whisper_full_get_token_p(ctx, i, k);
                quantos++;
            }
            // só a primeira palavra de cada trecho traz este número: vale para as outras até o próximo
            const float np = whisper_full_get_segment_no_speech_prob(ctx, i);
            if (np > 0.0f) semFala = np;
            saida += '\t';
            saida += std::to_string(quantos > 0 ? soma / quantos : 1.0f);
            saida += '\t';
            saida += std::to_string(semFala);
            saida += '\n';
        }
    }

    env->ReleaseFloatArrayElements(audio, dados, JNI_ABORT);
    env->ReleaseStringUTFChars(idioma, lang);
    env->ReleaseStringUTFChars(prompt, pr);

    jbyteArray r = env->NewByteArray((jsize) saida.size());
    env->SetByteArrayRegion(r, 0, (jsize) saida.size(), reinterpret_cast<const jbyte *>(saida.data()));
    return r;
}

}
