// The only native code of Saku AI: a thin layer between LlamaNative.kt and llama.cpp.
// Calls other than nativeStop are serialized by LlamaEngine.
#include <jni.h>
#include <android/log.h>

#include <algorithm>
#include <atomic>
#include <chrono>
#include <string>
#include <vector>

#include "chat.h"
#include "common.h"
#include "llama.h"
#include "mtmd.h"
#include "mtmd-helper.h"

#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, "SakuAI", __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, "SakuAI", __VA_ARGS__)

namespace {

constexpr int BATCH_SIZE = 512;

std::atomic<bool> g_stop{false};

using Clock = std::chrono::steady_clock;

double ms_since(Clock::time_point start) {
    return std::chrono::duration<double, std::milli>(Clock::now() - start).count();
}

struct Session {
    llama_model * model = nullptr;
    llama_context * ctx = nullptr;
    llama_batch_ext * batch = nullptr;
    llama_sampler * sampler = nullptr;
    common_chat_templates_ptr templates;
    mtmd::context_ptr mtmd; // the "describe this photo" vision encoder, null until nativeLoadVision succeeds

    int threads = 0; // kept to size mtmd's own context the same way as the text model

    std::string think_start;
    std::string think_end;
    bool think_open = false; // the prompt already opened the thinking block

    llama_pos position = 0;
    int generated = 0;
    int max_tokens = 0;
    int prompt_tokens = 0;
    double prompt_ms = 0;
    double generate_ms = 0;

    ~Session() {
        // Freed first and explicitly: mtmd must not outlive the text model/context it was built from.
        mtmd.reset();
        if (sampler) llama_sampler_free(sampler);
        if (batch) llama_batch_ext_free(batch);
        templates.reset();
        if (ctx) llama_free(ctx);
        if (model) llama_model_free(model);
    }
};

// Decodes tokens at the current position; only the last one produces logits.
int decode(Session & s, const llama_token * tokens, int count) {
    llama_batch_ext_clear(s.batch);
    for (int i = 0; i < count; i++) {
        const int32_t index = llama_batch_ext_add_token(s.batch, 0, tokens[i]);
        const llama_pos pos = s.position + i;
        llama_batch_ext_set_pos(s.batch, index, &pos);
    }
    llama_batch_ext_set_output_logits(s.batch, count - 1, true);
    const int result = llama_process(s.ctx, LLAMA_PROCESS_TYPE_DECODE, s.batch);
    if (result == 0) s.position += count;
    return result;
}

} // namespace

// Temperature 0 always picks the most likely token.
llama_sampler * make_sampler(float temperature) {
    llama_sampler * sampler = llama_sampler_chain_init(llama_sampler_chain_default_params());
    if (temperature <= 0) {
        llama_sampler_chain_add(sampler, llama_sampler_init_greedy());
        return sampler;
    }
    llama_sampler_chain_add(sampler, llama_sampler_init_top_k(40));
    llama_sampler_chain_add(sampler, llama_sampler_init_top_p(0.9f, 1));
    llama_sampler_chain_add(sampler, llama_sampler_init_temp(temperature));
    llama_sampler_chain_add(sampler, llama_sampler_init_dist(LLAMA_DEFAULT_SEED));
    return sampler;
}

// Small models drift into the language of earlier messages; this keeps each answer in the
// language of the question it answers. The chat shows plain text, so LaTeX would appear raw
// (the app also rewrites any LaTeX that slips through).
constexpr const char * LANGUAGE_RULE =
    "Always reply in the same language as the user's latest message. "
    "Write math as plain text (for example 3 × 10^15 or 9.9 / 3), never LaTeX. "
    "You have no internet access and no information past your training data: never claim to have "
    "searched or browsed the internet, and never state a current date, score, price, or office-holder "
    "as settled fact. If asked to search, browse, or for live or current information, say plainly that "
    "you cannot access the internet directly, and tell the user to use this app's own \"Cari berita\" or "
    "\"Baca halaman web\" feature instead.";

// Renders [messages] with LANGUAGE_RULE as a system message in front. It is added here, not
// stored in the conversation, so dropping old messages never drops it. A template that rejects
// system messages gets the plain conversation instead of failing the whole answer.
common_chat_params apply_template(Session & s, const std::vector<common_chat_msg> & messages, bool think, bool reasoning) {
    common_chat_templates_inputs inputs;
    inputs.add_generation_prompt = true;
    inputs.enable_thinking = think;
    if (reasoning) inputs.reasoning_format = COMMON_REASONING_FORMAT_DEEPSEEK;
    common_chat_msg system;
    system.role = "system";
    system.content = LANGUAGE_RULE;
    inputs.messages.reserve(messages.size() + 1);
    inputs.messages.push_back(system);
    inputs.messages.insert(inputs.messages.end(), messages.begin(), messages.end());
    try {
        return common_chat_templates_apply(s.templates.get(), inputs);
    } catch (const std::exception & e) {
        LOGI("template rejected the system message, answering without it: %s", e.what());
        inputs.messages = messages;
        return common_chat_templates_apply(s.templates.get(), inputs);
    }
}

extern "C" {

JNIEXPORT void JNICALL
Java_com_ald_sakuai_engine_LlamaNative_nativeInit(JNIEnv * env, jobject, jstring lib_dir) {
    const char * dir = env->GetStringUTFChars(lib_dir, nullptr);
    // llama.cpp prints to stderr, which Android discards; keep its warnings and errors in logcat.
    llama_log_set([](ggml_log_level level, const char * text, void *) {
        if (level == GGML_LOG_LEVEL_ERROR) {
            LOGE("%s", text);
        } else if (level == GGML_LOG_LEVEL_WARN) {
            LOGI("%s", text);
        }
    }, nullptr);
    ggml_backend_load_all_from_path(dir);
    env->ReleaseStringUTFChars(lib_dir, dir);
    llama_backend_init();
}

JNIEXPORT jlong JNICALL
Java_com_ald_sakuai_engine_LlamaNative_nativeLoad(
        JNIEnv * env, jobject, jstring model_path, jint threads, jint context_size) {
    const char * chars = env->GetStringUTFChars(model_path, nullptr);
    const std::string path = chars;
    env->ReleaseStringUTFChars(model_path, chars);

    auto * s = new Session();
    try {
        llama_model_params model_params = llama_model_default_params();
        model_params.n_gpu_layers = 0;
        s->model = llama_model_load_from_file(path.c_str(), model_params);
        if (!s->model) throw std::runtime_error("cannot load model file");

        llama_context_params ctx_params = llama_context_default_params();
        ctx_params.n_ctx = context_size;
        ctx_params.n_batch = BATCH_SIZE;
        ctx_params.n_ubatch = BATCH_SIZE;
        ctx_params.n_threads = threads;
        ctx_params.n_threads_batch = threads;
        s->ctx = llama_init_from_model(s->model, ctx_params);
        if (!s->ctx) throw std::runtime_error("cannot create context (not enough memory?)");
        llama_set_abort_callback(s->ctx, [](void *) { return g_stop.load(); }, nullptr);

        s->batch = llama_batch_ext_init(s->ctx);
        s->templates = common_chat_templates_init(s->model, "");
        s->threads = threads;

    } catch (const std::exception & e) {
        LOGE("load failed: %s", e.what());
        delete s;
        return 0;
    }
    LOGI("model loaded, %d threads, context %d", threads, context_size);
    return reinterpret_cast<jlong>(s);
}

JNIEXPORT void JNICALL
Java_com_ald_sakuai_engine_LlamaNative_nativeFree(JNIEnv *, jobject, jlong handle) {
    delete reinterpret_cast<Session *>(handle);
}

// Loads the vision encoder ("mmproj") for the "describe this photo" feature. The model
// itself must already be loaded via nativeLoad. Returns false if the file is missing or
// does not match this model (the feature is simply unavailable; nothing else is affected).
JNIEXPORT jboolean JNICALL
Java_com_ald_sakuai_engine_LlamaNative_nativeLoadVision(
        JNIEnv * env, jobject, jlong handle, jstring mmproj_path) {
    Session & s = *reinterpret_cast<Session *>(handle);
    const char * chars = env->GetStringUTFChars(mmproj_path, nullptr);
    const std::string path = chars;
    env->ReleaseStringUTFChars(mmproj_path, chars);

    mtmd_context_params params = mtmd_context_params_default();
    params.use_gpu = false;
    params.n_threads = s.threads;
    s.mtmd.reset(mtmd_init_from_file(path.c_str(), s.model, params));
    if (!s.mtmd) LOGE("vision model load failed: %s", path.c_str());
    return s.mtmd != nullptr;
}

JNIEXPORT void JNICALL
Java_com_ald_sakuai_engine_LlamaNative_nativeResetStop(JNIEnv *, jobject) {
    g_stop = false;
}

JNIEXPORT void JNICALL
Java_com_ald_sakuai_engine_LlamaNative_nativeStop(JNIEnv *, jobject) {
    g_stop = true;
}

// Reads the conversation (UTF-8 bytes per message). Returns 0, 1 if stopped, or a negative error code.
// When the conversation no longer fits, the oldest messages are left out.
JNIEXPORT jint JNICALL
Java_com_ald_sakuai_engine_LlamaNative_nativeStart(
        JNIEnv * env, jobject, jlong handle, jbooleanArray from_user, jobjectArray contents,
        jboolean think, jint max_tokens, jfloat temperature) {
    Session & s = *reinterpret_cast<Session *>(handle);

    std::vector<common_chat_msg> messages(env->GetArrayLength(contents));
    std::vector<jboolean> users(messages.size());
    env->GetBooleanArrayRegion(from_user, 0, static_cast<jsize>(users.size()), users.data());
    for (size_t i = 0; i < messages.size(); i++) {
        auto bytes = static_cast<jbyteArray>(env->GetObjectArrayElement(contents, static_cast<jsize>(i)));
        std::string text(env->GetArrayLength(bytes), '\0');
        env->GetByteArrayRegion(bytes, 0, static_cast<jsize>(text.size()), reinterpret_cast<jbyte *>(text.data()));
        env->DeleteLocalRef(bytes);
        messages[i].role = users[i] ? "user" : "assistant";
        messages[i].content = std::move(text);
    }
    if (messages.empty()) return -1;

    try {
        const llama_vocab * vocab = llama_model_get_vocab(s.model);
        const int context = static_cast<int>(llama_n_ctx(s.ctx));
        // Room left for the answer.
        const int reserve = std::min(static_cast<int>(max_tokens), context / 4);

        std::vector<llama_token> tokens;
        while (true) {
            const common_chat_params params = apply_template(s, messages, think, /*reasoning=*/true);

            // Special tokens are only recognized in template text, never in what the user typed.
            tokens.clear();
            for (const auto & part : params.prompt.parts) {
                const auto piece = common_tokenize(vocab, part.text, tokens.empty(), !part.is_input);
                tokens.insert(tokens.end(), piece.begin(), piece.end());
            }

            s.think_start = params.thinking_start_tag.empty() ? "<think>" : params.thinking_start_tag;
            s.think_end = params.thinking_end_tags.empty() ? "</think>" : params.thinking_end_tags.front();
            const size_t last = params.generation_prompt.find_last_not_of(" \n\r\t");
            const std::string tail = last == std::string::npos ? "" : params.generation_prompt.substr(0, last + 1);
            s.think_open = tail.size() >= s.think_start.size() &&
                    tail.compare(tail.size() - s.think_start.size(), s.think_start.size(), s.think_start) == 0;

            if (static_cast<int>(tokens.size()) <= context - reserve || messages.size() == 1) break;
            // Drop the oldest message, and keep the history starting with the user.
            do {
                messages.erase(messages.begin());
            } while (messages.size() > 1 && messages.front().role != "user");
        }

        const int count = static_cast<int>(tokens.size());
        if (count == 0 || count >= context) return -2; // too long

        llama_memory_clear(llama_get_memory(s.ctx), true);
        if (s.sampler) llama_sampler_free(s.sampler);
        s.sampler = make_sampler(temperature);
        s.position = 0;
        s.generated = 0;
        s.max_tokens = max_tokens;
        s.prompt_tokens = count;
        s.prompt_ms = 0;
        s.generate_ms = 0;

        const auto start = Clock::now();
        for (int i = 0; i < count; i += BATCH_SIZE) {
            if (g_stop) return 1;
            const int result = decode(s, tokens.data() + i, std::min(BATCH_SIZE, count - i));
            if (result == 2) return 1;
            if (result != 0) return -3;
        }
        s.prompt_ms = ms_since(start);
    } catch (const std::exception & e) {
        LOGE("prompt failed: %s", e.what());
        return -1;
    }
    return 0;
}

// Starts a one-shot "describe these photos" answer: the photos, one question, no history.
// After this call succeeds, nativeNext() streams the answer exactly like a text prompt does.
// Returns 0, or a negative error code: -2 the photos do not fit in the context, -4 vision not
// loaded, -5 a photo is unreadable, -6/-7 tokenize/decode failure.
JNIEXPORT jint JNICALL
Java_com_ald_sakuai_engine_LlamaNative_nativeDescribeImage(
        JNIEnv * env, jobject, jlong handle, jobjectArray images, jbyteArray prompt_bytes,
        jint max_tokens, jfloat temperature) {
    Session & s = *reinterpret_cast<Session *>(handle);
    if (!s.mtmd) return -4;

    std::string prompt(env->GetArrayLength(prompt_bytes), '\0');
    env->GetByteArrayRegion(prompt_bytes, 0, static_cast<jsize>(prompt.size()), reinterpret_cast<jbyte *>(prompt.data()));

    const jsize count = env->GetArrayLength(images);
    if (count <= 0) return -5;

    try {
        std::vector<mtmd::bitmap> bitmaps;
        bitmaps.reserve(count);
        for (jsize i = 0; i < count; i++) {
            auto bytes = static_cast<jbyteArray>(env->GetObjectArrayElement(images, i));
            std::vector<uint8_t> image(env->GetArrayLength(bytes));
            env->GetByteArrayRegion(bytes, 0, static_cast<jsize>(image.size()), reinterpret_cast<jbyte *>(image.data()));
            env->DeleteLocalRef(bytes);
            const mtmd_helper_bitmap_wrapper wrapper = mtmd_helper_bitmap_init_from_buf(
                    s.mtmd.get(), image.data(), image.size(), /*placeholder=*/false, mtmd_helper_init_opt_default());
            if (!wrapper.bitmap) return -5; // bitmaps read so far are freed by their wrappers
            bitmaps.emplace_back(wrapper.bitmap);
        }

        // One marker per photo, in order; each is replaced by that photo's tokens.
        const std::string marker = mtmd_default_marker();
        std::string content;
        for (jsize i = 0; i < count; i++) content += marker + "\n";
        std::vector<common_chat_msg> messages(1);
        messages[0].role = "user";
        messages[0].content = content + prompt;
        const common_chat_params params = apply_template(s, messages, /*think=*/false, /*reasoning=*/false);

        s.think_start = params.thinking_start_tag.empty() ? "<think>" : params.thinking_start_tag;
        s.think_end = params.thinking_end_tags.empty() ? "</think>" : params.thinking_end_tags.front();
        s.think_open = false; // a one-shot photo prompt never starts mid-thinking-block

        // mtmd_tokenize_from_parts() needs every text slice to stay alive until the call below,
        // so their storage ([owned]) is reserved up front and never reallocated while texts and
        // input_parts hold pointers into it. A template part with k markers gives at most k + 1
        // slices, so all parts together give at most parts + photos slices.
        const size_t max_slices = params.prompt.parts.size() + bitmaps.size() + 1;
        std::vector<std::string> owned;
        owned.reserve(max_slices);
        std::vector<mtmd_input_text> texts;
        texts.reserve(max_slices);
        std::vector<mtmd_input_part> input_parts;
        input_parts.reserve(max_slices + bitmaps.size());

        auto add_text = [&](std::string text, bool parse_special) {
            if (text.empty() || owned.size() == owned.capacity()) return;
            owned.push_back(std::move(text));
            texts.push_back({owned.back().c_str(), owned.back().size(), false, parse_special});
            input_parts.push_back({&texts.back(), nullptr});
        };

        size_t next_bitmap = 0;
        for (const auto & part : params.prompt.parts) {
            size_t from = 0;
            size_t pos;
            while ((pos = part.text.find(marker, from)) != std::string::npos && next_bitmap < bitmaps.size()) {
                add_text(part.text.substr(from, pos - from), !part.is_input);
                input_parts.push_back({nullptr, bitmaps[next_bitmap++].ptr.get()});
                from = pos + marker.size();
            }
            add_text(part.text.substr(from), !part.is_input);
        }
        if (next_bitmap != bitmaps.size()) return -6; // the template dropped a marker

        std::vector<const mtmd_input_part *> part_ptrs;
        part_ptrs.reserve(input_parts.size());
        for (const auto & part : input_parts) part_ptrs.push_back(&part);

        const mtmd::input_chunks chunks(mtmd_input_chunks_init());
        const int32_t tokenize_result = mtmd_tokenize_from_parts(
                s.mtmd.get(), chunks.ptr.get(), part_ptrs.data(), part_ptrs.size(), /*add_special=*/true);
        if (tokenize_result != 0) return -6;

        // Checked before decoding: overflowing the context mid-photo would fail far less clearly.
        const int context = static_cast<int>(llama_n_ctx(s.ctx));
        const int reserve = std::min(static_cast<int>(max_tokens), context / 4);
        if (static_cast<int>(mtmd_helper_get_n_pos(chunks.ptr.get())) > context - reserve) return -2;

        llama_memory_clear(llama_get_memory(s.ctx), true);
        if (s.sampler) llama_sampler_free(s.sampler);
        s.sampler = make_sampler(temperature);
        s.position = 0;
        s.generated = 0;
        s.max_tokens = max_tokens;
        s.prompt_tokens = static_cast<int>(mtmd_helper_get_n_tokens(chunks.ptr.get()));
        s.prompt_ms = 0;
        s.generate_ms = 0;

        const auto start = Clock::now();
        llama_pos new_n_past = 0;
        const int32_t eval_result = mtmd_helper_eval_chunks(
                s.mtmd.get(), s.ctx, chunks.ptr.get(), s.position, /*seq_id=*/0, BATCH_SIZE,
                /*logits_last=*/true, &new_n_past);
        if (eval_result != 0) return -7;
        s.position = new_n_past;
        s.prompt_ms = ms_since(start);
    } catch (const std::exception & e) {
        LOGE("describe image failed: %s", e.what());
        return -1;
    }
    return 0;
}

// [opening tag, closing tag, "1" if the answer starts inside the thinking block]
JNIEXPORT jobjectArray JNICALL
Java_com_ald_sakuai_engine_LlamaNative_nativeThinking(JNIEnv * env, jobject, jlong handle) {
    const Session & s = *reinterpret_cast<Session *>(handle);
    jobjectArray result = env->NewObjectArray(3, env->FindClass("java/lang/String"), nullptr);
    env->SetObjectArrayElement(result, 0, env->NewStringUTF(s.think_start.c_str()));
    env->SetObjectArrayElement(result, 1, env->NewStringUTF(s.think_end.c_str()));
    env->SetObjectArrayElement(result, 2, env->NewStringUTF(s.think_open ? "1" : "0"));
    return result;
}

JNIEXPORT void JNICALL
Java_com_ald_sakuai_engine_LlamaNative_nativeSetThreads(JNIEnv *, jobject, jlong handle, jint threads) {
    llama_set_n_threads(reinterpret_cast<Session *>(handle)->ctx, threads, threads);
}

// Writes one token. Returns its bytes (a token can end in the middle of a UTF-8 character),
// or null when the answer is finished or stopped.
JNIEXPORT jbyteArray JNICALL
Java_com_ald_sakuai_engine_LlamaNative_nativeNext(JNIEnv * env, jobject, jlong handle) {
    Session & s = *reinterpret_cast<Session *>(handle);
    if (g_stop || s.generated >= s.max_tokens || s.position >= static_cast<llama_pos>(llama_n_ctx(s.ctx))) {
        return nullptr;
    }
    std::string piece;
    try {
        const auto start = Clock::now();
        const llama_vocab * vocab = llama_model_get_vocab(s.model);
        llama_token token = llama_sampler_sample(s.sampler, s.ctx, -1);
        if (llama_vocab_is_eog(vocab, token)) return nullptr;

        piece = common_token_to_piece(vocab, token, false);
        if (piece.empty()) {
            // Some models mark the thinking tags as control tokens; Kotlin needs to see them.
            const std::string control = common_token_to_piece(vocab, token, true);
            if (control == s.think_start || control == s.think_end) piece = control;
        }
        if (decode(s, &token, 1) != 0) return nullptr;
        s.generated++;
        s.generate_ms += ms_since(start);
    } catch (const std::exception & e) {
        // An exception leaving native code would close the app.
        LOGE("generation failed: %s", e.what());
        return nullptr;
    }

    jbyteArray bytes = env->NewByteArray(static_cast<jsize>(piece.size()));
    env->SetByteArrayRegion(bytes, 0, static_cast<jsize>(piece.size()), reinterpret_cast<const jbyte *>(piece.data()));
    return bytes;
}

// [prompt tokens, prompt ms, generated tokens, generate ms]
JNIEXPORT jdoubleArray JNICALL
Java_com_ald_sakuai_engine_LlamaNative_nativeStats(JNIEnv * env, jobject, jlong handle) {
    const Session & s = *reinterpret_cast<Session *>(handle);
    const jdouble values[4] = {
        static_cast<jdouble>(s.prompt_tokens), s.prompt_ms,
        static_cast<jdouble>(s.generated), s.generate_ms,
    };
    jdoubleArray result = env->NewDoubleArray(4);
    env->SetDoubleArrayRegion(result, 0, 4, values);
    return result;
}

} // extern "C"
