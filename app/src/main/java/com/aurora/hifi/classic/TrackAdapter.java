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

public class TrackAdapter extends BaseAdapter {
    private final Context context;
    private final List<Track> tracks=new ArrayList<Track>();
    private final int imageSize;
    private final LruCache<String,Bitmap> artworkCache=new LruCache<String,Bitmap>(4*1024*1024){
        @Override protected int sizeOf(String key,Bitmap value){return value.getByteCount();}
    };
    public TrackAdapter(Context c,List<Track> t){context=c.getApplicationContext();imageSize=(int)(48*c.getResources().getDisplayMetrics().density+0.5f);setTracks(t);}
    public void setTracks(List<Track> items){tracks.clear();tracks.addAll(items);notifyDataSetChanged();}
    public int getCount(){return tracks.size();}
    public Object getItem(int p){return tracks.get(p);}
    public Track getItemTrack(int p){return tracks.get(p);}
    public long getItemId(int p){return tracks.get(p).id;}
    public View getView(int p,View recycled,ViewGroup parent){
        Track t=tracks.get(p);
        LinearLayout wrap=new LinearLayout(context);wrap.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row=new LinearLayout(context);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(2),dp(9),dp(3),dp(9));
        ImageView artwork=new ImageView(context);artwork.setScaleType(ImageView.ScaleType.CENTER_CROP);artwork.setTag(t.uri);artwork.setBackground(placeholder());
        Bitmap cached=artworkCache.get(t.uri);
        if(cached!=null)artwork.setImageBitmap(cached);else{artwork.setImageDrawable(placeholder());loadArtwork(t.uri,artwork);}
        row.addView(artwork,new LinearLayout.LayoutParams(dp(48),dp(48)));
        LinearLayout meta=new LinearLayout(context);meta.setOrientation(LinearLayout.VERTICAL);meta.setPadding(dp(12),0,dp(8),0);
        TextView title=new TextView(context);title.setText(t.title);title.setTextColor(0xFFE8EBEF);title.setTextSize(14);title.setTypeface(Typeface.DEFAULT,Typeface.NORMAL);title.setSingleLine(true);title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        TextView sub=new TextView(context);sub.setText((t.artist==null||t.artist.trim().isEmpty()?"未知艺术家":t.artist)+"  —  "+(t.album==null?"":t.album));sub.setTextColor(0xFF89939E);sub.setTextSize(10);sub.setSingleLine(true);sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        meta.addView(title);meta.addView(sub);row.addView(meta,new LinearLayout.LayoutParams(0,-2,1));
        TextView duration=new TextView(context);duration.setText(Track.formatTime(t.duration));duration.setTextColor(0xFF89939E);duration.setTextSize(10);row.addView(duration);
        View divider=new View(context);divider.setBackgroundColor(0x33252B32);
        wrap.addView(row);wrap.addView(divider,new LinearLayout.LayoutParams(-1,dp(1)));
        return wrap;
    }
    private void loadArtwork(final String uri,final ImageView target){
        new AsyncTask<Void,Void,Bitmap>(){
            protected Bitmap doInBackground(Void...v){
                MediaMetadataRetriever mmr=new MediaMetadataRetriever();
                try{mmr.setDataSource(context,Uri.parse(uri));byte[] data=mmr.getEmbeddedPicture();if(data==null)return null;
                    BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(data,0,data.length,opts);
                    opts.inSampleSize=1;while(opts.outWidth/opts.inSampleSize>256||opts.outHeight/opts.inSampleSize>256)opts.inSampleSize*=2;opts.inJustDecodeBounds=false;
                    return BitmapFactory.decodeByteArray(data,0,data.length,opts);
                }catch(Exception e){return null;}finally{try{mmr.release();}catch(Exception ignored){}}
            }
            protected void onPostExecute(Bitmap bitmap){if(bitmap!=null){artworkCache.put(uri,bitmap);if(uri.equals(target.getTag()))target.setImageBitmap(bitmap);}}
        }.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
    }
    private GradientDrawable placeholder(){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xFF303943,0xFF171D24});d.setCornerRadius(dp(4));d.setStroke(dp(1),0x553D4853);return d;}
    private int dp(float v){return (int)(v*context.getResources().getDisplayMetrics().density+0.5f);}
}
