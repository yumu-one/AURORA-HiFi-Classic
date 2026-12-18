package com.aurora.hifi.classic;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.net.Uri;
import android.os.SystemClock;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Decodes audio with MediaCodec and renders PCM16 through Android AudioTrack. */
public final class AudioTrackPlayer {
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
    private AudioTrack track;
    private long durationMs,positionMs;
    private int sampleRate,channels;
    private volatile boolean ready;

    public AudioTrackPlayer(Context c,Uri u,Listener l){context=c.getApplicationContext();uri=u;listener=l;}
    public void start(){worker=new Thread(this::decode,"Aurora-AudioTrack");worker.start();}
    public synchronized void pause(){paused=true;if(track!=null&&track.getPlayState()==AudioTrack.PLAYSTATE_PLAYING)track.pause();}
    public synchronized void resume(){if(!running)return;paused=false;if(track!=null&&track.getPlayState()==AudioTrack.PLAYSTATE_PAUSED)track.play();notifyAll();}
    public void seekTo(long ms){seekRequest=Math.max(0,Math.min(durationMs,ms));synchronized(this){notifyAll();}}
    public long getDuration(){return durationMs;}
    public long getPosition(){AudioTrack t=track;if(t!=null&&ready){long frames=Integer.toUnsignedLong(t.getPlaybackHeadPosition());long played=frames*1000L/Math.max(1,sampleRate);return Math.max(0,Math.min(durationMs,played));}return positionMs;}
    public boolean isPlaying(){AudioTrack t=track;return running&&!paused&&t!=null&&t.getPlayState()==AudioTrack.PLAYSTATE_PLAYING;}
    public void stop(){running=false;synchronized(this){notifyAll();}if(track!=null)try{track.pause();track.flush();}catch(Throwable ignored){}if(worker!=null&&Thread.currentThread()!=worker){worker.interrupt();try{worker.join(2500);}catch(InterruptedException e){Thread.currentThread().interrupt();}}}
    private void waitIfPaused() throws InterruptedException{synchronized(this){while(running&&paused&&seekRequest<0)wait();}}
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
                if(requested>=0){seekRequest=-1;ex.seekTo(requested*1000L,MediaExtractor.SEEK_TO_CLOSEST_SYNC);codec.flush();inputDone=false;positionMs=requested;if(track!=null){track.pause();track.flush();track.play();}}
                waitIfPaused();if(!running)break;
                if(!inputDone){int in=codec.dequeueInputBuffer(10000);if(in>=0){ByteBuffer b=codec.getInputBuffer(in);b.clear();int n=ex.readSampleData(b,0);if(n<0){codec.queueInputBuffer(in,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM);inputDone=true;}else{codec.queueInputBuffer(in,0,n,ex.getSampleTime(),0);ex.advance();}}}
                int out=codec.dequeueOutputBuffer(info,10000);
                if(out==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){
                    MediaFormat f=codec.getOutputFormat();sampleRate=f.getInteger(MediaFormat.KEY_SAMPLE_RATE);channels=f.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                    if(channels<1||channels>2)throw new IllegalStateException("AudioTrack 当前仅支持单声道或立体声音轨");
                    int mask=channels==1?AudioFormat.CHANNEL_OUT_MONO:AudioFormat.CHANNEL_OUT_STEREO;
                    int min=AudioTrack.getMinBufferSize(sampleRate,mask,AudioFormat.ENCODING_PCM_16BIT);
                    if(min<=0)throw new IllegalStateException("系统不支持当前采样率的 AudioTrack 输出："+sampleRate+"Hz");
                    int buffer=Math.max(min*4,sampleRate*channels*2/5);
                    track=new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                        .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(sampleRate).setChannelMask(mask).build())
                        .setTransferMode(AudioTrack.MODE_STREAM).setBufferSizeInBytes(buffer).build();
                    if(track.getState()!=AudioTrack.STATE_INITIALIZED)throw new IllegalStateException("AudioTrack 初始化失败");
                    track.play();ready=true;announced=true;
                    String route="系统默认输出";try{if(track.getRoutedDevice()!=null)route=track.getRoutedDevice().getProductName().toString();}catch(Throwable ignored){}
                    listener.onReady(durationMs,sampleRate,channels,route);
                }else if(out>=0){
                    if(info.size>0){
                        if(!announced)throw new IllegalStateException("解码器未提供输出格式");
                        ByteBuffer pcm=codec.getOutputBuffer(out).duplicate();pcm.position(info.offset);pcm.limit(info.offset+info.size);
                        int enc=codec.getOutputFormat().containsKey(MediaFormat.KEY_PCM_ENCODING)?codec.getOutputFormat().getInteger(MediaFormat.KEY_PCM_ENCODING):AudioFormat.ENCODING_PCM_16BIT;
                        byte[] data;
                        if(enc==AudioFormat.ENCODING_PCM_FLOAT){int count=info.size/4;data=new byte[count*2];pcm.order(ByteOrder.LITTLE_ENDIAN);for(int i=0;i<count;i++){float v=pcm.getFloat();int q=Math.max(-32768,Math.min(32767,Math.round(v*32767f)));data[i*2]=(byte)q;data[i*2+1]=(byte)(q>>8);}}
                        else if(enc==AudioFormat.ENCODING_PCM_16BIT){data=new byte[info.size];pcm.get(data);}
                        else throw new IllegalStateException("当前 AudioTrack 解码输出格式暂不支持："+enc);
                        int offset=0;while(running&&offset<data.length){waitIfPaused();if(!running)break;int n=track.write(data,offset,data.length-offset,AudioTrack.WRITE_BLOCKING);if(n<0)throw new IllegalStateException("AudioTrack 写入失败："+n);if(n==0)continue;offset+=n;long pos=getPosition();if(pos>0)listener.onPosition(pos);}
                    }
                    codec.releaseOutputBuffer(out,false);if((info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0)outputDone=true;
                }
            }
            if(running&&track!=null){long expected=durationMs;while(running&&getPosition()+40<expected)SystemClock.sleep(20);}
            if(running)listener.onComplete();
        }catch(InterruptedException e){Thread.currentThread().interrupt();}
        catch(Exception e){if(running)listener.onError(e.getMessage()==null?"AudioTrack 播放失败":e.getMessage());}
        finally{running=false;if(codec!=null){try{codec.stop();}catch(Throwable ignored){}try{codec.release();}catch(Throwable ignored){}}try{ex.release();}catch(Throwable ignored){}if(track!=null){try{track.pause();track.flush();track.release();}catch(Throwable ignored){}track=null;}ready=false;}
    }
}
