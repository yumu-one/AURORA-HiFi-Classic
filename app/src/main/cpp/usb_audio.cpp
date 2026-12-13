#include <jni.h>
#include <aaudio/AAudio.h>
#include <atomic>
#include <algorithm>
#include <cstdint>
#include <cstring>
#include <vector>

static AAudioStream* gStream = nullptr;
static std::vector<int16_t> gRing;
static std::atomic<uint64_t> gRead{0}, gWrite{0};
static std::atomic<int> gError{0};
static int gChannels = 2;

static void audioErrorCallback(AAudioStream*, void*, aaudio_result_t error) { gError.store(static_cast<int>(error), std::memory_order_release); }

static aaudio_data_callback_result_t audioCallback(
        AAudioStream*, void* userData, void* audioData, int32_t frames) {
    auto* out = static_cast<int16_t*>(audioData);
    const uint64_t read = gRead.load(std::memory_order_relaxed);
    const uint64_t write = gWrite.load(std::memory_order_acquire);
    const uint64_t available = write - read;
    const uint64_t requested = static_cast<uint64_t>(frames) * gChannels;
    const uint64_t copied = std::min(available, requested);
    for (uint64_t i = 0; i < copied; ++i) {
        out[i] = gRing[(read + i) % gRing.size()];
    }
    if (copied < requested) {
        std::memset(out + copied, 0, (requested - copied) * sizeof(int16_t));
    }
    gRead.store(read + copied, std::memory_order_release);
    return AAUDIO_CALLBACK_RESULT_CONTINUE;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_aurora_hifi_classic_UsbExclusiveAudio_nativeOpen(
        JNIEnv*, jclass, jint deviceId, jint sampleRate, jint channels) {
    if (gStream) return -10;
    if (channels < 1 || channels > 2 || sampleRate < 8000 || sampleRate > 384000) return -11;
    gChannels = channels;
    gRing.assign(1 << 19, 0);
    gRead.store(0); gWrite.store(0); gError.store(0);
    AAudioStreamBuilder* builder = nullptr;
    aaudio_result_t result = AAudio_createStreamBuilder(&builder);
    if (result != AAUDIO_OK || !builder) return static_cast<jint>(result);
    AAudioStreamBuilder_setDirection(builder, AAUDIO_DIRECTION_OUTPUT);
    AAudioStreamBuilder_setSharingMode(builder, AAUDIO_SHARING_MODE_EXCLUSIVE);
    AAudioStreamBuilder_setPerformanceMode(builder, AAUDIO_PERFORMANCE_MODE_LOW_LATENCY);
    AAudioStreamBuilder_setFormat(builder, AAUDIO_FORMAT_PCM_I16);
    AAudioStreamBuilder_setSampleRate(builder, sampleRate);
    AAudioStreamBuilder_setChannelCount(builder, channels);
    if (deviceId >= 0) AAudioStreamBuilder_setDeviceId(builder, deviceId);
    AAudioStreamBuilder_setDataCallback(builder, audioCallback, nullptr);
    AAudioStreamBuilder_setErrorCallback(builder, audioErrorCallback, nullptr);
    result = AAudioStreamBuilder_openStream(builder, &gStream);
    AAudioStreamBuilder_delete(builder);
    if (result != AAUDIO_OK || !gStream) { gStream = nullptr; return static_cast<jint>(result); }
    if (AAudioStream_getSharingMode(gStream) != AAUDIO_SHARING_MODE_EXCLUSIVE ||
        (deviceId >= 0 && AAudioStream_getDeviceId(gStream) != deviceId) ||
        AAudioStream_getFormat(gStream) != AAUDIO_FORMAT_PCM_I16 ||
        AAudioStream_getChannelCount(gStream) != channels ||
        AAudioStream_getSampleRate(gStream) != sampleRate) {
        AAudioStream_close(gStream); gStream = nullptr; gRing.clear(); return -12;
    }
    result = AAudioStream_requestStart(gStream);
    if (result != AAUDIO_OK) { AAudioStream_close(gStream); gStream = nullptr; return static_cast<jint>(result); }
    return 0;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_aurora_hifi_classic_UsbExclusiveAudio_nativeWrite(
        JNIEnv* env, jclass, jbyteArray data, jint offset, jint length) {
    if (gError.load(std::memory_order_acquire) != 0) return -1000;
    if (!gStream || !data || offset < 0 || length < 0 || offset + length > env->GetArrayLength(data) || (length & 1)) return -1;
    jbyte* bytes = env->GetByteArrayElements(data, nullptr);
    if (!bytes) return -2;
    const uint8_t* src = reinterpret_cast<const uint8_t*>(bytes + offset);
    const uint64_t write = gWrite.load(std::memory_order_relaxed);
    const uint64_t read = gRead.load(std::memory_order_acquire);
    const uint64_t capacity = gRing.size();
    const uint64_t free = capacity - std::min<uint64_t>(capacity, write - read);
    const uint64_t count = std::min<uint64_t>(free, length / 2);
    for (uint64_t i = 0; i < count; ++i) { int16_t sample; std::memcpy(&sample, src + i * 2, sizeof(sample)); gRing[(write + i) % capacity] = sample; }
    gWrite.store(write + count, std::memory_order_release);
    env->ReleaseByteArrayElements(data, bytes, JNI_ABORT);
    return static_cast<jint>(count * 2);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_aurora_hifi_classic_UsbExclusiveAudio_nativePause(JNIEnv*, jclass) {
    return gStream ? AAudioStream_requestPause(gStream) : -1;
}
extern "C" JNIEXPORT jint JNICALL
Java_com_aurora_hifi_classic_UsbExclusiveAudio_nativeResume(JNIEnv*, jclass) {
    return gStream ? AAudioStream_requestStart(gStream) : -1;
}
extern "C" JNIEXPORT void JNICALL
Java_com_aurora_hifi_classic_UsbExclusiveAudio_nativeClose(JNIEnv*, jclass) {
    if (gStream) { AAudioStream_requestStop(gStream); AAudioStream_close(gStream); gStream = nullptr; }
    gRing.clear(); gRead.store(0); gWrite.store(0);
}
extern "C" JNIEXPORT jint JNICALL
Java_com_aurora_hifi_classic_UsbExclusiveAudio_nativeGetDeviceId(JNIEnv*, jclass) {
    return gStream ? AAudioStream_getDeviceId(gStream) : -1;
}
extern "C" JNIEXPORT jint JNICALL
Java_com_aurora_hifi_classic_UsbExclusiveAudio_nativeGetSampleRate(JNIEnv*, jclass) {
    return gStream ? AAudioStream_getSampleRate(gStream) : 0;
}
extern "C" JNIEXPORT jint JNICALL
Java_com_aurora_hifi_classic_UsbExclusiveAudio_nativeGetChannelCount(JNIEnv*, jclass) {
    return gStream ? AAudioStream_getChannelCount(gStream) : 0;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_aurora_hifi_classic_UsbExclusiveAudio_nativePendingBytes(JNIEnv*, jclass) {
    if (gError.load(std::memory_order_acquire) != 0) return -1000;
    if (!gStream) return 0;
    const uint64_t pending = gWrite.load(std::memory_order_acquire) - gRead.load(std::memory_order_acquire);
    return static_cast<jint>(std::min<uint64_t>(pending * 2, 0x7fffffff));
}
