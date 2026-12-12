package com.aurora.hifi.classic;

import android.Manifest;
import android.app.Activity;
import android.content.ContentUris;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.media.MediaMetadataRetriever;
import android.graphics.BitmapFactory;
import android.provider.DocumentsContract;
import android.os.Environment;
import android.provider.Settings;
import android.widget.ImageView;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.io.IOException;
import java.util.*;

public class MainActivity extends Activity {
    private static final int REQ_STORAGE=41, REQ_LRC=42, REQ_FOLDER=43, REQ_ALL_FILES=44;
    private int BG=0xFF0B0D10, PANEL=0xFF15191E, PANEL2=0xFF1D232A;
    private int TEXT=0xFFF0F2F4, MUTED=0xFF929BA5, ACCENT=0xFFD4DCE4;
    private boolean english=false;
    private int palette=0;
    private final List<Track> tracks=new ArrayList<Track>();
    private final List<LrcLine> lyrics=new ArrayList<LrcLine>();
    private TrackAdapter adapter;
    private TextView status,now,lyric,time,play;
    private ImageView cover;
    private Uri selectedTree;
    private final Map<String,Uri> folderLyrics=new HashMap<String,Uri>();
    private final Map<String,String> audioFileNames=new HashMap<String,String>();
    private EditText search;
    private ListView list;
    private MediaPlayer player;
    private int index=-1;
    private SeekBar seek;
    private final Handler handler=new Handler();
    private boolean seeking=false,prepared=false;
    private Runnable ticker;

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        english=getPreferences(0).getBoolean("english",false); palette=getPreferences(0).getInt("palette",0); String savedTree=getPreferences(0).getString("music_tree",null);if(savedTree!=null)try{selectedTree=Uri.parse(savedTree);}catch(Exception ignored){} applyPalette();
        if(Build.VERSION.SDK_INT>=21){getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);}
        buildUi();
        adapter=new TrackAdapter(this,new ArrayList<Track>());
        list.setAdapter(adapter);
        list.setOnItemClickListener((a,v,p,id)->playTrack(tracks.indexOf(adapter.getItemTrack(p))));
        requestAccess();
        startTicker();
    }

    private void buildUi(){
        LinearLayout page=new LinearLayout(this);page.setOrientation(1);page.setBackgroundColor(BG);
        page.setPadding(dp(20),dp(18),dp(20),dp(8));
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setOrientation(0);
        LinearLayout brand=new LinearLayout(this);brand.setOrientation(1);
        TextView logo=label("A U R O R A",22,TEXT,true);if(Build.VERSION.SDK_INT>=21)logo.setLetterSpacing(0.12f);
        TextView edition=label("REFERENCE AUDIO PLAYER  /  CLASSIC",9,MUTED,true);
        brand.addView(logo);brand.addView(edition);
        TextView mark=label("⚙  "+(english?"SETTINGS":"设置"),10,ACCENT,true);mark.setGravity(Gravity.CENTER);mark.setOnClickListener(v->showSettings());
        GradientDrawable markBg=shape(PANEL2,dp(7),0xFF303841,1);mark.setBackground(markBg);mark.setPadding(dp(12),dp(9),dp(12),dp(9));
        header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));header.addView(mark);
        page.addView(header);
        LinearLayout folderRow=new LinearLayout(this);folderRow.setGravity(Gravity.CENTER_VERTICAL);folderRow.setPadding(0,dp(12),0,0);
        TextView chooseFolder=label(english?"＋ SELECT MUSIC FOLDER":"＋ 选择音乐文件夹",11,ACCENT,true);chooseFolder.setPadding(dp(12),dp(9),dp(12),dp(9));chooseFolder.setBackground(shape(PANEL2,dp(8),0xFF303841,1));chooseFolder.setOnClickListener(v->chooseMusicFolder());
        TextView allFiles=label(english?"ALL FILES ACCESS":"所有文件权限",10,MUTED,true);allFiles.setGravity(Gravity.CENTER);allFiles.setPadding(dp(12),dp(9),dp(12),dp(9));allFiles.setOnClickListener(v->requestAllFilesAccess());
        folderRow.addView(chooseFolder,new LinearLayout.LayoutParams(0,-2,1));folderRow.addView(allFiles);page.addView(folderRow);
        View gap=new View(this);page.addView(gap,new LinearLayout.LayoutParams(1,dp(22)));

        LinearLayout titleRow=new LinearLayout(this);titleRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView title=label(english?"MUSIC LIBRARY":"音乐库",25,TEXT,true);
        status=label(english?"Preparing library":"正在准备本地曲库",11,MUTED,false);
        LinearLayout heading=new LinearLayout(this);heading.setOrientation(1);heading.addView(title);heading.addView(status);
        titleRow.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        TextView refresh=label("↻",24,ACCENT,false);refresh.setGravity(Gravity.CENTER);refresh.setBackground(shape(PANEL,dp(12),0xFF303841,1));refresh.setPadding(dp(14),dp(7),dp(14),dp(7));refresh.setOnClickListener(v->scan());
        titleRow.addView(refresh);page.addView(titleRow);
        View g2=new View(this);page.addView(g2,new LinearLayout.LayoutParams(1,dp(16)));

        search=new EditText(this);search.setSingleLine(true);search.setTextColor(TEXT);search.setHintTextColor(MUTED);search.setHint(english?"Search title, artist or album":"搜索曲名、艺术家或专辑");search.setTextSize(14);search.setPadding(dp(15),0,dp(15),0);search.setBackground(shape(PANEL,dp(12),0xFF293039,1));
        page.addView(search,new LinearLayout.LayoutParams(-1,dp(48)));
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int count){filter(s.toString());}public void afterTextChanged(Editable e){}});
        View g3=new View(this);page.addView(g3,new LinearLayout.LayoutParams(1,dp(13)));
        TextView section=label(english?"ALL TRACKS                                      TITLE / ARTIST":"全部曲目                                      标题 / 艺术家",9,MUTED,true);page.addView(section);
        list=new ListView(this);list.setDivider(new android.graphics.drawable.ColorDrawable(0xFF252B32));list.setDividerHeight(dp(1));list.setCacheColorHint(Color.TRANSPARENT);list.setSelector(android.R.color.transparent);list.setBackgroundColor(BG);
        page.addView(list,new LinearLayout.LayoutParams(-1,0,1));

        LinearLayout dock=new LinearLayout(this);dock.setOrientation(1);dock.setPadding(dp(15),dp(13),dp(15),dp(12));dock.setBackground(shape(PANEL,dp(16),0xFF2A3139,1));
        LinearLayout trackRow=new LinearLayout(this);trackRow.setGravity(Gravity.CENTER_VERTICAL);
        cover=new ImageView(this);cover.setScaleType(ImageView.ScaleType.CENTER_CROP);cover.setBackground(shape(PANEL2,dp(10),0,0));trackRow.addView(cover,new LinearLayout.LayoutParams(dp(58),dp(58)));
        LinearLayout trackMeta=new LinearLayout(this);trackMeta.setOrientation(1);trackMeta.setPadding(dp(12),0,0,0);
        now=label("尚未播放",14,TEXT,true);TextView sub=label("AURORA  /  READY",9,MUTED,true);trackMeta.addView(now);trackMeta.addView(sub);
        trackRow.addView(trackMeta,new LinearLayout.LayoutParams(0,-2,1));
        play=label("▶",19,TEXT,true);play.setGravity(Gravity.CENTER);play.setBackground(shape(0xFFE1E6EB,dp(24),0,0));play.setTextColor(BG);trackRow.addView(play,new LinearLayout.LayoutParams(dp(46),dp(46)));
        play.setOnClickListener(v->toggle());dock.addView(trackRow);
        seek=new SeekBar(this);seek.setMax(1000);if(Build.VERSION.SDK_INT>=21){seek.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENT));seek.setThumbTintList(android.content.res.ColorStateList.valueOf(ACCENT));seek.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF3B444E));}
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){seeking=true;}public void onStopTrackingTouch(SeekBar b){if(prepared&&player!=null)player.seekTo((int)(player.getDuration()*b.getProgress()/1000f));seeking=false;}public void onProgressChanged(SeekBar b,int p,boolean f){}});
        dock.addView(seek,new LinearLayout.LayoutParams(-1,dp(24)));
        LinearLayout foot=new LinearLayout(this);foot.setGravity(Gravity.CENTER_VERTICAL);
        time=label("0:00  /  0:00",10,MUTED,true);
        TextView importButton=label(english?"IMPORT LRC":"导入 LRC",10,ACCENT,true);importButton.setPadding(dp(12),dp(6),dp(12),dp(6));importButton.setBackground(shape(PANEL2,dp(8),0,0));importButton.setOnClickListener(v->chooseLrc());
        foot.addView(time,new LinearLayout.LayoutParams(0,-2,1));foot.addView(importButton);dock.addView(foot);
        lyric=label(english?"Load synchronized lyrics after selecting a track":"选择歌曲后载入同步歌词",12,MUTED,false);lyric.setGravity(Gravity.CENTER);lyric.setPadding(0,dp(8),0,0);dock.addView(lyric);
        View dockGap=new View(this);page.addView(dockGap,new LinearLayout.LayoutParams(1,dp(10)));page.addView(dock);
        setContentView(page);
    }

    private void applyPalette(){
        if(palette==1){BG=0xFF101820;PANEL=0xFF1B2935;PANEL2=0xFF26394A;ACCENT=0xFF79C7D8;}
        else if(palette==2){BG=0xFF171014;PANEL=0xFF251820;PANEL2=0xFF35212C;ACCENT=0xFFE6A0B8;}
        else if(palette==3){BG=0xFF10170F;PANEL=0xFF1B2819;PANEL2=0xFF293A25;ACCENT=0xFFB7D98B;}
        else{BG=0xFF0B0D10;PANEL=0xFF15191E;PANEL2=0xFF1D232A;ACCENT=0xFFD4DCE4;}
    }
    private void showSettings(){
        final String[] languages={"简体中文","English"};
        new android.app.AlertDialog.Builder(this).setTitle(english?"Language":"语言")
            .setSingleChoiceItems(languages,english?1:0,(d,w)->{english=(w==1);getPreferences(0).edit().putBoolean("english",english).apply();d.dismiss();showPaletteSettings();})
            .setNegativeButton(english?"Cancel":"取消",null).show();
    }
    private void showPaletteSettings(){
        final String[] names=english?new String[]{"Obsidian / Silver","Ocean / Cyan","Burgundy / Rose","Forest / Lime"}:new String[]{"曜石黑 / 银白","深海蓝 / 冰青","勃艮第 / 玫瑰","森林绿 / 青柠"};
        new android.app.AlertDialog.Builder(this).setTitle(english?"Color theme":"颜色主题")
            .setSingleChoiceItems(names,palette,(d,w)->{palette=w;getPreferences(0).edit().putInt("palette",palette).apply();d.dismiss();recreate();})
            .setNegativeButton(english?"Cancel":"取消",null).show();
    }
    private void filter(String q){if(adapter==null)return;String s=q==null?"":q.trim().toLowerCase(Locale.ROOT);List<Track> out=new ArrayList<Track>();for(Track t:tracks){String v=(t.title+" "+t.artist+" "+t.album).toLowerCase(Locale.ROOT);if(v.contains(s))out.add(t);}adapter.setTracks(out);status.setText(out.size()+" 首曲目  /  本地文件");}
    private TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private GradientDrawable shape(int color,int radius,int stroke,int width){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(radius);if(width>0)d.setStroke(width,stroke);return d;}
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}

    private void requestAccess(){
        if(Build.VERSION.SDK_INT>=30 && !Environment.isExternalStorageManager()) status.setText("请授予所有文件访问权限，或选择音乐文件夹");
        String permission = Build.VERSION.SDK_INT >= 33 ? "android.permission.READ_MEDIA_AUDIO" : Manifest.permission.READ_EXTERNAL_STORAGE;
        if(Build.VERSION.SDK_INT>=23 && checkSelfPermission(permission)!=PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{permission},REQ_STORAGE); else scan();
    }
    private void requestAllFilesAccess(){
        if(Build.VERSION.SDK_INT<30){requestAccess();return;}
        if(Environment.isExternalStorageManager()){Toast.makeText(this,"已获得所有文件访问权限",Toast.LENGTH_SHORT).show();return;}
        try{Intent i=new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);i.setData(Uri.parse("package:"+getPackageName()));startActivityForResult(i,REQ_ALL_FILES);}
        catch(Exception e){try{startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));}catch(Exception ignored){}}
    }
    private void chooseMusicFolder(){
        if(Build.VERSION.SDK_INT<21){Toast.makeText(this,"文件夹选择需要 Android 5.0 或更高版本",Toast.LENGTH_LONG).show();return;}
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION|Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
        try{startActivityForResult(i,REQ_FOLDER);}catch(Exception e){Toast.makeText(this,"系统不支持文件夹选择",Toast.LENGTH_SHORT).show();}
    }
    private String baseName(String n){if(n==null)return "";int d=n.lastIndexOf('.');return (d>0?n.substring(0,d):n).toLowerCase(Locale.ROOT);}
    private void scanSelectedFolder(final Uri tree){
        status.setText("正在扫描所选文件夹…");
        new AsyncTask<Void,Void,List<Track>>(){protected List<Track> doInBackground(Void...v){List<Track> out=new ArrayList<Track>();folderLyrics.clear();audioFileNames.clear();scanTree(tree,DocumentsContract.getTreeDocumentId(tree),out,0);for(Track t:out){Uri l=folderLyrics.get(audioFileNames.get(t.uri));if(l!=null)folderLyrics.put(t.uri,l);}Collections.sort(out,(a,b)->a.title.compareToIgnoreCase(b.title));return out;}
            protected void onPostExecute(List<Track> out){tracks.clear();tracks.addAll(out);filter(search.getText().toString());status.setText("文件夹已索引 / "+tracks.size()+" 首曲目");}}.execute();
    }
    private void scanTree(Uri tree,String parentId,List<Track> out,int depth){
        if(depth>12)return;Cursor c=null;
        try{Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,parentId);
            c=getContentResolver().query(children,new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE},null,null,null);if(c==null)return;
            while(c.moveToNext()){String doc=c.getString(0),name=c.getString(1),mime=c.getString(2);Uri child=DocumentsContract.buildDocumentUriUsingTree(tree,doc);
                if(DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)){scanTree(tree,doc,out,depth+1);continue;}
                String lower=name==null?"":name.toLowerCase(Locale.ROOT);
                if(lower.endsWith(".lrc")){folderLyrics.put(baseName(name),child);continue;}
                if(!(mime!=null&&mime.startsWith("audio/"))&&!lower.matches(".*\\.(mp3|flac|wav|m4a|aac|ogg|opus|ape|aiff|wma)$"))continue;
                MediaMetadataRetriever mmr=new MediaMetadataRetriever();try{mmr.setDataSource(this,child);String title=mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE),artist=mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST),album=mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM),dur=mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);out.add(new Track(child.toString().hashCode(),title==null?name:title,artist,album,dur==null?0:Long.parseLong(dur),child.toString()));audioFileNames.put(child.toString(),baseName(name));}catch(Exception ignored){}finally{try{mmr.release();}catch(Exception ignored){}}
            }
        }catch(Exception ignored){}finally{if(c!=null)c.close();}
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==REQ_STORAGE){if(g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)scan();else status.setText("未获得音乐读取权限，请在系统设置中允许访问音频文件");}}
    private void scan(){if(selectedTree!=null){scanSelectedFolder(selectedTree);return;}status.setText("正在扫描本地音频…");new AsyncTask<Void,Void,List<Track>>(){protected List<Track> doInBackground(Void...v){List<Track> out=new ArrayList<Track>();Cursor c=null;try{Uri u=MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;String[] cols={MediaStore.Audio.Media._ID,MediaStore.Audio.Media.TITLE,MediaStore.Audio.Media.ARTIST,MediaStore.Audio.Media.ALBUM,MediaStore.Audio.Media.DURATION};c=getContentResolver().query(u,cols,MediaStore.Audio.Media.IS_MUSIC+" != 0",null,MediaStore.Audio.Media.TITLE+" COLLATE NOCASE ASC");if(c!=null)while(c.moveToNext()){long id=c.getLong(c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID));out.add(new Track(id,c.getString(c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)),c.getString(c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)),c.getString(c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)),c.getLong(c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)),ContentUris.withAppendedId(u,id).toString()));}}catch(Exception ignored){}finally{if(c!=null)c.close();}return out;}protected void onPostExecute(List<Track> out){tracks.clear();tracks.addAll(out);filter(search.getText().toString());status.setText("曲库已索引  /  "+tracks.size()+" 首曲目");}}.execute();}
    private void chooseLrc(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("text/*");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);try{startActivityForResult(i,REQ_LRC);}catch(Exception e){Toast.makeText(this,"当前系统不支持文件选择器",Toast.LENGTH_SHORT).show();}}
    @Override protected void onActivityResult(int r,int result,Intent data){super.onActivityResult(r,result,data);if(r==REQ_ALL_FILES){if(Build.VERSION.SDK_INT>=30&&Environment.isExternalStorageManager())scan();else status.setText("尚未授予所有文件访问权限");return;}if(r==REQ_FOLDER&&result==RESULT_OK&&data!=null&&data.getData()!=null){Uri tree=data.getData();try{getContentResolver().takePersistableUriPermission(tree,data.getFlags()&(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION));}catch(Exception ignored){}selectedTree=tree;getPreferences(0).edit().putString("music_tree",tree.toString()).apply();scanSelectedFolder(tree);return;}if(r==REQ_LRC&&result==RESULT_OK&&data!=null&&data.getData()!=null){Uri u=data.getData();try{getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}try{lyrics.clear();lyrics.addAll(LrcParser.parse(LyricReader.read(this,u)));lyric.setText(lyrics.isEmpty()?"没有识别到有效的时间标签":"歌词已载入 · "+lyrics.size()+" 行");}catch(Exception e){lyric.setText("歌词读取失败");}}}
    private void playTrack(int p){if(tracks.isEmpty()||p<0||p>=tracks.size())return;release();index=p;lyrics.clear();Track t=tracks.get(p);now.setText(t.title);loadCover(t);Uri sidecar=folderLyrics.get(t.uri);if(sidecar==null)sidecar=folderLyrics.get(baseName(t.title));if(sidecar!=null)try{lyrics.addAll(LrcParser.parse(LyricReader.read(this,sidecar)));}catch(Exception ignored){}lyric.setText(lyrics.isEmpty()?"请导入当前歌曲的 .lrc 歌词":"已自动载入同步歌词 · "+lyrics.size()+" 行");try{player=new MediaPlayer();player.setDataSource(this,Uri.parse(t.uri));player.setOnPreparedListener(mp->{prepared=true;mp.start();play.setText("Ⅱ");});player.setOnCompletionListener(mp->{if(index+1<tracks.size())playTrack(index+1);else play.setText("▶");});player.setOnErrorListener((mp,w,e)->{now.setText("音频解码或读取失败");release();return true;});player.prepareAsync();}catch(IOException e){now.setText("无法打开音频文件");release();}}
    private String baseNameFromUri(String value){try{return baseName(Uri.parse(value).getLastPathSegment());}catch(Exception e){return "";}}
    private void loadCover(Track t){if(cover==null)return;cover.setImageDrawable(null);MediaMetadataRetriever m=new MediaMetadataRetriever();try{m.setDataSource(this,Uri.parse(t.uri));byte[] b=m.getEmbeddedPicture();if(b!=null)cover.setImageBitmap(BitmapFactory.decodeByteArray(b,0,b.length));}catch(Exception ignored){}finally{try{m.release();}catch(Exception ignored){}}}
    private void toggle(){if(player==null){if(!tracks.isEmpty())playTrack(index>=0?index:0);return;}if(!prepared)return;if(player.isPlaying()){player.pause();play.setText("▶");}else{player.start();play.setText("Ⅱ");}}
    private void startTicker(){ticker=new Runnable(){public void run(){if(prepared&&player!=null)try{int d=player.getDuration(),p=player.getCurrentPosition();if(d>0){time.setText(Track.formatTime(p)+"  /  "+Track.formatTime(d));if(!seeking)seek.setProgress((int)(p*1000f/d));int a=-1;for(int i=0;i<lyrics.size();i++){if(lyrics.get(i).timeMs<=p)a=i;else break;}if(a>=0)lyric.setText(lyrics.get(a).text);}}catch(Exception ignored){}handler.postDelayed(this,250);}};handler.post(ticker);}
    private void release(){prepared=false;if(player!=null){try{player.reset();player.release();}catch(Exception ignored){}player=null;}if(play!=null)play.setText("▶");}
    @Override protected void onDestroy(){handler.removeCallbacks(ticker);release();super.onDestroy();}
}
