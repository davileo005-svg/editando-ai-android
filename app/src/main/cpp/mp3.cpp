// Ponte entre o app e o LAME (codificador de MP3). O LAME fica numa biblioteca
// separada (libmp3lame.so), como pede a licença LGPL dele.
#include <jni.h>
#include <vector>
#include "lame.h"

extern "C" {

JNIEXPORT jlong JNICALL
Java_ai_editando_app_kit_Mp3_abrir(JNIEnv *, jclass, jint taxa, jint kbps) {
    lame_t l = lame_init();
    if (!l) return 0;
    lame_set_in_samplerate(l, taxa);
    lame_set_num_channels(l, 2);
    lame_set_mode(l, JOINT_STEREO);
    lame_set_VBR(l, vbr_off);
    lame_set_brate(l, kbps);
    lame_set_quality(l, 2); // 2 = alta qualidade (0 é mais lento sem ganho audível)
    if (lame_init_params(l) < 0) {
        lame_close(l);
        return 0;
    }
    return reinterpret_cast<jlong>(l);
}

JNIEXPORT jbyteArray JNICALL
Java_ai_editando_app_kit_Mp3_codificar(JNIEnv *env, jclass, jlong h, jfloatArray esq, jfloatArray dir, jint n) {
    auto l = reinterpret_cast<lame_t>(h);
    std::vector<unsigned char> buf((size_t) (1.25 * n) + 7200);
    jfloat *e = env->GetFloatArrayElements(esq, nullptr);
    jfloat *d = env->GetFloatArrayElements(dir, nullptr);
    int bytes = lame_encode_buffer_ieee_float(l, e, d, n, buf.data(), (int) buf.size());
    env->ReleaseFloatArrayElements(esq, e, JNI_ABORT);
    env->ReleaseFloatArrayElements(dir, d, JNI_ABORT);
    if (bytes < 0) bytes = 0;
    jbyteArray r = env->NewByteArray(bytes);
    env->SetByteArrayRegion(r, 0, bytes, reinterpret_cast<const jbyte *>(buf.data()));
    return r;
}

JNIEXPORT jbyteArray JNICALL
Java_ai_editando_app_kit_Mp3_terminar(JNIEnv *env, jclass, jlong h) {
    auto l = reinterpret_cast<lame_t>(h);
    std::vector<unsigned char> buf(16384);
    int bytes = lame_encode_flush(l, buf.data(), (int) buf.size());
    lame_close(l);
    if (bytes < 0) bytes = 0;
    jbyteArray r = env->NewByteArray(bytes);
    env->SetByteArrayRegion(r, 0, bytes, reinterpret_cast<const jbyte *>(buf.data()));
    return r;
}

JNIEXPORT void JNICALL
Java_ai_editando_app_kit_Mp3_descartar(JNIEnv *, jclass, jlong h) {
    if (h != 0) lame_close(reinterpret_cast<lame_t>(h));
}

}
