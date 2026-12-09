// Ponte entre o app (Kotlin) e o Whisper, que reconhece a fala dentro do celular.
#include <jni.h>
#include <atomic>
#include <string>
#include "whisper.h"

static std::atomic<int> g_progresso{0};
static std::atomic<bool> g_parar{false};

extern "C" {

JNIEXPORT jlong JNICALL
Java_ai_editando_app_Whisper_carregar(JNIEnv *env, jobject, jstring caminho) {
    const char *p = env->GetStringUTFChars(caminho, nullptr);
    whisper_context_params cp = whisper_context_default_params();
    cp.use_gpu = false;
    whisper_context *ctx = whisper_init_from_file_with_params(p, cp);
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

// Devolve uma linha por palavra: inicio<TAB>fim<TAB>texto (tempos em centésimos de segundo).
JNIEXPORT jbyteArray JNICALL
Java_ai_editando_app_Whisper_transcrever(JNIEnv *env, jobject, jlong ptr, jfloatArray audio,
                                         jstring idioma, jstring prompt, jint threads, jboolean caprichar) {
    auto *ctx = reinterpret_cast<whisper_context *>(ptr);
    const char *lang = env->GetStringUTFChars(idioma, nullptr);
    const char *pr = env->GetStringUTFChars(prompt, nullptr);
    jsize n = env->GetArrayLength(audio);
    jfloat *dados = env->GetFloatArrayElements(audio, nullptr);

    g_progresso.store(0);
    g_parar.store(false);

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
        for (int i = 0; i < segs; i++) {
            saida += std::to_string(whisper_full_get_segment_t0(ctx, i));
            saida += '\t';
            saida += std::to_string(whisper_full_get_segment_t1(ctx, i));
            saida += '\t';
            saida += whisper_full_get_segment_text(ctx, i);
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
