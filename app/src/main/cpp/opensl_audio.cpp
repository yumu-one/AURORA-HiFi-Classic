#include <jni.h>
#include <SLES/OpenSLES.h>
#include <SLES/OpenSLES_Android.h>
#include <algorithm>
#include <condition_variable>
#include <cstdint>
#include <mutex>

static SLObjectItf gEngineObject=nullptr;
static SLEngineItf gEngine=nullptr;
static SLObjectItf gOutputMix=nullptr;
static SLObjectItf gPlayerObject=nullptr;
static SLPlayItf gPlay=nullptr;
static SLAndroidSimpleBufferQueueItf gQueue=nullptr;

static std::mutex gMutex;
static std::mutex gLifecycleMutex;
static std::condition_variable gQueueChanged;
static int gQueued=0;
static int gWriters=0;
static bool gOpen=false;

static void queueCallback(SLAndroidSimpleBufferQueueItf, void*) {
    std::lock_guard<std::mutex> lock(gMutex);
    if(gQueued>0) --gQueued;
    gQueueChanged.notify_all();
}

static void destroyPlayer() {
    {
        std::unique_lock<std::mutex> lock(gMutex);
        gOpen=false;
        gQueueChanged.notify_all();
        gQueueChanged.wait(lock, [] { return gWriters==0; });
    }

    if(gPlayerObject) { (*gPlayerObject)->Destroy(gPlayerObject); gPlayerObject=nullptr; }
    gPlay=nullptr;
    gQueue=nullptr;
    if(gOutputMix) { (*gOutputMix)->Destroy(gOutputMix); gOutputMix=nullptr; }
    if(gEngineObject) { (*gEngineObject)->Destroy(gEngineObject); gEngineObject=nullptr; }
    gEngine=nullptr;

    {
        std::lock_guard<std::mutex> lock(gMutex);
        gQueued=0;
        gQueueChanged.notify_all();
    }
}

extern "C" JNIEXPORT jint JNICALL
Java_com_aurora_hifi_classic_OpenSlAudio_nativeOpen(JNIEnv*,jclass,jint rate,jint channels) {
    std::lock_guard<std::mutex> lifecycle(gLifecycleMutex);
    {
        std::lock_guard<std::mutex> lock(gMutex);
        if(gOpen) return -10;
    }
    if(rate<8000||rate>192000||(channels!=1&&channels!=2)) return -11;

    SLresult r=slCreateEngine(&gEngineObject,0,nullptr,0,nullptr,nullptr);
    if(r!=SL_RESULT_SUCCESS||!gEngineObject) { destroyPlayer(); return (jint)r; }
    r=(*gEngineObject)->Realize(gEngineObject,SL_BOOLEAN_FALSE);
    if(r!=SL_RESULT_SUCCESS) { destroyPlayer(); return (jint)r; }
    r=(*gEngineObject)->GetInterface(gEngineObject,SL_IID_ENGINE,&gEngine);
    if(r!=SL_RESULT_SUCCESS) { destroyPlayer(); return (jint)r; }
    r=(*gEngine)->CreateOutputMix(gEngine,&gOutputMix,0,nullptr,nullptr);
    if(r!=SL_RESULT_SUCCESS) { destroyPlayer(); return (jint)r; }
    r=(*gOutputMix)->Realize(gOutputMix,SL_BOOLEAN_FALSE);
    if(r!=SL_RESULT_SUCCESS) { destroyPlayer(); return (jint)r; }

    SLDataLocator_AndroidSimpleBufferQueue loc{SL_DATALOCATOR_ANDROIDSIMPLEBUFFERQUEUE,4};
    SLDataFormat_PCM fmt{SL_DATAFORMAT_PCM,(SLuint32)channels,(SLuint32)(rate*1000),
        SL_PCMSAMPLEFORMAT_FIXED_16,SL_PCMSAMPLEFORMAT_FIXED_16,
        channels==1?SL_SPEAKER_FRONT_CENTER:(SL_SPEAKER_FRONT_LEFT|SL_SPEAKER_FRONT_RIGHT),
        SL_BYTEORDER_LITTLEENDIAN};
    SLDataSource source{&loc,&fmt};
    SLDataLocator_OutputMix outLoc{SL_DATALOCATOR_OUTPUTMIX,gOutputMix};
    SLDataSink sink{&outLoc,nullptr};
    const SLInterfaceID ids[1]={SL_IID_ANDROIDSIMPLEBUFFERQUEUE};
    const SLboolean req[1]={SL_BOOLEAN_TRUE};
    r=(*gEngine)->CreateAudioPlayer(gEngine,&gPlayerObject,&source,&sink,1,ids,req);
    if(r!=SL_RESULT_SUCCESS) { destroyPlayer(); return (jint)r; }
    r=(*gPlayerObject)->Realize(gPlayerObject,SL_BOOLEAN_FALSE);
    if(r!=SL_RESULT_SUCCESS) { destroyPlayer(); return (jint)r; }
    r=(*gPlayerObject)->GetInterface(gPlayerObject,SL_IID_PLAY,&gPlay);
    if(r!=SL_RESULT_SUCCESS) { destroyPlayer(); return (jint)r; }
    r=(*gPlayerObject)->GetInterface(gPlayerObject,SL_IID_ANDROIDSIMPLEBUFFERQUEUE,&gQueue);
    if(r!=SL_RESULT_SUCCESS) { destroyPlayer(); return (jint)r; }
    r=(*gQueue)->RegisterCallback(gQueue,queueCallback,nullptr);
    if(r!=SL_RESULT_SUCCESS) { destroyPlayer(); return (jint)r; }
    r=(*gPlay)->SetPlayState(gPlay,SL_PLAYSTATE_PLAYING);
    if(r!=SL_RESULT_SUCCESS) { destroyPlayer(); return (jint)r; }

    {
        std::lock_guard<std::mutex> lock(gMutex);
        gQueued=0;
        gOpen=true;
        gQueueChanged.notify_all();
    }
    return 0;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_aurora_hifi_classic_OpenSlAudio_nativeWrite(JNIEnv* env,jclass,jbyteArray array,jint offset,jint length) {
    if(!array||offset<0||length<0) return -1;
    const jsize arrayLength=env->GetArrayLength(array);
    if(offset>arrayLength||length>arrayLength-offset) return -1;

    SLAndroidSimpleBufferQueueItf queue=nullptr;
    {
        std::lock_guard<std::mutex> lock(gMutex);
        if(!gOpen||!gQueue) return -1;
        queue=gQueue;
        ++gWriters;
    }

    jbyte* bytes=env->GetByteArrayElements(array,nullptr);
    if(!bytes) {
        std::lock_guard<std::mutex> lock(gMutex);
        --gWriters;
        gQueueChanged.notify_all();
        return -2;
    }

    jint written=0;
    jint error=0;
    while(written<length) {
        const jint chunk=std::min<jint>(8192,length-written);
        {
            std::unique_lock<std::mutex> lock(gMutex);
            gQueueChanged.wait(lock, [] { return !gOpen||gQueued<4; });
            if(!gOpen) break;
            ++gQueued;
        }

        const SLresult result=(*queue)->Enqueue(queue,bytes+offset+written,(SLuint32)chunk);
        if(result!=SL_RESULT_SUCCESS) {
            std::lock_guard<std::mutex> lock(gMutex);
            if(gQueued>0) --gQueued;
            gQueueChanged.notify_all();
            error=(jint)result;
            break;
        }
        written+=chunk;
    }

    env->ReleaseByteArrayElements(array,bytes,JNI_ABORT);
    {
        std::lock_guard<std::mutex> lock(gMutex);
        --gWriters;
        gQueueChanged.notify_all();
    }
    return error!=0?error:written;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_aurora_hifi_classic_OpenSlAudio_nativePause(JNIEnv*,jclass) {
    std::lock_guard<std::mutex> lock(gMutex);
    return gOpen&&gPlay?(*gPlay)->SetPlayState(gPlay,SL_PLAYSTATE_PAUSED):-1;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_aurora_hifi_classic_OpenSlAudio_nativeResume(JNIEnv*,jclass) {
    std::lock_guard<std::mutex> lock(gMutex);
    return gOpen&&gPlay?(*gPlay)->SetPlayState(gPlay,SL_PLAYSTATE_PLAYING):-1;
}

extern "C" JNIEXPORT void JNICALL
Java_com_aurora_hifi_classic_OpenSlAudio_nativeClose(JNIEnv*,jclass) {
    std::lock_guard<std::mutex> lifecycle(gLifecycleMutex);
    destroyPlayer();
}

extern "C" JNIEXPORT jint JNICALL
Java_com_aurora_hifi_classic_OpenSlAudio_nativeQueuedBuffers(JNIEnv*,jclass) {
    std::lock_guard<std::mutex> lock(gMutex);
    return gQueued;
}
