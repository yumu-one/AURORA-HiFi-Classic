package com.aurora.hifi.classic;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.AsyncTask;
import android.util.LruCache;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/** Album-art-first library rows for the Android 4.4-compatible Classic interface. */
public class TrackAdapter extends BaseAdapter {
    private final Context context;
    private final List<Track> tracks=new ArrayList<Track>();
    private final int titleColor,secondaryColor;
    private final LruCache<String,Bitmap> artworkCache=new LruCache<String,Bitmap>(8*1024*1024){
        @Override protected int sizeOf(String key,Bitmap value){return value.getByteCount();}
    };
    private static class Holder {
        ImageView artwork;
        TextView title,artist,duration;
    }
    public TrackAdapter(Context c,List<Track> t){
        context=c.getApplicationContext();
        android.util.TypedValue value=new android.util.TypedValue();
        context.getTheme().resolveAttribute(android.R.attr.textColorPrimary,value,true);
        titleColor=value.data;
        context.getTheme().resolveAttribute(android.R.attr.textColorSecondary,value,true);
        secondaryColor=value.data;
        setTracks(t);
    }
    public void setTracks(List<Track> items){tracks.clear();tracks.addAll(items);notifyDataSetChanged();}
    public int getCount(){return tracks.size();}
    public Object getItem(int p){return tracks.get(p);}
    public Track getItemTrack(int p){return tracks.get(p);}
    public long getItemId(int p){return tracks.get(p).id;}

    public View getView(int position,View recycled,ViewGroup parent){
        Holder h;
        if(recycled==null){
            LinearLayout row=new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(4),dp(9),dp(6),dp(9));row.setMinimumHeight(dp(78));
            h=new Holder();
            h.artwork=new ImageView(context);h.artwork.setScaleType(ImageView.ScaleType.CENTER_CROP);
            h.artwork.setBackground(placeholder());if(android.os.Build.VERSION.SDK_INT>=21)h.artwork.setClipToOutline(true);
            LinearLayout.LayoutParams art=new LinearLayout.LayoutParams(dp(60),dp(60));
            art.rightMargin=dp(15);row.addView(h.artwork,art);
            LinearLayout meta=new LinearLayout(context);meta.setOrientation(LinearLayout.VERTICAL);
            meta.setGravity(Gravity.CENTER_VERTICAL);
            h.title=new TextView(context);h.title.setTextColor(titleColor);h.title.setTextSize(14);
            h.title.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
            h.title.setSingleLine(true);h.title.setEllipsize(android.text.TextUtils.TruncateAt.END);
            h.artist=new TextView(context);h.artist.setTextColor(secondaryColor);h.artist.setTextSize(11);
            h.artist.setSingleLine(true);h.artist.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams titleLp=new LinearLayout.LayoutParams(-1,-2);
            meta.addView(h.title,titleLp);
            LinearLayout.LayoutParams artistLp=new LinearLayout.LayoutParams(-1,-2);artistLp.topMargin=dp(4);
            meta.addView(h.artist,artistLp);
            row.addView(meta,new LinearLayout.LayoutParams(0,-2,1));
            h.duration=new TextView(context);h.duration.setTextColor(secondaryColor);h.duration.setTextSize(10);
            h.duration.setGravity(Gravity.CENTER);h.duration.setPadding(dp(10),0,dp(2),0);
            row.addView(h.duration,new LinearLayout.LayoutParams(-2,-2));
            if(android.os.Build.VERSION.SDK_INT>=21){
                android.util.TypedValue bg=new android.util.TypedValue();
                context.getTheme().resolveAttribute(android.R.attr.selectableItemBackground,bg,true);
                if(bg.resourceId!=0)row.setBackgroundResource(bg.resourceId);
            }
            row.setTag(h);recycled=row;
        }else h=(Holder)recycled.getTag();

        Track track=tracks.get(position);
        h.title.setText(track.title==null?"未知曲目":track.title);
        h.artist.setText(track.artist==null||track.artist.trim().isEmpty()?"未知艺术家":track.artist);
        h.duration.setText(Track.formatTime(track.duration));
        h.artwork.setTag(track.uri);
        Bitmap cached=artworkCache.get(track.uri);
        if(cached!=null)h.artwork.setImageBitmap(cached);
        else{h.artwork.setImageDrawable(placeholder());loadArtwork(track.uri,h.artwork);}
        return recycled;
    }
    private void loadArtwork(final String uri,final ImageView target){
        new AsyncTask<Void,Void,Bitmap>(){
            protected Bitmap doInBackground(Void...v){
                MediaMetadataRetriever mmr=new MediaMetadataRetriever();
                try{
                    mmr.setDataSource(context,Uri.parse(uri));byte[] data=mmr.getEmbeddedPicture();
                    if(data==null)return null;
                    BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;
                    BitmapFactory.decodeByteArray(data,0,data.length,opts);opts.inSampleSize=1;
                    while(opts.outWidth/opts.inSampleSize>320||opts.outHeight/opts.inSampleSize>320)opts.inSampleSize*=2;
                    opts.inJustDecodeBounds=false;return BitmapFactory.decodeByteArray(data,0,data.length,opts);
                }catch(Exception e){return null;}finally{try{mmr.release();}catch(Exception ignored){}}
            }
            protected void onPostExecute(Bitmap bitmap){
                if(bitmap!=null){artworkCache.put(uri,bitmap);if(uri.equals(target.getTag()))target.setImageBitmap(bitmap);}
            }
        }.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
    }
    private GradientDrawable placeholder(){
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xFF3A424B,0xFF20262D});
        d.setCornerRadius(dp(12));d.setStroke(dp(1),0x553D4853);return d;
    }
    private int dp(float v){return (int)(v*context.getResources().getDisplayMetrics().density+0.5f);}
}