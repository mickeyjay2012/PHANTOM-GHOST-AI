#include <jni.h>
#include <algorithm>
#include <mutex>
#include <string>
#include <cstdint>
#include <vector>

#include "llama.h"

namespace {
std::once_flag backend_once;
std::mutex runtime_mutex;
llama_model * g_model = nullptr;
llama_context * g_context = nullptr;
std::string g_model_path;

void unload_locked() {
    if (g_context != nullptr) {
        llama_free(g_context);
        g_context = nullptr;
    }
    if (g_model != nullptr) {
        llama_model_free(g_model);
        g_model = nullptr;
    }
    g_model_path.clear();
}

std::string from_java(JNIEnv * env, jstring value) {
    if (value == nullptr) return {};
    const jchar * chars = env->GetStringChars(value, nullptr);
    if (chars == nullptr) return {};
    const jsize length = env->GetStringLength(value);
    std::string result;
    result.reserve(static_cast<size_t>(length) * 3);
    for (jsize i = 0; i < length; ++i) {
        uint32_t codepoint = chars[i];
        if (codepoint >= 0xD800 && codepoint <= 0xDBFF &&
            i + 1 < length && chars[i + 1] >= 0xDC00 && chars[i + 1] <= 0xDFFF) {
            codepoint = 0x10000 + ((codepoint - 0xD800) << 10) + (chars[++i] - 0xDC00);
        } else if (codepoint >= 0xD800 && codepoint <= 0xDFFF) {
            codepoint = 0xFFFD;
        }
        if (codepoint <= 0x7F) {
            result.push_back(static_cast<char>(codepoint));
        } else if (codepoint <= 0x7FF) {
            result.push_back(static_cast<char>(0xC0 | (codepoint >> 6)));
            result.push_back(static_cast<char>(0x80 | (codepoint & 0x3F)));
        } else if (codepoint <= 0xFFFF) {
            result.push_back(static_cast<char>(0xE0 | (codepoint >> 12)));
            result.push_back(static_cast<char>(0x80 | ((codepoint >> 6) & 0x3F)));
            result.push_back(static_cast<char>(0x80 | (codepoint & 0x3F)));
        } else {
            result.push_back(static_cast<char>(0xF0 | (codepoint >> 18)));
            result.push_back(static_cast<char>(0x80 | ((codepoint >> 12) & 0x3F)));
            result.push_back(static_cast<char>(0x80 | ((codepoint >> 6) & 0x3F)));
            result.push_back(static_cast<char>(0x80 | (codepoint & 0x3F)));
        }
    }
    env->ReleaseStringChars(value, chars);
    return result;
}

jstring to_java(JNIEnv * env, const std::string & value) {
    std::vector<jchar> utf16;
    utf16.reserve(value.size());
    size_t i = 0;
    while (i < value.size()) {
        const uint8_t first = static_cast<uint8_t>(value[i]);
        uint32_t codepoint = 0xFFFD;
        size_t width = 1;
        if (first <= 0x7F) {
            codepoint = first;
        } else if ((first & 0xE0) == 0xC0 && i + 1 < value.size()) {
            const uint8_t b1 = static_cast<uint8_t>(value[i + 1]);
            if ((b1 & 0xC0) == 0x80) {
                codepoint = ((first & 0x1F) << 6) | (b1 & 0x3F);
                width = codepoint >= 0x80 ? 2 : 1;
                if (width == 1) codepoint = 0xFFFD;
            }
        } else if ((first & 0xF0) == 0xE0 && i + 2 < value.size()) {
            const uint8_t b1 = static_cast<uint8_t>(value[i + 1]);
            const uint8_t b2 = static_cast<uint8_t>(value[i + 2]);
            if ((b1 & 0xC0) == 0x80 && (b2 & 0xC0) == 0x80) {
                const uint32_t candidate = ((first & 0x0F) << 12) | ((b1 & 0x3F) << 6) | (b2 & 0x3F);
                if (candidate >= 0x800 && !(candidate >= 0xD800 && candidate <= 0xDFFF)) {
                    codepoint = candidate;
                    width = 3;
                }
            }
        } else if ((first & 0xF8) == 0xF0 && i + 3 < value.size()) {
            const uint8_t b1 = static_cast<uint8_t>(value[i + 1]);
            const uint8_t b2 = static_cast<uint8_t>(value[i + 2]);
            const uint8_t b3 = static_cast<uint8_t>(value[i + 3]);
            if ((b1 & 0xC0) == 0x80 && (b2 & 0xC0) == 0x80 && (b3 & 0xC0) == 0x80) {
                const uint32_t candidate = ((first & 0x07) << 18) | ((b1 & 0x3F) << 12) |
                                           ((b2 & 0x3F) << 6) | (b3 & 0x3F);
                if (candidate >= 0x10000 && candidate <= 0x10FFFF) {
                    codepoint = candidate;
                    width = 4;
                }
            }
        }
        i += width;
        if (codepoint <= 0xFFFF) {
            utf16.push_back(static_cast<jchar>(codepoint));
        } else {
            codepoint -= 0x10000;
            utf16.push_back(static_cast<jchar>(0xD800 + (codepoint >> 10)));
            utf16.push_back(static_cast<jchar>(0xDC00 + (codepoint & 0x3FF)));
        }
    }
    return env->NewString(utf16.data(), static_cast<jsize>(utf16.size()));
}

std::string format_chat(const std::vector<std::string> & roles,
                        const std::vector<std::string> & contents) {
    std::vector<llama_chat_message> messages;
    messages.reserve(roles.size());
    for (size_t i = 0; i < roles.size(); ++i) {
        messages.push_back({roles[i].c_str(), contents[i].c_str()});
    }

    const char * tmpl = llama_model_chat_template(g_model, nullptr);
    if (tmpl == nullptr) {
        return {};
    }

    const int32_t required = llama_chat_apply_template(
        tmpl, messages.data(), messages.size(), true, nullptr, 0
    );
    if (required <= 0 || required > 256 * 1024) {
        return {};
    }

    std::vector<char> buffer(static_cast<size_t>(required) + 1, '\0');
    const int32_t written = llama_chat_apply_template(
        tmpl, messages.data(), messages.size(), true,
        buffer.data(), static_cast<int32_t>(buffer.size())
    );
    if (written < 0 || written > required) {
        return {};
    }
    return std::string(buffer.data(), static_cast<size_t>(written));
}

bool decode_tokens(llama_context * context,
                   const std::vector<llama_token> & tokens) {
    if (tokens.empty()) return false;
    llama_batch_ext * batch = llama_batch_ext_init(context);
    if (batch == nullptr) return false;

    bool ok = true;
    for (size_t i = 0; i < tokens.size(); ++i) {
        const int32_t index = llama_batch_ext_add_token(batch, 0, tokens[i]);
        if (index < 0) {
            ok = false;
            break;
        }
        const llama_pos position = static_cast<llama_pos>(i);
        if (!llama_batch_ext_set_pos(batch, index, &position)) {
            ok = false;
            break;
        }
    }

    if (ok) {
        ok = llama_batch_ext_set_output_logits(
            batch, static_cast<int32_t>(tokens.size() - 1), true
        );
    }
    if (ok) {
        ok = llama_process(context, LLAMA_PROCESS_TYPE_DECODE, batch) == 0;
    }
    llama_batch_ext_free(batch);
    return ok;
}

bool decode_next(llama_context * context, llama_token token, llama_pos position) {
    llama_batch_ext * batch = llama_batch_ext_init(context);
    if (batch == nullptr) return false;
    const int32_t index = llama_batch_ext_add_token(batch, 0, token);
    bool ok = index >= 0;
    if (ok) ok = llama_batch_ext_set_pos(batch, index, &position);
    if (ok) ok = llama_batch_ext_set_output_logits(batch, index, true);
    if (ok) ok = llama_process(context, LLAMA_PROCESS_TYPE_DECODE, batch) == 0;
    llama_batch_ext_free(batch);
    return ok;
}
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_phantomghost_ai_brain_LlamaCppRuntime_nativeRuntimeInfo(
        JNIEnv * env, jobject /* thiz */) {
    std::call_once(backend_once, []() { llama_backend_init(); });
    const char * info = llama_print_system_info();
    return env->NewStringUTF(info == nullptr ? "llama.cpp native runtime loaded" : info);
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_phantomghost_ai_brain_LlamaCppRuntime_nativeLoadModel(
        JNIEnv * env, jobject /* thiz */, jstring jpath, jint jthreads, jint jcontext) {
    const std::string path = from_java(env, jpath);
    if (path.empty()) return env->NewStringUTF("Model path is empty.");

    std::lock_guard<std::mutex> lock(runtime_mutex);
    if (g_model != nullptr && g_context != nullptr && g_model_path == path) {
        return env->NewStringUTF("OK");
    }
    unload_locked();
    std::call_once(backend_once, []() { llama_backend_init(); });

    try {
        llama_model_params model_params = llama_model_default_params();
        model_params.n_gpu_layers = 0;
        g_model = llama_model_load_from_file(path.c_str(), model_params);
        if (g_model == nullptr) {
            return env->NewStringUTF("llama.cpp could not load this GGUF model.");
        }

        llama_context_params context_params = llama_context_default_params();
        const uint32_t context_size = static_cast<uint32_t>(
            std::clamp(jcontext, 512, 4096)
        );
        const int32_t threads = std::clamp(jthreads, 1, 16);
        context_params.n_ctx = context_size;
        context_params.n_batch = context_size;
        context_params.n_ubatch = std::min<uint32_t>(128, context_size);
        context_params.n_threads = threads;
        context_params.n_threads_batch = threads;
        context_params.no_perf = true;
        context_params.flash_attn_type = LLAMA_FLASH_ATTN_TYPE_DISABLED;

        g_context = llama_init_from_model(g_model, context_params);
        if (g_context == nullptr) {
            unload_locked();
            return env->NewStringUTF("llama.cpp could not allocate the model context. Try closing other apps or using a smaller context.");
        }
        g_model_path = path;
        return env->NewStringUTF("OK");
    } catch (...) {
        unload_locked();
        return env->NewStringUTF("Unexpected native error while loading the model.");
    }
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_phantomghost_ai_brain_LlamaCppRuntime_nativeGenerate(
        JNIEnv * env, jobject /* thiz */,
        jobjectArray jroles, jobjectArray jcontents, jint jmax_tokens) {
    std::lock_guard<std::mutex> lock(runtime_mutex);
    if (g_model == nullptr || g_context == nullptr) {
        return env->NewStringUTF("ERROR: Offline model is not loaded.");
    }
    if (jroles == nullptr || jcontents == nullptr) {
        return env->NewStringUTF("ERROR: Chat history is missing.");
    }

    const jsize count = std::min(env->GetArrayLength(jroles), env->GetArrayLength(jcontents));
    if (count <= 0 || count > 16) {
        return env->NewStringUTF("ERROR: Chat history must contain between 1 and 16 messages.");
    }

    std::vector<std::string> roles;
    std::vector<std::string> contents;
    roles.reserve(static_cast<size_t>(count));
    contents.reserve(static_cast<size_t>(count));
    for (jsize i = 0; i < count; ++i) {
        auto role = static_cast<jstring>(env->GetObjectArrayElement(jroles, i));
        auto content = static_cast<jstring>(env->GetObjectArrayElement(jcontents, i));
        roles.push_back(from_java(env, role));
        contents.push_back(from_java(env, content));
        if (role != nullptr) env->DeleteLocalRef(role);
        if (content != nullptr) env->DeleteLocalRef(content);
        if (roles.back() != "system" && roles.back() != "user" && roles.back() != "assistant") {
            return env->NewStringUTF("ERROR: Unsupported chat role.");
        }
        if (contents.back().size() > 12000) {
            return env->NewStringUTF("ERROR: A chat message is too long.");
        }
    }

    const std::string prompt = format_chat(roles, contents);
    if (prompt.empty()) {
        return env->NewStringUTF("ERROR: The model has no compatible embedded chat template, or prompt formatting failed.");
    }

    const llama_vocab * vocab = llama_model_get_vocab(g_model);
    const int32_t token_count = llama_tokenize(
        vocab, prompt.c_str(), static_cast<int32_t>(prompt.size()),
        nullptr, 0, true, true
    );
    if (token_count >= 0 || token_count == INT32_MIN) {
        return env->NewStringUTF("ERROR: Could not size the tokenized prompt.");
    }
    std::vector<llama_token> tokens(static_cast<size_t>(-token_count));
    const int32_t actual_tokens = llama_tokenize(
        vocab, prompt.c_str(), static_cast<int32_t>(prompt.size()),
        tokens.data(), static_cast<int32_t>(tokens.size()), true, true
    );
    if (actual_tokens <= 0) {
        return env->NewStringUTF("ERROR: Prompt tokenization failed.");
    }
    tokens.resize(static_cast<size_t>(actual_tokens));

    const uint32_t context_size = llama_n_ctx(g_context);
    const int max_tokens = std::clamp(jmax_tokens, 1, 256);
    if (tokens.size() + static_cast<size_t>(max_tokens) >= context_size) {
        return env->NewStringUTF("ERROR: Conversation is too long for the current 2048-token context. Shorten the history and try again.");
    }

    llama_memory_clear(llama_get_memory(g_context), true);
    if (!decode_tokens(g_context, tokens)) {
        return env->NewStringUTF("ERROR: The model failed while processing the prompt.");
    }

    llama_sampler_chain_params sampler_params = llama_sampler_chain_default_params();
    sampler_params.no_perf = true;
    llama_sampler * sampler = llama_sampler_chain_init(sampler_params);
    if (sampler == nullptr) {
        return env->NewStringUTF("ERROR: Could not initialize text sampling.");
    }
    llama_sampler * top_k = llama_sampler_init_top_k(40);
    llama_sampler * top_p = llama_sampler_init_top_p(0.90f, 1);
    llama_sampler * temperature = llama_sampler_init_temp(0.70f);
    llama_sampler * distribution = llama_sampler_init_dist(LLAMA_DEFAULT_SEED);
    if (top_k == nullptr || top_p == nullptr || temperature == nullptr || distribution == nullptr) {
        if (top_k != nullptr) llama_sampler_free(top_k);
        if (top_p != nullptr) llama_sampler_free(top_p);
        if (temperature != nullptr) llama_sampler_free(temperature);
        if (distribution != nullptr) llama_sampler_free(distribution);
        llama_sampler_free(sampler);
        return env->NewStringUTF("ERROR: Could not configure text sampling.");
    }
    llama_sampler_chain_add(sampler, top_k);
    llama_sampler_chain_add(sampler, top_p);
    llama_sampler_chain_add(sampler, temperature);
    llama_sampler_chain_add(sampler, distribution);

    std::string output;
    llama_pos position = static_cast<llama_pos>(tokens.size());
    for (int i = 0; i < max_tokens; ++i) {
        const llama_token next = llama_sampler_sample(sampler, g_context, -1);
        if (llama_vocab_is_eog(vocab, next)) break;

        char piece[256];
        int32_t piece_size = llama_token_to_piece(vocab, next, piece, sizeof(piece), 0, false);
        if (piece_size < 0) {
            std::vector<char> larger(static_cast<size_t>(-piece_size) + 1, '\0');
            piece_size = llama_token_to_piece(vocab, next, larger.data(),
                                              static_cast<int32_t>(larger.size()), 0, false);
            if (piece_size < 0) {
                llama_sampler_free(sampler);
                return env->NewStringUTF("ERROR: Could not decode generated text.");
            }
            output.append(larger.data(), static_cast<size_t>(piece_size));
        } else if (piece_size > 0) {
            output.append(piece, static_cast<size_t>(piece_size));
        }

        ++position;
        if (i + 1 < max_tokens && !decode_next(g_context, next, position - 1)) {
            llama_sampler_free(sampler);
            return env->NewStringUTF("ERROR: Native token generation failed.");
        }
    }

    llama_sampler_free(sampler);
    if (output.empty()) {
        return env->NewStringUTF("The model finished without producing visible text. Please try a different prompt.");
    }
    return to_java(env, output);
}

extern "C"
JNIEXPORT void JNICALL
Java_com_phantomghost_ai_brain_LlamaCppRuntime_nativeUnloadModel(
        JNIEnv * /*env*/, jobject /*thiz*/) {
    std::lock_guard<std::mutex> lock(runtime_mutex);
    unload_locked();
}
