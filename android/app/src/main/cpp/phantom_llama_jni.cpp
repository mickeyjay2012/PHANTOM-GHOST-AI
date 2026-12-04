#include <jni.h>
#include <mutex>
#include <string>

#include "llama.h"

namespace {
std::once_flag backend_once;
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_phantomghost_ai_brain_LlamaCppRuntime_nativeRuntimeInfo(
        JNIEnv *env,
        jobject /* thiz */) {
    std::call_once(backend_once, []() {
        llama_backend_init();
    });

    const char *info = llama_print_system_info();
    return env->NewStringUTF(info == nullptr ? "llama.cpp native runtime loaded" : info);
}
