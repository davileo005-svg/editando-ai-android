# Editando.ai - regras do R8 (ofuscação do APK)

# Whisper: as funções nativas (C++) procuram a classe e os métodos pelo nome.
-keep class ai.editando.app.Whisper { *; }
-keepclasseswithmembernames,includedescriptorclasses class * { native <methods>; }

# Trabalhos em segundo plano (WorkManager cria pelo nome da classe).
-keep class * extends androidx.work.ListenableWorker { <init>(...); }

# Relatórios de erro mais legíveis
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# ONNX Runtime (separador de voz): o código nativo procura as classes Java pelo nome.
-keep class ai.onnxruntime.** { *; }

# Kit do Criador: codificador de MP3 (JNI)
-keep class ai.editando.app.kit.Mp3 { *; }

# Login com o Google (Credential Manager)
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** {
  *;
}
