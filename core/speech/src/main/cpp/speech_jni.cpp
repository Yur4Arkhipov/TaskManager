#include <jni.h>
#include <zlib.h>
#include <algorithm>
#include <array>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <memory>
#include <stdexcept>
#include <vector>
#include "tinyasr.h"

namespace {
struct Session {
    tinyasr_models *models = nullptr;
    tinyasr_session *decoder = nullptr;

    ~Session() {
        if (decoder) tinyasr_session_free(decoder);
        if (models) tinyasr_free(models);
    }
};

class UtfChars {
    JNIEnv *env;
    jstring value;
public:
    const char *data;
    UtfChars(JNIEnv *env, jstring value)
        : env(env), value(value), data(env->GetStringUTFChars(value, nullptr)) {
        if (!data) throw std::runtime_error("Cannot read path");
    }
    ~UtfChars() { env->ReleaseStringUTFChars(value, data); }
};

// Only the checked compressed files live on disk. Bound decompression even for bad inputs.
std::vector<uint8_t> unpack(const char *path, size_t limit) {
    // Both assets are single-member gzip files. Use ISIZE to avoid reallocating
    // and copying the entire model while the byte buffer grows.
    std::unique_ptr<FILE, decltype(&fclose)> input(std::fopen(path, "rb"), fclose);
    uint8_t footer[4];
    if (!input || std::fseek(input.get(), -4, SEEK_END) != 0 ||
        std::fread(footer, 1, 4, input.get()) != 4) {
        throw std::runtime_error("Missing or incomplete speech archive");
    }
    const size_t size = footer[0] | (footer[1] << 8) | (footer[2] << 16) | (size_t(footer[3]) << 24);
    if (!size || size > limit) throw std::runtime_error("Invalid model size");

    std::unique_ptr<gzFile_s, decltype(&gzclose)> file(gzopen(path, "rb"), gzclose);
    if (!file || gzdirect(file.get())) throw std::runtime_error("Invalid speech archive");
    std::vector<uint8_t> bytes(size);
    if (gzread(file.get(), bytes.data(), size) != static_cast<int>(size) ||
        gzgetc(file.get()) != -1 || gzclose(file.release()) != Z_OK) {
        throw std::runtime_error("Corrupted speech archive");
    }
    return bytes;
}

void fail(JNIEnv *env, const char *message) {
    if (!env->ExceptionCheck()) env->ThrowNew(env->FindClass("java/lang/IllegalStateException"), message);
}

// Return ordinary UTF-8 rather than JNI modified UTF-8 for multilingual text.
jbyteArray copyEvents(JNIEnv *env, const char *json) {
    if (!json) {
        fail(env, "Decoder returned no events");
        return nullptr;
    }
    const auto length = static_cast<jsize>(std::strlen(json));
    auto result = env->NewByteArray(length);
    if (result) env->SetByteArrayRegion(result, 0, length, reinterpret_cast<const jbyte *>(json));
    return result;
}
}

#define BRIDGE(name) Java_com_jacqulin_core_tendo_speech_SpeechNativeBridge_##name

extern "C" JNIEXPORT jlong JNICALL BRIDGE(openSession)(
        JNIEnv *env, jobject, jstring modelPath, jstring vadPath, jstring language) {
    try {
        UtfChars model(env, modelPath), vad(env, vadPath), lang(env, language);
        auto session = std::make_unique<Session>();
        char err[512]{};
        {
            auto weights = unpack(model.data, 96u << 20);
            auto detector = unpack(vad.data, 12u << 20);
            session->models = tinyasr_load(weights.data(), weights.size(), detector.data(), detector.size(), err, sizeof err);
        }
        if (!session->models) throw std::runtime_error(err);
        tinyasr_set_threads(session->models, 2);
        session->decoder = tinyasr_session_new(session->models, lang.data, nullptr, 4, 0, err, sizeof err);
        if (!session->decoder) throw std::runtime_error(err[0] ? err : "Cannot initialize TinyASR");
        return reinterpret_cast<jlong>(session.release());
    } catch (const std::exception &error) {
        fail(env, error.what());
        return 0;
    }
}

extern "C" JNIEXPORT jbyteArray JNICALL BRIDGE(pushSamples)(
        JNIEnv *env, jobject, jlong handle, jshortArray input) {
    auto *session = reinterpret_cast<Session *>(handle);
    const auto n = env->GetArrayLength(input);
    std::array<jshort, 1600> pcm{};
    std::array<float, 1600> audio{};
    if (!session || n <= 0 || static_cast<size_t>(n) > pcm.size()) {
        fail(env, "Invalid 16 kHz audio block");
        return nullptr;
    }
    env->GetShortArrayRegion(input, 0, n, pcm.data());
    if (env->ExceptionCheck()) return nullptr;
    std::transform(pcm.begin(), pcm.begin() + n, audio.begin(), [](jshort x) { return x / 32768.f; });
    return copyEvents(env, tinyasr_session_push(session->decoder, audio.data(), n));
}

extern "C" JNIEXPORT jbyteArray JNICALL BRIDGE(finishSession)(JNIEnv *env, jobject, jlong handle) {
    auto *session = reinterpret_cast<Session *>(handle);
    return copyEvents(env, session ? tinyasr_session_finish(session->decoder) : nullptr);
}

extern "C" JNIEXPORT void JNICALL BRIDGE(closeSession)(JNIEnv *, jobject, jlong handle) {
    delete reinterpret_cast<Session *>(handle);
}

extern "C" JNIEXPORT jint JNICALL BRIDGE(version)(JNIEnv *, jobject) {
    return static_cast<jint>(tinyasr_version());
}
