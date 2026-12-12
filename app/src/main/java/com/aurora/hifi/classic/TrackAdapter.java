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

/** Compact, album-art-led library rows inspired by modern Android music players. */
public class TrackAdapter extends BaseAdapter {
    private final Context context;
    private final List<Track> tracks=new ArrayList<Track>();
    private final LruCache<String,Bitmap> artworkCache=new LruCache<String,Bitmap>(6*1024*1024){
        @Override protected int sizeOf(String key,Bitmap value){return value.getByteCount();}
    };
    public TrackAdapter(Context c,List<Track> t){context=c.getApplicationContext();setTracks(t);}
    public void setTracks(List<Track> items){tracks.clear();tracks.addAll(items);notifyDataSetChanged();}
    public int getCount(){return tracks.size();}
    public Object getItem(int p){return tracks.get(p);}
    public Track getItemTrack(int p){return tracks.get(p);}
    public long getItemId(int p){return tracks.get(p).id;}
    public View getView(int p,View recycled,ViewGroup parent){
        Track t=tracks.get(p);
        LinearLayout row=new LinearLayout(context);row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(3),dp(7),dp(7),dp(7));
        ImageView artwork=new ImageView(context);artwork.setScaleType(ImageView.ScaleType.CENTER_CROP);
        artwork.setTag(t.uri);artwork.setBackground(placeholder());
        Bitmap cached=artworkCache.get(t.uri);
        if(cached!=null)artwork.setImageBitmap(cached);else{artwork.setImageDrawable(placeholder());loadArtwork(t.uri,artwork);}
        LinearLayout.LayoutParams artLp=new LinearLayout.LayoutParams(dp(54),dp(54));
        artLp.rightMargin=dp(13);row.addView(artwork,artLp);
        LinearLayout meta=new LinearLayout(context);meta.setOrientation(LinearLayout.VERTICAL);
        TextView title=new TextView(context);title.setText(t.title==null?"未知曲目":t.title);
        title.setTextColor(0xFFF0F2F4);title.setTextSize(14);title.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        title.setSingleLine(true);title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        TextView artist=new TextView(context);
        artist.setText(t.artist==null||t.artist.trim().isEmpty()?"未知艺术家":t.artist);
        artist.setTextColor(0xFF9AA4AE);artist.setTextSize(11);artist.setSingleLine(true);
        artist.setEllipsize(android.text.TextUtils.TruncateAt.END);
        meta.addView(title);meta.addView(artist);
        row.addView(meta,new LinearLayout.LayoutParams(0,-2,1));
        TextView duration=new TextView(context);duration.setText(Track.formatTime(t.duration));
        duration.setTextColor(0xFF89939E);duration.setTextSize(10);
        duration.setGravity(Gravity.CENTER);duration.setPadding(dp(8),0,dp(3),0);
        row.addView(duration,new LinearLayout.LayoutParams(-2,-2));
        if(android.os.Build.VERSION.SDK_INT>=21){
            android.util.TypedValue value=new android.util.TypedValue();
            context.getTheme().resolveAttribute(android.R.attr.selectableItemBackground,value,true);
            if(value.resourceId!=0)row.setBackgroundResource(value.resourceId);
        }
        return row;
    }
    private void loadArtwork(final String uri,final ImageView target){
        new AsyncTask<Void,Void,Bitmap>(){
            protected Bitmap doInBackground(Void...v){
                MediaMetadataRetriever mmr=new MediaMetadataRetriever();
                try{mmr.setDataSource(context,Uri.parse(uri));byte[] data=mmr.getEmbeddedPicture();if(data==null)return null;
                    BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(data,0,data.length,opts);
                    opts.inSampleSize=1;while(opts.outWidth/opts.inSampleSize>256||opts.outHeight/opts.inSampleSize>256)opts.inSampleSize*=2;
                    opts.inJustDecodeBounds=false;return BitmapFactory.decodeByteArray(data,0,data.length,opts);
                }catch(Exception e){return null;}finally{try{mmr.release();}catch(Exception ignored){}}
            }
            protected void onPostExecute(Bitmap bitmap){if(bitmap!=null){artworkCache.put(uri,bitmap);if(uri.equals(target.getTag()))target.setImageBitmap(bitmap);}}
        }.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
    }
    private GradientDrawable placeholder(){
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xFF343D47,0xFF1A2027});
        d.setCornerRadius(dp(7));d.setStroke(dp(1),0x553D4853);return d;
    }
    private int dp(float v){return (int)(v*context.getResources().getDisplayMetrics().density+0.5f);}
}
