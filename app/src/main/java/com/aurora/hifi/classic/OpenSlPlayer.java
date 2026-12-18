package com.aurora.hifi.classic;

import android.content.Context;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.net.Uri;
import android.os.SystemClock;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** MediaCodec decoder feeding real PCM16 buffers to the OpenSL ES buffer queue. */
public final class OpenSlPlayer {
    public interface Listener {
        void onReady(long durationMs,int sampleRate,int channels,String route);
        void onPosition(long positionMs);
        void onComplete();
        void onError(String message);
    }
    private final Context context;
    private final Uri uri;
    private final Listener listener;
    private volatile boolean running=true,paused;
    private volatile long seekRequest=-1;
    private Thread worker;
    private long durationMs,positionMs;
    private int sampleRate,channels;
    private volatile boolean ready;

    public OpenSlPlayer(Context c,Uri u,Listener l){context=c.getApplicationContext();uri=u;listener=l;}
    public void start(){worker=new Thread(this::decode,"Aurora-OpenSL");worker.start();}
    public synchronized void pause(){paused=true;if(ready)OpenSlAudio.pause();}
    public synchronized void resume(){if(!running)return;paused=false;if(ready)OpenSlAudio.resume();notifyAll();}
    public void seekTo(long ms){seekRequest=Math.max(0,Math.min(durationMs,ms));synchronized(this){notifyAll();}}
    public long getDuration(){return durationMs;}
    public long getPosition(){return positionMs;}
    public boolean isPlaying(){return running&&!paused&&ready;}
    public void stop(){running=false;synchronized(this){notifyAll();}if(ready)OpenSlAudio.close();if(worker!=null&&Thread.currentThread()!=worker){worker.interrupt();try{worker.join(2500);}catch(InterruptedException e){Thread.currentThread().interrupt();}}}
    private void waitIfPaused() throws InterruptedException{synchronized(this){while(running&&paused&&seekRequest<0)wait();}}
    private void openOutput() throws Exception {
        int result=OpenSlAudio.open(sampleRate,channels);
        if(result!=0)throw new IllegalStateException("OpenSL ES 初始化失败，错误码："+result);
        ready=true;
    }
    private void decode(){
        MediaExtractor ex=new MediaExtractor();MediaCodec codec=null;
        try{
            ex.setDataSource(context,uri,null);int selected=-1;MediaFormat input=null;
            for(int i=0;i<ex.getTrackCount();i++){MediaFormat f=ex.getTrackFormat(i);String m=f.getString(MediaFormat.KEY_MIME);if(m!=null&&m.startsWith("audio/")){selected=i;input=f;break;}}
            if(selected<0)throw new IllegalStateException("文件中没有可解码的音轨");
            ex.selectTrack(selected);if(input.containsKey(MediaFormat.KEY_DURATION))durationMs=input.getLong(MediaFormat.KEY_DURATION)/1000L;
            codec=MediaCodec.createDecoderByType(input.getString(MediaFormat.KEY_MIME));codec.configure(input,null,null,0);codec.start();
            MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();boolean inputDone=false,outputDone=false,announced=false;
            while(running&&!outputDone){
                long requested=seekRequest;
                if(requested>=0){
                    seekRequest=-1;ex.seekTo(requested*1000L,MediaExtractor.SEEK_TO_CLOSEST_SYNC);codec.flush();inputDone=false;positionMs=requested;
                    if(ready){OpenSlAudio.close();ready=false;openOutput();}
                }
                waitIfPaused();if(!running)break;
                if(!inputDone){int in=codec.dequeueInputBuffer(10000);if(in>=0){ByteBuffer b=codec.getInputBuffer(in);b.clear();int n=ex.readSampleData(b,0);if(n<0){codec.queueInputBuffer(in,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM);inputDone=true;}else{codec.queueInputBuffer(in,0,n,ex.getSampleTime(),0);ex.advance();}}}
                int out=codec.dequeueOutputBuffer(info,10000);
                if(out==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){
                    MediaFormat f=codec.getOutputFormat();sampleRate=f.getInteger(MediaFormat.KEY_SAMPLE_RATE);channels=f.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                    if(channels<1||channels>2)throw new IllegalStateException("OpenSL ES 当前仅支持单声道或立体声音轨");
                    openOutput();announced=true;listener.onReady(durationMs,sampleRate,channels,"Android 系统路由 · OpenSL ES");
                }else if(out>=0){
                    if(info.size>0){
                        if(!announced)throw new IllegalStateException("解码器未提供输出格式");
                        ByteBuffer pcm=codec.getOutputBuffer(out).duplicate();pcm.position(info.offset);pcm.limit(info.offset+info.size);
                        int enc=codec.getOutputFormat().containsKey(MediaFormat.KEY_PCM_ENCODING)?codec.getOutputFormat().getInteger(MediaFormat.KEY_PCM_ENCODING):2;
                        byte[] data;
                        if(enc==4){int count=info.size/4;data=new byte[count*2];pcm.order(ByteOrder.LITTLE_ENDIAN);for(int i=0;i<count;i++){float v=pcm.getFloat();int q=Math.max(-32768,Math.min(32767,Math.round(v*32767f)));data[i*2]=(byte)q;data[i*2+1]=(byte)(q>>8);}}
                        else if(enc==2){data=new byte[info.size];pcm.get(data);}
                        else throw new IllegalStateException("OpenSL ES 暂不支持解码输出格式："+enc);
                        int offset=0;while(running&&offset<data.length){waitIfPaused();if(!running)break;int n=OpenSlAudio.write(data,offset,data.length-offset);if(n<0)throw new IllegalStateException("OpenSL ES 缓冲写入失败："+n);if(n==0)continue;offset+=n;}
                        if(info.presentationTimeUs>=0){positionMs=info.presentationTimeUs/1000L;listener.onPosition(positionMs);}
                    }
                    codec.releaseOutputBuffer(out,false);if((info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0)outputDone=true;
                }
            }
            if(running){while(running&&OpenSlAudio.queuedBuffers()>0)SystemClock.sleep(12);if(running)listener.onComplete();}
        }catch(InterruptedException e){Thread.currentThread().interrupt();}
        catch(Exception e){if(running)listener.onError(e.getMessage()==null?"OpenSL ES 播放失败":e.getMessage());}
        finally{running=false;if(ready){OpenSlAudio.close();ready=false;}if(codec!=null){try{codec.stop();}catch(Throwable ignored){}try{codec.release();}catch(Throwable ignored){}}try{ex.release();}catch(Throwable ignored){}}
    }
}
