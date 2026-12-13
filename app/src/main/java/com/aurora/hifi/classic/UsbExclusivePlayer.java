package com.aurora.hifi.classic;

import android.content.Context;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.net.Uri;
import android.os.Build;
import android.os.SystemClock;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** MediaCodec -> verified AAudio EXCLUSIVE PCM16 output. */
public final class UsbExclusivePlayer {
    public interface Listener {
        void onReady(long durationMs, int sampleRate, int channels, int deviceId);
        void onPosition(long positionMs);
        void onComplete();
        void onError(String message);
    }

    private final Context context;
    private final Uri uri;
    private final int deviceId;
    private final Listener listener;
    private volatile boolean running=true, paused;
    private volatile long seekRequest=-1;
    private Thread worker;
    private long durationMs, positionMs;
    private int sampleRate, channels;
    private boolean opened;

    public UsbExclusivePlayer(Context c, Uri u, int device, Listener l) {
        context=c.getApplicationContext(); uri=u; deviceId=device; listener=l;
    }
    public void start() {
        worker=new Thread(this::decode,"Aurora-USB-Exclusive");
        worker.start();
    }
    public void pause() {
        paused=true;
        if(opened) UsbExclusiveAudio.pause();
    }
    public void resume() {
        if(!running)return;
        paused=false;
        if(opened) UsbExclusiveAudio.resume();
        synchronized(this){notifyAll();}
    }
    public void seekTo(long ms) {
        seekRequest=Math.max(0,Math.min(durationMs,ms));
        synchronized(this){notifyAll();}
    }
    public long getDuration(){return durationMs;}
    public long getPosition(){return positionMs;}
    public boolean isPlaying(){return running&&!paused&&opened;}
    public boolean isExclusiveOpen(){return running&&opened;}
    public void stop() {
        running=false;
        synchronized(this){notifyAll();}
        if(worker!=null){worker.interrupt();if(Thread.currentThread()!=worker){try{worker.join(2500);}catch(InterruptedException e){Thread.currentThread().interrupt();}}}
    }

    private void decode() {
        MediaExtractor extractor=new MediaExtractor();
        MediaCodec codec=null;
        try {
            extractor.setDataSource(context,uri,null);
            int track=-1;
            MediaFormat format=null;
            for(int i=0;i<extractor.getTrackCount();i++){
                MediaFormat f=extractor.getTrackFormat(i);
                String mime=f.getString(MediaFormat.KEY_MIME);
                if(mime!=null&&mime.startsWith("audio/")){track=i;format=f;break;}
            }
            if(track<0)throw new IllegalStateException("文件中没有可解码的音轨");
            extractor.selectTrack(track);
            if(format.containsKey(MediaFormat.KEY_DURATION))durationMs=format.getLong(MediaFormat.KEY_DURATION)/1000L;
            String mime=format.getString(MediaFormat.KEY_MIME);
            codec=MediaCodec.createDecoderByType(mime);
            codec.configure(format,null,null,0);
            codec.start();
            MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
            boolean inputDone=false, outputDone=false, announced=false;
            ByteBuffer[] inputs=codec.getInputBuffers();
            while(running&&!outputDone){
                long requested=seekRequest;
                if(requested>=0){
                    seekRequest=-1;
                    extractor.seekTo(requested*1000L,MediaExtractor.SEEK_TO_CLOSEST_SYNC);
                    codec.flush();
                    inputDone=false;
                    positionMs=requested;
                }
                synchronized(this){while(running&&paused&&seekRequest<0)wait();}
                if(!running)break;
                if(!inputDone){
                    int in=codec.dequeueInputBuffer(10000);
                    if(in>=0){
                        ByteBuffer b=codec.getInputBuffer(in);
                        int n=extractor.readSampleData(b,0);
                        if(n<0){codec.queueInputBuffer(in,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM);inputDone=true;}
                        else{
                            long pts=extractor.getSampleTime();
                            codec.queueInputBuffer(in,0,n,pts,0);
                            extractor.advance();
                        }
                    }
                }
                int out=codec.dequeueOutputBuffer(info,10000);
                if(out==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){
                    MediaFormat outFormat=codec.getOutputFormat();
                    sampleRate=outFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE);
                    channels=outFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                    if(channels>2)throw new IllegalStateException("当前 USB 独占输出暂不支持超过 2 声道的音轨");
                    int open=UsbExclusiveAudio.openExclusive(deviceId,sampleRate,channels);
                    if(open!=0)throw new IllegalStateException("USB 独占输出打开失败（AAudio: "+open+"），设备可能不支持当前采样率/独占模式");
                    opened=true;
                    if(UsbExclusiveAudio.actualDeviceId()!=deviceId)throw new IllegalStateException("系统实际输出设备与所选 USB DAC 不一致");
                    announced=true;
                    listener.onReady(durationMs,sampleRate,channels,deviceId);
                } else if(out>=0){
                    if(info.size>0){
                        if(!announced)throw new IllegalStateException("解码器未提供输出格式");
                        ByteBuffer pcm=codec.getOutputBuffer(out).duplicate();
                        pcm.position(info.offset);pcm.limit(info.offset+info.size);
                        int encoding=Build.VERSION.SDK_INT>=24&&codec.getOutputFormat().containsKey(MediaFormat.KEY_PCM_ENCODING)
                                ?codec.getOutputFormat().getInteger(MediaFormat.KEY_PCM_ENCODING):2;
                        byte[] bytes;
                        if(encoding!=2&&encoding!=4)throw new IllegalStateException("USB 独占输出暂不支持此 PCM 位深（"+encoding+"）");
                        if(encoding==4){
                            int samples=info.size/4;
                            bytes=new byte[samples*2];
                            pcm.order(ByteOrder.LITTLE_ENDIAN);
                            for(int i=0;i<samples;i++){
                                float v=pcm.getFloat();
                                int q=Math.max(-32768,Math.min(32767,Math.round(v*32767f)));
                                bytes[i*2]=(byte)(q&255);bytes[i*2+1]=(byte)((q>>8)&255);
                            }
                        } else {
                            bytes=new byte[info.size];pcm.get(bytes);
                        }
                        int offset=0;
                        while(running&&offset<bytes.length){
                            synchronized(this){while(running&&paused)wait();}
                            if(!running)break;
                            int wrote=UsbExclusiveAudio.write(bytes,offset,bytes.length-offset);
                            if(wrote<0)throw new IllegalStateException("USB PCM 写入失败（"+wrote+"）");
                            if(wrote==0){SystemClock.sleep(3);continue;}
                            offset+=wrote;
                            long frames=(long)wrote/(2L*channels);
                            positionMs+=frames*1000L/sampleRate;
                            if((positionMs%200)<20)listener.onPosition(positionMs);
                        }
                    }
                    codec.releaseOutputBuffer(out,false);
                    if((info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0)outputDone=true;
                }
            }
            if(running&&opened){while(running){int pending=UsbExclusiveAudio.pendingBytes();if(pending<0)throw new IllegalStateException("USB DAC 已断开或独占音频流发生错误");if(pending==0)break;SystemClock.sleep(8);}}
            if(running){listener.onPosition(durationMs>0?durationMs:positionMs);listener.onComplete();}
        } catch(InterruptedException ignored) {
            Thread.currentThread().interrupt();
        } catch(Exception e) {
            if(running)listener.onError(e.getMessage()==null?"USB 独占播放失败":e.getMessage());
        } finally {
            running=false;
            if(codec!=null){try{codec.stop();}catch(Exception ignored){}try{codec.release();}catch(Exception ignored){}}
            try{extractor.release();}catch(Exception ignored){}
            if(opened)UsbExclusiveAudio.close();
        }
    }
}
