package com.aurora.hifi.classic;

import android.os.Build;

/** JNI bridge to a real OpenSL ES Android output-mix player. */
public final class OpenSlAudio {
    static { System.loadLibrary("aurora_opensl_audio"); }
    private OpenSlAudio() {}
    public static int open(int sampleRate,int channels){return nativeOpen(sampleRate,channels);}
    public static int write(byte[] pcm,int offset,int length){return nativeWrite(pcm,offset,length);}
    public static int pause(){return nativePause();}
    public static int resume(){return nativeResume();}
    public static int queuedBuffers(){return nativeQueuedBuffers();}
    public static void close(){nativeClose();}
    private static native int nativeOpen(int sampleRate,int channels);
    private static native int nativeWrite(byte[] data,int offset,int length);
    private static native int nativePause();
    private static native int nativeResume();
    private static native void nativeClose();
    private static native int nativeQueuedBuffers();
}
