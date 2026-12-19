package com.aurora.hifi.classic;

import android.Manifest;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ContentUris;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.media.MediaMetadata;
import android.graphics.drawable.BitmapDrawable;
import android.media.PlaybackParams;
import android.media.audiofx.Equalizer;
import android.media.MediaMetadataRetriever;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.net.Uri;
import android.os.*;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.Gravity;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.view.View;
import android.widget.*;
import java.io.InputStream;
import java.io.IOException;
import java.util.*;

public class MainActivity extends Activity {
    private static final int REQ_STORAGE=41, REQ_LRC=42, REQ_FOLDER=43, REQ_ALL_FILES=44, REQ_BACKGROUND=45;
    private int BG=0xFF0B0D10, PANEL=0xFF15191E, PANEL2=0xFF1D232A;
    private int defaultAccent=0xFFD4DCE4;
    private int TEXT=0xFFFFFFFF, MUTED=0xFFFFFFFF, ACCENT=0xFFFFFFFF;
    private boolean english=false, seeking=false, prepared=false;
    private int palette=0, themeMode=0, index=-1, currentLyric=-1, blurAmount=16;
    private int lyricFontSize=15, currentLyricFontSize=21, lyricBlurStrength=4;
    private final List<Track> tracks=new ArrayList<Track>();
    private final PlaybackQueue playbackQueue=new PlaybackQueue();
    private final List<LrcLine> lyrics=new ArrayList<LrcLine>();
    private final List<TextView> expandedLyricViews=new ArrayList<TextView>();
    private TrackAdapter adapter;
    private TextView status,now,nowArtist,lyric,time,play,expandedTitle,expandedArtist,expandedTime,expandedPlay,expandedLyricHint;
    private ImageView cover, expandedCover, backgroundImage, expandedBackground;
    private View homeScrim;
    private LinearLayout homePage;
    private View expandedBackdropTint;
    private FrameLayout root, expandedPage, expandedArtworkFrame;
    private View expandedArtworkSurface;
    private int expandedArtworkBaseHeight, expandedArtworkMaxHeight;
    private float artworkZoomProgress=0f, artworkTouchDownY;
    private float miniTouchDownY;
    private boolean artworkDragging=false, miniTouchDragging=false;
    private float morphTouchDownY=0f, morphProgress=0f;
    private float morphDownProgress=0f;
    private boolean morphTouchMoved=false, morphOpening=true, morphOverlayReady=false, morphPreparing=false, morphFinishPending=false;
    private float morphPendingTarget=0f;
    private android.animation.ValueAnimator morphGestureAnimator;
    private int morphGeneration=0;
    private float morphMiniCoverCorner=0f;
    private float morphGestureTravel=0f;
    private android.view.VelocityTracker morphVelocityTracker;
    private ImageView morphMiniSnapshot;
    private MorphCoverView gestureMorph;
    private android.graphics.RectF morphFromBounds, morphToBounds, morphPanelFrom, morphPanelTo;
    private android.graphics.RectF morphPanelClipRect=new android.graphics.RectF();
    private float morphPanelCorner=0f;
    private android.animation.ValueAnimator artworkZoomAnimator;
    private LinearLayout expandedLyricColumn;
    private ScrollView lyricScroll, playerScroll;
    private FrameLayout lyricLayer;
    private LinearLayout expandedFooter, expandedSongInfo;
    private LinearLayout miniPlayerBar, miniSongMeta;
    private FrameLayout miniCoverFrame;
    private View glassSettingsPanel;
    private int miniBarOffsetDp=0, miniInfoOffsetDp=0, miniInfoTextSize=13, miniInfoGapDp=3, miniBarHeightDp=64, miniCoverSizeDp=48, glassStrength=72, settingsGlassStrength=72, glassTransparency=68, glassRefraction=55;
    private int immersiveFooterOffsetDp=0,immersiveInfoOffsetDp=0,immersiveInfoTextSize=27,immersiveInfoGapDp=7,immersiveFooterScale=104;
    private boolean lyricImmersive=false;
    private Runnable lyricImmersiveTask;
    private Uri backgroundUri;
    private final List<Uri> selectedTrees=new ArrayList<Uri>();
    private final Map<String,Uri> folderLyrics=new HashMap<String,Uri>();
    private final Map<String,String> audioFileNames=new HashMap<String,String>();
    private EditText search;
    private View glassSource, glassSearch, glassNav;
    private Runnable glassRefreshTask;
    private Bitmap glassSnapshot,glassBlurSnapshot;
    private float glassSnapshotScale=1f;
    private boolean glassBackdropContinuous=false,glassBackdropScheduled=false,glassBackdropDirty=true;
    private long lastGlassCaptureNs=0L;
    private final java.util.IdentityHashMap<View,BackdropGlassDrawable> glassDrawables=new java.util.IdentityHashMap<View,BackdropGlassDrawable>();
    private ListView list;
    private MediaPlayer player;
    private UsbExclusivePlayer usbPlayer;
    private AudioTrackPlayer audioTrackPlayer;
    private OpenSlPlayer openSlPlayer;
    private int usbDeviceId=-1;
    private boolean usbExclusiveEnabled=false;
    private String audioOutputMode="auto";
    private MediaSession mediaSession;
    private android.content.BroadcastReceiver mediaActionReceiver;
    private long lastMediaNotificationUpdate=0L;
    private String lastMediaMetadataUri=null;
    private static final String ACTION_MEDIA_PREVIOUS="com.aurora.hifi.classic.MEDIA_PREVIOUS";
    private static final String ACTION_MEDIA_TOGGLE="com.aurora.hifi.classic.MEDIA_TOGGLE";
    private static final String ACTION_MEDIA_NEXT="com.aurora.hifi.classic.MEDIA_NEXT";
    private static final String MEDIA_CHANNEL_ID="aurora_playback";
    private static final int MEDIA_NOTIFICATION_ID=7301;
    private Equalizer equalizer;
    private final Map<Short,android.animation.ValueAnimator> eqBandAnimators=new HashMap<Short,android.animation.ValueAnimator>();
    private android.animation.ValueAnimator speedAnimator;
    private float playbackSpeed=1.0f;
    private SeekBar seek, expandedSeek;
    private final Handler handler=new Handler();
    private Runnable ticker;
    private boolean playerTransition=false, lyricMode=false, shuffleEnabled=false, settingsOpen=false;
    private int repeatMode=0;
    private List<Track> preShuffleTracks=null;
    private int expandedSubMode=0;
    private LinearLayout expandedContent, queueColumn;
    private ScrollView expandedScroll;
    private TextView expandedFormat, expandedDuration, queueAction, lyricsAction, footerShuffle, footerRepeat;
    private TextView miniHiResBadge, expandedHiResBadge;
    private boolean currentTrackHiRes=false;
    private FrameLayout usbExclusivePage;
    private TextView usbWindowStatus, usbWindowDevice, usbWindowOutput, usbWindowError, usbWindowToggle, usbWindowTrack, usbWindowPlay;
    private LinearLayout usbWindowDeviceList;
    private android.media.AudioDeviceCallback usbDeviceCallback;
    private String usbLastError="";
    private android.content.BroadcastReceiver usbPermissionReceiver;
    private int usbPendingAudioDeviceId=-1;
    private static final String ACTION_USB_PERMISSION="com.aurora.hifi.classic.USB_PERMISSION";
    private static final class AudioInfo { final String display; final boolean hiRes; AudioInfo(String d,boolean h){display=d;hiRes=h;} }
    // The cover itself fades through alpha, revealing the artwork-derived backdrop beneath it.
    private final class ArtworkFadeImageView extends ImageView {
        private final android.graphics.Paint maskPaint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        ArtworkFadeImageView(){super(MainActivity.this);}
        @Override protected void onDraw(android.graphics.Canvas canvas){
            int w=getWidth(),h=getHeight();if(w<=0||h<=0){super.onDraw(canvas);return;}
            int layer=canvas.saveLayer(0,0,w,h,null);
            super.onDraw(canvas);
            maskPaint.setShader(new android.graphics.LinearGradient(0,h*0.70f,0,h,0xFFFFFFFF,0x00FFFFFF,android.graphics.Shader.TileMode.CLAMP));
            maskPaint.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN));
            canvas.drawRect(0,0,w,h,maskPaint);
            maskPaint.setXfermode(null);maskPaint.setShader(null);
            canvas.restoreToCount(layer);
        }
    }
    // Masks only the lyric viewport's top edge, allowing lines to dissolve behind the fixed track header.
    private final class LyricFadeFrameLayout extends FrameLayout {
        private final Paint mask=new Paint(Paint.ANTI_ALIAS_FLAG);
        LyricFadeFrameLayout(){super(MainActivity.this);setWillNotDraw(false);}
        @Override protected void dispatchDraw(Canvas canvas){
            int w=getWidth(),h=getHeight();
            if(w<=0||h<=0){super.dispatchDraw(canvas);return;}
            int save=canvas.saveLayer(0,0,w,h,null);
            super.dispatchDraw(canvas);
            float fade=Math.min(dp(76),h*.22f);
            mask.setShader(new LinearGradient(0,0,0,fade,0x00FFFFFF,0xFFFFFFFF,Shader.TileMode.CLAMP));
            mask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
            canvas.drawRect(0,0,w,fade,mask);
            mask.setXfermode(null);mask.setShader(null);
            canvas.restoreToCount(save);
        }
    }

    // Locally drawn Apple Music-style filled transport and bottom navigation glyphs.
    private final class AppleStyleIcon extends TextView {
        private String glyph;
        private final android.graphics.Paint ink=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        AppleStyleIcon(String name,int size,int color){super(MainActivity.this);glyph=name;setText("");setTextSize(size);setTextColor(color);setGravity(Gravity.CENTER);setIncludeFontPadding(false);ink.setStrokeWidth(dp(1.9f));ink.setStrokeCap(android.graphics.Paint.Cap.ROUND);ink.setStrokeJoin(android.graphics.Paint.Join.ROUND);}
        void setGlyph(String name){glyph=name;invalidate();}
        @Override protected void onDraw(android.graphics.Canvas c){
            float side=Math.min(getWidth(),getHeight())*.58f;if(side<=0)return;c.save();c.translate((getWidth()-side)/2,(getHeight()-side)/2);c.scale(side/24f,side/24f);
            ink.setColor(getCurrentTextColor());ink.setStyle(android.graphics.Paint.Style.STROKE);ink.setStrokeWidth(1.9f);android.graphics.Path p=new android.graphics.Path();
            switch(glyph){
                case "play":ink.setStyle(android.graphics.Paint.Style.FILL);p.moveTo(6,3);p.lineTo(21,12);p.lineTo(6,21);p.close();c.drawPath(p,ink);break;
                case "pause":ink.setStyle(android.graphics.Paint.Style.FILL);c.drawRoundRect(4,2,9,22,1.5f,1.5f,ink);c.drawRoundRect(15,2,20,22,1.5f,1.5f,ink);break;
                case "previous":case "next":{
                    ink.setStyle(android.graphics.Paint.Style.FILL);
                    boolean back="previous".equals(glyph);
                    if(back){p.moveTo(11,3);p.lineTo(1,12);p.lineTo(11,21);p.close();c.drawPath(p,ink);p.reset();p.moveTo(23,3);p.lineTo(13,12);p.lineTo(23,21);p.close();c.drawPath(p,ink);}
                    else{p.moveTo(1,3);p.lineTo(11,12);p.lineTo(1,21);p.close();c.drawPath(p,ink);p.reset();p.moveTo(13,3);p.lineTo(23,12);p.lineTo(13,21);p.close();c.drawPath(p,ink);}
                    break;
                }
                case "shuffle":p.moveTo(3,7);p.cubicTo(9,7,14,17,20,17);p.moveTo(16,13);p.lineTo(20,17);p.lineTo(16,21);p.moveTo(3,17);p.cubicTo(9,17,14,7,20,7);p.moveTo(16,3);p.lineTo(20,7);p.lineTo(16,11);c.drawPath(p,ink);break;
                case "repeat":case "repeat-one":p.moveTo(17,3);p.lineTo(21,7);p.lineTo(17,11);p.moveTo(21,7);p.lineTo(6,7);p.quadTo(3,7,3,10);p.lineTo(3,12);p.moveTo(7,21);p.lineTo(3,17);p.lineTo(7,13);p.moveTo(3,17);p.lineTo(18,17);p.quadTo(21,17,21,14);p.lineTo(21,12);c.drawPath(p,ink);if("repeat-one".equals(glyph)){ink.setStyle(android.graphics.Paint.Style.FILL);ink.setTextSize(8);c.drawText("1",9,14,ink);}break;
                case "queue":{
                    ink.setStyle(android.graphics.Paint.Style.FILL);
                    for(int y:new int[]{5,12,19})c.drawCircle(3.5f,y,1.7f,ink);
                    ink.setStyle(android.graphics.Paint.Style.STROKE);ink.setStrokeWidth(2.5f);
                    for(int y:new int[]{5,12,19})c.drawLine(8, y,22,y,ink);
                    break;
                }
                case "lyrics":{
                    ink.setStyle(android.graphics.Paint.Style.STROKE);ink.setStrokeWidth(2.1f);
                    p.moveTo(5,3);p.lineTo(19,3);p.quadTo(22,3,22,6);p.lineTo(22,15);p.quadTo(22,18,19,18);p.lineTo(12,18);p.lineTo(7,22);p.lineTo(7,18);p.lineTo(5,18);p.quadTo(2,18,2,15);p.lineTo(2,6);p.quadTo(2,3,5,3);c.drawPath(p,ink);
                    ink.setStyle(android.graphics.Paint.Style.FILL);ink.setTextSize(8);ink.setTypeface(android.graphics.Typeface.create("sans-serif",android.graphics.Typeface.BOLD));c.drawText("“",6.5f,13,ink);c.drawText("”",13.5f,13,ink);break;
                }
                case "route":{
                    ink.setStyle(android.graphics.Paint.Style.STROKE);ink.setStrokeWidth(2.0f);
                    c.drawArc(3,2,21,20,215,110,false,ink);c.drawArc(6,5,18,17,215,110,false,ink);c.drawArc(9,8,15,14,215,110,false,ink);
                    ink.setStyle(android.graphics.Paint.Style.FILL);p.moveTo(12,13);p.lineTo(4,22);p.lineTo(20,22);p.close();c.drawPath(p,ink);break;
                }
                case "heart":case "heart-filled":p.moveTo(12,20);p.cubicTo(10,18,3,13,3,8);p.cubicTo(3,3,9,2,12,7);p.cubicTo(15,2,21,3,21,8);p.cubicTo(21,13,14,18,12,20);if("heart-filled".equals(glyph))ink.setStyle(android.graphics.Paint.Style.FILL);c.drawPath(p,ink);break;
                case "more":ink.setStyle(android.graphics.Paint.Style.FILL);c.drawCircle(5,12,1.8f,ink);c.drawCircle(12,12,1.8f,ink);c.drawCircle(19,12,1.8f,ink);break;
                case "home":p.moveTo(3,11);p.lineTo(12,3);p.lineTo(21,11);p.moveTo(6,10);p.lineTo(6,21);p.lineTo(18,21);p.lineTo(18,10);c.drawPath(p,ink);break;
                case "library":c.drawRoundRect(3,4,21,20,2,2,ink);c.drawLine(7,8,7,16,ink);c.drawLine(11,8,11,16,ink);c.drawLine(15,8,15,16,ink);break;
                case "search":c.drawCircle(10,10,6.5f,ink);c.drawLine(15,15,21,21,ink);break;
                case "settings":c.drawCircle(12,12,8,ink);c.drawCircle(12,12,3,ink);for(int a=0;a<8;a++){double q=a*Math.PI/4;c.drawLine((float)(12+9*Math.cos(q)),(float)(12+9*Math.sin(q)),(float)(12+11*Math.cos(q)),(float)(12+11*Math.sin(q)),ink);}break;
                default:c.drawCircle(12,12,8,ink);
            }c.restore();
        }
    }    private TextView iconControl(String name,int size,View.OnClickListener click){AppleStyleIcon v=new AppleStyleIcon(name,size,TEXT);v.setOnClickListener(click);return v;}
    private void setPlaybackIcon(TextView view,boolean playing){if(view instanceof AppleStyleIcon)((AppleStyleIcon)view).setGlyph(playing?"pause":"play");else if(view!=null)view.setText(playing?"Ⅱ":"▶");}

    private MorphCoverView transitionCover;
    private Bitmap currentArtworkBackdrop, backgroundLayerBitmap;
    private int rawArtworkAccent=0xFFD4DCE4;

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        english=getPreferences(0).getBoolean("english",false);
        themeMode=getPreferences(0).getInt("theme_mode",0);
        palette=themeMode==1?-1:0;
        blurAmount=getPreferences(0).getInt("background_blur",16);
        lyricFontSize=getPreferences(0).getInt("lyric_font_size",15);
        currentLyricFontSize=getPreferences(0).getInt("current_lyric_font_size",21);
        lyricBlurStrength=getPreferences(0).getInt("lyric_blur_strength",4);
        playbackSpeed=Math.max(0.1f,Math.min(5.0f,getPreferences(0).getFloat("playback_speed",1.0f)));
        miniBarOffsetDp=getPreferences(0).getInt("mini_bar_offset",0);
        miniInfoOffsetDp=getPreferences(0).getInt("mini_info_offset",0);
        miniInfoTextSize=getPreferences(0).getInt("mini_info_size",13);
        miniInfoGapDp=getPreferences(0).getInt("mini_info_gap",3);
        miniBarHeightDp=getPreferences(0).getInt("mini_bar_height",64);miniCoverSizeDp=getPreferences(0).getInt("mini_cover_size",48);
        glassStrength=getPreferences(0).getInt("glass_strength",72);settingsGlassStrength=getPreferences(0).getInt("settings_glass_strength",72);glassTransparency=getPreferences(0).getInt("glass_transparency",68);glassRefraction=getPreferences(0).getInt("glass_refraction",55);
        immersiveFooterOffsetDp=getPreferences(0).getInt("immersive_footer_offset",0);immersiveInfoOffsetDp=getPreferences(0).getInt("immersive_info_offset",0);immersiveInfoTextSize=getPreferences(0).getInt("immersive_info_size",27);immersiveInfoGapDp=getPreferences(0).getInt("immersive_info_gap",7);immersiveFooterScale=100;
        String savedTrees=getPreferences(0).getString("music_trees",null);
        String legacyTree=getPreferences(0).getString("music_tree",null);
        String savedBackground=getPreferences(0).getString("background_uri",null);
        if(savedTrees!=null)try{for(String value:savedTrees.split("\\n"))if(!value.trim().isEmpty())selectedTrees.add(Uri.parse(value));}catch(Exception ignored){}else if(legacyTree!=null)try{selectedTrees.add(Uri.parse(legacyTree));}catch(Exception ignored){}
        if(savedBackground!=null)try{backgroundUri=Uri.parse(savedBackground);}catch(Exception ignored){}
        applyPalette();
        if(Build.VERSION.SDK_INT>=21){getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);}
        prefer120HzDisplayMode();
        buildUi();
        initializeMediaSession();
        adapter=new TrackAdapter(this,new ArrayList<Track>());
        list.setAdapter(adapter);
        // Keep the floating glass surfaces in sync with the content moving beneath them.
        list.setOnScrollListener(new android.widget.AbsListView.OnScrollListener(){
            public void onScrollStateChanged(android.widget.AbsListView view,int scrollState){
                boolean moving=scrollState!=android.widget.AbsListView.OnScrollListener.SCROLL_STATE_IDLE;
                setGlassBackdropContinuous(moving);
                if(!moving)requestGlassBackdropRefresh();
            }
            public void onScroll(android.widget.AbsListView view,int firstVisibleItem,int visibleItemCount,int totalItemCount){
                if(glassBackdropContinuous)requestGlassBackdropRefresh();
            }
        });
        list.setOnItemClickListener((a,v,p,id)->startLibraryQueue(tracks.indexOf(adapter.getItemTrack(p))));
        requestAccess();
        startTicker();
    }

    /**
     * Request the panel's 120 Hz mode for the entire MORWEN activity.
     * Android may ignore the request when the panel, power policy or system
     * display settings do not allow 120 Hz.
     */
    private void prefer120HzDisplayMode(){
        try{
            android.view.WindowManager.LayoutParams params=getWindow().getAttributes();
            params.preferredRefreshRate=120f;
            if(Build.VERSION.SDK_INT>=23){
                android.view.Display display=getWindowManager().getDefaultDisplay();
                android.view.Display.Mode best=null;
                float bestRate=0f;
                for(android.view.Display.Mode mode:display.getSupportedModes()){
                    float rate=mode.getRefreshRate();
                    if(rate>=119f&&rate<=121f&&rate>bestRate){best=mode;bestRate=rate;}
                }
                if(best!=null)params.preferredDisplayModeId=best.getModeId();
            }
            getWindow().setAttributes(params);
        }catch(Throwable ignored){}
    }

    @Override protected void onResume(){
        super.onResume();
        prefer120HzDisplayMode();
    }

    private void buildUi(){
        root=new FrameLayout(this);
        backgroundImage=new ImageView(this);backgroundImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        root.addView(backgroundImage,new FrameLayout.LayoutParams(-1,-1));
        homeScrim=new View(this);homeScrim.setBackgroundColor(backgroundUri!=null?Color.TRANSPARENT:(isDarkTheme()?0xA8000000:0x22000000));root.addView(homeScrim,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout page=new LinearLayout(this);homePage=page;page.setOrientation(1);page.setPadding(dp(20),dp(14),dp(20),dp(10));
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout heading=new LinearLayout(this);heading.setOrientation(1);
        TextView eyebrow=label("A U R O R A   /   REFERENCE AUDIO",9,TEXT,true);eyebrow.setLetterSpacing(0.16f);eyebrow.setAlpha(0.72f);
        TextView title=label(english?"Music":"音乐",30,TEXT,true);title.setLetterSpacing(-0.025f);
        TextView subtitle=label(english?"YOUR LOCAL LIBRARY":"本地音乐库",10,TEXT,true);subtitle.setAlpha(0.68f);
        heading.addView(eyebrow);LinearLayout.LayoutParams titleLp=new LinearLayout.LayoutParams(-1,-2);titleLp.topMargin=dp(3);heading.addView(title,titleLp);LinearLayout.LayoutParams subtitleLp=new LinearLayout.LayoutParams(-1,-2);subtitleLp.topMargin=dp(1);heading.addView(subtitle,subtitleLp);
        TextView settings=label("⚙",21,TEXT,false);settings.setGravity(Gravity.CENTER);settings.setBackground(shape(PANEL,dp(24),0x223F4852,1));
        header.addView(heading,new LinearLayout.LayoutParams(0,-2,1));header.addView(settings,new LinearLayout.LayoutParams(dp(44),dp(44)));
        settings.setOnClickListener(v->showSettings());page.addView(header);
        LinearLayout sourceRow=new LinearLayout(this);sourceRow.setGravity(Gravity.CENTER_VERTICAL);sourceRow.setPadding(0,dp(12),0,dp(10));
        TextView source=label(english?"LOCAL FILES":"本地文件",11,ACCENT,true);glassSource=source;
        source.setPadding(dp(14),dp(8),dp(14),dp(8));source.setBackground(shape(PANEL,dp(18),0,0));
        source.setOnClickListener(v->chooseMusicFolder());source.setOnLongClickListener(v->{showFolderSettings();return true;});
        TextView permission=label(english?"ACCESS":"文件权限",10,MUTED,true);permission.setGravity(Gravity.CENTER);
        permission.setPadding(dp(12),dp(8),dp(4),dp(8));permission.setOnClickListener(v->requestAllFilesAccess());
        sourceRow.addView(source,new LinearLayout.LayoutParams(0,-2,1));sourceRow.addView(permission);page.addView(sourceRow);
        LinearLayout searchWrap=new LinearLayout(this);searchWrap.setGravity(Gravity.CENTER_VERTICAL);
        search=new EditText(this);search.setSingleLine(true);search.setTextColor(Color.WHITE);search.setHintTextColor(Color.WHITE);
        search.setHint(english?"Search songs, artists, albums":"搜索歌曲、歌手、专辑");search.setTextSize(14);
        search.setPadding(dp(17),0,dp(17),0);glassSearch=search;search.setBackground(glassSurface(18));search.setLetterSpacing(0.01f);
        searchWrap.addView(search,new LinearLayout.LayoutParams(-1,dp(46)));page.addView(searchWrap);
        search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int count){filter(s.toString());}public void afterTextChanged(android.text.Editable e){}});
        LinearLayout section=new LinearLayout(this);section.setGravity(Gravity.CENTER_VERTICAL);section.setPadding(dp(2),dp(16),dp(2),dp(8));
        LinearLayout sectionText=new LinearLayout(this);sectionText.setOrientation(1);
        sectionText.addView(label(english?"All songs":"全部歌曲",19,TEXT,true));
        status=label(english?"Loading library":"正在读取本地曲库",10,MUTED,false);sectionText.addView(status);
        TextView refresh=label("↻",22,TEXT,false);refresh.setGravity(Gravity.CENTER);refresh.setOnClickListener(v->scan());
        section.addView(sectionText,new LinearLayout.LayoutParams(0,-2,1));section.addView(refresh,new LinearLayout.LayoutParams(dp(40),dp(40)));page.addView(section);
        list=new ListView(this);list.setDivider(null);list.setDividerHeight(0);
        list.setCacheColorHint(Color.TRANSPARENT);list.setSelector(android.R.color.transparent);list.setBackgroundColor(Color.TRANSPARENT);
        page.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout bottom=new LinearLayout(this);bottom.setOrientation(1);bottom.setPadding(dp(2),dp(7),dp(2),dp(2));
        miniPlayerBar=new LinearLayout(this);LinearLayout mini=miniPlayerBar;mini.setGravity(Gravity.CENTER_VERTICAL);mini.setPadding(dp(9),dp(8),dp(8),dp(8));mini.setBackground(glassPanel());
        if(Build.VERSION.SDK_INT>=21)mini.setElevation(dp(8));
        miniCoverFrame=new FrameLayout(this);
        cover=new ImageView(this);cover.setScaleType(ImageView.ScaleType.CENTER_CROP);cover.setBackground(shape(PANEL2,dp(999),0,0));
        cover.setClipToOutline(true);
        cover.setOutlineProvider(new android.view.ViewOutlineProvider(){@Override public void getOutline(View view,android.graphics.Outline outline){outline.setOval(0,0,view.getWidth(),view.getHeight());}});
        miniCoverFrame.addView(cover,new FrameLayout.LayoutParams(-1,-1));
        miniHiResBadge=createHiResBadge(false);
        FrameLayout.LayoutParams miniBadgeLp=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.RIGHT);
        miniBadgeLp.setMargins(0,0,dp(2),dp(2));miniCoverFrame.addView(miniHiResBadge,miniBadgeLp);
        mini.addView(miniCoverFrame,new LinearLayout.LayoutParams(dp(miniCoverSizeDp),dp(miniCoverSizeDp)));
        miniSongMeta=new LinearLayout(this);LinearLayout meta=miniSongMeta;meta.setOrientation(1);meta.setGravity(Gravity.CENTER_VERTICAL);meta.setPadding(dp(11),0,dp(8),0);
        now=label("选择一首歌曲",13,TEXT,true);nowArtist=label("本地音乐",10,MUTED,false);
        setMarquee(now);setMarquee(nowArtist);
        meta.addView(now);LinearLayout.LayoutParams artistLp=new LinearLayout.LayoutParams(-1,-2);artistLp.topMargin=dp(miniInfoGapDp);meta.addView(nowArtist,artistLp);
        mini.addView(meta,new LinearLayout.LayoutParams(0,-2,1));
        TextView previousMini=iconControl("previous",18,v->previousTrack());
        TextView playMini=iconControl("play",18,v->toggle());
        TextView nextMini=iconControl("next",18,v->nextTrack());
        mini.addView(previousMini,new LinearLayout.LayoutParams(dp(34),dp(42)));
        play=playMini;play.setBackgroundColor(Color.TRANSPARENT);play.setTextColor(Color.WHITE);
        mini.addView(play,new LinearLayout.LayoutParams(dp(40),dp(40)));
        mini.addView(nextMini,new LinearLayout.LayoutParams(dp(34),dp(42)));
        applyMiniLayoutSettings();
        // The home mini-player itself is the gesture origin: hold and pull upward to enter immersive mode.
        // The transition begins after release; the cover never follows the finger while dragging.
        mini.setOnTouchListener((v,event)->handleMiniPlayerTouch(event));
        cover.setOnTouchListener((v,event)->handleMiniPlayerTouch(event));
        meta.setOnTouchListener((v,event)->handleMiniPlayerTouch(event));
        bottom.addView(mini);
        seek=createSeek();seek.setProgressDrawable(new android.graphics.drawable.ClipDrawable(shape(ACCENT,dp(3),0,0),Gravity.LEFT,android.graphics.drawable.ClipDrawable.HORIZONTAL));
        seek.setVisibility(View.GONE);
        time=label("0:00 / 0:00",9,MUTED,true);time.setVisibility(View.GONE);
        LinearLayout nav=new LinearLayout(this);nav.setGravity(Gravity.CENTER);nav.setPadding(dp(7),dp(7),dp(7),dp(7));
        glassNav=nav;nav.setBackground(glassSurface(999));
        LinearLayout home=navItem("home",english?"Home":"首页",true);
        LinearLayout settingsTab=navItem("settings",english?"Settings":"设置",false);
        LinearLayout searchTab=navItem("search",english?"Search":"搜索",false);
        LinearLayout[] tabs={home,settingsTab,searchTab};
        for(LinearLayout tab:tabs)nav.addView(tab,new LinearLayout.LayoutParams(0,dp(64),1));
        home.setOnClickListener(v->{list.setSelection(0);});
        settingsTab.setOnClickListener(v->showSettings());
        searchTab.setOnClickListener(v->{search.requestFocus();((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(search,android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);});
        LinearLayout.LayoutParams navLp=new LinearLayout.LayoutParams(-1,-2);navLp.topMargin=dp(8);bottom.addView(nav,navLp);
        root.addView(page,new FrameLayout.LayoutParams(-1,-1));
        FrameLayout.LayoutParams floatingLp=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        floatingLp.leftMargin=dp(14);floatingLp.rightMargin=dp(14);floatingLp.bottomMargin=dp(10);
        root.addView(bottom,floatingLp);
        bottom.setClipChildren(false);bottom.setClipToPadding(false);
        buildExpandedPlayer();setContentView(root);applyBackground();root.post(this::refreshGlassBackdrops);
    }

    private LinearLayout navItem(String glyph,String text,boolean active){
        LinearLayout wrap=new LinearLayout(this);wrap.setOrientation(1);wrap.setGravity(Gravity.CENTER);
        wrap.setPadding(dp(2),dp(5),dp(2),dp(4));
        if(active)wrap.setBackground(shape(isDarkTheme()?0x665E6873:0x44FFFFFF,dp(24),0x224A5662,1));
        TextView icon=new AppleStyleIcon(glyph,19,active?ACCENT:MUTED);
        TextView caption=label(text,9,active?TEXT:MUTED,active);caption.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams iconLp=new LinearLayout.LayoutParams(-1,dp(30));
        wrap.addView(icon,iconLp);
        LinearLayout.LayoutParams textLp=new LinearLayout.LayoutParams(-1,dp(18));
        wrap.addView(caption,textLp);return wrap;
    }

    private android.graphics.drawable.Drawable glassPanel(){ return glassPanel(glassStrength); }
    private android.graphics.drawable.Drawable glassPanel(int strength){
        boolean light=!isDarkTheme();
        // Neutral smoked glass: avoid near-white in light mode and near-black in dark mode.
        GradientDrawable glass=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            light
                ?new int[]{0xC9C7CDD3,0xBFC0C6CD,0xC9C7CDD3}
                :new int[]{0xB94D5660,0xB23E4650,0xB94D5660});
        // Full capsule silhouette: both left and right ends stay completely rounded.
        glass.setCornerRadius(dp(999));
        int alpha=230-(Math.max(0,Math.min(100,glassTransparency))*175/100);
        glass.setAlpha(Math.min(245,alpha));
        // Borderless glass surface.
        return glass;
    }

    private void stylePlaybackSeekBar(SeekBar s){
        if(s==null)return;
        // Plain progress track only: no glow, bloom, or endpoint dot.
        s.setProgressDrawable(new PlaybackProgressDrawable());
        android.graphics.drawable.ColorDrawable invisibleThumb=
            new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT);
        s.setThumb(invisibleThumb);
        s.setThumbOffset(0);
        s.setPadding(0,0,0,0);
        s.setMinimumHeight(dp(24));
        if(Build.VERSION.SDK_INT>=21)s.setSplitTrack(false);
        s.invalidate();
    }

    private final class PlaybackProgressDrawable extends android.graphics.drawable.Drawable{
        private final android.graphics.Paint paint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final float density=getResources().getDisplayMetrics().density;
        private float px(float value){return value*density;}
        @Override public void draw(android.graphics.Canvas canvas){
            android.graphics.Rect b=getBounds();
            if(b.isEmpty())return;
            float left=b.left,right=b.right,center=b.exactCenterY();
            float half=px(1.6f);
            paint.setShader(null);
            paint.clearShadowLayer();
            paint.setColor(0x557E9AB8);
            canvas.drawRoundRect(left,center-half,right,center+half,half,half,paint);            float fraction=Math.max(0f,Math.min(1f,getLevel()/10000f));
            float end=left+(right-left)*fraction;
            if(fraction>0f){
                paint.setColor(0xFFFFFFFF);
                canvas.drawRoundRect(left,center-half,end,center+half,half,half,paint);
            }
        }
        @Override protected boolean onLevelChange(int level){invalidateSelf();return true;}
        @Override public void setAlpha(int alpha){paint.setAlpha(alpha);invalidateSelf();}
        @Override public void setColorFilter(android.graphics.ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
        @Override public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
    }

    private SeekBar createSeek(){
        SeekBar s=new SeekBar(this);s.setMax(1000);stylePlaybackSeekBar(s);
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){seeking=true;}public void onStopTrackingTouch(SeekBar b){if(prepared&&usbPlayer!=null)usbPlayer.seekTo((long)(usbPlayer.getDuration()*b.getProgress()/1000f));else if(prepared&&player!=null)player.seekTo((int)(player.getDuration()*b.getProgress()/1000f));seeking=false;}public void onProgressChanged(SeekBar b,int p,boolean f){}});
        return s;
    }



    private TextView createFavoriteAction(){
        TextView star=iconControl("heart",22,v->{});
        star.setGravity(Gravity.CENTER);
        if(index>=0&&index<playbackQueue.size()){
            String key="favorite_"+Integer.toHexString(playbackQueue.get(index).uri.hashCode());
            if(star instanceof AppleStyleIcon)((AppleStyleIcon)star).setGlyph(getPreferences(0).getBoolean(key,false)?"heart-filled":"heart");
        }
        star.setOnClickListener(v->{
            if(index<0||index>=playbackQueue.size())return;
            String key="favorite_"+Integer.toHexString(playbackQueue.get(index).uri.hashCode());
            boolean next=!getPreferences(0).getBoolean(key,false);
            getPreferences(0).edit().putBoolean(key,next).apply();
            if(star instanceof AppleStyleIcon)((AppleStyleIcon)star).setGlyph(next?"heart-filled":"heart");
        });
        return star;
    }

    private TextView createMoreAction(){
        TextView more=iconControl("more",18,v->{});
        more.setGravity(Gravity.CENTER);
        more.setOnClickListener(v->{
            android.widget.PopupMenu menu=new android.widget.PopupMenu(this,more);
            menu.getMenu().add("导入当前歌曲歌词").setOnMenuItemClickListener(item->{chooseLrc();return true;});
            menu.getMenu().add("音频输出信息").setOnMenuItemClickListener(item->{showAudioRouteInfo();return true;});
            menu.getMenu().add("播放器设置").setOnMenuItemClickListener(item->{showSettings();return true;});
            menu.show();
        });
        return more;
    }

    private LinearLayout buildSharedPlaybackFooter(){
        LinearLayout footer=new LinearLayout(this);
        footer.setOrientation(LinearLayout.VERTICAL);
        footer.setPadding(dp(20),dp(10),dp(20),dp(10));
        footer.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0x00121C30,0x8C101A2D,0xE6101B30,0xF20B172A}));
        // Keep track metadata physically attached to the playback controls.
        // This prevents the scrollable artwork area from leaving an arbitrary gap
        // between the title/actions and the seek bar on tall displays.
        if(expandedSongInfo!=null){
            if(expandedSongInfo.getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)expandedSongInfo.getParent()).removeView(expandedSongInfo);
            footer.addView(expandedSongInfo,new LinearLayout.LayoutParams(-1,-2));
        }
        SeekBar bar=expandedSeek;
        if(bar==null)bar=createSeek();
        if(bar.getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)bar.getParent()).removeView(bar);
        expandedSeek=bar;
        LinearLayout.LayoutParams seekLp=new LinearLayout.LayoutParams(-1,dp(24));
        footer.addView(bar,seekLp);
        LinearLayout details=new LinearLayout(this);
        details.setGravity(Gravity.CENTER_VERTICAL);
        TextView elapsed=expandedTime==null?label("0:00",10,TEXT,true):expandedTime;
        TextView format=expandedFormat==null?label("",9,MUTED,true):expandedFormat;
        TextView total=expandedDuration==null?label("0:00",10,MUTED,true):expandedDuration;
        if(elapsed.getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)elapsed.getParent()).removeView(elapsed);
        if(format.getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)format.getParent()).removeView(format);
        if(total.getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)total.getParent()).removeView(total);
        details.addView(elapsed,new LinearLayout.LayoutParams(0,-2,1));
        format.setGravity(Gravity.CENTER);
        details.addView(format,new LinearLayout.LayoutParams(0,-2,3));
        total.setGravity(Gravity.RIGHT);
        details.addView(total,new LinearLayout.LayoutParams(0,-2,1));
        footer.addView(details);
        LinearLayout controls=new LinearLayout(this);
        controls.setGravity(Gravity.CENTER);
        controls.setPadding(0,dp(10),0,dp(8));
        TextView previous=iconControl("previous",22,v->previousTrack());
        TextView toggle=iconControl("pause",25,v->toggle());
        expandedPlay=toggle;
        TextView next=iconControl("next",22,v->nextTrack());
        previous.setTextColor(Color.WHITE);toggle.setTextColor(Color.WHITE);next.setTextColor(Color.WHITE);
        controls.addView(previous,new LinearLayout.LayoutParams(0,dp(54),1));
        controls.addView(toggle,new LinearLayout.LayoutParams(0,dp(54),1));
        controls.addView(next,new LinearLayout.LayoutParams(0,dp(54),1));
        footer.addView(controls);
        LinearLayout tabs=new LinearLayout(this);
        tabs.setGravity(Gravity.CENTER);
        TextView lyricsTab=iconControl("lyrics",19,v->{if(expandedSubMode==1)showPlayerMode();else showLyricMode();});
        TextView routeTab=iconControl("route",19,v->showAudioRouteInfo());
        TextView queueTab=iconControl("queue",19,v->showQueueMode());
        TextView[] tabViews={lyricsTab,routeTab,queueTab};
        for(TextView tab:tabViews){
            tab.setGravity(Gravity.CENTER);
            tab.setTextColor(Color.WHITE);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(46),1);
            lp.leftMargin=dp(5);lp.rightMargin=dp(5);
            tabs.addView(tab,lp);
        }
        lyricsTab.setOnClickListener(v->{if(expandedSubMode==1)showPlayerMode();else showLyricMode();});
        routeTab.setOnClickListener(v->showAudioRouteInfo());
        queueTab.setOnClickListener(v->{if(expandedSubMode==2)showPlayerMode();else showQueueMode();});
        int active=expandedSubMode;
        for(int i=0;i<tabViews.length;i++){
            boolean selected=(i==0&&active==1)||(i==2&&active==2);
            tabViews[i].setBackgroundColor(Color.TRANSPARENT);
            tabViews[i].setTextColor(Color.WHITE);
        }
        footer.addView(tabs);
        return footer;
    }

    private void showAudioRouteInfo(){
        String message="当前由 Android 系统音频输出管理播放。\nUSB DAC 是否以独占/Bit-perfect 模式工作，取决于系统与设备协商；本播放器不会在未验证时标记为独占输出。";
        new android.app.AlertDialog.Builder(this).setTitle("音频输出").setMessage(message)
            .setPositiveButton("知道了",null).show();
    }

    private void buildExpandedPlayer(){
        artworkZoomProgress=0f;
        expandedPage=new FrameLayout(this);expandedPage.setVisibility(View.GONE);expandedPage.setBackgroundColor(BG);
        expandedPage.setClipToOutline(true);
        expandedPage.setOutlineProvider(new android.view.ViewOutlineProvider(){
            @Override public void getOutline(View view,android.graphics.Outline outline){
                android.graphics.RectF r=morphPanelClipRect;
                if(r==null||r.isEmpty()){outline.setRoundRect(0,0,view.getWidth(),view.getHeight(),0f);return;}
                outline.setRoundRect(Math.max(0,Math.round(r.left)),Math.max(0,Math.round(r.top)),Math.min(view.getWidth(),Math.round(r.right)),Math.min(view.getHeight(),Math.round(r.bottom)),Math.max(0f,morphPanelCorner));
            }
        });
        expandedBackground=new ImageView(this);expandedBackground.setScaleType(ImageView.ScaleType.CENTER_CROP);expandedPage.addView(expandedBackground,new FrameLayout.LayoutParams(-1,-1));
        View dim=new View(this);dim.setBackgroundColor(0x18313B54);expandedPage.addView(dim,new FrameLayout.LayoutParams(-1,-1));
        expandedBackdropTint=new View(this);
        // No second opaque color wash: the cover's own alpha mask reveals the palette backdrop. 
        expandedBackdropTint.setBackgroundColor(0x14071327);
        expandedPage.addView(expandedBackdropTint,new FrameLayout.LayoutParams(-1,-1));
        // The lower player surface grows behind the artwork as it is pulled open.
        // A user-selected background remains untouched; only the default artwork
        // backdrop receives this subtle bottom-up surface.
        expandedArtworkSurface=new View(this);
        android.graphics.drawable.GradientDrawable playerSurface=new android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0x000B172A,0x30101D35,0xE6101B30,0xF20B172A});
        expandedArtworkSurface.setBackground(playerSurface);
        expandedArtworkSurface.setAlpha(0f);
        expandedPage.addView(expandedArtworkSurface,new FrameLayout.LayoutParams(-1,-1));
        expandedScroll=new ScrollView(this);playerScroll=expandedScroll;lyricScroll=expandedScroll;expandedScroll.setFillViewport(true);expandedScroll.setVerticalScrollBarEnabled(false);
        expandedContent=new LinearLayout(this);expandedContent.setOrientation(1);expandedContent.setPadding(0,0,0,dp(190));
        // Halcyon-style immersive artwork: the album image starts at the very top edge,
        // spans the display width, and softly dissolves into the player surface below.
        FrameLayout artworkFrame=new FrameLayout(this);expandedArtworkFrame=artworkFrame;
        expandedCover=new ArtworkFadeImageView();expandedCover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        artworkFrame.addView(expandedCover,new FrameLayout.LayoutParams(-1,-1));
        expandedCover.setOnTouchListener(null);
        artworkFrame.setOnTouchListener((v,event)->handleArtworkPullTouch(event));
        expandedCover.setClickable(false);
        expandedCover.setFocusable(false);
        expandedHiResBadge=createHiResBadge(true);
        FrameLayout.LayoutParams hiResLp=new FrameLayout.LayoutParams(-2,-2,Gravity.RIGHT|Gravity.BOTTOM);
        hiResLp.setMargins(0,0,dp(20),dp(26));artworkFrame.addView(expandedHiResBadge,hiResLp);
        // Keep the upper artwork area clean: no Now Playing label, collapse chevron, or overflow button.
        int artworkHeight=Math.max(dp(420),(int)(getResources().getDisplayMetrics().heightPixels*0.61f));
        expandedArtworkBaseHeight=artworkHeight;
        // Keep album artwork in its original cropped hero region; only the backdrop fills the screen.
        expandedArtworkMaxHeight=artworkHeight;
        expandedContent.addView(artworkFrame,new LinearLayout.LayoutParams(-1,artworkHeight));
        LinearLayout songInfo=new LinearLayout(this);songInfo.setGravity(Gravity.CENTER_VERTICAL);songInfo.setPadding(dp(4),dp(2),dp(4),dp(6));
        LinearLayout songMeta=new LinearLayout(this);songMeta.setOrientation(1);
        expandedTitle=label("尚未播放",25,0xFFF4F5F8,true);expandedArtist=label("本地音乐",18,0xFFB8C0CC,false);
        setMarquee(expandedTitle);setMarquee(expandedArtist);
        songMeta.addView(expandedTitle);LinearLayout.LayoutParams artistLp=new LinearLayout.LayoutParams(-1,-2);artistLp.topMargin=dp(5);songMeta.addView(expandedArtist,artistLp);
        songMeta.setOnTouchListener((view,event)->handleSongTitlePullTouch(event));
        songInfo.addView(songMeta,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout.LayoutParams favoriteLp=new LinearLayout.LayoutParams(dp(42),dp(46));favoriteLp.rightMargin=dp(8);songInfo.addView(createFavoriteAction(),favoriteLp);
        songInfo.addView(createMoreAction(),new LinearLayout.LayoutParams(dp(42),dp(46)));
        expandedSongInfo=songInfo;
        expandedSeek=createSeek();LinearLayout.LayoutParams seekLp=new LinearLayout.LayoutParams(-1,dp(30));seekLp.topMargin=dp(8);expandedContent.addView(expandedSeek,seekLp);
        LinearLayout details=new LinearLayout(this);details.setGravity(Gravity.CENTER_VERTICAL);
        expandedTime=label("0:00",10,TEXT,true);expandedFormat=label("— · — kHz · — bit · — ch",9,MUTED,true);expandedDuration=label("0:00",10,MUTED,true);
        details.addView(expandedTime,new LinearLayout.LayoutParams(0,-2,1));details.addView(expandedFormat,new LinearLayout.LayoutParams(0,-2,3));details.addView(expandedDuration,new LinearLayout.LayoutParams(0,-2,1));expandedDuration.setGravity(Gravity.RIGHT);expandedContent.addView(details);
        LinearLayout controls=new LinearLayout(this);controls.setGravity(Gravity.CENTER);controls.setPadding(0,dp(14),0,dp(12));
        TextView shuffle=iconControl("shuffle",20,v->toggleShuffle());TextView previous=iconControl("previous",22,v->previousTrack());expandedPlay=iconControl("pause",25,v->toggle());TextView next=iconControl("next",22,v->nextTrack());TextView repeat=iconControl("repeat",20,v->cycleRepeat());
        controls.addView(shuffle,new LinearLayout.LayoutParams(dp(48),dp(58)));controls.addView(previous,new LinearLayout.LayoutParams(dp(60),dp(58)));controls.addView(expandedPlay,new LinearLayout.LayoutParams(dp(76),dp(58)));controls.addView(next,new LinearLayout.LayoutParams(dp(60),dp(58)));controls.addView(repeat,new LinearLayout.LayoutParams(dp(48),dp(58)));expandedContent.addView(controls);
        LinearLayout actions=new LinearLayout(this);actions.setGravity(Gravity.CENTER);actions.setPadding(0,dp(4),0,dp(8));
        lyricsAction=label("♫  歌词",11,TEXT,true);queueAction=label("☷  播放队列",11,TEXT,true);
        lyricsAction.setGravity(Gravity.CENTER);queueAction.setGravity(Gravity.CENTER);
        lyricsAction.setBackground(shape(PANEL,dp(22),0x334A5662,1));queueAction.setBackground(shape(PANEL,dp(22),0x334A5662,1));
        actions.addView(lyricsAction,new LinearLayout.LayoutParams(0,dp(44),1));View spacer=new View(this);actions.addView(spacer,new LinearLayout.LayoutParams(dp(10),1));actions.addView(queueAction,new LinearLayout.LayoutParams(0,dp(44),1));expandedContent.addView(actions);
        lyricsAction.setOnClickListener(v->showLyricMode());queueAction.setOnClickListener(v->showQueueMode());
        // The default expanded player is artwork-only; lyrics are shown only in lyric mode.
        expandedLyricHint=null;
        expandedLyricColumn=null;
        queueColumn=new LinearLayout(this);queueColumn.setOrientation(1);queueColumn.setVisibility(View.GONE);expandedContent.addView(queueColumn);
        controls.setVisibility(View.GONE);
        actions.setVisibility(View.GONE);
        expandedContent.setPadding(0,0,0,dp(190));
        expandedContent.setLayoutParams(new ScrollView.LayoutParams(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT,android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
        expandedScroll.addView(expandedContent);
        expandedPage.addView(expandedScroll,new FrameLayout.LayoutParams(-1,-1));
        FrameLayout.LayoutParams footerLp=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);
        expandedFooter=buildSharedPlaybackFooter();        expandedPage.addView(expandedFooter,footerLp);
        applyImmersiveLayoutSettings();
        root.addView(expandedPage,new FrameLayout.LayoutParams(-1,-1));
        expandedPage.post(this::applyImmersiveLayoutSettings);
        applyAccentToPlayerTree(expandedPage);
    }

    private float morphTravelDistance(){
        if(root==null||miniPlayerBar==null)return dp(240);
        int[] rootPos=new int[2],miniPos=new int[2];
        root.getLocationOnScreen(rootPos);
        miniPlayerBar.getLocationOnScreen(miniPos);
        return Math.max(dp(240),miniPos[1]-rootPos[1]);
    }

    private boolean handleMiniPlayerTouch(android.view.MotionEvent event){
        switch(event.getActionMasked()){
            case android.view.MotionEvent.ACTION_DOWN:
                morphTouchDownY=event.getRawY();
                morphTouchMoved=false;
                if(playerTransition){
                    if(morphGestureAnimator!=null){android.animation.ValueAnimator active=morphGestureAnimator;morphGestureAnimator=null;active.cancel();}
                    morphFinishPending=false;
                }else morphProgress=0f;
                morphDownProgress=morphProgress;
                morphGestureTravel=morphTravelDistance();
                if(morphVelocityTracker!=null)morphVelocityTracker.recycle();
                morphVelocityTracker=android.view.VelocityTracker.obtain();
                morphVelocityTracker.addMovement(event);
                return true;
            case android.view.MotionEvent.ACTION_MOVE:{
                if(morphVelocityTracker!=null)morphVelocityTracker.addMovement(event);
                float upward=morphTouchDownY-event.getRawY();
                if(upward>dp(24)&&!morphTouchMoved){
                    morphTouchMoved=true;
                    if(!morphOverlayReady&&!morphPreparing)prepareMorphGesture(true);
                }
                if(morphTouchMoved){
                    float travel=Math.max(dp(240),morphGestureTravel);
                    float dragProgress=(upward-dp(24))/Math.max(dp(1),travel-dp(24));
                    morphProgress=Math.max(0f,Math.min(1f,morphDownProgress+dragProgress));
                    applyMorphGestureProgress();
                }
                return true;
            }
            case android.view.MotionEvent.ACTION_UP:{
                if(morphVelocityTracker!=null){
                    morphVelocityTracker.addMovement(event);
                    morphVelocityTracker.computeCurrentVelocity(1000);
                }
                if(morphTouchMoved){
                    float velocity=morphVelocityTracker!=null?morphVelocityTracker.getYVelocity():0f;
                    float threshold=dp(1000);
                    float target=velocity>=threshold?0f:(velocity<=-threshold?1f:(morphProgress>=0.25f?1f:0f));
                    finishMorphGesture(target);
                }else expandPlayer();
                morphTouchMoved=false;
                if(morphVelocityTracker!=null){morphVelocityTracker.recycle();morphVelocityTracker=null;}
                return true;
            }
            case android.view.MotionEvent.ACTION_CANCEL:
                if(morphTouchMoved||morphPreparing)finishMorphGesture(0f);
                morphTouchMoved=false;
                if(morphVelocityTracker!=null){morphVelocityTracker.recycle();morphVelocityTracker=null;}
                return true;
        }
        return true;
    }

    private boolean handleArtworkPullTouch(android.view.MotionEvent event){
        switch(event.getActionMasked()){
            case android.view.MotionEvent.ACTION_DOWN:
                morphTouchDownY=event.getRawY();
                morphTouchMoved=false;
                if(playerTransition){
                    if(morphGestureAnimator!=null){android.animation.ValueAnimator active=morphGestureAnimator;morphGestureAnimator=null;active.cancel();}
                    morphFinishPending=false;
                }else morphProgress=1f;
                morphDownProgress=morphProgress;
                morphGestureTravel=morphTravelDistance();
                if(morphVelocityTracker!=null)morphVelocityTracker.recycle();
                morphVelocityTracker=android.view.VelocityTracker.obtain();
                morphVelocityTracker.addMovement(event);
                return true;
            case android.view.MotionEvent.ACTION_MOVE:{
                if(morphVelocityTracker!=null)morphVelocityTracker.addMovement(event);
                float downward=event.getRawY()-morphTouchDownY;
                if(downward>dp(24)&&!morphTouchMoved){
                    morphTouchMoved=true;
                    if(!morphOverlayReady&&!morphPreparing)prepareMorphGesture(false);
                }
                if(morphTouchMoved){
                    float travel=Math.max(dp(240),morphGestureTravel);
                    float closeProgress=(downward-dp(24))/Math.max(dp(1),travel-dp(24));
                    morphProgress=Math.max(0f,Math.min(1f,morphDownProgress-closeProgress));
                    applyMorphGestureProgress();
                }
                return true;
            }
            case android.view.MotionEvent.ACTION_UP:{
                if(morphVelocityTracker!=null){
                    morphVelocityTracker.addMovement(event);
                    morphVelocityTracker.computeCurrentVelocity(1000);
                }
                if(morphTouchMoved){
                    float velocity=morphVelocityTracker!=null?morphVelocityTracker.getYVelocity():0f;
                    float closeDistance=1f-morphProgress;
                    float target=(velocity<=-dp(420))?1f:((velocity>=dp(1250)||closeDistance>=0.25f)?0f:1f);
                    finishMorphGesture(target);
                }else collapsePlayer();
                morphTouchMoved=false;
                if(morphVelocityTracker!=null){morphVelocityTracker.recycle();morphVelocityTracker=null;}
                return true;
            }
            case android.view.MotionEvent.ACTION_CANCEL:
                if(morphTouchMoved||morphPreparing)finishMorphGesture(1f);
                morphTouchMoved=false;
                if(morphVelocityTracker!=null){morphVelocityTracker.recycle();morphVelocityTracker=null;}
                return true;
        }
        return true;
    }

    // Ported/adapted from Kifranei/Halcyon PlayerMorph.kt and MiniPlayerOpeningGesture.kt (Apache-2.0).
    // This Java View implementation keeps one canonical 0..1 progress for both directions.
    private void prepareMorphGesture(boolean opening){
        if(root==null||expandedPage==null||miniPlayerBar==null||expandedArtworkFrame==null)return;
        final int generation=++morphGeneration;
        if(morphGestureAnimator!=null){android.animation.ValueAnimator old=morphGestureAnimator;morphGestureAnimator=null;old.cancel();}
        morphPreparing=true;morphFinishPending=false;morphOpening=opening;playerTransition=true;
        if(opening){
            setImmersivePlayerWindow(true);
            expandedPage.setVisibility(View.VISIBLE);
            // Keep the page transparent until the canonical capsule clip and mini-pill snapshot are ready.
            expandedPage.setAlpha(0f);
            expandedCover.setAlpha(0f);
            if(expandedFooter!=null){
                expandedFooter.animate().cancel();
                expandedFooter.setVisibility(View.VISIBLE);
                expandedFooter.setTranslationY(dp(immersiveFooterOffsetDp)+Math.max(expandedFooter.getHeight(),dp(120))+dp(32));
                expandedFooter.setAlpha(0f);
            }
        }else{
            expandedPage.setVisibility(View.VISIBLE);
            expandedPage.setAlpha(1f);
            // Keep the current hero artwork visible until its shared morph overlay is ready.
            expandedCover.setAlpha(1f);
            miniPlayerBar.setAlpha(0f);
            if(expandedFooter!=null){
                expandedFooter.animate().cancel();
                expandedFooter.setVisibility(View.VISIBLE);
                expandedFooter.setTranslationY(dp(immersiveFooterOffsetDp)+Math.max(expandedFooter.getHeight(),dp(120))+dp(32));
                expandedFooter.setAlpha(1f);
            }
        }
        root.post(()->{
            if(generation!=morphGeneration)return;
            if(root.getWidth()<=0||expandedArtworkFrame.getWidth()<=0||expandedArtworkFrame.getHeight()<=0){
                // A GONE expanded page has no measured artwork bounds yet. Wait one layout
                // frame before sampling endpoints; never morph the cover toward a 1x1 target.
                final boolean pending=morphFinishPending;
                final float pendingTarget=morphPendingTarget;
                morphPreparing=false;
                morphFinishPending=false;
                root.postDelayed(()->{
                    if(generation!=morphGeneration)return;
                    prepareMorphGesture(opening);
                    if(pending){morphFinishPending=true;morphPendingTarget=pendingTarget;}
                },16L);
                return;
            }
            try{
                int[] rp=new int[2],a=new int[2],b=new int[2],cp=new int[2];
                root.getLocationOnScreen(rp);
                miniPlayerBar.getLocationOnScreen(a);
                // Measure the hero viewport from the top of its scroll content.
                if(expandedScroll!=null)expandedScroll.scrollTo(0,0);
                int viewportWidth=Math.max(root.getWidth(),expandedScroll==null?0:expandedScroll.getWidth());
                if(viewportWidth>0){
                    android.view.ViewGroup.LayoutParams contentWidthLp=expandedContent.getLayoutParams();
                    if(contentWidthLp!=null&&contentWidthLp.width!=viewportWidth){contentWidthLp.width=viewportWidth;expandedContent.setLayoutParams(contentWidthLp);}
                    expandedContent.setMinimumWidth(viewportWidth);
                    android.view.ViewGroup.LayoutParams heroWidthLp=expandedArtworkFrame.getLayoutParams();
                    if(heroWidthLp!=null&&heroWidthLp.width!=viewportWidth){heroWidthLp.width=viewportWidth;expandedArtworkFrame.setLayoutParams(heroWidthLp);}
                    expandedContent.requestLayout();expandedArtworkFrame.requestLayout();
                }
                expandedArtworkFrame.getLocationOnScreen(b);
                cover.getLocationOnScreen(cp);
                float ax=a[0]-rp[0],ay=a[1]-rp[1],bx=b[0]-rp[0],by=b[1]-rp[1];
                float cx=cp[0]-rp[0],cy=cp[1]-rp[1];
                float cw=Math.max(dp(1),cover.getWidth()),ch=Math.max(dp(1),cover.getHeight());
                morphMiniCoverCorner=ch*.5f;
                morphFromBounds=new android.graphics.RectF(cx,cy,cx+cw,cy+ch);
                morphToBounds=new android.graphics.RectF(bx,by,bx+expandedArtworkFrame.getWidth(),by+expandedArtworkFrame.getHeight());
                morphPanelFrom=new android.graphics.RectF(ax,ay,ax+miniPlayerBar.getWidth(),ay+miniPlayerBar.getHeight());
                morphPanelTo=new android.graphics.RectF(0,0,root.getWidth(),root.getHeight());

                // Snapshot the complete original pill once. The expanded page is clipped
                // over it, so this preserves the real mini-player contents at progress 0.
                if(morphMiniSnapshot!=null){
                    root.removeView(morphMiniSnapshot);
                    if(morphMiniSnapshot.getDrawable() instanceof BitmapDrawable){
                        Bitmap oldBitmap=((BitmapDrawable)morphMiniSnapshot.getDrawable()).getBitmap();
                        morphMiniSnapshot.setImageDrawable(null);
                        if(oldBitmap!=null&&!oldBitmap.isRecycled())oldBitmap.recycle();
                    }
                    morphMiniSnapshot=null;
                }
                int oldVisibility=miniPlayerBar.getVisibility();
                float oldAlpha=miniPlayerBar.getAlpha();
                miniPlayerBar.setVisibility(View.VISIBLE);
                miniPlayerBar.setAlpha(1f);
                Bitmap pill=Bitmap.createBitmap(Math.max(1,miniPlayerBar.getWidth()),Math.max(1,miniPlayerBar.getHeight()),Bitmap.Config.ARGB_8888);
                Canvas pillCanvas=new Canvas(pill);
                miniPlayerBar.draw(pillCanvas);
                miniPlayerBar.setAlpha(oldAlpha);
                miniPlayerBar.setVisibility(oldVisibility);
                morphMiniSnapshot=new ImageView(MainActivity.this);
                morphMiniSnapshot.setScaleType(ImageView.ScaleType.FIT_XY);
                morphMiniSnapshot.setImageBitmap(pill);
                FrameLayout.LayoutParams pillLp=new FrameLayout.LayoutParams(Math.max(1,miniPlayerBar.getWidth()),Math.max(1,miniPlayerBar.getHeight()));
                pillLp.leftMargin=Math.round(ax);pillLp.topMargin=Math.round(ay);
                root.addView(morphMiniSnapshot,pillLp);

                if(gestureMorph!=null)root.removeView(gestureMorph);
                gestureMorph=new MorphCoverView(MainActivity.this);
                gestureMorph.setScaleType(ImageView.ScaleType.CENTER_CROP);
                android.graphics.drawable.Drawable art=cover.getDrawable()!=null?cover.getDrawable():expandedCover.getDrawable();
                if(art!=null)gestureMorph.setImageDrawable(art);
                else gestureMorph.setBackgroundColor(0xFF18263B);
                gestureMorph.setCornerRadius(morphMiniCoverCorner);
                android.graphics.RectF r=interpolateMorphRect(morphFromBounds,morphToBounds,morphProgress);
                FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(Math.max(1,Math.round(r.width())),Math.max(1,Math.round(r.height())));
                lp.leftMargin=Math.round(r.left);lp.topMargin=Math.round(r.top);
                root.addView(gestureMorph,lp);
                morphOverlayReady=true;morphPreparing=false;
                expandedPage.setAlpha(1f);
                expandedCover.setAlpha(0f);
                miniPlayerBar.setAlpha(0f);
                if(currentTrackHiRes)animateHiResBadge(opening);
                applyMorphGestureProgress();
                if(morphFinishPending){
                    float target=morphPendingTarget;
                    morphFinishPending=false;
                    finishMorphGesture(target);
                }
            }catch(Throwable error){
                morphPreparing=false;morphFinishPending=false;playerTransition=false;
                if(morphMiniSnapshot!=null){root.removeView(morphMiniSnapshot);morphMiniSnapshot=null;}
                if(gestureMorph!=null){root.removeView(gestureMorph);gestureMorph=null;}
                expandedCover.setAlpha(1f);expandedPage.setAlpha(1f);
                if(opening){expandedPage.setVisibility(View.GONE);miniPlayerBar.setAlpha(1f);setImmersivePlayerWindow(false);}
                else{expandedPage.setVisibility(View.VISIBLE);miniPlayerBar.setAlpha(1f);}
            }
        });
    }

    private android.graphics.RectF interpolateMorphRect(android.graphics.RectF start,android.graphics.RectF end,float p){
        float t=Math.max(0f,Math.min(1f,p));
        return new android.graphics.RectF(
            start.left+(end.left-start.left)*t,
            start.top+(end.top-start.top)*t,
            start.right+(end.right-start.right)*t,
            start.bottom+(end.bottom-start.bottom)*t
        );
    }

    private void applyMorphGestureProgress(){
        if(!morphOverlayReady||gestureMorph==null||morphFromBounds==null||morphToBounds==null||root==null)return;
        float p=Math.max(0f,Math.min(1f,morphProgress));
        // Halcyon's liquid surface: vertical edges lead, horizontal growth follows a t² curve.
        float tx=p*p;
        android.graphics.RectF panel=new android.graphics.RectF(
            morphPanelFrom.left+(morphPanelTo.left-morphPanelFrom.left)*tx,
            morphPanelFrom.top+(morphPanelTo.top-morphPanelFrom.top)*p,
            morphPanelFrom.right+(morphPanelTo.right-morphPanelFrom.right)*tx,
            morphPanelFrom.bottom+(morphPanelTo.bottom-morphPanelFrom.bottom)*p
        );
        morphPanelClipRect.set(Math.max(0f,panel.left),Math.max(0f,panel.top),
            Math.min(root.getWidth(),panel.right),Math.min(root.getHeight(),panel.bottom));
        morphPanelCorner=Math.max(0f,Math.min(miniPlayerBar.getHeight()*.5f,miniPlayerBar.getHeight()*.5f*(1f-p)));
        expandedPage.setClipBounds(null);
        expandedPage.invalidateOutline();

        android.graphics.RectF art=interpolateMorphRect(morphFromBounds,morphToBounds,p);
        FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)gestureMorph.getLayoutParams();
        lp.width=Math.max(1,Math.round(art.width()));
        lp.height=Math.max(1,Math.round(art.height()));
        lp.leftMargin=Math.round(art.left);
        lp.topMargin=Math.round(art.top);
        gestureMorph.setLayoutParams(lp);
        gestureMorph.setCornerRadius(morphMiniCoverCorner*(1f-p));
        gestureMorph.setFadeProgress(p);

        // The real pill snapshot hands its content to the expanding page without a blank frame.
        if(morphMiniSnapshot!=null)morphMiniSnapshot.setAlpha(1f-p);
        miniPlayerBar.setAlpha(0f);
        expandedPage.setAlpha(1f);
        expandedCover.setAlpha(0f);
        if(expandedArtworkSurface!=null)expandedArtworkSurface.setAlpha(backgroundUri==null?p:0f);
        if(expandedFooter!=null){
            float base=dp(immersiveFooterOffsetDp);
            float hidden=base+Math.max(expandedFooter.getHeight(),dp(120))+dp(32);
            expandedFooter.setVisibility(View.VISIBLE);
            expandedFooter.setTranslationY(hidden+(base-hidden)*p);
            expandedFooter.setAlpha(p);
        }
    }

    private void finishMorphGesture(float target){
        target=Math.max(0f,Math.min(1f,target));
        if(!morphOverlayReady){
            if(morphPreparing){morphFinishPending=true;morphPendingTarget=target;return;}
            playerTransition=false;return;
        }
        if(morphGestureAnimator!=null){
            android.animation.ValueAnimator old=morphGestureAnimator;
            morphGestureAnimator=null;
            old.cancel();
        }
        if(artworkZoomAnimator!=null){artworkZoomAnimator.cancel();artworkZoomAnimator=null;}
        final float destination=target;
        final int generation=morphGeneration;
        android.animation.ValueAnimator animator=android.animation.ValueAnimator.ofFloat(morphProgress,destination);
        animator.setDuration(Math.max(100L,(long)(460L*Math.abs(destination-morphProgress))));
        animator.setInterpolator(new android.view.animation.PathInterpolator(.2f,0f,0f,1f));
        animator.addUpdateListener(a->{
            if(generation!=morphGeneration)return;
            morphProgress=(Float)a.getAnimatedValue();
            applyMorphGestureProgress();
        });
        morphGestureAnimator=animator;
        animator.addListener(new android.animation.AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(android.animation.Animator animation){
                if(morphGestureAnimator!=animation||generation!=morphGeneration)return;
                morphGestureAnimator=null;
                if(gestureMorph!=null){root.removeView(gestureMorph);gestureMorph=null;}
                if(morphMiniSnapshot!=null){
                    root.removeView(morphMiniSnapshot);
                    if(morphMiniSnapshot.getDrawable() instanceof BitmapDrawable){
                        Bitmap b=((BitmapDrawable)morphMiniSnapshot.getDrawable()).getBitmap();
                        morphMiniSnapshot.setImageDrawable(null);
                        if(b!=null&&!b.isRecycled())b.recycle();
                    }
                    morphMiniSnapshot=null;
                }
                morphOverlayReady=false;morphPreparing=false;morphFinishPending=false;
                morphPanelClipRect.setEmpty();morphPanelCorner=0f;
                expandedPage.setClipBounds(null);expandedPage.invalidateOutline();
                expandedPage.setAlpha(1f);expandedCover.setAlpha(1f);
                // The home mini-player must stay hidden while the expanded player is open.
                // Restoring it here stacked a second title/control bar over the real footer.
                miniPlayerBar.setAlpha(destination>=1f?0f:1f);
                if(destination>=1f){
                    expandedPage.setVisibility(View.VISIBLE);
                    morphProgress=1f;
                    if(expandedFooter!=null){
                        expandedFooter.setVisibility(View.VISIBLE);
                        expandedFooter.setTranslationY(dp(immersiveFooterOffsetDp));
                        expandedFooter.setAlpha(1f);
                    }
                }else{
                    expandedPage.setVisibility(View.GONE);
                    morphProgress=0f;
                    if(expandedFooter!=null){
                        expandedFooter.setVisibility(View.VISIBLE);
                        expandedFooter.setTranslationY(dp(immersiveFooterOffsetDp)+Math.max(expandedFooter.getHeight(),dp(120))+dp(32));
                        expandedFooter.setAlpha(0f);
                    }
                    applyArtworkZoom(0f);
                    setImmersivePlayerWindow(false);
                }
                playerTransition=false;
                requestGlassBackdropRefresh();
            }
        });
        animator.start();
    }

    private boolean handleSongTitlePullTouch(android.view.MotionEvent event){return false;}
    private void applyArtworkZoom(float progress){
        artworkZoomProgress=Math.max(0f,Math.min(1f,progress));
        // Keep the artwork in its original cropped display region during immersion.
        // Only the separate backdrop/surface transitions; never stretch the cover to full screen.
        // Never replace or tint a custom user background during the cover morph.
        if(expandedArtworkSurface!=null)expandedArtworkSurface.setAlpha(backgroundUri==null?artworkZoomProgress:0f);
    }
    private void animateArtworkZoom(float target,long duration){
        if(artworkZoomAnimator!=null)artworkZoomAnimator.cancel();
        artworkZoomAnimator=android.animation.ValueAnimator.ofFloat(artworkZoomProgress,target);
        artworkZoomAnimator.setDuration(duration);
        artworkZoomAnimator.setInterpolator(new android.view.animation.DecelerateInterpolator());
        artworkZoomAnimator.addUpdateListener(a->applyArtworkZoom((Float)a.getAnimatedValue()));
        artworkZoomAnimator.start();
    }
    private void showLyricMode(){
        lyricMode=true;expandedSubMode=1;lyricImmersive=false;
        if(lyricImmersiveTask!=null)handler.removeCallbacks(lyricImmersiveTask);
        if(expandedFooter!=null){expandedFooter.animate().cancel();expandedFooter.setVisibility(View.VISIBLE);expandedFooter.setAlpha(1f);expandedFooter.setTranslationY(0f);}
        // Keep the original player scroll/content intact underneath; lyrics get their own viewport.
        if(playerScroll!=null)playerScroll.setVisibility(View.GONE);
        if(lyricLayer!=null)expandedPage.removeView(lyricLayer);
        lyricLayer=new FrameLayout(this);
        lyricLayer.setBackgroundColor(Color.TRANSPARENT);

        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(18),dp(24),dp(18),dp(12));
        ImageView mini=new ImageView(this);mini.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mini.setImageDrawable(cover==null?null:cover.getDrawable());mini.setBackground(shape(PANEL2,dp(9),0,0));
        top.addView(mini,new LinearLayout.LayoutParams(dp(48),dp(48)));
        LinearLayout meta=new LinearLayout(this);meta.setOrientation(1);meta.setPadding(dp(14),0,0,0);meta.setGravity(Gravity.CENTER_VERTICAL);
        Track current=playbackQueue.getCurrentTrack();
        TextView miniTitle=label(current!=null&&current.title!=null?current.title:"尚未播放",15,TEXT,true);
        TextView miniArtist=label(current!=null&&current.artist!=null?current.artist:"本地音乐",11,TEXT,false);
        setMarquee(miniTitle);setMarquee(miniArtist);meta.addView(miniTitle);meta.addView(miniArtist);
        top.addView(meta,new LinearLayout.LayoutParams(0,-2,1));
        top.addView(createFavoriteAction(),new LinearLayout.LayoutParams(dp(40),dp(48)));
        top.addView(createMoreAction(),new LinearLayout.LayoutParams(dp(40),dp(48)));
        TextView lyricSize=label("Aa",15,TEXT,true);lyricSize.setGravity(Gravity.CENTER);
        lyricSize.setOnClickListener(v->showLyricSizeSettings());
        top.addView(lyricSize,new LinearLayout.LayoutParams(dp(40),dp(48)));
        TextView back=label("‹",28,TEXT,false);back.setGravity(Gravity.CENTER);back.setOnClickListener(v->showPlayerMode());
        top.addView(back,new LinearLayout.LayoutParams(dp(30),dp(48)));
        FrameLayout.LayoutParams topLp=new FrameLayout.LayoutParams(-1,dp(88),Gravity.TOP);

        LyricFadeFrameLayout fadeViewport=new LyricFadeFrameLayout();
        ScrollView lyricsViewport=new ScrollView(this);lyricScroll=lyricsViewport;
        lyricsViewport.setFillViewport(false);lyricsViewport.setVerticalScrollBarEnabled(false);
        lyricsViewport.setClipToPadding(false);lyricsViewport.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout holder=new LinearLayout(this);holder.setGravity(Gravity.TOP|Gravity.START);holder.setOrientation(1);
        // The active line is anchored at a fixed upper-left focus point; the list moves beneath it.
        int screenFocusY=(int)(getResources().getDisplayMetrics().heightPixels*0.30f);
        int lineStep=dp(Math.max(38,currentLyricFontSize+22));
        holder.setPadding(dp(24),Math.max(dp(88),screenFocusY-lineStep),dp(22),dp(300));
        expandedLyricColumn=new LinearLayout(this);expandedLyricColumn.setOrientation(1);expandedLyricColumn.setGravity(Gravity.START);
        holder.addView(expandedLyricColumn,new LinearLayout.LayoutParams(-1,-2));
        lyricsViewport.addView(holder);
        fadeViewport.addView(lyricsViewport,new FrameLayout.LayoutParams(-1,-1));
        // Full-screen lyric canvas: the active line is kept at 30% screen height,
        // while every preceding and following line remains available to scroll.
        FrameLayout.LayoutParams viewportLp=new FrameLayout.LayoutParams(-1,-1);
        lyricLayer.addView(fadeViewport,viewportLp);
        // Keep song metadata as a dedicated overlay above the scrolling/fading lyric canvas.
        lyricLayer.addView(top,topLp);
        top.bringToFront();
        expandedPage.addView(lyricLayer,new FrameLayout.LayoutParams(-1,-1));
        if(expandedFooter!=null)expandedFooter.bringToFront();
        expandedLyricHint=null;
        refreshExpandedLyrics();
        if(currentLyric>=0)updateLyricHighlight(currentLyric,true);
        scheduleLyricImmersion();
    }

    private void syncPlaybackState(){
        index=playbackQueue.getCurrentIndex();
        shuffleEnabled=playbackQueue.isShuffleEnabled();
        repeatMode=playbackQueue.getRepeatMode();
        if(footerShuffle!=null)footerShuffle.setTextColor(Color.WHITE);
        if(footerRepeat!=null){
            if(footerRepeat instanceof AppleStyleIcon)((AppleStyleIcon)footerRepeat).setGlyph(repeatMode==PlaybackQueue.REPEAT_ONE?"repeat-one":"repeat");
            footerRepeat.setTextColor(repeatMode==PlaybackQueue.REPEAT_OFF?TEXT:ACCENT);
        }
    }

    private void toggleShuffle(){
        if(playbackQueue.size()<2)return;
        playbackQueue.toggleShuffle();
        syncPlaybackState();
        if(expandedSubMode==2&&expandedPage.getVisibility()==View.VISIBLE)showQueueMode();
    }

    private void cycleRepeat(){
        int mode=playbackQueue.cycleRepeatMode();
        syncPlaybackState();
        String message=mode==PlaybackQueue.REPEAT_OFF?"循环关闭":
                (mode==PlaybackQueue.REPEAT_ALL?"列表循环":"单曲循环");
        Toast.makeText(this,message,Toast.LENGTH_SHORT).show();
        if(expandedSubMode==2&&expandedPage.getVisibility()==View.VISIBLE)showQueueMode();
    }

    private void showQueueMode(){
        lyricMode=false;expandedSubMode=2;
        if(lyricLayer!=null){expandedPage.removeView(lyricLayer);lyricLayer=null;}
        if(playerScroll!=null)playerScroll.setVisibility(View.VISIBLE);
        expandedContent.removeAllViews();expandedContent.setPadding(dp(20),dp(8),dp(20),dp(190));
        LinearLayout compact=new LinearLayout(this);compact.setGravity(Gravity.CENTER_VERTICAL);compact.setPadding(0,dp(10),0,dp(12));
        ImageView compactCover=new ImageView(this);compactCover.setScaleType(ImageView.ScaleType.CENTER_CROP);compactCover.setImageDrawable(cover.getDrawable());compactCover.setBackground(shape(PANEL2,dp(9),0,0));
        compact.addView(compactCover,new LinearLayout.LayoutParams(dp(44),dp(44)));
        LinearLayout compactMeta=new LinearLayout(this);compactMeta.setOrientation(1);compactMeta.setPadding(dp(12),0,dp(6),0);
        TextView compactTitle=label(playbackQueue.getCurrentTrack()!=null?playbackQueue.getCurrentTrack().title:"尚未播放",14,TEXT,true);
        TextView compactArtist=label(playbackQueue.getCurrentTrack()!=null?playbackQueue.getCurrentTrack().artist:"本地音乐",10,MUTED,false);
        setMarquee(compactTitle);setMarquee(compactArtist);compactMeta.addView(compactTitle);compactMeta.addView(compactArtist);
        compact.addView(compactMeta,new LinearLayout.LayoutParams(0,-2,1));
        compact.addView(createFavoriteAction(),new LinearLayout.LayoutParams(dp(38),dp(44)));
        compact.addView(createMoreAction(),new LinearLayout.LayoutParams(dp(38),dp(44)));
        expandedContent.addView(compact);
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);top.setPadding(dp(2),dp(4),dp(2),dp(12));
        TextView back=label("‹",30,TEXT,false);back.setGravity(Gravity.CENTER);back.setOnClickListener(v->showPlayerMode());
        LinearLayout heading=new LinearLayout(this);heading.setOrientation(1);heading.setPadding(dp(12),0,0,0);
        heading.addView(label("继续播放",19,TEXT,true));
        heading.addView(label((index>=0?index+1:0)+" / "+playbackQueue.size(),10,MUTED,true));
        top.addView(back,new LinearLayout.LayoutParams(dp(42),dp(48)));top.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        TextView shuffle=label(shuffleEnabled?"⤨":"⤨",19,shuffleEnabled?ACCENT:TEXT,true);shuffle.setGravity(Gravity.CENTER);shuffle.setOnClickListener(v->toggleShuffle());
        TextView repeat=label(repeatMode==2?"↻¹":"↻",19,repeatMode>0?ACCENT:TEXT,true);repeat.setGravity(Gravity.CENTER);repeat.setOnClickListener(v->cycleRepeat());
        top.addView(shuffle,new LinearLayout.LayoutParams(dp(38),dp(44)));top.addView(repeat,new LinearLayout.LayoutParams(dp(38),dp(44)));
        expandedContent.addView(top);
        LinearLayout nowPlaying=new LinearLayout(this);nowPlaying.setGravity(Gravity.CENTER_VERTICAL);nowPlaying.setPadding(dp(13),dp(11),dp(13),dp(11));nowPlaying.setBackground(shape(PANEL,dp(18),0x334A5662,1));
        ImageView art=new ImageView(this);art.setScaleType(ImageView.ScaleType.CENTER_CROP);art.setImageDrawable(cover.getDrawable());nowPlaying.addView(art,new LinearLayout.LayoutParams(dp(48),dp(48)));
        LinearLayout currentMeta=new LinearLayout(this);currentMeta.setOrientation(1);currentMeta.setPadding(dp(12),0,0,0);currentMeta.setGravity(Gravity.CENTER_VERTICAL);
        currentMeta.addView(label("NOW PLAYING",9,MUTED,true));
        currentMeta.addView(label(playbackQueue.getCurrentTrack()!=null?playbackQueue.getCurrentTrack().title:"尚未播放",14,TEXT,true));
        nowPlaying.addView(currentMeta,new LinearLayout.LayoutParams(0,-2,1));expandedContent.addView(nowPlaying);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setVerticalScrollBarEnabled(false);
        queueColumn=new LinearLayout(this);queueColumn.setOrientation(1);queueColumn.setPadding(0,dp(14),0,dp(24));
        queueColumn.setOnDragListener((target,event)->{
            if(event.getAction()==android.view.DragEvent.ACTION_DRAG_STARTED)return event.getClipDescription()!=null;
            if(event.getAction()==android.view.DragEvent.ACTION_DROP){
                try{
                    int from=Integer.parseInt(event.getClipData().getItemAt(0).getText().toString());
                    int to=playbackQueue.size()-1;
                    for(int n=0;n<playbackQueue.size();n++){
                        View child=queueColumn.getChildAt(n*2);
                        if(child!=null&&event.getY()<child.getY()+child.getHeight()/2f){to=n;break;}
                    }
                    if(from>=0&&from<playbackQueue.size()&&to>=0&&to<playbackQueue.size()&&from!=to){
                        playbackQueue.move(from,to);
                        syncPlaybackState();
                        showQueueMode();
                    }
                    return true;
                }catch(Exception ignored){return false;}
            }
            return true;        });
        for(int i=0;i<playbackQueue.size();i++){
            final int p=i;Track t=playbackQueue.get(i);
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(10),dp(10),dp(10),dp(10));
            if(i==index)row.setBackground(shape(PANEL,dp(15),0x334A5662,1));
            ImageView rowArt=new ImageView(this);
            rowArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
            rowArt.setBackground(shape(PANEL2,dp(8),0,0));
            if(i==index&&cover!=null&&cover.getDrawable()!=null)rowArt.setImageDrawable(cover.getDrawable());
            else rowArt.setImageResource(android.R.drawable.ic_media_play);
            row.addView(rowArt,new LinearLayout.LayoutParams(dp(44),dp(44)));
            LinearLayout info=new LinearLayout(this);info.setOrientation(1);info.setGravity(Gravity.CENTER_VERTICAL);
            TextView song=label(t.title==null?"未知曲目":t.title,14,i==index?ACCENT:TEXT,i==index);
            TextView artist=label(t.artist==null||t.artist.trim().isEmpty()?"未知艺术家":t.artist,11,MUTED,false);
            info.addView(song);LinearLayout.LayoutParams artistLp=new LinearLayout.LayoutParams(-1,-2);artistLp.topMargin=dp(3);info.addView(artist,artistLp);
            row.addView(info,new LinearLayout.LayoutParams(0,-2,1));
            TextView drag=label("☰",17,MUTED,true);drag.setGravity(Gravity.CENTER);
            row.addView(drag,new LinearLayout.LayoutParams(dp(34),dp(44)));
            TextView duration=label(Track.formatTime(t.duration),10,MUTED,true);row.addView(duration);
            row.setOnClickListener(v->{playTrack(p);showPlayerMode();});
            row.setOnLongClickListener(v->{
                android.content.ClipData data=android.content.ClipData.newPlainText("queue-index",String.valueOf(p));
                if(Build.VERSION.SDK_INT>=24)v.startDragAndDrop(data,new View.DragShadowBuilder(v),v,0);
                else v.startDrag(data,new View.DragShadowBuilder(v),v,0);
                return true;
            });
            queueColumn.addView(row);
            View divider=new View(this);divider.setBackgroundColor(0x223F4852);LinearLayout.LayoutParams divLp=new LinearLayout.LayoutParams(-1,dp(1));divLp.leftMargin=dp(48);queueColumn.addView(divider,divLp);
        }
        scroll.addView(queueColumn);LinearLayout.LayoutParams scrollLp=new LinearLayout.LayoutParams(-1,0,1);scrollLp.topMargin=dp(8);expandedContent.addView(scroll,scrollLp);
        if(expandedPage!=null)applyAccentToPlayerTree(expandedPage);
    }
    private void showPlayerMode(){
        lyricMode=false;expandedSubMode=0;lyricImmersive=false;
        if(lyricImmersiveTask!=null)handler.removeCallbacks(lyricImmersiveTask);
        root.removeView(expandedPage);
        buildExpandedPlayer();
        expandedPage.setVisibility(View.VISIBLE);
        refreshExpandedLyrics();
    }

    private void setMarquee(TextView view){
        if(view==null)return;
        view.setSingleLine(true);
        if(Build.VERSION.SDK_INT<=25){
            view.setEllipsize(android.text.TextUtils.TruncateAt.END);
            view.setSelected(false);
        }else{
            view.setEllipsize(android.text.TextUtils.TruncateAt.MARQUEE);
            view.setMarqueeRepeatLimit(-1);
            view.setSelected(true);
        }
        view.setFocusable(false);
        view.setFocusableInTouchMode(false);
    }

    private TextView control(String text,View.OnClickListener click){TextView v=label(text,20,TEXT,true);v.setGravity(Gravity.CENTER);v.setOnClickListener(click);return v;}
    private void setImmersivePlayerWindow(boolean immersive){
        if(Build.VERSION.SDK_INT>=21){
            getWindow().setStatusBarColor(immersive?Color.TRANSPARENT:BG);
            getWindow().setNavigationBarColor(BG);
        }
        if(Build.VERSION.SDK_INT>=19){
            View decor=getWindow().getDecorView();
            int flags=decor.getSystemUiVisibility();
            int layoutFlags=View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN;
            int fullscreenFlag=View.SYSTEM_UI_FLAG_FULLSCREEN;
            if(immersive){
                // Hide only the status bar while the expanded player is open.
                // Keep the navigation bar visible and let the artwork use the full display.
                flags|=layoutFlags|fullscreenFlag;
            }else{
                flags&=~(layoutFlags|fullscreenFlag);
            }
            decor.setSystemUiVisibility(flags);
        }
    }

    private TextView animateHiResBadge(boolean expanding){
        if(!currentTrackHiRes||root==null||miniHiResBadge==null||expandedHiResBadge==null)return null;
        View from=expanding?miniHiResBadge:expandedHiResBadge;
        View to=expanding?expandedHiResBadge:miniHiResBadge;
        if(from.getWidth()<=0||from.getHeight()<=0||to.getWidth()<=0||to.getHeight()<=0)return null;
        int[] p=new int[2],q=new int[2],rp=new int[2];from.getLocationOnScreen(p);to.getLocationOnScreen(q);root.getLocationOnScreen(rp);
        TextView moving=createHiResBadge(true);
        moving.setVisibility(View.VISIBLE);
        moving.measure(View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED),View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
        int w=Math.max(1,moving.getMeasuredWidth()),h=Math.max(1,moving.getMeasuredHeight());
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(w,h);
        lp.leftMargin=p[0]-rp[0];lp.topMargin=p[1]-rp[1];root.addView(moving,lp);
        moving.setPivotX(0f);moving.setPivotY(0f);
        moving.setScaleX((float)from.getWidth()/w);moving.setScaleY((float)from.getHeight()/h);
        from.setAlpha(0f);to.setAlpha(0f);
        moving.animate().translationX(q[0]-p[0]).translationY(q[1]-p[1]).scaleX((float)to.getWidth()/w).scaleY((float)to.getHeight()/h)
            .setDuration(460).setInterpolator(new android.view.animation.PathInterpolator(0.18f,0.72f,0.22f,1f))
            .withEndAction(()->{root.removeView(moving);from.setAlpha(1f);to.setAlpha(1f);}).start();
        return moving;
    }
    private void animateMorphBounds(MorphCoverView view,float sx,float sy,float sw,float sh,
            float ex,float ey,float ew,float eh,float startRadius,float endRadius,Runnable finish){
        android.animation.ValueAnimator animator=android.animation.ValueAnimator.ofFloat(0f,1f);
        animator.setDuration(520);
        animator.setInterpolator(new android.view.animation.PathInterpolator(0.22f,0.78f,0.18f,1f));
        animator.addUpdateListener(a->{
            float t=(Float)a.getAnimatedValue();
            android.view.ViewGroup.LayoutParams raw=view.getLayoutParams();
            if(raw instanceof FrameLayout.LayoutParams){
                FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)raw;
                lp.width=Math.max(1,Math.round(sw+(ew-sw)*t));
                lp.height=Math.max(1,Math.round(sh+(eh-sh)*t));
                lp.leftMargin=Math.round(sx+(ex-sx)*t);
                lp.topMargin=Math.round(sy+(ey-sy)*t);
                view.setLayoutParams(lp);
            }
            view.setCornerRadius(startRadius+(endRadius-startRadius)*t);
        });
        animator.addListener(new android.animation.AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(android.animation.Animator animation){if(finish!=null)finish.run();}
        });
        animator.start();
    }
    private void expandPlayer(){
        if(expandedPage==null||expandedPage.getVisibility()==View.VISIBLE||playerTransition)return;
        morphProgress=0f;
        prepareMorphGesture(true);
        morphFinishPending=true;
        morphPendingTarget=1f;
        if(morphOverlayReady){morphFinishPending=false;finishMorphGesture(1f);}
    }
    private void collapsePlayer(){
        if(expandedPage==null||expandedPage.getVisibility()!=View.VISIBLE||playerTransition)return;
        morphProgress=1f;
        prepareMorphGesture(false);
        morphFinishPending=true;
        morphPendingTarget=0f;
        if(morphOverlayReady){morphFinishPending=false;finishMorphGesture(0f);}
    }
    private void scheduleLyricImmersion(){
        if(expandedFooter==null)return;
        if(lyricImmersiveTask!=null)handler.removeCallbacks(lyricImmersiveTask);
        lyricImmersiveTask=()->{
            if(expandedPage==null||expandedPage.getVisibility()!=View.VISIBLE||expandedSubMode!=1||expandedFooter==null)return;
            lyricImmersive=true;
            expandedFooter.animate().translationY(expandedFooter.getHeight()+dp(28)).alpha(0f).setDuration(380)
                .setInterpolator(new android.view.animation.AccelerateInterpolator()).withEndAction(()->{
                    if(lyricImmersive&&expandedFooter!=null)expandedFooter.setVisibility(View.INVISIBLE);
                }).start();
        };
        handler.postDelayed(lyricImmersiveTask,1000);
    }
    private void revealFooterThenCover(){
        if(lyricImmersiveTask!=null)handler.removeCallbacks(lyricImmersiveTask);
        lyricImmersive=false;
        if(expandedFooter==null){showPlayerMode();return;}
        expandedFooter.setVisibility(View.VISIBLE);
        expandedFooter.animate().cancel();
        expandedFooter.setTranslationY(expandedFooter.getHeight()+dp(28));expandedFooter.setAlpha(0f);
        expandedFooter.animate().translationY(0f).alpha(1f).setDuration(240)
            .setInterpolator(new android.view.animation.DecelerateInterpolator()).withEndAction(()->showPlayerMode()).start();
    }
    @Override public void onBackPressed(){
        if(usbExclusivePage!=null){closeUsbExclusiveWindow();return;}
        if(settingsOpen){closeSettingsPage();return;}
        if(playerTransition){
            // Reverse the in-flight morph itself. Do not choose a destination from a
            // progress threshold: Back must always run the exact same path backwards.
            finishMorphGesture(morphOpening?0f:1f);
            return;
        }
        if(expandedPage!=null&&expandedPage.getVisibility()==View.VISIBLE){
            if(expandedSubMode==1){revealFooterThenCover();}
            else if(expandedSubMode!=0){showPlayerMode();}
            else collapsePlayer();
            return;
        }
        super.onBackPressed();
    }

    private void refreshExpandedLyrics(){
        if(expandedTitle==null)return;
        expandedTitle.setText(playbackQueue.getCurrentTrack()!=null?playbackQueue.getCurrentTrack().title:"尚未播放");
        expandedArtist.setText(playbackQueue.getCurrentTrack()!=null&&playbackQueue.getCurrentTrack().artist!=null?playbackQueue.getCurrentTrack().artist:"本地音乐");
        expandedCover.setImageDrawable(cover==null?null:cover.getDrawable());
        if(backgroundLayerBitmap!=null)expandedBackground.setImageBitmap(backgroundLayerBitmap);else{expandedBackground.setImageDrawable(null);expandedBackground.setBackgroundColor(BG);}
        if(expandedSubMode!=1||expandedLyricColumn==null)return;
        expandedLyricColumn.removeAllViews();expandedLyricViews.clear();
        if(lyrics.isEmpty()){TextView empty=label("暂无同步歌词\n导入同名 .lrc 文件或手动载入",13,MUTED,false);empty.setGravity(Gravity.CENTER);empty.setPadding(0,dp(30),0,dp(30));expandedLyricColumn.addView(empty);return;}
        for(int i=0;i<lyrics.size();i++){final int n=i;TextView line=label(lyrics.get(i).text,15,0xFF9DA5AE,false);line.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);line.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);line.setPadding(dp(8),dp(7),dp(8),dp(7));line.setMaxLines(3);line.setEllipsize(android.text.TextUtils.TruncateAt.END);line.setIncludeFontPadding(true);line.setLineSpacing(dp(4),1.0f);line.getPaint().setSubpixelText(true);line.getPaint().setAntiAlias(true);line.setOnClickListener(v->{if(player!=null&&prepared){long target=Math.max(0,Math.min((long)player.getDuration(),lyrics.get(n).timeMs));player.seekTo((int)target);if(seek!=null&&player.getDuration()>0)seek.setProgress((int)(target*1000L/player.getDuration()));if(expandedSeek!=null&&player.getDuration()>0)expandedSeek.setProgress((int)(target*1000L/player.getDuration()));}});expandedLyricColumn.addView(line,new LinearLayout.LayoutParams(-1,-2));expandedLyricViews.add(line);}
        int active=currentLyric;currentLyric=-1;updateLyricHighlight(active,false);
        for(TextView line:expandedLyricViews){line.setAlpha(0f);line.setTranslationY(dp(8));line.animate().alpha(1f).translationY(0f).setDuration(220).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();}
    }
    private CharSequence buildLyricDisplayText(String raw,boolean active){
        if(raw==null)return "";
        String[] rows=raw.split("\\n",-1);
        if(rows.length<=1)return raw;
        SpannableStringBuilder styled=new SpannableStringBuilder(raw);
        int offset=rows[0].length()+1;
        // Stacked lyric convention: original, translation, then phonetic/transliteration.
        for(int i=1;i<rows.length;i++){
            int end=offset+rows[i].length();
            if(end>offset){
                float size=i==1?0.78f:0.68f;
                int color=i==1?0xFFD0D7E0:0xFF9AA8B8;
                styled.setSpan(new RelativeSizeSpan(size),offset,end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                styled.setSpan(new ForegroundColorSpan(color),offset,end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            offset=end+1;
        }
        return styled;
    }

    private void updateLyricHighlight(int active,boolean scroll){
        if(active==currentLyric&&active>=0&&!scroll)return;
        currentLyric=active;
        for(int i=0;i<expandedLyricViews.size();i++){
            TextView v=expandedLyricViews.get(i);int distance=active<0?3:Math.abs(i-active);
            v.animate().cancel();boolean selected=distance==0;
            v.setTextColor(Color.WHITE);
            v.setText(buildLyricDisplayText(lyrics.get(i).text,selected));
            float scale=selected?1.08f:Math.max(0.90f,1f-distance*0.018f);
            float focusAlpha=selected?1f:Math.max(0.12f,0.78f-distance*0.14f);
            v.animate().scaleX(scale).scaleY(scale).alpha(focusAlpha)
                .setDuration(230).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
            v.setTextSize(selected?currentLyricFontSize:lyricFontSize);
            v.setTypeface(Typeface.DEFAULT,selected?Typeface.BOLD:Typeface.NORMAL);
            v.setLayerType(View.LAYER_TYPE_SOFTWARE,null);
            float blurRadius=selected?0f:Math.min(12.0f,lyricBlurStrength*(0.45f+distance*0.28f));
            v.getPaint().setMaskFilter(selected||lyricBlurStrength<=0?null:new BlurMaskFilter(dp(blurRadius),BlurMaskFilter.Blur.NORMAL));
            v.invalidate();
        }
        if(scroll&&active>=0&&active<expandedLyricViews.size()&&lyricScroll!=null){
            final View target=expandedLyricViews.get(active);
            final int focusY=(int)(getResources().getDisplayMetrics().heightPixels*0.30f);
            lyricScroll.post(()->lyricScroll.smoothScrollTo(0,Math.max(0,target.getTop()-focusY)));
        }
    }

        private void showLyricSizeSettings(){
        LinearLayout panel=new LinearLayout(this);
        panel.setOrientation(1);
        panel.setPadding(dp(22),dp(14),dp(22),dp(8));

        TextView allLabel=label("其他歌词 · "+lyricFontSize+" sp",13,TEXT,true);
        SeekBar allSize=new SeekBar(this);
        allSize.setMax(22);
        allSize.setProgress(Math.max(0,Math.min(22,lyricFontSize-10)));
        TextView allPreview=label("其他歌词示例  /  All lyrics",lyricFontSize,TEXT,false);
        allPreview.setPadding(0,dp(4),0,dp(12));
        allSize.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
            public void onProgressChanged(SeekBar b,int p,boolean fromUser){
                int value=10+p;
                allLabel.setText("其他歌词 · "+value+" sp");
                allPreview.setTextSize(value);
            }
        });

        TextView currentLabel=label("当前播放歌词 · "+currentLyricFontSize+" sp",13,TEXT,true);
        SeekBar currentSize=new SeekBar(this);
        currentSize.setMax(26);
        currentSize.setProgress(Math.max(0,Math.min(26,currentLyricFontSize-14)));
        TextView currentPreview=label("当前播放歌词示例  /  Current line",currentLyricFontSize,ACCENT,true);
        currentPreview.setPadding(0,dp(4),0,dp(8));
        TextView blurLabel=label("非当前歌词模糊 · "+lyricBlurStrength,13,TEXT,true);
        SeekBar blurSeek=new SeekBar(this);blurSeek.setMax(12);blurSeek.setProgress(lyricBlurStrength);
        blurSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
            public void onProgressChanged(SeekBar b,int p,boolean fromUser){lyricBlurStrength=p;blurLabel.setText("非当前歌词模糊 · "+p);if(fromUser&&expandedSubMode==1){int active=currentLyric;currentLyric=-1;updateLyricHighlight(active,false);}}
        });
        currentSize.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
            public void onProgressChanged(SeekBar b,int p,boolean fromUser){
                int value=14+p;
                currentLabel.setText("当前播放歌词 · "+value+" sp");
                currentPreview.setTextSize(value);
            }
        });

        panel.addView(allLabel);
        panel.addView(allSize);
        panel.addView(allPreview);
        panel.addView(currentLabel);
        panel.addView(currentSize);
        panel.addView(currentPreview);
        panel.addView(blurLabel);panel.addView(blurSeek);
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this)
            .setTitle("歌词字号")
            .setView(panel)
            .setPositiveButton("应用",null)
            .setNegativeButton("取消",null)
            .setNeutralButton("恢复默认",null)
            .create();
        dialog.setOnShowListener(d->{
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
                lyricFontSize=10+allSize.getProgress();
                currentLyricFontSize=14+currentSize.getProgress();
                getPreferences(0).edit()
                    .putInt("lyric_font_size",lyricFontSize)
                    .putInt("current_lyric_font_size",currentLyricFontSize)
                    .putInt("lyric_blur_strength",lyricBlurStrength)
                    .apply();
                refreshLyricFontSizes();
                dialog.dismiss();
            });
            dialog.getButton(android.app.AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
                lyricFontSize=15;
                currentLyricFontSize=21;
                lyricBlurStrength=4;
                blurSeek.setProgress(4);
                allSize.setProgress(5);
                currentSize.setProgress(7);
                allLabel.setText("其他歌词 · 15 sp");
                currentLabel.setText("当前播放歌词 · 21 sp");
                allPreview.setTextSize(15);
                currentPreview.setTextSize(21);
                getPreferences(0).edit()
                    .putInt("lyric_font_size",15)
                    .putInt("current_lyric_font_size",21)
                    .putInt("lyric_blur_strength",4)
                    .apply();
                refreshLyricFontSizes();
            });
        });
        dialog.show();
    }

    private void refreshLyricFontSizes(){
        int active=currentLyric;
        currentLyric=-1;
        updateLyricHighlight(active,false);
    }

    private boolean isSystemDark(){
        return (getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
            != android.content.res.Configuration.UI_MODE_NIGHT_NO;
    }
    private boolean isDarkTheme(){return themeMode==2||(themeMode==0&&isSystemDark());}
    private void applyPalette(){
        boolean dark=isDarkTheme();
        BG=dark?0xFF101216:0xFFF3F5F7;
        PANEL=dark?0xFF1A1E23:0xFFE5E9ED;
        PANEL2=dark?0xFF252B32:0xFFD8DEE4;
        TEXT=dark?Color.WHITE:0xFF171B20;
        MUTED=dark?0xFFD5D9DE:0xFF454D56;        ACCENT=defaultAccent;
    }
    private void showAppearanceSettings(){
        String[] modes={"跟随系统","浅色模式","深色模式"};
        new android.app.AlertDialog.Builder(this).setTitle("外观模式")
            .setSingleChoiceItems(modes,themeMode,(d,which)->{
                themeMode=which;palette=which==1?-1:0;
                getPreferences(0).edit().putInt("theme_mode",themeMode).apply();
                d.dismiss();recreate();
            }).setNegativeButton("取消",null).show();
    }
    private String getArtworkSkinSummary(){
        boolean enabled=getPreferences(0).getBoolean("artwork_skin",true);
        String[] names={"自然","鲜艳","柔和","明亮","冷调","暖调"};
        int style=getPreferences(0).getInt("artwork_skin_style",0);
        int white=getPreferences(0).getInt("artwork_skin_white",18);
        return (enabled?"已开启 · ":"已关闭 · ")+names[Math.max(0,Math.min(names.length-1,style))]+" · 混白 "+white+"%";
    }
    private void showArtworkSkinSettings(){
        final android.content.SharedPreferences prefs=getPreferences(0);
        final String[] names={"自然","鲜艳","柔和","明亮","冷调","暖调"};
        final int[] selected={Math.max(0,Math.min(names.length-1,prefs.getInt("artwork_skin_style",0)))};
        final int[] white={Math.max(0,Math.min(100,prefs.getInt("artwork_skin_white",18)))};
        final boolean[] enabled={prefs.getBoolean("artwork_skin",true)};
        LinearLayout content=new LinearLayout(this);content.setOrientation(1);
        content.setPadding(dp(22),dp(8),dp(22),dp(4));
        TextView intro=label("选择封面颜色的提取风格，再调整它与白色的混合比例。",13,MUTED,false);
        intro.setPadding(0,0,0,dp(12));content.addView(intro);
        RadioGroup styles=new RadioGroup(this);styles.setOrientation(1);
        for(int i=0;i<names.length;i++){
            RadioButton option=new RadioButton(this);option.setText(names[i]);option.setTextColor(TEXT);
            option.setTextSize(14);option.setId(0x5300+i);styles.addView(option);
        }
        styles.check(0x5300+selected[0]);content.addView(styles);
        TextView amount=label("与白色混合 · "+white[0]+"%",13,TEXT,true);
        amount.setPadding(0,dp(14),0,dp(2));content.addView(amount);
        SeekBar mix=new SeekBar(this);mix.setMax(100);mix.setProgress(white[0]);content.addView(mix);
        TextView preview=label("颜色预览",13,Color.WHITE,true);preview.setGravity(Gravity.CENTER);
        preview.setPadding(dp(12),dp(12),dp(12),dp(12));
        LinearLayout.LayoutParams previewLp=new LinearLayout.LayoutParams(-1,dp(48));previewLp.topMargin=dp(8);content.addView(preview,previewLp);
        final int[] previewColor={defaultAccent};
        Runnable updatePreview=()->{
            int base=transformArtworkColor(rawArtworkAccent,selected[0]);
            previewColor[0]=blendColor(base,Color.WHITE,white[0]/100f);
            preview.setBackground(shape(previewColor[0],dp(14),0x55777777,1));
            amount.setText("与白色混合 · "+white[0]+"%");
        };
        styles.setOnCheckedChangeListener((group,id)->{if(id>=0x5300&&id<0x5300+names.length){selected[0]=id-0x5300;updatePreview.run();}});
        mix.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar bar,int value,boolean fromUser){white[0]=value;updatePreview.run();}
            public void onStartTrackingTouch(SeekBar bar){}
            public void onStopTrackingTouch(SeekBar bar){}
        });
        updatePreview.run();
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this)
            .setTitle("封面提取颜色皮肤").setView(content)
            .setNeutralButton(enabled[0]?"关闭皮肤":"开启皮肤",(d,w)->{
                boolean next=!enabled[0];prefs.edit().putBoolean("artwork_skin",next).apply();
                if(next&&index>=0&&index<tracks.size())loadCover(tracks.get(index));
                else{ACCENT=defaultAccent;applyPalette();}
                refreshArtworkSkinSettingRow();
            })
            .setNegativeButton("取消",null).setPositiveButton("应用",null).create();
        dialog.setOnShowListener(v->dialog.getButton(-1).setOnClickListener(button->{
            prefs.edit().putInt("artwork_skin_style",selected[0])
                .putInt("artwork_skin_white",white[0]).apply();
            if(index>=0&&index<tracks.size())loadCover(tracks.get(index));
            else{ACCENT=blendColor(transformArtworkColor(defaultAccent,selected[0]),Color.WHITE,white[0]/100f);applyPalette();}
            dialog.dismiss();refreshArtworkSkinSettingRow();
        }));
        dialog.show();
    }
    private void refreshArtworkSkinSettingRow(){
        if(settingsPage instanceof android.view.ViewGroup){
            refreshSettingRowText((android.view.ViewGroup)settingsPage,"封面提取颜色皮肤",getArtworkSkinSummary());
        }
    }
    private void refreshSettingRowText(android.view.ViewGroup group,String title,String value){
        for(int i=0;i<group.getChildCount();i++){
            View child=group.getChildAt(i);
            if(child instanceof android.view.ViewGroup)refreshSettingRowText((android.view.ViewGroup)child,title,value);
            if(child instanceof TextView&&title.contentEquals(((TextView)child).getText())){
                if(i+1<group.getChildCount()&&group.getChildAt(i+1) instanceof TextView)
                    ((TextView)group.getChildAt(i+1)).setText(value);
            }
        }
    }
    private void showSettings(){
        if(root==null||settingsOpen)return;
        settingsOpen=true;
        LinearLayout page=new LinearLayout(this);
        page.setOrientation(1);
        page.setPadding(dp(18),dp(10),dp(18),dp(12));
        page.setBackgroundColor(BG);

        LinearLayout header=new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView back=label("‹",32,0xFFFFFFFF,false);
        back.setGravity(Gravity.CENTER);
        header.addView(back,new LinearLayout.LayoutParams(dp(48),dp(48)));
        TextView heading=label(english?"PLAYER SETTINGS":"播放器设置",19,0xFFFFFFFF,true);
        LinearLayout.LayoutParams headingLp=new LinearLayout.LayoutParams(0,-2,1);
        headingLp.leftMargin=dp(8);
        header.addView(heading,headingLp);
        page.addView(header);
        back.setOnClickListener(v->closeSettingsPage());

        ScrollView scroll=new ScrollView(this);
        scroll.setFillViewport(false);
        LinearLayout panel=new LinearLayout(this);
        panel.setOrientation(1);
        panel.setPadding(dp(10),dp(12),dp(10),dp(18));
        panel.setBackground(settingsSurface());
        glassSettingsPanel=panel;
        addSettingRow(panel,"外观模式",themeMode==0?"跟随系统":(themeMode==1?"浅色模式":"深色模式"),()->showAppearanceSettings());
        addSettingRow(panel,"封面提取颜色皮肤",getArtworkSkinSummary(),()->showArtworkSkinSettings());
        addSettingRow(panel,"播放速度",String.format(Locale.ROOT,"%.1fx",playbackSpeed)+" · 0.1x–5.0x",()->showPlaybackSpeedSettings());
        addSettingRow(panel,"均衡器（EQ）",equalizerSummary(),()->showEqualizerSettings());
        audioOutputMode=getPreferences(0).getString("audio_output_mode","auto");
        if(!"audiotrack".equals(audioOutputMode)&&!"opensles".equals(audioOutputMode))audioOutputMode="auto";
        addSettingRow(panel,"音频输出通道",audioOutputModeLabel(audioOutputMode),()->showAudioOutputSettings());
        usbExclusiveEnabled=getPreferences(0).getBoolean("usb_exclusive_enabled",false);
        usbDeviceId=getPreferences(0).getInt("usb_exclusive_device",-1);
        addSettingRow(panel,"USB DAC 独占输出",usbExclusiveEnabled?"已配置 · 设备 ID "+usbDeviceId:"独立控制中心",()->showUsbExclusiveWindow());
        addSettingRow(panel,english?"Language":"语言","简体中文 / English",()->showLanguageSettings());
        addSettingRow(panel,english?"Background image":"播放器背景图",backgroundUri==null?"未设置":"已设置自定义图片",()->chooseBackground());
        addSettingRow(panel,english?"Crop / reposition":"重新裁剪背景","拖动调整位置 · 双指缩放",()->recropBackground());
        addSettingRow(panel,english?"Background blur":"背景模糊",blurAmount+" / 28",()->showBlurSettings());
        addSettingRow(panel,"沉浸封面布局","调整沉浸播放器底部控制栏与歌曲信息的位置、大小和间距",()->showImmersiveLayoutSettings());
        addSettingRow(panel,"模块背景高斯模糊","模糊底栏、本地文件、搜索与设置模块后方的背景",()->showGlassSettings());
        addSettingRow(panel,english?"Music folders":"音乐文件夹",selectedTrees.size()+" 个已添加",()->showFolderSettings());
        scroll.addView(panel,new ScrollView.LayoutParams(-1,-2));
        LinearLayout.LayoutParams scrollLp=new LinearLayout.LayoutParams(-1,0,1);
        scrollLp.topMargin=dp(14);
        page.addView(scroll,scrollLp);

        FrameLayout.LayoutParams pageLp=new FrameLayout.LayoutParams(-1,-1);
        root.addView(page,pageLp);
        page.setAlpha(0f);
        page.setTranslationY(dp(10));
        page.animate().alpha(1f).translationY(0f).setDuration(220)
            .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
        settingsPage=page;glassSettingsPanel=panel;page.post(this::refreshGlassBackdrops);
    }
    private View settingsPage;

    private String audioOutputModeLabel(String mode){
        if("audiotrack".equals(mode))return "AudioTrack · PCM16 实际输出";
        if("opensles".equals(mode))return "OpenSL ES · PCM16 实际输出";
        return "系统默认 · MediaPlayer";
    }
    private void showAudioOutputSettings(){
        final String[] modes={"auto","audiotrack","opensles"};
        final String[] labels={"系统默认（MediaPlayer）","AudioTrack（解码后 PCM16 输出）","OpenSL ES（解码后 PCM16 输出）"};
        int checked="audiotrack".equals(audioOutputMode)?1:("opensles".equals(audioOutputMode)?2:0);
        new android.app.AlertDialog.Builder(this)
            .setTitle("音频输出通道")
            .setSingleChoiceItems(labels,checked,(dialog,which)->{
                String mode=modes[which];
                audioOutputMode=mode;
                getPreferences(0).edit().putString("audio_output_mode",mode).apply();
                dialog.dismiss();
                showSettings();
            })
            .setNegativeButton("关闭",null)
            .setMessage("这里只显示已经接入实际播放链路的模式。USB DAC 的 AAudio 独占输出请在独立控制中心启用；Hi-Res 是音源规格标识，不是独立输出后端。")
            .show();
    }

    private void showUsbExclusiveWindow(){
        if(root==null||usbExclusivePage!=null)return;
        usbExclusiveEnabled=getPreferences(0).getBoolean("usb_exclusive_enabled",false);
        usbDeviceId=getPreferences(0).getInt("usb_exclusive_device",-1);
        usbLastError="";
        FrameLayout page=new FrameLayout(this);
        page.setBackgroundColor(BG);
        LinearLayout column=new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(dp(18),dp(12),dp(18),dp(16));
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
        TextView back=label("‹",32,TEXT,false);back.setGravity(Gravity.CENTER);
        header.addView(back,new LinearLayout.LayoutParams(dp(44),dp(48)));
        LinearLayout titleBox=new LinearLayout(this);titleBox.setOrientation(1);
        titleBox.addView(label("USB 独占输出",20,TEXT,true));
        titleBox.addView(label("USB DAC · AAudio Exclusive",10,MUTED,false));
        header.addView(titleBox,new LinearLayout.LayoutParams(0,-2,1));
        TextView refresh=label("↻",25,TEXT,true);refresh.setGravity(Gravity.CENTER);refresh.setBackground(glassSurface(22));
        header.addView(refresh,new LinearLayout.LayoutParams(dp(46),dp(44)));
        column.addView(header);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);
        LinearLayout content=new LinearLayout(this);content.setOrientation(1);content.setPadding(0,dp(18),0,dp(12));
        LinearLayout statusCard=new LinearLayout(this);statusCard.setOrientation(1);statusCard.setPadding(dp(18),dp(18),dp(18),dp(18));statusCard.setBackground(glassPanel(settingsGlassStrength));
        statusCard.addView(label("独占状态",11,MUTED,true));
        usbWindowStatus=label("尚未建立独占音频流",22,TEXT,true);LinearLayout.LayoutParams st=new LinearLayout.LayoutParams(-1,-2);st.topMargin=dp(8);statusCard.addView(usbWindowStatus,st);
        usbWindowDevice=label("未选择 USB DAC",12,MUTED,false);st=new LinearLayout.LayoutParams(-1,-2);st.topMargin=dp(8);statusCard.addView(usbWindowDevice,st);
        usbWindowOutput=label("输出参数将在成功打开独占流后显示",11,MUTED,false);st=new LinearLayout.LayoutParams(-1,-2);st.topMargin=dp(5);statusCard.addView(usbWindowOutput,st);
        usbWindowError=label("",11,0xFFFF8A80,false);st=new LinearLayout.LayoutParams(-1,-2);st.topMargin=dp(8);statusCard.addView(usbWindowError,st);
        content.addView(statusCard);
        LinearLayout playbackCard=new LinearLayout(this);playbackCard.setOrientation(1);playbackCard.setPadding(dp(16),dp(14),dp(16),dp(12));playbackCard.setBackground(glassPanel(settingsGlassStrength));
        TextView playingLabel=label("当前播放",11,MUTED,true);playbackCard.addView(playingLabel);
        Track activeTrack=playbackQueue.getCurrentTrack();
        usbWindowTrack=label(activeTrack==null?"尚未选择歌曲":(activeTrack.title==null?"未知曲目":activeTrack.title),14,TEXT,true);
        LinearLayout.LayoutParams trackLp=new LinearLayout.LayoutParams(-1,-2);trackLp.topMargin=dp(7);playbackCard.addView(usbWindowTrack,trackLp);
        LinearLayout transport=new LinearLayout(this);transport.setGravity(Gravity.CENTER);transport.setPadding(0,dp(8),0,0);
        TextView prev=label("上一首",12,TEXT,true);prev.setGravity(Gravity.CENTER);transport.addView(prev,new LinearLayout.LayoutParams(0,dp(40),1));prev.setOnClickListener(v->previousTrack());
        usbWindowPlay=label(usbPlayer!=null&&usbPlayer.isPlaying()?"暂停":"播放",12,TEXT,true);usbWindowPlay.setGravity(Gravity.CENTER);transport.addView(usbWindowPlay,new LinearLayout.LayoutParams(0,dp(40),1));usbWindowPlay.setOnClickListener(v->toggle());
        TextView next=label("下一首",12,TEXT,true);next.setGravity(Gravity.CENTER);transport.addView(next,new LinearLayout.LayoutParams(0,dp(40),1));next.setOnClickListener(v->nextTrack());
        playbackCard.addView(transport);LinearLayout.LayoutParams playbackLp=new LinearLayout.LayoutParams(-1,-2);playbackLp.topMargin=dp(12);content.addView(playbackCard,playbackLp);
        TextView deviceTitle=label("可用 USB 输出设备",16,TEXT,true);st=new LinearLayout.LayoutParams(-1,-2);st.topMargin=dp(22);st.bottomMargin=dp(8);content.addView(deviceTitle,st);
        usbWindowDeviceList=new LinearLayout(this);usbWindowDeviceList.setOrientation(1);content.addView(usbWindowDeviceList);
        TextView infoTitle=label("工作方式",15,TEXT,true);st=new LinearLayout.LayoutParams(-1,-2);st.topMargin=dp(22);st.bottomMargin=dp(8);content.addView(infoTitle,st);
        TextView info=label("启用后，播放歌曲时由 MediaCodec 解码，再将 PCM 送入指定 USB DAC 的 AAudio 独占流。只有系统确实授予 Exclusive，且设备 ID、采样率、声道数和 PCM 格式全部匹配，才会报告成功。",12,MUTED,false);info.setLineSpacing(dp(4),1f);content.addView(info);
        TextView limits=label("要求：Android 8.0 或更高版本。当前输出为 PCM 16-bit；不等同于原始位深直通或 Bit-perfect。设备不支持对应格式时会明确失败，不会自动切回普通输出。",11,MUTED,false);limits.setLineSpacing(dp(4),1f);st=new LinearLayout.LayoutParams(-1,-2);st.topMargin=dp(10);content.addView(limits,st);
        scroll.addView(content);column.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout actions=new LinearLayout(this);actions.setGravity(Gravity.CENTER_VERTICAL);actions.setPadding(0,dp(10),0,0);
        usbWindowToggle=label(usbExclusiveEnabled?"关闭独占输出":"启用独占输出",14,TEXT,true);TextView enable=usbWindowToggle;enable.setGravity(Gravity.CENTER);enable.setPadding(dp(18),dp(13),dp(18),dp(13));enable.setBackground(shape(PANEL2,dp(24),0x665F6B78,1));
        actions.addView(enable,new LinearLayout.LayoutParams(-1,dp(52)));column.addView(actions);
        page.addView(column,new FrameLayout.LayoutParams(-1,-1));
        root.addView(page,new FrameLayout.LayoutParams(-1,-1));
        page.setAlpha(0f);page.setTranslationY(dp(12));page.animate().alpha(1f).translationY(0f).setDuration(220).start();
        usbExclusivePage=page;
        back.setOnClickListener(v->closeUsbExclusiveWindow());
        refresh.setOnClickListener(v->refreshUsbExclusiveWindow());
        enable.setOnClickListener(v->{
            if(!UsbExclusiveAudio.isSupported()){
                usbLastError="当前 Android 版本不支持 AAudio Exclusive（需要 Android 8.0+）";                updateUsbExclusiveWindow();return;
            }
            if(usbExclusiveEnabled){
                usbExclusiveEnabled=false;usbDeviceId=-1;
                getPreferences(0).edit().putBoolean("usb_exclusive_enabled",false).putInt("usb_exclusive_device",-1).apply();
                if(usbPlayer!=null&&index>=0&&index<playbackQueue.size()){release();playTrack(index);}
                Toast.makeText(this,"已关闭 USB 独占输出",Toast.LENGTH_SHORT).show();
            }else{
                if(usbDeviceId<0){usbLastError="请先选择一个 USB DAC";updateUsbExclusiveWindow();return;}
                usbExclusiveEnabled=true;
                getPreferences(0).edit().putBoolean("usb_exclusive_enabled",true).putInt("usb_exclusive_device",usbDeviceId).apply();
                usbLastError="";
                if(index>=0&&index<playbackQueue.size())playTrack(index);
                else{usbLastError="已启用。选择一首歌曲开始建立并验证独占音频流。";}
            }
            updateUsbExclusiveWindow();
        });
        if(Build.VERSION.SDK_INT>=23){
            usbDeviceCallback=new android.media.AudioDeviceCallback(){
                @Override public void onAudioDevicesAdded(android.media.AudioDeviceInfo[] added){refreshUsbExclusiveWindow();}
                @Override public void onAudioDevicesRemoved(android.media.AudioDeviceInfo[] removed){refreshUsbExclusiveWindow();}
            };
            ((android.media.AudioManager)getSystemService(AUDIO_SERVICE)).registerAudioDeviceCallback(usbDeviceCallback,handler);
        }
        refreshUsbExclusiveWindow();
    }

    private void registerUsbPermissionReceiver(){
        if(usbPermissionReceiver!=null)return;
        usbPermissionReceiver=new android.content.BroadcastReceiver(){
            @Override public void onReceive(android.content.Context context,Intent intent){
                if(intent==null||!ACTION_USB_PERMISSION.equals(intent.getAction()))return;
                android.hardware.usb.UsbDevice device=intent.getParcelableExtra(android.hardware.usb.UsbManager.EXTRA_DEVICE);
                boolean granted=intent.getBooleanExtra(android.hardware.usb.UsbManager.EXTRA_PERMISSION_GRANTED,false);
                if(granted&&usbPendingAudioDeviceId>=0){
                    usbDeviceId=usbPendingAudioDeviceId;
                    getPreferences(0).edit().putInt("usb_exclusive_device",usbDeviceId).apply();
                    usbLastError="";
                    Toast.makeText(MainActivity.this,"USB 设备授权成功："+usbUsbDeviceName(device),Toast.LENGTH_SHORT).show();
                    if(usbExclusiveEnabled&&index>=0&&index<playbackQueue.size())playTrack(index);
                }else{
                    usbLastError="未获得 USB 设备授权。请在系统弹窗中允许访问设备后重试。";
                    Toast.makeText(MainActivity.this,"USB 设备授权未通过",Toast.LENGTH_SHORT).show();
                }
                usbPendingAudioDeviceId=-1;
                refreshUsbExclusiveWindow();
            }
        };
        android.content.IntentFilter filter=new android.content.IntentFilter(ACTION_USB_PERMISSION);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(usbPermissionReceiver,filter,android.content.Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(usbPermissionReceiver,filter);
    }

    private String usbUsbDeviceName(android.hardware.usb.UsbDevice device){
        if(device==null)return "USB DAC";
        String name=null;
        if(Build.VERSION.SDK_INT>=21)name=device.getProductName();
        if(name==null||name.trim().isEmpty())name="USB "+device.getVendorId()+":"+device.getProductId();
        return name;
    }

    private void requestUsbPermissionForAudioDevice(UsbExclusiveAudio.Device audioDevice){
        android.hardware.usb.UsbManager manager=(android.hardware.usb.UsbManager)getSystemService(USB_SERVICE);
        if(manager==null){usbLastError="系统 USB 管理服务不可用";updateUsbExclusiveWindow();return;}
        ArrayList<android.hardware.usb.UsbDevice> candidates=new ArrayList<>();
        java.util.HashMap<String,android.hardware.usb.UsbDevice> all=manager.getDeviceList();
        for(android.hardware.usb.UsbDevice device:all.values()){
            boolean audio=false;
            for(int i=0;i<device.getInterfaceCount();i++){
                if(device.getInterface(i).getInterfaceClass()==android.hardware.usb.UsbConstants.USB_CLASS_AUDIO){audio=true;break;}
            }
            if(audio)candidates.add(device);
        }
        if(candidates.isEmpty()){
            usbLastError="系统音频路由已发现设备，但 USB Host 未枚举到 USB Audio 设备。请重新插拔 DAC 后刷新。";
            updateUsbExclusiveWindow();return;
        }
        android.hardware.usb.UsbDevice chosen=null;
        String audioName=audioDevice.name==null?"":audioDevice.name.toLowerCase(java.util.Locale.ROOT);
        for(android.hardware.usb.UsbDevice device:candidates){
            String product=usbUsbDeviceName(device).toLowerCase(java.util.Locale.ROOT);
            if(!audioName.isEmpty()&&(audioName.contains(product)||product.contains(audioName))){chosen=device;break;}
        }
        if(chosen==null&&candidates.size()==1)chosen=candidates.get(0);
        if(chosen!=null){requestUsbHostPermission(manager,chosen,audioDevice.id);return;}
        String[] labels=new String[candidates.size()];
        for(int i=0;i<candidates.size();i++){
            android.hardware.usb.UsbDevice d=candidates.get(i);
            labels[i]=usbUsbDeviceName(d)+"  ("+d.getVendorId()+":"+d.getProductId()+")";
        }
        new android.app.AlertDialog.Builder(this).setTitle("选择要授权的 USB DAC")
            .setItems(labels,(dialog,which)->requestUsbHostPermission(manager,candidates.get(which),audioDevice.id))
            .setNegativeButton("取消",null).show();
    }

    private void requestUsbHostPermission(android.hardware.usb.UsbManager manager,android.hardware.usb.UsbDevice device,int audioDeviceId){
        if(manager.hasPermission(device)){
            usbDeviceId=audioDeviceId;
            getPreferences(0).edit().putInt("usb_exclusive_device",usbDeviceId).apply();
            usbLastError="";
            Toast.makeText(this,"USB 设备已授权："+usbUsbDeviceName(device),Toast.LENGTH_SHORT).show();
            refreshUsbExclusiveWindow();
            return;
        }
        try{
            registerUsbPermissionReceiver();
            usbPendingAudioDeviceId=audioDeviceId;
            Intent permissionIntent=new Intent(ACTION_USB_PERMISSION).setPackage(getPackageName());
            int flags=PendingIntent.FLAG_UPDATE_CURRENT;
            if(Build.VERSION.SDK_INT>=31)flags|=PendingIntent.FLAG_MUTABLE;
            PendingIntent pending=PendingIntent.getBroadcast(this,7302,permissionIntent,flags);
            manager.requestPermission(device,pending);
            usbLastError="等待 Android 系统 USB 授权弹窗…";
            updateUsbExclusiveWindow();
        }catch(Exception e){
            usbPendingAudioDeviceId=-1;
            usbLastError="无法请求 USB 授权："+e.getMessage();
            updateUsbExclusiveWindow();
        }
    }

    private void refreshUsbExclusiveWindow(){
        if(usbExclusivePage==null)return;
        usbWindowDeviceList.removeAllViews();
        android.media.AudioManager am=(android.media.AudioManager)getSystemService(AUDIO_SERVICE);
        List<UsbExclusiveAudio.Device> devices=UsbExclusiveAudio.findUsbOutputs(am);
        boolean selectedFound=false;
        for(UsbExclusiveAudio.Device d:devices){
            if(d.id==usbDeviceId)selectedFound=true;
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(14),dp(13),dp(12),dp(13));row.setBackground(glassSurface(18));
            LinearLayout names=new LinearLayout(this);names.setOrientation(1);
            names.addView(label(d.name,13,TEXT,true));
            names.addView(label("设备 ID "+d.id+(d.id==usbDeviceId?" · 当前选择":""),10,MUTED,false));
            row.addView(names,new LinearLayout.LayoutParams(0,-2,1));
            TextView choose=label(d.id==usbDeviceId?"已选择":"选择",11,TEXT,true);choose.setGravity(Gravity.CENTER);row.addView(choose,new LinearLayout.LayoutParams(dp(58),dp(34)));
            row.setOnClickListener(v->requestUsbPermissionForAudioDevice(d));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(8);usbWindowDeviceList.addView(row,lp);
        }
        if(devices.isEmpty()){
            TextView none=label("没有检测到 USB DAC / USB 耳机。连接设备后点右上角刷新。",12,MUTED,false);none.setPadding(dp(14),dp(18),dp(14),dp(18));usbWindowDeviceList.addView(none);
        }
        if(usbExclusiveEnabled&&usbDeviceId>=0&&!selectedFound)usbLastError="已选择的 USB 设备已断开，请重新连接或选择其他设备。";
        updateUsbExclusiveWindow();
    }

    private void updateUsbExclusiveWindow(){
        if(usbExclusivePage==null||usbWindowStatus==null)return;
        boolean active=usbPlayer!=null&&usbPlayer.isExclusiveOpen();
        boolean supported=UsbExclusiveAudio.isSupported();
        usbWindowStatus.setText(active?(usbPlayer.isPlaying()?"EXCLUSIVE · 正在输出":"EXCLUSIVE · 已暂停"):(usbExclusiveEnabled?"已启用 · 等待独占流验证":"未启用"));
        usbWindowStatus.setTextColor(active?0xFF7DDEA2:TEXT);
        String deviceName="未选择 USB DAC";
        if(usbDeviceId>=0){
            android.media.AudioManager am=(android.media.AudioManager)getSystemService(AUDIO_SERVICE);
            for(UsbExclusiveAudio.Device d:UsbExclusiveAudio.findUsbOutputs(am))if(d.id==usbDeviceId){deviceName=d.name+" · ID "+d.id;break;}
            if(deviceName.equals("未选择 USB DAC"))deviceName="所选设备 ID "+usbDeviceId+"（当前未连接）";
        }
        usbWindowDevice.setText(deviceName);
        if(active){
            usbWindowOutput.setText(UsbExclusiveAudio.actualSampleRate()+" Hz · "+UsbExclusiveAudio.actualChannels()+" ch · PCM 16-bit · AAudio Exclusive");
        }else if(!supported)usbWindowOutput.setText("此设备系统版本不支持：需要 Android 8.0+");
        else usbWindowOutput.setText("未建立音频流 · 采样率/声道将在播放时协商并核验");
        usbWindowError.setText(usbLastError);
        if(usbWindowToggle!=null)usbWindowToggle.setText(usbExclusiveEnabled?"关闭独占输出":"启用独占输出");
        if(usbWindowTrack!=null){Track t=playbackQueue.getCurrentTrack();usbWindowTrack.setText(t==null?"尚未选择歌曲":(t.title==null?"未知曲目":t.title));}
        if(usbWindowPlay!=null)usbWindowPlay.setText(usbPlayer!=null&&usbPlayer.isPlaying()?"暂停":"播放");
        if(usbWindowDeviceList!=null&&usbWindowDeviceList.getChildCount()>0){}
    }

    private void closeUsbExclusiveWindow(){
        if(usbExclusivePage==null)return;
        FrameLayout closing=usbExclusivePage;usbExclusivePage=null;
        if(usbDeviceCallback!=null&&Build.VERSION.SDK_INT>=23){
            try{((android.media.AudioManager)getSystemService(AUDIO_SERVICE)).unregisterAudioDeviceCallback(usbDeviceCallback);}catch(Exception ignored){}
            usbDeviceCallback=null;
        }
        if(usbPermissionReceiver!=null){try{unregisterReceiver(usbPermissionReceiver);}catch(Exception ignored){}usbPermissionReceiver=null;}
        usbPendingAudioDeviceId=-1;
        closing.animate().alpha(0f).translationY(dp(8)).setDuration(170).withEndAction(()->{if(root!=null)root.removeView(closing);}).start();
    }

    private void closeSettingsPage(){
        if(!settingsOpen||settingsPage==null)return;
        View closing=settingsPage;
        settingsOpen=false;
        settingsPage=null;glassSettingsPanel=null;
        closing.animate().alpha(0f).translationY(dp(8)).setDuration(170)
            .withEndAction(()->{if(root!=null)root.removeView(closing);}).start();
    }
    private android.graphics.drawable.Drawable glassSurface(float radiusDp){
        int strength=Math.max(0,Math.min(100,glassStrength));
        int alpha=230-(glassTransparency*175/100);
        int edge=70+(glassTransparency*90/100);
        int top=Color.argb(alpha,77,86,96),mid=Color.argb(Math.max(65,alpha-18),58,67,77);
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{top,mid,top});
        d.setCornerRadius(dp(radiusDp));
        // Borderless glass surface.
        return d;
    }
    private void applyGlassSettings(){ if(glassSettingsPanel!=null)glassSettingsPanel.setBackground(glassPanel(settingsGlassStrength)); refreshGlassBackdrops(); }    /**
     * Bitmap-backed glass surface. The backdrop is captured independently from the
     * target views, preventing recursive backdrop capture in the hardware renderer.
     */
    private final class BackdropGlassDrawable extends android.graphics.drawable.Drawable{
        private Bitmap bitmap;
        private final android.graphics.Rect sourceRect=new android.graphics.Rect();
        private float radius;
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        private int drawableAlpha=255;
        private android.graphics.ColorFilter colorFilter;
        BackdropGlassDrawable(float radiusDp,float blurDp){radius=dp(radiusDp);}
        void update(Bitmap shared,android.graphics.Rect src,float radiusDp,float blurDp){
            bitmap=shared;
            sourceRect.set(src);
            radius=dp(radiusDp);
            invalidateSelf();
        }
        @Override public void draw(Canvas canvas){
            Rect b=getBounds();
            if(b.isEmpty())return;
            Path path=new Path();
            path.addRoundRect(new RectF(b),radius,radius,Path.Direction.CW);
            int save=canvas.save();
            canvas.clipPath(path);
            if(bitmap!=null&&!bitmap.isRecycled()&&!sourceRect.isEmpty()){
                paint.setAlpha(Math.min(255,drawableAlpha));
                paint.setColorFilter(colorFilter);
                canvas.drawBitmap(bitmap,sourceRect,new RectF(b),paint);
                paint.setColorFilter(null);
                paint.setAlpha(255);
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.argb(Math.min(210,20+glassTransparency*60/100),43,51,61));
            canvas.drawRoundRect(new RectF(b),radius,radius,paint);
            // No perimeter stroke on glass bars.
            paint.setStyle(Paint.Style.FILL);
            canvas.restoreToCount(save);
        }
        @Override public void setAlpha(int a){drawableAlpha=a;invalidateSelf();}
        @Override public void setColorFilter(android.graphics.ColorFilter f){colorFilter=f;invalidateSelf();}
        @Override public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
    }

    private void requestGlassBackdropRefresh(){
        glassBackdropDirty=true;
        if(root==null||glassBackdropScheduled)return;
        glassBackdropScheduled=true;
        android.view.Choreographer.getInstance().postFrameCallback(glassFrameCallback);
    }

    private void setGlassBackdropContinuous(boolean continuous){
        glassBackdropContinuous=continuous;
        if(continuous)requestGlassBackdropRefresh();
        else requestGlassBackdropRefresh();
    }

    private final android.view.Choreographer.FrameCallback glassFrameCallback=new android.view.Choreographer.FrameCallback(){
        @Override public void doFrame(long frameTimeNanos){
            if(root==null){glassBackdropScheduled=false;return;}
            if(!glassBackdropContinuous&&!glassBackdropDirty){glassBackdropScheduled=false;return;}
            if(glassBackdropDirty||frameTimeNanos-lastGlassCaptureNs>=8_333_333L){
                captureGlassBackdropFrame();
                lastGlassCaptureNs=frameTimeNanos;
                glassBackdropDirty=false;
            }
            if(glassBackdropContinuous){
                android.view.Choreographer.getInstance().postFrameCallback(this);
            }else{
                glassBackdropScheduled=false;
            }
        }
    };

    private void captureGlassBackdropFrame(){
        if(root==null||root.getWidth()<=0||root.getHeight()<=0)return;
        ArrayList<View> targets=new ArrayList<View>();
        if(miniPlayerBar!=null&&miniPlayerBar.getWidth()>0)targets.add(miniPlayerBar);
        if(glassNav!=null&&glassNav.getWidth()>0)targets.add(glassNav);
        if(glassSource!=null&&glassSource.getWidth()>0)targets.add(glassSource);
        if(glassSearch!=null&&glassSearch.getWidth()>0)targets.add(glassSearch);
        if(glassSettingsPanel!=null&&glassSettingsPanel.getWidth()>0&&glassSettingsPanel.isShown())targets.add(glassSettingsPanel);
        if(targets.isEmpty())return;

        float scale=Math.min(1f,480f/Math.max(1,root.getWidth()));
        int bw=Math.max(1,Math.round(root.getWidth()*scale));
        int bh=Math.max(1,Math.round(root.getHeight()*scale));
        if(glassSnapshot==null||glassSnapshot.isRecycled()||glassSnapshot.getWidth()!=bw||glassSnapshot.getHeight()!=bh){
            if(glassSnapshot!=null&&!glassSnapshot.isRecycled())glassSnapshot.recycle();
            if(glassBlurSnapshot!=null&&!glassBlurSnapshot.isRecycled())glassBlurSnapshot.recycle();
            glassBlurSnapshot=null;
            glassSnapshot=Bitmap.createBitmap(bw,bh,Bitmap.Config.ARGB_8888);
        }
        glassSnapshotScale=scale;
        ArrayList<Integer> visibility=new ArrayList<Integer>(targets.size());
        for(View v:targets){visibility.add(v.getVisibility());v.setVisibility(View.INVISIBLE);}
        // Sample the home layer only; never let the immersive page or morph overlays
        // contaminate the backdrop used by the home search/source/navigation bars.
        View[] transientLayers={expandedPage,gestureMorph,morphMiniSnapshot};
        int[] transientVisibility=new int[transientLayers.length];
        for(int i=0;i<transientLayers.length;i++){
            View layer=transientLayers[i];
            transientVisibility[i]=layer==null?View.GONE:layer.getVisibility();
            if(layer!=null)layer.setVisibility(View.INVISIBLE);
        }
        try{
            Canvas captureCanvas=new Canvas(glassSnapshot);
            captureCanvas.drawColor(Color.TRANSPARENT,android.graphics.PorterDuff.Mode.CLEAR);
            captureCanvas.scale(scale,scale);
            // Compose only the actual home backdrop and home content. Drawing the
            // whole root during a player morph can capture transient artwork layers.
            if(backgroundImage!=null)backgroundImage.draw(captureCanvas);
            if(homeScrim!=null)homeScrim.draw(captureCanvas);
            if(homePage!=null)homePage.draw(captureCanvas);
        }catch(Throwable captureError){
            return;
        }finally{
            for(int i=0;i<targets.size();i++)targets.get(i).setVisibility(visibility.get(i));
            for(int i=0;i<transientLayers.length;i++){
                if(transientLayers[i]!=null)transientLayers[i].setVisibility(transientVisibility[i]);
            }
        }

        Bitmap blurInput=null;
        try{
            blurInput=glassSnapshot.copy(Bitmap.Config.ARGB_8888,false);
            Bitmap blurred=blurBackdrop(blurInput,Math.max(2f,glassStrength*.22f*scale));
            blurInput=null; // blurBackdrop owns/recycles the input on success.
            if(glassBlurSnapshot!=null&&!glassBlurSnapshot.isRecycled())glassBlurSnapshot.recycle();
            glassBlurSnapshot=blurred;
        }catch(Throwable blurError){
            if(blurInput!=null&&!blurInput.isRecycled())blurInput.recycle();
            glassBlurSnapshot=glassSnapshot;
        }

        int[] rp=new int[2];
        root.getLocationOnScreen(rp);
        Bitmap liveBackdrop=glassBlurSnapshot!=null&&!glassBlurSnapshot.isRecycled()?glassBlurSnapshot:glassSnapshot;
        for(View v:targets){
            int[] pos=new int[2];
            v.getLocationOnScreen(pos);
            int l=Math.max(0,Math.round((pos[0]-rp[0])*scale));
            int t=Math.max(0,Math.round((pos[1]-rp[1])*scale));
            int rr=Math.min(bw,Math.round(l+v.getWidth()*scale));
            int bb=Math.min(bh,Math.round(t+v.getHeight()*scale));
            if(rr<=l||bb<=t)continue;
            android.graphics.Rect src=new android.graphics.Rect(l,t,rr,bb);
            float radius=(v==miniPlayerBar||v==glassNav)?999f:(v==glassSource?18f:(v==glassSearch?24f:22f));
            float blurDp=Math.max(2f,(v==glassSettingsPanel?settingsGlassStrength:glassStrength)*.22f);
            BackdropGlassDrawable drawable=glassDrawables.get(v);
            if(drawable==null){
                drawable=new BackdropGlassDrawable(radius,blurDp);
                glassDrawables.put(v,drawable);
                v.setBackground(drawable);
            }
            drawable.update(liveBackdrop,src,radius,blurDp);
        }
    }

    private void refreshGlassBackdrops(){requestGlassBackdropRefresh();}

    private Bitmap blurBackdrop(Bitmap source,float radius){
        android.renderscript.RenderScript rs=null;
        try{
            rs=android.renderscript.RenderScript.create(this);
            android.renderscript.Allocation input=android.renderscript.Allocation.createFromBitmap(rs,source);
            android.renderscript.Allocation output=android.renderscript.Allocation.createTyped(rs,input.getType());
            android.renderscript.ScriptIntrinsicBlur blur=android.renderscript.ScriptIntrinsicBlur.create(rs,android.renderscript.Element.U8_4(rs));
            blur.setRadius(Math.min(25f,Math.max(1f,radius)));blur.setInput(input);blur.forEach(output);
            Bitmap result=Bitmap.createBitmap(source.getWidth(),source.getHeight(),Bitmap.Config.ARGB_8888);
            output.copyTo(result);blur.destroy();input.destroy();output.destroy();rs.destroy();source.recycle();return result;
        }catch(Throwable e){if(rs!=null)try{rs.destroy();}catch(Throwable ignored){}return source;}
    }

    private void showGlassSettings(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(22),dp(14),dp(22),dp(8));
        TextView moduleValue=label("底栏玻璃模糊："+glassStrength+" / 100",13,TEXT,true);
        TextView moduleNote=label("调整悬浮播放栏、导航栏的玻璃质感。",11,MUTED,false);
        moduleNote.setPadding(0,dp(6),0,dp(8));
        SeekBar moduleSlider=new SeekBar(this);moduleSlider.setMax(100);moduleSlider.setProgress(glassStrength);
        moduleSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
            public void onProgressChanged(SeekBar b,int p,boolean fromUser){moduleValue.setText("底栏玻璃模糊："+p+" / 100");}
        });
        TextView transparencyValue=label("玻璃通透度："+glassTransparency+" / 100",13,TEXT,true);
        SeekBar transparencySlider=new SeekBar(this);transparencySlider.setMax(100);transparencySlider.setProgress(glassTransparency);
        transparencySlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}public void onProgressChanged(SeekBar b,int p,boolean fromUser){transparencyValue.setText("玻璃通透度："+p+" / 100");}});
        TextView refractionValue=label(String.format(java.util.Locale.US,"折射率：%.2fx",1f+glassRefraction/100f),13,TEXT,true);
        SeekBar refractionSlider=new SeekBar(this);refractionSlider.setMax(100);refractionSlider.setProgress(glassRefraction);
        refractionSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}public void onProgressChanged(SeekBar b,int p,boolean fromUser){refractionValue.setText(String.format(java.util.Locale.US,"折射率：%.2fx",1f+p/100f));}});
        TextView settingsValue=label("设置页面模糊："+settingsGlassStrength+" / 100",13,TEXT,true);
        settingsValue.setPadding(0,dp(14),0,0);
        TextView settingsNote=label("单独调整设置页面的高斯模糊，和其他模块互不影响。",11,MUTED,false);
        settingsNote.setPadding(0,dp(6),0,dp(8));
        SeekBar settingsSlider=new SeekBar(this);settingsSlider.setMax(100);settingsSlider.setProgress(settingsGlassStrength);
        settingsSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
            public void onProgressChanged(SeekBar b,int p,boolean fromUser){settingsValue.setText("设置页面模糊："+p+" / 100");}
        });
        box.addView(moduleValue);box.addView(moduleNote);box.addView(moduleSlider);box.addView(transparencyValue);box.addView(transparencySlider);box.addView(refractionValue);box.addView(refractionSlider);
        box.addView(settingsValue);box.addView(settingsNote);box.addView(settingsSlider);
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this).setTitle("模块背景高斯模糊").setView(box)
            .setPositiveButton("应用",null).setNegativeButton("取消",null).setNeutralButton("恢复默认",null).create();
        dialog.setOnShowListener(d->{
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
                glassStrength=moduleSlider.getProgress();settingsGlassStrength=settingsSlider.getProgress();glassTransparency=transparencySlider.getProgress();glassRefraction=refractionSlider.getProgress();
                getPreferences(0).edit().putInt("glass_strength",glassStrength).putInt("settings_glass_strength",settingsGlassStrength).putInt("glass_transparency",glassTransparency).putInt("glass_refraction",glassRefraction).apply();
                applyGlassSettings();dialog.dismiss();
            });
            dialog.getButton(android.app.AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
                glassStrength=72;settingsGlassStrength=72;glassTransparency=68;glassRefraction=55;moduleSlider.setProgress(72);settingsSlider.setProgress(72);transparencySlider.setProgress(68);refractionSlider.setProgress(55);
                moduleValue.setText("底栏玻璃模糊：72 / 100");settingsValue.setText("设置页面模糊：72 / 100");
                getPreferences(0).edit().putInt("glass_strength",72).putInt("settings_glass_strength",72).putInt("glass_transparency",68).putInt("glass_refraction",55).apply();applyGlassSettings();
            });
        });
        dialog.show();
    }
    private android.graphics.drawable.Drawable settingsSurface(){
        GradientDrawable surface=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0xE51A2028,0xE012171E,0xE51A2028});
        surface.setCornerRadius(dp(26));surface.setStroke(dp(1),0x557F8B98);return surface;
    }
    private void addSettingRow(LinearLayout panel,String title,String detail,Runnable action){
        LinearLayout row=new LinearLayout(this);row.setOrientation(1);row.setPadding(dp(15),dp(14),dp(15),dp(14));
        TextView name=label(title,14,TEXT,true);name.setLetterSpacing(0.005f);
        TextView value=label(detail,11,TEXT,false);value.setAlpha(0.68f);value.setPadding(0,dp(5),0,0);row.addView(name);row.addView(value);
        row.setBackground(shape(isDarkTheme()?0xB91D232B:0xD72A3038,dp(17),0x334D5966,dp(1)));
        row.setOnClickListener(v->{v.animate().alpha(0.72f).setDuration(65).withEndAction(()->{v.animate().alpha(1f).setDuration(100).start();action.run();}).start();});
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(8);panel.addView(row,lp);
    }
    private void showPlaybackSpeedSettings(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(22),dp(12),dp(22),dp(8));
        TextView value=label(String.format(Locale.ROOT,"%.1fx",playbackSpeed),24,TEXT,true);value.setGravity(Gravity.CENTER);
        SeekBar speed=new SeekBar(this);speed.setMax(49);speed.setProgress(Math.max(0,Math.min(49,Math.round((playbackSpeed-0.1f)*10f))));
        TextView range=label("0.1x                         1.0x                         5.0x",10,MUTED,false);range.setGravity(Gravity.CENTER);
        speed.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
            public void onProgressChanged(SeekBar b,int p,boolean fromUser){
                float next=(1+p)/10f;value.setText(String.format(Locale.ROOT,"%.1fx",next));
                if(fromUser)animatePlaybackSpeed(next);
            }
        });
        box.addView(value);box.addView(speed);box.addView(range);
        new android.app.AlertDialog.Builder(this).setTitle("播放速度").setView(box)
            .setPositiveButton("完成",(d,w)->getPreferences(0).edit().putFloat("playback_speed",playbackSpeed).apply())
            .setNeutralButton("恢复 1.0x",(d,w)->{playbackSpeed=1f;applyPlaybackSpeed(1f);getPreferences(0).edit().putFloat("playback_speed",1f).apply();})
            .setNegativeButton("关闭",null).show();
    }
    private void animatePlaybackSpeed(float target){
        if(speedAnimator!=null)speedAnimator.cancel();
        float from=playbackSpeed;playbackSpeed=target;
        speedAnimator=android.animation.ValueAnimator.ofFloat(from,target);
        speedAnimator.setDuration(180);
        speedAnimator.setInterpolator(new android.view.animation.DecelerateInterpolator());
        speedAnimator.addUpdateListener(a->applyPlaybackSpeed((Float)a.getAnimatedValue()));
        speedAnimator.start();
    }
    private void applyPlaybackSpeed(float speed){
        if(player==null||Build.VERSION.SDK_INT<23)return;
        try{PlaybackParams params=player.getPlaybackParams();params.setSpeed(Math.max(0.1f,Math.min(5f,speed)));player.setPlaybackParams(params);}catch(RuntimeException ignored){}
    }
    private String equalizerSummary(){
        if(equalizer==null)return "5 段均衡器 · 播放时启用";
        try{return equalizer.getNumberOfBands()+" 段 · "+(equalizer.getEnabled()?"已开启":"已关闭");}catch(Throwable e){return "设备音效不可用";}
    }
    private String eqBandKey(short band){return "eq_band_"+band;}
    private void restoreEqualizerBands(){
        if(equalizer==null)return;
        try{for(short i=0;i<equalizer.getNumberOfBands();i++){
            short min=equalizer.getBandLevelRange()[0],max=equalizer.getBandLevelRange()[1];
            short level=(short)getPreferences(0).getInt(eqBandKey(i),0);
            equalizer.setBandLevel(i,(short)Math.max(min,Math.min(max,level)));
        }}catch(Throwable ignored){}
    }
    private void showEqualizerSettings(){
        if(equalizer==null){
            new android.app.AlertDialog.Builder(this).setTitle("均衡器（EQ）")
                .setMessage("请先播放一首歌曲。当前设备或系统音频服务也可能不支持均衡器效果。")
                .setPositiveButton("知道了",null).show();return;
        }
        final Equalizer eq=equalizer;
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(18),dp(6),dp(18),dp(8));
        CheckBox enabled=new CheckBox(this);enabled.setText("启用均衡器");enabled.setTextColor(TEXT);enabled.setButtonTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        try{enabled.setChecked(eq.getEnabled());}catch(Throwable ignored){}
        enabled.setOnCheckedChangeListener((button,on)->{try{eq.setEnabled(on);}catch(Throwable ignored){}});
        box.addView(enabled);
        short count=eq.getNumberOfBands();short[] range=eq.getBandLevelRange();
        for(short band=0;band<count;band++){
            final short bandIndex=band;
            int frequency=0;try{frequency=eq.getCenterFreq(bandIndex)/1000;}catch(Throwable ignored){}
            final int centerFrequency=frequency;
            LinearLayout row=new LinearLayout(this);row.setOrientation(1);row.setPadding(0,dp(5),0,dp(3));
            TextView caption=label((centerFrequency>0?centerFrequency+" Hz":"频段 "+(band+1))+" · 0.0 dB",12,TEXT,true);
            SeekBar control=new SeekBar(this);control.setMax(range[1]-range[0]);
            short initial=0;try{initial=eq.getBandLevel(bandIndex);}catch(Throwable ignored){}
            control.setProgress(initial-range[0]);
            control.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onStartTrackingTouch(SeekBar b){}
                public void onStopTrackingTouch(SeekBar b){getPreferences(0).edit().putInt(eqBandKey(bandIndex),b.getProgress()+range[0]).apply();}
                public void onProgressChanged(SeekBar b,int p,boolean fromUser){
                    short target=(short)(p+range[0]);caption.setText((centerFrequency>0?centerFrequency+" Hz":"频段 "+(bandIndex+1))+" · "+String.format(Locale.ROOT,"%.1f dB",target/100f));
                    if(fromUser)animateEqualizerBand(bandIndex,target);
                }
            });
            row.addView(caption);row.addView(control);box.addView(row);
        }
        new android.app.AlertDialog.Builder(this).setTitle("均衡器（EQ）").setView(box)
            .setPositiveButton("完成",(d,w)->{for(short i=0;i<count;i++){try{getPreferences(0).edit().putInt(eqBandKey(i),eq.getBandLevel(i)).apply();}catch(Throwable ignored){}}})
            .setNeutralButton("重置",(d,w)->{for(short i=0;i<count;i++)animateEqualizerBand(i,(short)0);})
            .setNegativeButton("关闭",null).show();
    }
    private void animateEqualizerBand(short band,short target){        if(equalizer==null)return;
        android.animation.ValueAnimator old=eqBandAnimators.get(band);if(old!=null)old.cancel();
        short start=0;try{start=equalizer.getBandLevel(band);}catch(Throwable ignored){}
        android.animation.ValueAnimator animator=android.animation.ValueAnimator.ofInt(start,target);
        animator.setDuration(140);animator.setInterpolator(new android.view.animation.DecelerateInterpolator());
        animator.addUpdateListener(a->{if(equalizer!=null)try{equalizer.setBandLevel(band,((Integer)a.getAnimatedValue()).shortValue());}catch(Throwable ignored){}});
        animator.start();eqBandAnimators.put(band,animator);
    }

    private void showFolderSettings(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(18),dp(8),dp(18),dp(8));TextView note=label("可连续添加多个音乐目录；点击目录即可移除。",11,MUTED,false);note.setPadding(0,0,0,dp(10));box.addView(note);
        for(int n=0;n<selectedTrees.size();n++){final int at=n;TextView item=label("▣  "+selectedTrees.get(n).getLastPathSegment()+"     ×",13,TEXT,false);item.setPadding(dp(8),dp(11),dp(8),dp(11));item.setOnClickListener(v->{selectedTrees.remove(at);saveMusicFolders();scan();});box.addView(item);}
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this).setTitle("音乐目录").setView(box).setPositiveButton("＋ 添加文件夹",(d,w)->chooseMusicFolder()).setNegativeButton("关闭",null).setNeutralButton("清空目录",(d,w)->{selectedTrees.clear();saveMusicFolders();scan();}).create();dialog.show();
    }
    private void saveMusicFolders(){StringBuilder value=new StringBuilder();for(Uri u:selectedTrees){if(value.length()>0)value.append((char)10);value.append(u.toString());}getPreferences(0).edit().putString("music_trees",value.toString()).apply();}
    private void showLanguageSettings(){final String[] a={"简体中文","English"};android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this).setTitle("语言").setSingleChoiceItems(a,english?1:0,(d,w)->{english=w==1;getPreferences(0).edit().putBoolean("english",english).apply();d.dismiss();recreate();}).setNegativeButton("取消",null).create();dialog.show();}
    private void chooseBackground(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("image/*");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);try{startActivityForResult(i,REQ_BACKGROUND);}catch(Exception e){Toast.makeText(this,"无法打开图片选择器",Toast.LENGTH_SHORT).show();}}
    private void applyMiniLayoutSettings(){
        if(miniPlayerBar!=null){miniPlayerBar.setTranslationY(dp(miniBarOffsetDp));miniPlayerBar.setMinimumHeight(dp(miniBarHeightDp));int vertical=Math.max(2,(miniBarHeightDp-miniCoverSizeDp)/2);miniPlayerBar.setPadding(dp(9),dp(vertical),dp(8),dp(vertical));}
        if(miniCoverFrame!=null){android.view.ViewGroup.LayoutParams cp=miniCoverFrame.getLayoutParams();if(cp!=null){cp.width=dp(miniCoverSizeDp);cp.height=dp(miniCoverSizeDp);miniCoverFrame.setLayoutParams(cp);}}
        if(miniSongMeta!=null)miniSongMeta.setTranslationY(dp(miniInfoOffsetDp));
        if(now!=null)now.setTextSize(miniInfoTextSize);
        if(nowArtist!=null)nowArtist.setTextSize(Math.max(9,miniInfoTextSize-3));
        if(nowArtist!=null&&nowArtist.getLayoutParams() instanceof LinearLayout.LayoutParams){
            LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)nowArtist.getLayoutParams();
            lp.topMargin=dp(miniInfoGapDp);nowArtist.setLayoutParams(lp);
        }
    }
    private void applyImmersiveLayoutSettings(){
        if(expandedFooter!=null){
            expandedFooter.setTranslationY(dp(immersiveFooterOffsetDp));
            // Keep the immersive footer level; do not scale around its bottom edge.
            expandedFooter.setPivotX(expandedFooter.getWidth()/2f);
            expandedFooter.setPivotY(expandedFooter.getHeight()/2f);
            expandedFooter.setScaleX(1f);expandedFooter.setScaleY(1f);
        }
        if(expandedSongInfo!=null)expandedSongInfo.setTranslationY(dp(immersiveInfoOffsetDp));
        if(expandedTitle!=null)expandedTitle.setTextSize(immersiveInfoTextSize);
        if(expandedArtist!=null){
            expandedArtist.setTextSize(Math.max(14,immersiveInfoTextSize-7));
            if(expandedArtist.getLayoutParams() instanceof LinearLayout.LayoutParams){
                LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)expandedArtist.getLayoutParams();
                lp.topMargin=dp(immersiveInfoGapDp);expandedArtist.setLayoutParams(lp);
            }
        }
    }
    private void showImmersiveLayoutSettings(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(22),dp(8),dp(22),dp(8));
        TextView footerPosLabel=label("",12,TEXT,true);
        TextView infoPosLabel=label("",12,TEXT,true),infoSizeLabel=label("",12,TEXT,true),infoGapLabel=label("",12,TEXT,true);
        SeekBar footerPos=new SeekBar(this),infoPos=new SeekBar(this),infoSize=new SeekBar(this),infoGap=new SeekBar(this);
        footerPos.setMax(24);footerPos.setProgress(immersiveFooterOffsetDp+12);
        infoPos.setMax(24);infoPos.setProgress(immersiveInfoOffsetDp+12);
        infoSize.setMax(8);infoSize.setProgress(Math.max(0,Math.min(8,immersiveInfoTextSize-24)));
        infoGap.setMax(12);infoGap.setProgress(Math.max(0,Math.min(12,immersiveInfoGapDp)));
        Runnable refresh=()->{
            footerPosLabel.setText("沉浸底栏上下位置："+(footerPos.getProgress()-12)+" dp");
            infoPosLabel.setText("歌曲信息上下位置："+(infoPos.getProgress()-12)+" dp");
            infoSizeLabel.setText("歌曲信息字号："+(24+infoSize.getProgress())+" sp");
            infoGapLabel.setText("歌名与歌手间距："+infoGap.getProgress()+" dp");
        };
        SeekBar.OnSeekBarChangeListener listener=new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
            public void onProgressChanged(SeekBar b,int p,boolean fromUser){refresh.run();}
        };
        footerPos.setOnSeekBarChangeListener(listener);
        infoPos.setOnSeekBarChangeListener(listener);infoSize.setOnSeekBarChangeListener(listener);infoGap.setOnSeekBarChangeListener(listener);
        box.addView(footerPosLabel);box.addView(footerPos);
        box.addView(infoPosLabel);box.addView(infoPos);box.addView(infoSizeLabel);box.addView(infoSize);box.addView(infoGapLabel);box.addView(infoGap);refresh.run();
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this).setTitle("沉浸封面布局").setView(box)
            .setPositiveButton("应用",null).setNegativeButton("取消",null).setNeutralButton("恢复默认",null).create();
        dialog.setOnShowListener(d->{
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
                immersiveFooterOffsetDp=footerPos.getProgress()-12;immersiveFooterScale=100;
                immersiveInfoOffsetDp=infoPos.getProgress()-12;immersiveInfoTextSize=24+infoSize.getProgress();immersiveInfoGapDp=infoGap.getProgress();
                getPreferences(0).edit().putInt("immersive_footer_offset",immersiveFooterOffsetDp).putInt("immersive_footer_scale",immersiveFooterScale)
                    .putInt("immersive_info_offset",immersiveInfoOffsetDp).putInt("immersive_info_size",immersiveInfoTextSize).putInt("immersive_info_gap",immersiveInfoGapDp).apply();
                applyImmersiveLayoutSettings();dialog.dismiss();
            });
            dialog.getButton(android.app.AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
                footerPos.setProgress(12);infoPos.setProgress(12);infoSize.setProgress(3);infoGap.setProgress(7);refresh.run();
                immersiveFooterOffsetDp=0;immersiveFooterScale=100;immersiveInfoOffsetDp=0;immersiveInfoTextSize=27;immersiveInfoGapDp=7;
                getPreferences(0).edit().putInt("immersive_footer_offset",0).putInt("immersive_footer_scale",100)
                    .putInt("immersive_info_offset",0).putInt("immersive_info_size",27).putInt("immersive_info_gap",7).apply();
                applyImmersiveLayoutSettings();
            });
        });
        dialog.show();
    }
    private void showMiniLayoutSettings(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(22),dp(8),dp(22),dp(8));
        TextView barLabel=label("",12,TEXT,true),infoLabel=label("",12,TEXT,true),sizeLabel=label("",12,TEXT,true),gapLabel=label("",12,TEXT,true);
        TextView heightLabel=label("",12,TEXT,true),coverLabel=label("",12,TEXT,true);
        SeekBar bar=new SeekBar(this),info=new SeekBar(this),size=new SeekBar(this),gap=new SeekBar(this),height=new SeekBar(this),coverSize=new SeekBar(this);
        bar.setMax(24);bar.setProgress(miniBarOffsetDp+12);
        info.setMax(24);info.setProgress(miniInfoOffsetDp+12);
        size.setMax(6);size.setProgress(miniInfoTextSize-10);
        gap.setMax(10);gap.setProgress(miniInfoGapDp);
        height.setMax(32);height.setProgress(Math.max(0,Math.min(32,miniBarHeightDp-52)));
        coverSize.setMax(28);coverSize.setProgress(Math.max(0,Math.min(28,miniCoverSizeDp-36)));
        Runnable refresh=()->{
            barLabel.setText("底栏上下位置："+(bar.getProgress()-12)+" dp");
            infoLabel.setText("歌曲信息上下位置："+(info.getProgress()-12)+" dp");
            sizeLabel.setText("歌曲信息字号："+(10+size.getProgress())+" sp");
            gapLabel.setText("歌名与歌手间距："+gap.getProgress()+" dp");
            heightLabel.setText("底栏高度："+(52+height.getProgress())+" dp");
            coverLabel.setText("底栏封面大小："+(36+coverSize.getProgress())+" dp");
        };
        SeekBar.OnSeekBarChangeListener listener=new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}
            public void onProgressChanged(SeekBar s,int p,boolean fromUser){refresh.run();}
        };
        bar.setOnSeekBarChangeListener(listener);info.setOnSeekBarChangeListener(listener);
        size.setOnSeekBarChangeListener(listener);gap.setOnSeekBarChangeListener(listener);height.setOnSeekBarChangeListener(listener);coverSize.setOnSeekBarChangeListener(listener);
        box.addView(barLabel);box.addView(bar);box.addView(infoLabel);box.addView(info);
        box.addView(sizeLabel);box.addView(size);box.addView(gapLabel);box.addView(gap);box.addView(heightLabel);box.addView(height);box.addView(coverLabel);box.addView(coverSize);refresh.run();
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this).setTitle("底栏与歌曲信息布局").setView(box)
            .setPositiveButton("应用",null).setNegativeButton("取消",null).setNeutralButton("恢复默认",null).create();
        dialog.setOnShowListener(d->{
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
                miniBarOffsetDp=bar.getProgress()-12;miniInfoOffsetDp=info.getProgress()-12;
                miniInfoTextSize=10+size.getProgress();miniInfoGapDp=gap.getProgress();miniBarHeightDp=52+height.getProgress();miniCoverSizeDp=36+coverSize.getProgress();
                getPreferences(0).edit().putInt("mini_bar_offset",miniBarOffsetDp)
                    .putInt("mini_info_offset",miniInfoOffsetDp).putInt("mini_info_size",miniInfoTextSize)
                    .putInt("mini_info_gap",miniInfoGapDp).putInt("mini_bar_height",miniBarHeightDp).putInt("mini_cover_size",miniCoverSizeDp).apply();
                applyMiniLayoutSettings();dialog.dismiss();
            });
            dialog.getButton(android.app.AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
                bar.setProgress(12);info.setProgress(12);size.setProgress(3);gap.setProgress(3);height.setProgress(12);coverSize.setProgress(12);refresh.run();
                miniBarOffsetDp=0;miniInfoOffsetDp=0;miniInfoTextSize=13;miniInfoGapDp=3;miniBarHeightDp=64;miniCoverSizeDp=48;
                getPreferences(0).edit().putInt("mini_bar_offset",0).putInt("mini_info_offset",0)
                    .putInt("mini_info_size",13).putInt("mini_info_gap",3).putInt("mini_bar_height",64).putInt("mini_cover_size",48).apply();
                applyMiniLayoutSettings();
            });
        });
        dialog.show();
    }
    private void showBlurSettings(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);
        box.setPadding(dp(22),dp(12),dp(22),dp(8));
        TextView value=label("模糊强度  ·  "+blurAmount+" / 28",14,TEXT,true);
        value.setPadding(0,0,0,dp(8));
        SeekBar slider=new SeekBar(this);
        slider.setMax(28);slider.setProgress(Math.max(0,Math.min(28,blurAmount)));
        slider.setPadding(dp(4),dp(8),dp(4),dp(8));
        slider.setMinimumHeight(dp(48));
        slider.setLayoutParams(new LinearLayout.LayoutParams(-1,dp(58)));
        TextView hint=label("向右拖动可增强背景模糊。",11,MUTED,false);
        hint.setPadding(0,dp(4),0,0);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar bar){}
            public void onStopTrackingTouch(SeekBar bar){}
            public void onProgressChanged(SeekBar bar,int progress,boolean fromUser){
                value.setText("模糊强度  ·  "+progress+" / 28");
            }
        });
        box.addView(value);box.addView(slider);box.addView(hint);
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this).setTitle("背景图片模糊").setView(box)
            .setPositiveButton("应用",(d,w)->{
                blurAmount=slider.getProgress();
                getPreferences(0).edit().putInt("background_blur",blurAmount).apply();
                applyBackground();
            })
            .setNegativeButton("取消",null)
            .setNeutralButton("恢复默认",(d,w)->{
                blurAmount=16;getPreferences(0).edit().putInt("background_blur",blurAmount).apply();applyBackground();
            }).create();
        dialog.show();
    }
    private InputStream openBackgroundStream(Uri uri)throws IOException{
        if("file".equalsIgnoreCase(uri.getScheme()))return new java.io.FileInputStream(new java.io.File(uri.getPath()));
        return getContentResolver().openInputStream(uri);
    }
    private Bitmap decodeBackgroundUri(Uri uri,int maxWidth,int maxHeight)throws IOException{
        BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
        InputStream in=openBackgroundStream(uri);try{BitmapFactory.decodeStream(in,null,bounds);}finally{if(in!=null)in.close();}
        if(bounds.outWidth<=0||bounds.outHeight<=0)throw new IOException("Unsupported image");
        BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=1;
        while(bounds.outWidth/opts.inSampleSize>maxWidth||bounds.outHeight/opts.inSampleSize>maxHeight)opts.inSampleSize*=2;
        InputStream data=openBackgroundStream(uri);try{return BitmapFactory.decodeStream(data,null,opts);}finally{if(data!=null)data.close();}
    }
    private void recropBackground(){if(backgroundUri==null){chooseBackground();return;}try{Bitmap bitmap=decodeBackgroundUri(backgroundUri,2400,3600);if(bitmap!=null)showCropEditor(bitmap);else chooseBackground();}catch(Exception e){Toast.makeText(this,"无法读取当前背景，请重新选择图片",Toast.LENGTH_SHORT).show();chooseBackground();}}
    private void showCropEditor(Bitmap bitmap){final CropEditorView editor=new CropEditorView(this,bitmap);LinearLayout wrap=new LinearLayout(this);wrap.setOrientation(1);wrap.setPadding(dp(8),dp(8),dp(8),dp(8));wrap.addView(editor,new LinearLayout.LayoutParams(-1,dp(470)));TextView hint=label("拖动调整位置 · 双指缩放",11,MUTED,false);hint.setGravity(Gravity.CENTER);hint.setPadding(0,dp(8),0,0);wrap.addView(hint);new android.app.AlertDialog.Builder(this).setTitle("裁剪背景图").setView(wrap).setPositiveButton("应用",(d,w)->{Bitmap cropped=editor.getCroppedBitmap(1200,2133);if(cropped!=null)saveCroppedBackground(cropped);}).setNegativeButton("取消",null).show();}
    private void saveCroppedBackground(Bitmap bitmap){try{
        java.io.File file=new java.io.File(getFilesDir(),"player_background.png");
        java.io.FileOutputStream out=new java.io.FileOutputStream(file);
        try{bitmap.compress(Bitmap.CompressFormat.PNG,100,out);out.flush();}finally{out.close();}
        backgroundUri=Uri.fromFile(file);
        getPreferences(0).edit().putString("background_uri",backgroundUri.toString()).apply();
        applyBackground();
        
        Toast.makeText(this,"背景已更新",Toast.LENGTH_SHORT).show();
    }catch(Exception e){Toast.makeText(this,"背景图片保存失败",Toast.LENGTH_SHORT).show();}}

    private void applyBackground(){
        if(backgroundImage==null)return;
        if(backgroundUri==null){backgroundLayerBitmap=null;backgroundImage.setImageDrawable(null);backgroundImage.setBackgroundColor(BG);if(expandedBackground!=null){expandedBackground.setImageDrawable(null);expandedBackground.setBackgroundColor(BG);}return;}
        try{Bitmap src=decodeBackgroundUri(backgroundUri,1200,1800);if(src==null)throw new IOException("Image decode failed");Bitmap small=Bitmap.createScaledBitmap(src,Math.max(1,src.getWidth()/2),Math.max(1,src.getHeight()/2),true);Bitmap blurred=boxBlur(small,Math.max(1,blurAmount/3));backgroundLayerBitmap=blurred;backgroundImage.setImageBitmap(backgroundLayerBitmap);if(expandedBackground!=null)expandedBackground.setImageBitmap(backgroundLayerBitmap);if(src!=small&&!src.isRecycled())src.recycle();if(small!=blurred&&!small.isRecycled())small.recycle();}catch(Exception e){Toast.makeText(this,"背景图片读取失败",Toast.LENGTH_SHORT).show();}    }
    private Bitmap boxBlur(Bitmap input,int radius){
        if(radius<=0)return input;
        int w=input.getWidth(),h=input.getHeight();int[] pix=new int[w*h];input.getPixels(pix,0,w,0,0,w,h);
        for(int pass=0;pass<3;pass++){
            int[] tmp=new int[pix.length];
            for(int y=0;y<h;y++){int row=y*w;for(int x=0;x<w;x++){long a=0,r=0,g=0,b=0;int n=0;for(int k=-radius;k<=radius;k++){int xx=Math.max(0,Math.min(w-1,x+k));int c=pix[row+xx];a+=(c>>>24)&255;r+=(c>>16)&255;g+=(c>>8)&255;b+=c&255;n++;}tmp[row+x]=((int)(a/n)<<24)|((int)(r/n)<<16)|((int)(g/n)<<8)|(int)(b/n);}}
            pix=tmp;tmp=new int[pix.length];
            for(int x=0;x<w;x++)for(int y=0;y<h;y++){long a=0,r=0,g=0,b=0;int n=0;for(int k=-radius;k<=radius;k++){int yy=Math.max(0,Math.min(h-1,y+k));int c=pix[yy*w+x];a+=(c>>>24)&255;r+=(c>>16)&255;g+=(c>>8)&255;b+=c&255;n++;}tmp[y*w+x]=((int)(a/n)<<24)|((int)(r/n)<<16)|((int)(g/n)<<8)|(int)(b/n);}
            pix=tmp;
        }
        Bitmap out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);out.setPixels(pix,0,w,0,0,w,h);return out;
    }

    // Artwork handoff overlay adapted from Halcyon PlayerMorph.kt; fade is enabled only as the art reaches its hero size.
    private final class MorphCoverView extends ImageView {
        private float cornerRadius,fadeProgress;
        private final Paint fadePaint=new Paint(Paint.ANTI_ALIAS_FLAG);
        MorphCoverView(android.content.Context context){super(context);setScaleType(ImageView.ScaleType.CENTER_CROP);setClipToOutline(true);setOutlineProvider(new android.view.ViewOutlineProvider(){@Override public void getOutline(View view,android.graphics.Outline outline){outline.setRoundRect(0,0,view.getWidth(),view.getHeight(),cornerRadius);}});}
        void setCornerRadius(float radius){cornerRadius=radius;if(Build.VERSION.SDK_INT>=21)invalidateOutline();}
        void setFadeProgress(float progress){fadeProgress=Math.max(0f,Math.min(1f,progress));invalidate();}
        @Override protected void onDraw(Canvas canvas){
            int w=getWidth(),h=getHeight();if(w<=0||h<=0){super.onDraw(canvas);return;}
            if(fadeProgress<0.72f){super.onDraw(canvas);return;}
            int save=canvas.saveLayer(0,0,w,h,null);super.onDraw(canvas);
            fadePaint.setShader(new LinearGradient(0,h*.68f,0,h,0xFFFFFFFF,0x00FFFFFF,Shader.TileMode.CLAMP));
            fadePaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
            canvas.drawRect(0,0,w,h,fadePaint);fadePaint.setXfermode(null);fadePaint.setShader(null);
            canvas.restoreToCount(save);
        }
    }

    private TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.WHITE);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private GradientDrawable shape(int color,int radius,int stroke,int width){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(radius);if(width>0)d.setStroke(width,stroke);return d;}
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private void filter(String q){if(adapter==null)return;String s=q==null?"":q.trim().toLowerCase(Locale.ROOT);List<Track> out=new ArrayList<Track>();for(Track t:tracks){String v=(t.title+" "+t.artist+" "+t.album).toLowerCase(Locale.ROOT);if(v.contains(s))out.add(t);}adapter.setTracks(out);if(status!=null)status.setText(out.size()+" 首曲目  /  本地文件");}
    private void requestAccess(){if(Build.VERSION.SDK_INT>=30&&!Environment.isExternalStorageManager())status.setText("可选择音乐文件夹，或按需授予文件访问权限");String permission=Manifest.permission.READ_EXTERNAL_STORAGE;if(Build.VERSION.SDK_INT>=23&&checkSelfPermission(permission)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{permission},REQ_STORAGE);else scan();}
    private void requestAllFilesAccess(){if(Build.VERSION.SDK_INT<30){requestAccess();return;}if(Environment.isExternalStorageManager()){Toast.makeText(this,"已获得所有文件访问权限",Toast.LENGTH_SHORT).show();return;}try{Intent i=new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);i.setData(Uri.parse("package:"+getPackageName()));startActivityForResult(i,REQ_ALL_FILES);}catch(Exception e){try{startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));}catch(Exception ignored){}}}
    private void chooseMusicFolder(){if(Build.VERSION.SDK_INT<21){Toast.makeText(this,"文件夹选择需要 Android 5.0 或更高版本",Toast.LENGTH_LONG).show();return;}Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION|Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);try{startActivityForResult(i,REQ_FOLDER);}catch(Exception e){Toast.makeText(this,"系统不支持文件夹选择",Toast.LENGTH_SHORT).show();}}
    private String baseName(String n){if(n==null)return "";int d=n.lastIndexOf('.');return (d>0?n.substring(0,d):n).toLowerCase(Locale.ROOT);}
    private void scanSelectedFolder(final Uri tree){scan();}
    private void scanAllSelectedFolders(final List<Uri> folders){status.setText("正在扫描 "+folders.size()+" 个音乐目录…");new AsyncTask<Void,Void,List<Track>>(){protected List<Track> doInBackground(Void...v){List<Track> out=new ArrayList<Track>();folderLyrics.clear();audioFileNames.clear();for(Uri tree:folders){try{scanTree(tree,DocumentsContract.getTreeDocumentId(tree),out,0);}catch(Exception ignored){}}Set<String> seen=new HashSet<String>();List<Track> unique=new ArrayList<Track>();for(Track t:out)if(seen.add(t.uri))unique.add(t);Collections.sort(unique,(x,y)->x.title.compareToIgnoreCase(y.title));return unique;}protected void onPostExecute(List<Track> out){tracks.clear();tracks.addAll(out);filter(search.getText().toString());status.setText("已索引 "+folders.size()+" 个目录 / "+tracks.size()+" 首曲目");}}.execute();}
    private void scanTree(Uri tree,String parentId,List<Track> out,int depth){if(depth>12)return;Cursor c=null;try{Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,parentId);c=getContentResolver().query(children,new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE},null,null,null);if(c==null)return;while(c.moveToNext()){String doc=c.getString(0),name=c.getString(1),mime=c.getString(2);Uri child=DocumentsContract.buildDocumentUriUsingTree(tree,doc);if(DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)){scanTree(tree,doc,out,depth+1);continue;}String lower=name==null?"":name.toLowerCase(Locale.ROOT);if(lower.endsWith(".lrc")){folderLyrics.put(baseName(name),child);continue;}if(!(mime!=null&&mime.startsWith("audio/"))&&!lower.matches(".*\\.(mp3|flac|wav|m4a|aac|ogg|opus|ape|aiff|wma)$"))continue;MediaMetadataRetriever mmr=new MediaMetadataRetriever();try{mmr.setDataSource(this,child);String title=mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE),artist=mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST),album=mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM),dur=mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);out.add(new Track(child.toString().hashCode(),title,artist,album,dur==null?0:Long.parseLong(dur),child.toString(),name));audioFileNames.put(child.toString(),baseName(name));}catch(Exception ignored){}finally{try{mmr.release();}catch(Exception ignored){}}}}catch(Exception ignored){}finally{if(c!=null)c.close();}}
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==REQ_STORAGE){if(g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)scan();else status.setText("未获得音乐读取权限，请在系统设置中允许访问音频文件");}}
    private void scan(){if(!selectedTrees.isEmpty()){scanAllSelectedFolders(new ArrayList<Uri>(selectedTrees));return;}status.setText("正在扫描本地音频…");new AsyncTask<Void,Void,List<Track>>(){protected List<Track> doInBackground(Void...v){List<Track> out=new ArrayList<Track>();Cursor c=null;try{Uri u=MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;String[] cols={MediaStore.Audio.Media._ID,MediaStore.Audio.Media.TITLE,MediaStore.Audio.Media.ARTIST,MediaStore.Audio.Media.ALBUM,MediaStore.Audio.Media.DURATION,MediaStore.Audio.Media.DISPLAY_NAME};c=getContentResolver().query(u,cols,MediaStore.Audio.Media.IS_MUSIC+" != 0",null,MediaStore.Audio.Media.TITLE+" COLLATE NOCASE ASC");if(c!=null)while(c.moveToNext()){long id=c.getLong(c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID));String fileName=c.getString(c.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME));String itemUri=ContentUris.withAppendedId(u,id).toString();out.add(new Track(id,c.getString(c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)),c.getString(c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)),c.getString(c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)),c.getLong(c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)),itemUri,fileName));}}catch(Exception ignored){}finally{if(c!=null)c.close();}return out;}protected void onPostExecute(List<Track> out){tracks.clear();tracks.addAll(out);filter(search.getText().toString());status.setText("曲库已索引  /  "+tracks.size()+" 首曲目");}}.execute();}
    private String lyricPreferenceKey(Track track){return "manual_lrc_"+Integer.toHexString(track.uri.hashCode());}
    private void importLyrics(Uri uri){
        try{
            String source=LyricReader.read(this,uri);
            String name=uri.getLastPathSegment();
            String lower=name==null?"":name.toLowerCase(Locale.ROOT);
            List<LrcLine> parsed=lower.endsWith(".json")?JsonLyricParser.parse(source):LrcParser.parse(source);
            if(parsed.isEmpty()){
                String message="未识别到有效歌词：请确认文件含有时间戳和歌词文本";
                if(expandedLyricHint!=null)expandedLyricHint.setText(message);
                Toast.makeText(this,message,Toast.LENGTH_LONG).show();
                return;
            }
            if(index>=0&&index<playbackQueue.size()){
                getPreferences(0).edit().putString(lyricPreferenceKey(playbackQueue.get(index)),source).apply();
            }
            lyrics.clear();lyrics.addAll(parsed);currentLyric=-1;
            if(expandedLyricHint!=null)expandedLyricHint.setText("歌词已载入 · "+lyrics.size()+" 行");
            refreshExpandedLyrics();
            Toast.makeText(this,"歌词导入成功 · "+lyrics.size()+" 行",Toast.LENGTH_SHORT).show();
        }catch(Exception e){
            String message="歌词读取失败："+(e.getMessage()==null?"文件编码或权限错误":e.getMessage());
            if(expandedLyricHint!=null)expandedLyricHint.setText(message);
            Toast.makeText(this,message,Toast.LENGTH_LONG).show();
        }
    }
    private void chooseLrc(){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"text/plain","application/json","application/octet-stream","text/*"});
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try{startActivityForResult(i,REQ_LRC);}catch(Exception e){Toast.makeText(this,"当前系统不支持文件选择器",Toast.LENGTH_SHORT).show();}
    }
    @Override protected void onActivityResult(int r,int result,Intent data){super.onActivityResult(r,result,data);if(r==REQ_ALL_FILES){if(Build.VERSION.SDK_INT>=30&&Environment.isExternalStorageManager())scan();else status.setText("尚未授予所有文件访问权限");return;}if(r==REQ_FOLDER&&result==RESULT_OK&&data!=null&&data.getData()!=null){Uri tree=data.getData();try{getContentResolver().takePersistableUriPermission(tree,data.getFlags()&(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION));}catch(Exception ignored){}boolean exists=false;for(Uri old:selectedTrees)if(old.equals(tree))exists=true;if(!exists)selectedTrees.add(tree);saveMusicFolders();scan();return;}if((r==REQ_LRC||r==REQ_BACKGROUND)&&result==RESULT_OK&&data!=null&&data.getData()!=null){Uri u=data.getData();try{getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}if(r==REQ_LRC){importLyrics(u);return;}if(r==REQ_BACKGROUND){try{Bitmap source=decodeBackgroundUri(u,2400,3600);if(source!=null)showCropEditor(source);else Toast.makeText(this,"图片格式无法读取，请换一张图片",Toast.LENGTH_SHORT).show();}catch(Exception e){Toast.makeText(this,"图片读取失败，请检查文件是否可访问",Toast.LENGTH_SHORT).show();}return;}try{lyrics.clear();lyrics.addAll(LrcParser.parse(LyricReader.read(this,u)));if(expandedLyricHint!=null)expandedLyricHint.setText(lyrics.isEmpty()?"没有识别到有效的时间标签":"歌词已载入 · "+lyrics.size()+" 行");currentLyric=-1;refreshExpandedLyrics();}catch(Exception e){if(expandedLyricHint!=null)expandedLyricHint.setText("歌词读取失败");}}}

    /**
     * MediaStore 扫描模式下查找音频文件同目录的 .lrc。
     * SAF 扫描仍优先使用 scanTree 收集到的授权文档 URI。
     */
    private Uri findMediaStoreSidecar(Track track){
        if(track==null||track.uri==null)return null;
        Cursor audio=null, files=null;
        try{
            Uri audioUri=Uri.parse(track.uri);
            List<String> audioProjection=new ArrayList<String>();
            audioProjection.add(MediaStore.MediaColumns.DISPLAY_NAME);
            if(Build.VERSION.SDK_INT>=29)audioProjection.add(MediaStore.MediaColumns.RELATIVE_PATH);
            else audioProjection.add(MediaStore.MediaColumns.DATA);
            String[] audioCols=audioProjection.toArray(new String[0]);
            String displayName=null,relativePath=null,dataPath=null;
            try{
                audio=getContentResolver().query(audioUri,audioCols,null,null,null);
                if(audio!=null&&audio.moveToFirst()){
                    int n=audio.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME);
                    int r=audio.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH);
                    int d=audio.getColumnIndex(MediaStore.MediaColumns.DATA);
                    if(n>=0)displayName=audio.getString(n);
                    if(r>=0)relativePath=audio.getString(r);
                    if(d>=0)dataPath=audio.getString(d);
                }
            }finally{if(audio!=null){audio.close();audio=null;}}
            if(displayName==null){
                String segment=audioUri.getLastPathSegment();
                if(segment!=null)displayName=segment;
            }
            String base=baseName(displayName);
            if(base.isEmpty())return null;
            String lrcName=base+".lrc";
            Uri filesUri=MediaStore.Files.getContentUri("external");
            List<String> fileProjection=new ArrayList<String>();
            fileProjection.add(MediaStore.Files.FileColumns._ID);
            fileProjection.add(MediaStore.MediaColumns.DISPLAY_NAME);
            if(Build.VERSION.SDK_INT>=29)fileProjection.add(MediaStore.MediaColumns.RELATIVE_PATH);
            else fileProjection.add(MediaStore.MediaColumns.DATA);
            String[] projection=fileProjection.toArray(new String[0]);
            String selection=MediaStore.MediaColumns.DISPLAY_NAME+"=?";
            String[] args={lrcName};
            files=getContentResolver().query(filesUri,projection,selection,args,null);
            if(files!=null){
                int idCol=files.getColumnIndex(MediaStore.Files.FileColumns._ID);
                int nameCol=files.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME);
                int relCol=files.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH);
                int dataCol=files.getColumnIndex(MediaStore.MediaColumns.DATA);
                while(files.moveToNext()){
                    String candidate= nameCol>=0?files.getString(nameCol):null;
                    if(candidate==null||!lrcName.equalsIgnoreCase(candidate))continue;
                    boolean sameDirectory=false;
                    if(relativePath!=null&&relCol>=0){
                        String candidateRel=files.getString(relCol);
                        sameDirectory=candidateRel!=null&&relativePath.replace('\\','/').equalsIgnoreCase(candidateRel.replace('\\','/'));
                    }else if(dataPath!=null&&dataCol>=0){
                        String candidatePath=files.getString(dataCol);
                        if(candidatePath!=null){
                            int a=dataPath.lastIndexOf('/'),b=candidatePath.lastIndexOf('/');
                            sameDirectory=a>=0&&b>=0&&dataPath.substring(0,a).equalsIgnoreCase(candidatePath.substring(0,b));
                        }
                    }
                    if(sameDirectory&&idCol>=0){
                        return ContentUris.withAppendedId(filesUri,files.getLong(idCol));
                    }
                }
            }
        }catch(RuntimeException ignored){
        }finally{
            if(audio!=null)audio.close();
            if(files!=null)files.close();
        }
        return null;
    }

    private void startLibraryQueue(int p){
        if(p<0||p>=tracks.size())return;
        playbackQueue.setQueue(tracks,p);
        syncPlaybackState();
        playTrack(index);
    }

    private void playTrack(int p){
        if(playbackQueue.isEmpty()||p<0||p>=playbackQueue.size())return;
        if(!playbackQueue.select(p))return;
        release();
        syncPlaybackState();
        lyrics.clear();
        currentLyric=-1;
        Track t=playbackQueue.get(p);
        now.setText(t.title==null?"未知曲目":t.title);
        if(nowArtist!=null)nowArtist.setText((t.artist==null||t.artist.trim().isEmpty()?"未知艺术家":t.artist)+(t.album==null||t.album.trim().isEmpty()?"":"  ·  "+t.album));
        loadCover(t);
        setHiResBadge(false);
        String savedLyrics=getPreferences(0).getString(lyricPreferenceKey(t),null);
        if(savedLyrics!=null){
            lyrics.addAll(LrcParser.parse(savedLyrics));
        }else{
            String fileBase=audioFileNames.get(t.uri);
            Uri sidecar=fileBase==null?null:folderLyrics.get(fileBase);
            if(sidecar==null)sidecar=folderLyrics.get(baseNameFromUri(t.uri));
            if(sidecar==null)sidecar=folderLyrics.get(baseName(t.title));
            if(sidecar!=null)try{lyrics.addAll(LrcParser.parse(LyricReader.read(this,sidecar)));}catch(Exception ignored){}
            if(lyrics.isEmpty()&&selectedTrees.isEmpty()){
                Uri mediaSidecar=findMediaStoreSidecar(t);
                if(mediaSidecar!=null)try{lyrics.addAll(LrcParser.parse(LyricReader.read(this,mediaSidecar)));}catch(Exception ignored){}
            }
        }
        if(expandedLyricHint!=null)expandedLyricHint.setText(lyrics.isEmpty()?"请导入当前歌曲的 .lrc 歌词":"已自动载入同步歌词 · "+lyrics.size()+" 行");
        refreshExpandedLyrics();
        loadAudioInfo(t);

        if(usbExclusiveEnabled){
            if(Build.VERSION.SDK_INT<26||usbDeviceId<0){now.setText("USB 独占设备未就绪，请在设置中重新选择设备");return;}
            final UsbExclusivePlayer[] holder=new UsbExclusivePlayer[1];
            final UsbExclusivePlayer candidate=new UsbExclusivePlayer(this,Uri.parse(t.uri),usbDeviceId,new UsbExclusivePlayer.Listener(){
                public void onReady(long duration,int rate,int ch,int device){handler.post(()->{
                    if(usbPlayer!=holder[0])return;
                    prepared=true;usbLastError="";setPlaybackIcon(play,true);if(expandedPlay!=null)setPlaybackIcon(expandedPlay,true);updateUsbExclusiveWindow();
                    if(expandedDuration!=null)expandedDuration.setText(Track.formatTime((int)duration));
                    now.setText((t.title==null?"未知曲目":t.title)+" · USB 独占 "+rate+"Hz");
                    updateMediaSession(true);
                });}
                public void onPosition(long pos){handler.post(()->{
                    if(usbPlayer!=holder[0])return;
                    time.setText(Track.formatTime((int)pos)+"  /  "+Track.formatTime((int)holder[0].getDuration()));
                    expandedTime.setText(Track.formatTime((int)pos));
                    if(!seeking&&holder[0].getDuration()>0){int v=(int)(pos*1000f/holder[0].getDuration());seek.setProgress(v);expandedSeek.setProgress(v);}
                    int a=-1;for(int i=0;i<lyrics.size();i++){if(lyrics.get(i).timeMs<=pos)a=i;else break;}
                    if(a>=0&&a!=currentLyric)updateLyricHighlight(a,true);
                });}                public void onComplete(){handler.post(()->{
                    if(usbPlayer!=holder[0])return;
                    updateMediaSession(false);int next=playbackQueue.getNextIndex();
                    if(next>=0)playTrack(next);else{prepared=false;usbPlayer=null;setPlaybackIcon(play,false);if(expandedPlay!=null)setPlaybackIcon(expandedPlay,false);updateUsbExclusiveWindow();}
                });}
                public void onError(String message){handler.post(()->{if(usbPlayer!=holder[0])return;now.setText(message);usbLastError=message;release();updateUsbExclusiveWindow();});}
            });
            usbPlayer=candidate;holder[0]=candidate;candidate.start();return;
        }
        try{
            if("opensles".equals(audioOutputMode)){
                startOpenSlTrack(t);
                return;
            }
            if("audiotrack".equals(audioOutputMode)){
                final AudioTrackPlayer[] holder=new AudioTrackPlayer[1];
                final AudioTrackPlayer candidate=new AudioTrackPlayer(this,Uri.parse(t.uri),new AudioTrackPlayer.Listener(){
                    public void onReady(long duration,int rate,int ch,String route){handler.post(()->{
                        if(audioTrackPlayer!=holder[0])return;
                        prepared=true;setPlaybackIcon(play,true);if(expandedPlay!=null)setPlaybackIcon(expandedPlay,true);
                        if(expandedDuration!=null)expandedDuration.setText(Track.formatTime((int)duration));
                        now.setText((t.title==null?"未知曲目":t.title)+" · AudioTrack "+rate+"Hz");
                        time.setText("00:00  /  "+Track.formatTime((int)duration));updateMediaSession(true);
                    });}
                    public void onPosition(long pos){handler.post(()->{
                        if(audioTrackPlayer!=holder[0])return;
                        time.setText(Track.formatTime((int)pos)+"  /  "+Track.formatTime((int)holder[0].getDuration()));
                        expandedTime.setText(Track.formatTime((int)pos));
                        if(!seeking&&holder[0].getDuration()>0){int v=(int)(pos*1000f/holder[0].getDuration());seek.setProgress(v);expandedSeek.setProgress(v);}
                        int a=-1;for(int i=0;i<lyrics.size();i++){if(lyrics.get(i).timeMs<=pos)a=i;else break;}
                        if(a>=0&&a!=currentLyric)updateLyricHighlight(a,true);
                    });}
                    public void onComplete(){handler.post(()->{
                        if(audioTrackPlayer!=holder[0])return;
                        updateMediaSession(false);int next=playbackQueue.getNextIndex();
                        if(next>=0)playTrack(next);else{prepared=false;audioTrackPlayer=null;setPlaybackIcon(play,false);if(expandedPlay!=null)setPlaybackIcon(expandedPlay,false);}
                    });}
                    public void onError(String message){handler.post(()->{if(audioTrackPlayer!=holder[0])return;now.setText(message);release();});}
                });
                audioTrackPlayer=candidate;holder[0]=candidate;candidate.start();return;
            }
            final MediaPlayer candidate=new MediaPlayer();
            player=candidate;
            candidate.setOnPreparedListener(mp->{
                if(player!=mp)return;
                try{
                    applyPlaybackSpeed(playbackSpeed);
                    mp.start();
                    prepared=true;
                    setPlaybackIcon(play,true);
                    if(expandedPlay!=null)setPlaybackIcon(expandedPlay,true);
                    updateMediaSession(true);
                }catch(RuntimeException e){
                    now.setText("播放启动失败，请尝试其他音频文件");
                    release();
                }
            });
            candidate.setOnCompletionListener(mp->{
                if(player!=mp)return;
                updateMediaSession(false);
                int next=playbackQueue.getNextIndex();
                if(next>=0)playTrack(next);
                else{setPlaybackIcon(play,false);if(expandedPlay!=null)setPlaybackIcon(expandedPlay,false);}
            });
            candidate.setOnErrorListener((mp,w,e)->{
                if(player==mp){
                    now.setText("音频解码或读取失败（"+w+"/"+e+"）");
                    release();
                }
                return true;
            });
            candidate.setDataSource(this,Uri.parse(t.uri));
            try{equalizer=new Equalizer(0,candidate.getAudioSessionId());equalizer.setEnabled(true);restoreEqualizerBands();}catch(Throwable effectError){equalizer=null;}
            candidate.prepareAsync();
        }catch(Exception e){
            now.setText("无法打开音频文件："+(e.getMessage()==null?"文件不可访问或格式不受支持":e.getMessage()));
            release();
            Toast.makeText(this,"播放失败：请确认文件仍可访问，或尝试其他音频格式",Toast.LENGTH_LONG).show();
        }
    }

    private void startOpenSlTrack(Track t){
        final OpenSlPlayer[] holder=new OpenSlPlayer[1];
        final OpenSlPlayer candidate=new OpenSlPlayer(this,Uri.parse(t.uri),new OpenSlPlayer.Listener(){
            public void onReady(long duration,int rate,int ch,String route){handler.post(()->{
                if(openSlPlayer!=holder[0])return;
                prepared=true;setPlaybackIcon(play,true);if(expandedPlay!=null)setPlaybackIcon(expandedPlay,true);
                if(expandedDuration!=null)expandedDuration.setText(Track.formatTime((int)duration));
                now.setText((t.title==null?"未知曲目":t.title)+" · OpenSL ES "+rate+"Hz");
                time.setText("00:00  /  "+Track.formatTime((int)duration));updateMediaSession(true);
            });}
            public void onPosition(long pos){handler.post(()->{
                if(openSlPlayer!=holder[0])return;
                time.setText(Track.formatTime((int)pos)+"  /  "+Track.formatTime((int)holder[0].getDuration()));
                expandedTime.setText(Track.formatTime((int)pos));
                if(!seeking&&holder[0].getDuration()>0){int v=(int)(pos*1000f/holder[0].getDuration());seek.setProgress(v);expandedSeek.setProgress(v);}
                int a=-1;for(int i=0;i<lyrics.size();i++){if(lyrics.get(i).timeMs<=pos)a=i;else break;}
                if(a>=0&&a!=currentLyric)updateLyricHighlight(a,true);
            });}
            public void onComplete(){handler.post(()->{
                if(openSlPlayer!=holder[0])return;
                updateMediaSession(false);int next=playbackQueue.getNextIndex();
                if(next>=0)playTrack(next);else{prepared=false;openSlPlayer=null;setPlaybackIcon(play,false);if(expandedPlay!=null)setPlaybackIcon(expandedPlay,false);}
            });}
            public void onError(String message){handler.post(()->{if(openSlPlayer!=holder[0])return;now.setText(message);release();});}
        });
        openSlPlayer=candidate;holder[0]=candidate;candidate.start();
    }
    private void loadAudioInfo(final Track track){
        if(expandedFormat!=null)expandedFormat.setText("读取音频信息…");
        setHiResBadge(false);
        new AsyncTask<Void,Void,AudioInfo>(){
            protected AudioInfo doInBackground(Void...v){
                MediaExtractor extractor=null;
                try{
                    extractor=new MediaExtractor();
                    extractor.setDataSource(MainActivity.this,Uri.parse(track.uri),null);
                    for(int i=0;i<extractor.getTrackCount();i++){
                        MediaFormat f=extractor.getTrackFormat(i);
                        String mime=f.containsKey(MediaFormat.KEY_MIME)?f.getString(MediaFormat.KEY_MIME):"";
                        if(mime!=null&&mime.startsWith("audio/")){
                            int rate=f.containsKey(MediaFormat.KEY_SAMPLE_RATE)?f.getInteger(MediaFormat.KEY_SAMPLE_RATE):0;
                            int channels=f.containsKey(MediaFormat.KEY_CHANNEL_COUNT)?f.getInteger(MediaFormat.KEY_CHANNEL_COUNT):0;
                            int bits=0;
                            if(f.containsKey("bits-per-sample"))bits=f.getInteger("bits-per-sample");
                            else if(f.containsKey("bits-per-coded-sample"))bits=f.getInteger("bits-per-coded-sample");
                            else if(f.containsKey("pcm-encoding")){
                                int encoding=f.getInteger("pcm-encoding");
                                if(encoding==21)bits=24;else if(encoding==22||encoding==4)bits=32;else if(encoding==2)bits=16;
                            }
                            String ext="音频";
                            try{String path=Uri.parse(track.uri).getLastPathSegment();if(path!=null){int dot=path.lastIndexOf('.');if(dot>=0)ext=path.substring(dot+1).toUpperCase(Locale.ROOT);}}catch(Exception ignored){}
                            String display=ext+" / "+(rate>0?(rate/1000f)+"kHz":"—kHz")+" / "+(bits>0?bits:"—")+"bits / "+(channels>0?channels:"—")+"ch";
                            // Conservative badge rule: require a reported rate above 48 kHz
                            // or a reported bit depth above 16-bit. Unknown metadata stays unbadged.
                            return new AudioInfo(display,rate>48000||bits>16);
                        }
                    }
                }catch(Throwable ignored){}finally{if(extractor!=null)try{extractor.release();}catch(Throwable ignored){}}
                return new AudioInfo("音频信息不可用",false);
            }
            protected void onPostExecute(AudioInfo info){
                if(index>=0&&index<playbackQueue.size()&&track.uri.equals(playbackQueue.get(index).uri)){
                    if(expandedFormat!=null)expandedFormat.setText(info.display);
                    setHiResBadge(info.hiRes);
                }
            }
        }.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
    }
    private TextView createHiResBadge(boolean large){
        TextView badge=label("Hi-Res",large?10:7,0xFFFFD36A,true);
        badge.setGravity(Gravity.CENTER);
        badge.setPadding(dp(large?9:4),dp(large?5:2),dp(large?9:4),dp(large?5:2));
        badge.setBackground(shape(0xE6171A1F,dp(large?10:5),0xFFFFD36A,1));
        badge.setVisibility(currentTrackHiRes?View.VISIBLE:View.GONE);
        return badge;
    }
    private void setHiResBadge(boolean visible){
        currentTrackHiRes=visible;
        int state=visible?View.VISIBLE:View.GONE;
        if(miniHiResBadge!=null)miniHiResBadge.setVisibility(state);
        if(expandedHiResBadge!=null)expandedHiResBadge.setVisibility(state);
    }
    private String baseNameFromUri(String value){try{return baseName(Uri.parse(value).getLastPathSegment());}catch(Exception e){return "";}}
    private int extractArtworkColor(Bitmap bitmap){
        if(bitmap==null||bitmap.isRecycled())return defaultAccent;
        int w=bitmap.getWidth(),h=bitmap.getHeight();
        int stepX=Math.max(1,w/36),stepY=Math.max(1,h/36);
        long bestScore=-1;int best=defaultAccent;
        float[] hsv=new float[3];
        int[] bins=new int[12*5*5];long[] scores=new long[bins.length];
        for(int y=0;y<h;y+=stepY)for(int x=0;x<w;x+=stepX){
            int color=bitmap.getPixel(x,y);
            Color.colorToHSV(color,hsv);
            if(hsv[1]<0.20f||hsv[2]<0.18f||hsv[2]>0.96f)continue;
            int hi=Math.min(11,(int)(hsv[0]/30f));
            int si=Math.min(4,(int)(hsv[1]*5));
            int vi=Math.min(4,(int)(hsv[2]*5));
            int bin=(hi*5+si)*5+vi;
            long score=(long)(hsv[1]*1000f)*(long)(1000f-Math.abs(hsv[2]-0.58f)*1300f);
            scores[bin]+=Math.max(1,score);
            bins[bin]++;
        }
        for(int i=0;i<scores.length;i++)if(scores[i]>bestScore){bestScore=scores[i];}
        if(bestScore<=0)return defaultAccent;
        int selected=0;for(int i=0;i<scores.length;i++)if(scores[i]==bestScore){selected=i;break;}
        int hue=(selected/25)*30+15;
        int sat=((selected/5)%5)*20+50;
        int val=(selected%5)*20+50;
        hsv[0]=hue;hsv[1]=Math.min(0.88f,sat/100f);hsv[2]=Math.min(0.92f,val/100f);
        return 0xFF000000|(Color.HSVToColor(hsv)&0x00FFFFFF);
    }
    private int transformArtworkColor(int color,int style){
        float[] hsv=new float[3];Color.colorToHSV(color,hsv);
        switch(style){
            case 1: hsv[1]=Math.min(1f,hsv[1]*1.28f);hsv[2]=Math.min(1f,hsv[2]*1.04f);break;
            case 2: hsv[1]*=0.62f;hsv[2]=Math.min(1f,hsv[2]*1.06f);break;
            case 3: hsv[1]*=0.78f;hsv[2]=Math.min(1f,hsv[2]*1.24f);break;
            case 4: hsv[0]=(hsv[0]+345f)%360f;hsv[1]=Math.min(1f,hsv[1]*1.06f);break;
            case 5: hsv[0]=(hsv[0]+15f)%360f;hsv[1]=Math.min(1f,hsv[1]*1.06f);break;
            default: break;
        }
        return Color.HSVToColor(hsv);
    }
    private int blendColor(int base,int tint,float amount){
        return Color.rgb((int)(Color.red(base)*(1-amount)+Color.red(tint)*amount),
            (int)(Color.green(base)*(1-amount)+Color.green(tint)*amount),
            (int)(Color.blue(base)*(1-amount)+Color.blue(tint)*amount));
    }
    private void applyArtworkPalette(Bitmap bitmap){
        // Artwork supplies the accent for playback content in every color profile;
        // the selected profile still controls the page background and surfaces.
        boolean skinEnabled=getPreferences(0).getBoolean("artwork_skin",true);
        int skinStyle=getPreferences(0).getInt("artwork_skin_style",0);
        int whiteMix=getPreferences(0).getInt("artwork_skin_white",18);
        int extracted=skinEnabled?transformArtworkColor(extractArtworkColor(bitmap),skinStyle):defaultAccent;
        rawArtworkAccent=skinEnabled?extractArtworkColor(bitmap):defaultAccent;
        extracted=skinEnabled?transformArtworkColor(rawArtworkAccent,skinStyle):defaultAccent;
        ACCENT=skinEnabled?blendColor(extracted,Color.WHITE,whiteMix/100f):defaultAccent;
        PANEL=blendColor(isDarkTheme()?0xFF1A1E23:0xFFE5E9ED,ACCENT,isDarkTheme()?0.12f:0.08f);
        PANEL2=blendColor(isDarkTheme()?0xFF252B32:0xFFD8DEE4,ACCENT,isDarkTheme()?0.20f:0.12f);
        // Keep typography neutral and naturally white; artwork color is reserved for icon accents.
        final int titleInk=isDarkTheme()?0xFFFFFFFF:0xFF171B20;
        final int secondaryInk=isDarkTheme()?0xFFD5D9DE:0xFF454D56;
        if(root!=null)root.setBackgroundColor(BG);
        if(play!=null){play.setBackgroundColor(Color.TRANSPARENT);play.setTextColor(Color.WHITE);}
        if(expandedPlay!=null){expandedPlay.setBackgroundColor(Color.TRANSPARENT);expandedPlay.setTextColor(Color.WHITE);}
        if(now!=null)now.setTextColor(titleInk);
        if(nowArtist!=null)nowArtist.setTextColor(secondaryInk);
        if(expandedTitle!=null)expandedTitle.setTextColor(titleInk);
        if(expandedArtist!=null)expandedArtist.setTextColor(secondaryInk);
        if(expandedLyricHint!=null)expandedLyricHint.setTextColor(secondaryInk);
        if(cover!=null)cover.setBackground(shape(PANEL2,dp(11),0,0));
        if(expandedCover!=null)expandedCover.setBackgroundColor(Color.TRANSPARENT);
        // Keep the playback timeline neutral-white like the reference UI; artwork accent is reserved for labels and metadata.
        stylePlaybackSeekBar(seek);
        stylePlaybackSeekBar(expandedSeek);
        if(expandedPage!=null)applyAccentToPlayerTree(expandedPage);
    }
    private int contrastColor(int color){return Color.WHITE;}
    private void applyAccentToPlayerTree(View view){
        if(view instanceof TextView){
            TextView text=(TextView)view;
            CharSequence value=text.getText();
            if(value!=null){
                String s=value.toString().trim();
                boolean hasLetter=false,hasSymbol=false;
                for(int i=0;i<s.length();i++){
                    char ch=s.charAt(i);
                    if(Character.isLetter(ch))hasLetter=true;
                    else if(!Character.isWhitespace(ch)&&!Character.isDigit(ch))hasSymbol=true;
                }
                // Tint icon-only controls, leaving explanatory labels readable.
                if(!hasLetter&&hasSymbol&&s.length()<=5)text.setTextColor(Color.WHITE);
            }
        }else if(view instanceof android.view.ViewGroup){
            android.view.ViewGroup group=(android.view.ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++)applyAccentToPlayerTree(group.getChildAt(i));
        }    }
    private void loadCover(final Track t){
        if(cover==null)return;
        cover.setImageDrawable(null);
        if(expandedCover!=null)expandedCover.setImageDrawable(null);
        new AsyncTask<Void,Void,Bitmap>(){
            protected Bitmap doInBackground(Void...v){
                MediaMetadataRetriever retriever=null;
                try{
                    retriever=new MediaMetadataRetriever();
                    retriever.setDataSource(MainActivity.this,Uri.parse(t.uri));
                    byte[] data=retriever.getEmbeddedPicture();
                    if(data==null||data.length==0)return null;
                    BitmapFactory.Options bounds=new BitmapFactory.Options();
                    bounds.inJustDecodeBounds=true;
                    BitmapFactory.decodeByteArray(data,0,data.length,bounds);
                    if(bounds.outWidth<=0||bounds.outHeight<=0)return null;
                    // Decode album artwork at display resolution instead of the old
                    // 640px thumbnail cap. The immersive player renders edge-to-edge,
                    // so a small RGB_565 bitmap becomes visibly soft when enlarged.
                    android.util.DisplayMetrics metrics=getResources().getDisplayMetrics();
                    int target=Math.min(2560,Math.max(1440,Math.max(metrics.widthPixels,metrics.heightPixels)*2));
                    int sample=1;
                    while(bounds.outWidth/sample>target||bounds.outHeight/sample>target)sample*=2;
                    BitmapFactory.Options opts=new BitmapFactory.Options();
                    opts.inSampleSize=sample;
                    opts.inPreferredConfig=Bitmap.Config.ARGB_8888;
                    opts.inScaled=false;
                    return BitmapFactory.decodeByteArray(data,0,data.length,opts);
                }catch(Throwable ignored){return null;}
                finally{if(retriever!=null)try{retriever.release();}catch(Throwable ignored){}}
            }
            protected void onPostExecute(Bitmap bmp){
                if(index<0||index>=playbackQueue.size()||!t.uri.equals(playbackQueue.get(index).uri))return;
                if(bmp==null){
                    if(expandedBackground!=null){expandedBackground.setImageDrawable(null);expandedBackground.setBackgroundColor(BG);}
                    return;
                }
                applyArtworkPalette(bmp);
                if(cover!=null)cover.setImageBitmap(bmp);
                if(expandedCover!=null)expandedCover.setImageBitmap(bmp);
                // Artwork decoding is asynchronous. If the player morph started
                // before the bitmap arrived, refresh its snapshot now instead of
                // leaving the rounded transition layer as an empty tinted panel.
                if(gestureMorph!=null){
                    gestureMorph.setImageBitmap(bmp);
                    gestureMorph.invalidate();
                }
                // The track artwork updates the cover and palette only. The lyric/player
                // backdrop remains the user's independent background layer.
            }
        }.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
    }

    private void initializeMediaSession(){
        if(Build.VERSION.SDK_INT<21)return;
        try{
            if(Build.VERSION.SDK_INT>=26){
                NotificationManager manager=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
                if(manager.getNotificationChannel(MEDIA_CHANNEL_ID)==null){
                    NotificationChannel channel=new NotificationChannel(MEDIA_CHANNEL_ID,"音乐播放",NotificationManager.IMPORTANCE_LOW);
                    channel.setDescription("AURORA 正在播放的音乐控制");
                    channel.setShowBadge(false);
                    manager.createNotificationChannel(channel);
                }
            }
            mediaSession=new MediaSession(this,"AURORA Hi-Fi");
            android.content.IntentFilter filter=new android.content.IntentFilter();
            filter.addAction(ACTION_MEDIA_PREVIOUS);filter.addAction(ACTION_MEDIA_TOGGLE);filter.addAction(ACTION_MEDIA_NEXT);
            mediaActionReceiver=new android.content.BroadcastReceiver(){
                @Override public void onReceive(android.content.Context context,Intent intent){
                    String action=intent.getAction();
                    if(ACTION_MEDIA_PREVIOUS.equals(action))previousTrack();
                    else if(ACTION_MEDIA_NEXT.equals(action))nextTrack();
                    else if(ACTION_MEDIA_TOGGLE.equals(action))toggle();
                }
            };
            if(Build.VERSION.SDK_INT>=33)registerReceiver(mediaActionReceiver,filter,android.content.Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(mediaActionReceiver,filter);
            mediaSession.setCallback(new MediaSession.Callback(){
                @Override public void onPlay(){if(player==null&&usbPlayer==null&&audioTrackPlayer==null){if(!playbackQueue.isEmpty())playTrack(index>=0?index:0);}else if(prepared&&!(usbPlayer!=null?usbPlayer.isPlaying():player.isPlaying()))toggle();}
                @Override public void onPause(){if(prepared&&(audioTrackPlayer!=null?audioTrackPlayer.isPlaying():(usbPlayer!=null?usbPlayer.isPlaying():(player!=null&&player.isPlaying()))))toggle();}
                @Override public void onSkipToNext(){nextTrack();}
                @Override public void onSkipToPrevious(){previousTrack();}
                @Override public void onSeekTo(long position){if(prepared&&openSlPlayer!=null){openSlPlayer.seekTo(Math.max(0,Math.min(openSlPlayer.getDuration(),position)));updateMediaSession(openSlPlayer.isPlaying());}else if(prepared&&audioTrackPlayer!=null){audioTrackPlayer.seekTo(Math.max(0,Math.min(audioTrackPlayer.getDuration(),position)));updateMediaSession(audioTrackPlayer.isPlaying());}else if(prepared&&usbPlayer!=null){usbPlayer.seekTo(Math.max(0,Math.min(usbPlayer.getDuration(),position)));updateMediaSession(usbPlayer.isPlaying());}else if(prepared&&player!=null){player.seekTo((int)Math.max(0,Math.min(player.getDuration(),position)));updateMediaSession(player.isPlaying());}}
            });
            mediaSession.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS|MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
        }catch(Throwable ignored){mediaSession=null;}
    }
    private PendingIntent mediaActionIntent(String action,int requestCode){
        Intent intent=new Intent(action).setPackage(getPackageName());
        return PendingIntent.getBroadcast(this,requestCode,intent,PendingIntent.FLAG_UPDATE_CURRENT|
            (Build.VERSION.SDK_INT>=23?PendingIntent.FLAG_IMMUTABLE:0));
    }
    private Bitmap mediaArtwork(){
        try{
            if(cover==null||cover.getDrawable()==null)return null;
            android.graphics.drawable.Drawable drawable=cover.getDrawable();
            if(drawable instanceof BitmapDrawable){
                Bitmap bitmap=((BitmapDrawable)drawable).getBitmap();
                if(bitmap!=null&&!bitmap.isRecycled())return bitmap;
            }
            int w=Math.max(1,drawable.getIntrinsicWidth()),h=Math.max(1,drawable.getIntrinsicHeight());
            w=Math.min(512,w);h=Math.min(512,h);
            Bitmap bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
            Canvas canvas=new Canvas(bitmap);drawable.setBounds(0,0,w,h);drawable.draw(canvas);
            return bitmap;
        }catch(Throwable ignored){return null;}
    }
    private void updateMediaSession(boolean playing){
        if(mediaSession==null||Build.VERSION.SDK_INT<21)return;
        long nowMs=SystemClock.elapsedRealtime();
        try{
            Track track=playbackQueue.getCurrentTrack();
            if(track==null)return;
            boolean trackChanged=!track.uri.equals(lastMediaMetadataUri);
            if(nowMs-lastMediaNotificationUpdate<900L&&!trackChanged){
                long p=prepared?(openSlPlayer!=null?openSlPlayer.getPosition():(audioTrackPlayer!=null?audioTrackPlayer.getPosition():(usbPlayer!=null?usbPlayer.getPosition():(player!=null?player.getCurrentPosition():0L)))):0L;
                mediaSession.setPlaybackState(new PlaybackState.Builder()
                    .setActions(PlaybackState.ACTION_PLAY|PlaybackState.ACTION_PAUSE|PlaybackState.ACTION_PLAY_PAUSE|PlaybackState.ACTION_SKIP_TO_NEXT|PlaybackState.ACTION_SKIP_TO_PREVIOUS|PlaybackState.ACTION_SEEK_TO)
                    .setState(playing?PlaybackState.STATE_PLAYING:(prepared?PlaybackState.STATE_PAUSED:PlaybackState.STATE_BUFFERING),p,playing?playbackSpeed:0f,nowMs).build());
                return;
            }
            lastMediaNotificationUpdate=nowMs;
            MediaMetadata.Builder metadata=new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE,track.title==null?"未知曲目":track.title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST,track.artist==null?"未知艺术家":track.artist)
                .putString(MediaMetadata.METADATA_KEY_ALBUM,track.album==null?"":track.album);
            if(prepared&&(player!=null||usbPlayer!=null||audioTrackPlayer!=null||openSlPlayer!=null))metadata.putLong(MediaMetadata.METADATA_KEY_DURATION,openSlPlayer!=null?(int)openSlPlayer.getDuration():(audioTrackPlayer!=null?(int)audioTrackPlayer.getDuration():(usbPlayer!=null?usbPlayer.getDuration():player.getDuration())));
            Bitmap art=mediaArtwork();if(art!=null)metadata.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART,art);
            mediaSession.setMetadata(metadata.build());
            lastMediaMetadataUri=track.uri;
            long actions=PlaybackState.ACTION_PLAY|PlaybackState.ACTION_PAUSE|PlaybackState.ACTION_PLAY_PAUSE|
                PlaybackState.ACTION_SKIP_TO_NEXT|PlaybackState.ACTION_SKIP_TO_PREVIOUS|PlaybackState.ACTION_SEEK_TO;
            int state=playing?PlaybackState.STATE_PLAYING:(prepared?PlaybackState.STATE_PAUSED:PlaybackState.STATE_BUFFERING);
            long position=prepared?(openSlPlayer!=null?openSlPlayer.getPosition():(audioTrackPlayer!=null?audioTrackPlayer.getPosition():(usbPlayer!=null?usbPlayer.getPosition():(player!=null?player.getCurrentPosition():0L)))):0L;
            float speed=playing?playbackSpeed:0f;
            mediaSession.setPlaybackState(new PlaybackState.Builder().setActions(actions)
                .setState(state,position,speed,SystemClock.elapsedRealtime()).build());
            mediaSession.setActive(true);
            Notification.Builder builder=Build.VERSION.SDK_INT>=26
                ?new Notification.Builder(this,MEDIA_CHANNEL_ID):new Notification.Builder(this);
            builder.setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle(track.title==null?"未知曲目":track.title)
                .setContentText(track.artist==null?"未知艺术家":track.artist)
                .setCategory(Notification.CATEGORY_TRANSPORT).setVisibility(Notification.VISIBILITY_PUBLIC)
                .setShowWhen(false).setOngoing(playing)
                .setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=23?PendingIntent.FLAG_IMMUTABLE:0)))
                .addAction(new Notification.Action.Builder(android.R.drawable.ic_media_previous,"上一首",mediaActionIntent(ACTION_MEDIA_PREVIOUS,1)).build())
                .addAction(new Notification.Action.Builder(playing?android.R.drawable.ic_media_pause:android.R.drawable.ic_media_play,playing?"暂停":"播放",mediaActionIntent(ACTION_MEDIA_TOGGLE,2)).build())
                .addAction(new Notification.Action.Builder(android.R.drawable.ic_media_next,"下一首",mediaActionIntent(ACTION_MEDIA_NEXT,3)).build());
            if(Build.VERSION.SDK_INT>=21)builder.setStyle(new Notification.MediaStyle()
                .setMediaSession(mediaSession.getSessionToken()).setShowActionsInCompactView(0,1,2));
            if(art!=null)builder.setLargeIcon(art);
            Notification notification=builder.build();
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).notify(MEDIA_NOTIFICATION_ID,notification);
        }catch(Throwable ignored){}
    }
    private void clearMediaSession(){
        try{
            if(mediaActionReceiver!=null){unregisterReceiver(mediaActionReceiver);mediaActionReceiver=null;}
            if(mediaSession!=null){mediaSession.setActive(false);mediaSession.release();mediaSession=null;}
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).cancel(MEDIA_NOTIFICATION_ID);
        }catch(Throwable ignored){}
    }

    private void toggle(){if(openSlPlayer!=null){if(!prepared)return;if(openSlPlayer.isPlaying()){openSlPlayer.pause();setPlaybackIcon(play,false);setPlaybackIcon(expandedPlay,false);}else{openSlPlayer.resume();setPlaybackIcon(play,true);setPlaybackIcon(expandedPlay,true);}updateMediaSession(openSlPlayer.isPlaying());return;}if(audioTrackPlayer!=null){if(!prepared)return;if(audioTrackPlayer.isPlaying()){audioTrackPlayer.pause();setPlaybackIcon(play,false);setPlaybackIcon(expandedPlay,false);}else{audioTrackPlayer.resume();setPlaybackIcon(play,true);setPlaybackIcon(expandedPlay,true);}updateMediaSession(audioTrackPlayer.isPlaying());return;}if(usbPlayer!=null){if(!prepared)return;if(usbPlayer.isPlaying()){usbPlayer.pause();setPlaybackIcon(play,false);setPlaybackIcon(expandedPlay,false);}else{usbPlayer.resume();setPlaybackIcon(play,true);setPlaybackIcon(expandedPlay,true);}updateMediaSession(usbPlayer.isPlaying());updateUsbExclusiveWindow();return;}if(player==null){if(!playbackQueue.isEmpty())playTrack(index>=0?index:0);return;}if(!prepared)return;if(player.isPlaying()){player.pause();setPlaybackIcon(play,false);setPlaybackIcon(expandedPlay,false);}else{player.start();setPlaybackIcon(play,true);setPlaybackIcon(expandedPlay,true);}updateMediaSession(player.isPlaying());}
    private void previousTrack(){int previous=playbackQueue.getPreviousIndex();if(previous>=0)playTrack(previous);}
    private void nextTrack(){int next=playbackQueue.getNextIndex();if(next>=0)playTrack(next);}
    private void startTicker(){ticker=new Runnable(){public void run(){if(prepared&&(player!=null||usbPlayer!=null||audioTrackPlayer!=null||openSlPlayer!=null))try{int d=openSlPlayer!=null?(int)openSlPlayer.getDuration():(audioTrackPlayer!=null?(int)audioTrackPlayer.getDuration():(usbPlayer!=null?(int)usbPlayer.getDuration():player.getDuration())),p=openSlPlayer!=null?(int)openSlPlayer.getPosition():(audioTrackPlayer!=null?(int)audioTrackPlayer.getPosition():(usbPlayer!=null?(int)usbPlayer.getPosition():player.getCurrentPosition()));if(d>0){String stamp=Track.formatTime(p)+"  /  "+Track.formatTime(d);time.setText(stamp);expandedTime.setText(Track.formatTime(p));if(expandedDuration!=null)expandedDuration.setText(Track.formatTime(d));if(!seeking){int progress=(int)(p*1000f/d);seek.setProgress(progress);expandedSeek.setProgress(progress);}int a=-1;for(int i=0;i<lyrics.size();i++){if(lyrics.get(i).timeMs<=p)a=i;else break;}if(a>=0){if(expandedLyricHint!=null)expandedLyricHint.setText(lyrics.get(a).text);if(a!=currentLyric)updateLyricHighlight(a,true);}if(mediaSession!=null&&mediaSession.isActive())updateMediaSession(openSlPlayer!=null?openSlPlayer.isPlaying():(audioTrackPlayer!=null?audioTrackPlayer.isPlaying():(usbPlayer!=null?usbPlayer.isPlaying():player.isPlaying())));}}catch(Exception ignored){}handler.postDelayed(this,250);}};handler.post(ticker);}
    private void release(){
        prepared=false;
        if(openSlPlayer!=null){OpenSlPlayer old=openSlPlayer;openSlPlayer=null;old.stop();}
        if(audioTrackPlayer!=null){AudioTrackPlayer old=audioTrackPlayer;audioTrackPlayer=null;old.stop();}
        if(usbPlayer!=null){UsbExclusivePlayer old=usbPlayer;usbPlayer=null;old.stop();}updateUsbExclusiveWindow();
        if(speedAnimator!=null){speedAnimator.cancel();speedAnimator=null;}
        for(android.animation.ValueAnimator animator:eqBandAnimators.values())if(animator!=null)animator.cancel();
        eqBandAnimators.clear();
        if(equalizer!=null){try{equalizer.setEnabled(false);equalizer.release();}catch(Throwable ignored){}equalizer=null;}
        if(player!=null){try{player.reset();player.release();}catch(Exception ignored){}player=null;}
        setPlaybackIcon(play,false);setPlaybackIcon(expandedPlay,false);
    }
    @Override protected void onDestroy(){
        handler.removeCallbacks(ticker);
        closeUsbExclusiveWindow();
        release();
        clearMediaSession();
        glassBackdropContinuous=false;
        glassBackdropScheduled=false;
        android.view.Choreographer.getInstance().removeFrameCallback(glassFrameCallback);
        if(glassSnapshot!=null&&!glassSnapshot.isRecycled())glassSnapshot.recycle();
        if(glassBlurSnapshot!=null&&!glassBlurSnapshot.isRecycled())glassBlurSnapshot.recycle();
        glassSnapshot=null;glassBlurSnapshot=null;glassDrawables.clear();
        if(morphVelocityTracker!=null){morphVelocityTracker.recycle();morphVelocityTracker=null;}
        super.onDestroy();
    }
}