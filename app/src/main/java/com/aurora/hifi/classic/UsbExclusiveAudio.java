package com.aurora.hifi.classic;

import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.Build;
import java.util.ArrayList;
import java.util.List;

/**
 * AAudio USB output endpoint. It deliberately refuses a stream unless Android
 * grants the requested device, PCM format and EXCLUSIVE sharing mode.
 * PCM16 samples are fed by the decoder thread through a bounded native ring buffer.
 */
public final class UsbExclusiveAudio {
    static { if (Build.VERSION.SDK_INT >= 26) System.loadLibrary("aurora_usb_audio"); }
    private UsbExclusiveAudio() {}

    public static final class Device {
        public final int id;
        public final String name;
        Device(int id, String name) { this.id=id; this.name=name; }
        @Override public String toString() { return name; }
    }

    public static List<Device> findUsbOutputs(AudioManager manager) {
        List<Device> result = new ArrayList<>();
        if (Build.VERSION.SDK_INT < 23) return result;
        for (AudioDeviceInfo device : manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
            int type=device.getType();
            if (type==AudioDeviceInfo.TYPE_USB_DEVICE ||
                type==AudioDeviceInfo.TYPE_USB_HEADSET ||
                (Build.VERSION.SDK_INT>=26 && type==AudioDeviceInfo.TYPE_USB_ACCESSORY)) {
                result.add(new Device(device.getId(), device.getProductName().toString()));
            }
        }
        return result;
    }

    public static boolean isSupported() { return Build.VERSION.SDK_INT >= 26; }
    public static int openExclusive(int deviceId, int sampleRate, int channels) {
        if (!isSupported()) return -100;
        return nativeOpen(deviceId, sampleRate, channels);
    }
    public static int write(byte[] pcm, int offset, int length) { return nativeWrite(pcm, offset, length); }
    public static int pause() { return nativePause(); }
    public static int resume() { return nativeResume(); }
    public static void close() { if (isSupported()) nativeClose(); }
    public static int actualDeviceId() { return nativeGetDeviceId(); }
    public static int actualSampleRate() { return nativeGetSampleRate(); }
    public static int actualChannels() { return nativeGetChannelCount(); }
    public static int pendingBytes() { return nativePendingBytes(); }

    private static native int nativeOpen(int deviceId, int sampleRate, int channels);
    private static native int nativeWrite(byte[] data, int offset, int length);
    private static native int nativePause();
    private static native int nativeResume();
    private static native void nativeClose();
    private static native int nativeGetDeviceId();
    private static native int nativeGetSampleRate();
    private static native int nativeGetChannelCount();
    private static native int nativePendingBytes();
}
