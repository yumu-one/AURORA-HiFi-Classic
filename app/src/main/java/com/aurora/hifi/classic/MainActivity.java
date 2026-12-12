package com.aurora.hifi.classic;

import android.Manifest;
import android.app.Activity;
import android.content.ContentUris;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.view.Gravity;
import android.widget.*;
import java.io.IOException;
import java.util.*;

public class MainActivity extends Activity {
    private static final int REQ_STORAGE=41, REQ_LRC=42;
    private final List<Track> tracks=new ArrayList<Track>();
    private final List<LrcLine> lyrics=new ArrayList<LrcLine>();
    private TrackAdapter adapter;
    private TextView status,now,lyric,time;
    private ListView list;
    private MediaPlayer player;
    private int index=-1;
    private Button play;
    private SeekBar seek;
    private final Handler handler=new Handler();
    private boolean seeking=false,prepared=false;
    private Runnable ticker;

    public void onCreate(Bundle b){super.onCreate(b);buildUi();adapter=new TrackAdapter(this,tracks);list.setAdapter(adapter);list.setOnItemClickListener((a,v,p,id)->playTrack(p));requestAccess();startTicker();}
    private void buildUi(){
        LinearLayout page=new LinearLayout(this);page.setOrientation(1);page.setPadding(18,20,18,12);page.setBackgroundColor(0xFF101319);
        TextView brand=new TextView(this);brand.setText("AURORA  /  HI-FI");brand.setTextColor(0xFFE8EDF5);brand.setTextSize(22);
        TextView edition=new TextView(this);edition.setText("CLASSIC  •  LOCAL LIBRARY + LYRICS");edition.setTextColor(0xFF8995A7);edition.setTextSize(11);
        status=new TextView(this);status.setText("正在准备音乐库…");status.setTextColor(0xFF9BA8BA);status.setPadding(0,12,0,8);
        list=new ListView(this);list.setDivider(null);list.setCacheColorHint(0);
        now=new TextView(this);now.setText("尚未播放");now.setTextColor(0xFFE8EDF5);now.setPadding(0,8,0,4);
        time=new TextView(this);time.setText("0:00 / 0:00");time.setTextColor(0xFF8995A7);
        seek=new SeekBar(this);seek.setMax(1000);seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){seeking=true;}
            public void onStopTrackingTouch(SeekBar b){if(prepared&&player!=null)player.seekTo((int)(player.getDuration()*b.getProgress()/1000f));seeking=false;}
            public void onProgressChanged(SeekBar b,int p,boolean f){}
        });
        lyric=new TextView(this);lyric.setText("选择歌曲后，可导入对应的 .lrc 歌词");lyric.setTextColor(0xFFB8C6D9);lyric.setTextSize(16);lyric.setGravity(Gravity.CENTER);lyric.setMinHeight(58);
        LinearLayout controls=new LinearLayout(this);controls.setGravity(Gravity.CENTER_VERTICAL);
        Button refresh=button("刷新"),prev=button("上一首"),next=button("下一首"),importLrc=button("导入 LRC");play=button("播放");
        controls.addView(refresh,new LinearLayout.LayoutParams(0,-2,1));controls.addView(prev,new LinearLayout.LayoutParams(0,-2,1));controls.addView(play,new LinearLayout.LayoutParams(0,-2,1));controls.addView(next,new LinearLayout.LayoutParams(0,-2,1));
        refresh.setOnClickListener(v->scan());prev.setOnClickListener(v->playTrack(index>0?index-1:tracks.size()-1));next.setOnClickListener(v->playTrack(index+1<tracks.size()?index+1:0));play.setOnClickListener(v->toggle());importLrc.setOnClickListener(v->chooseLrc());
        page.addView(brand);page.addView(edition);page.addView(status);page.addView(list,new LinearLayout.LayoutParams(-1,0,1));page.addView(now);page.addView(time);page.addView(seek);page.addView(lyric);page.addView(controls);page.addView(importLrc);setContentView(page);
    }
    private Button button(String s){Button b=new Button(this);b.setText(s);b.setTextColor(0xFFE8EDF5);b.setBackgroundColor(0xFF283342);return b;}
    private void requestAccess(){if(Build.VERSION.SDK_INT>=23&&checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE},REQ_STORAGE);else scan();}
    public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==REQ_STORAGE){if(g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)scan();else status.setText("未获得音乐读取权限");}}
    private void scan(){status.setText("正在扫描本地音频…");new AsyncTask<Void,Void,List<Track>>(){
        protected List<Track> doInBackground(Void...v){List<Track> out=new ArrayList<Track>();Cursor c=null;try{Uri u=MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;String[] cols={MediaStore.Audio.Media._ID,MediaStore.Audio.Media.TITLE,MediaStore.Audio.Media.ARTIST,MediaStore.Audio.Media.ALBUM,MediaStore.Audio.Media.DURATION};c=getContentResolver().query(u,cols,MediaStore.Audio.Media.IS_MUSIC+" != 0",null,MediaStore.Audio.Media.TITLE+" COLLATE NOCASE ASC");if(c!=null)while(c.moveToNext()){long id=c.getLong(c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID));out.add(new Track(id,c.getString(c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)),c.getString(c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)),c.getString(c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)),c.getLong(c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)),ContentUris.withAppendedId(u,id).toString()));}}catch(Exception ignored){}finally{if(c!=null)c.close();}return out;}
        protected void onPostExecute(List<Track> out){tracks.clear();tracks.addAll(out);adapter.notifyDataSetChanged();status.setText("曲库中有 "+tracks.size()+" 首歌曲");}
    }.execute();}
    private void chooseLrc(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("text/*");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);try{startActivityForResult(i,REQ_LRC);}catch(Exception e){Toast.makeText(this,"当前系统不支持文件选择器",0).show();}}
    protected void onActivityResult(int r,int result,Intent data){super.onActivityResult(r,result,data);if(r==REQ_LRC&&result==RESULT_OK&&data!=null&&data.getData()!=null){Uri u=data.getData();try{getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}try{lyrics.clear();lyrics.addAll(LrcParser.parse(LyricReader.read(this,u)));lyric.setText(lyrics.isEmpty()?"没有识别到有效的时间标签":"歌词已载入 · "+lyrics.size()+" 行");}catch(Exception e){lyric.setText("歌词读取失败");}}}
    private void playTrack(int p){if(tracks.isEmpty()||p<0||p>=tracks.size())return;release();index=p;lyrics.clear();lyric.setText("请导入这首歌曲对应的 .lrc 歌词");Track t=tracks.get(p);now.setText("正在加载："+t.title);try{player=new MediaPlayer();player.setDataSource(this,Uri.parse(t.uri));player.setOnPreparedListener(mp->{prepared=true;mp.start();now.setText("正在播放  •  "+t.title+" — "+t.artist);play.setText("暂停");});player.setOnCompletionListener(mp->{play.setText("播放");if(index+1<tracks.size())playTrack(index+1);});player.setOnErrorListener((mp,w,e)->{now.setText("播放失败：系统可能不支持该文件编码");release();return true;});player.prepareAsync();}catch(IOException e){now.setText("无法打开该音频文件");release();}}
    private void toggle(){if(player==null){if(!tracks.isEmpty())playTrack(index>=0?index:0);return;}if(!prepared)return;if(player.isPlaying()){player.pause();play.setText("继续");}else{player.start();play.setText("暂停");}}
    private void startTicker(){ticker=new Runnable(){public void run(){if(prepared&&player!=null)try{int d=player.getDuration(),p=player.getCurrentPosition();if(d>0){time.setText(Track.formatTime(p)+" / "+Track.formatTime(d));if(!seeking)seek.setProgress((int)(p*1000f/d));int a=-1;for(int i=0;i<lyrics.size();i++){if(lyrics.get(i).timeMs<=p)a=i;else break;}if(a>=0)lyric.setText(lyrics.get(a).text);}}catch(Exception ignored){}handler.postDelayed(this,250);}};handler.post(ticker);}
    private void release(){prepared=false;if(player!=null){try{player.reset();player.release();}catch(Exception ignored){}player=null;}play.setText("播放");}
    protected void onDestroy(){handler.removeCallbacks(ticker);release();super.onDestroy();}
}