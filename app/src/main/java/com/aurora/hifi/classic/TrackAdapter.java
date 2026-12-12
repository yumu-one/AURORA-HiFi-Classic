package com.aurora.hifi.classic;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

public class TrackAdapter extends BaseAdapter {
    private final Context context;
    private final List<Track> tracks=new ArrayList<Track>();
    public TrackAdapter(Context c,List<Track> t){context=c;setTracks(t);}
    public void setTracks(List<Track> items){tracks.clear();tracks.addAll(items);notifyDataSetChanged();}
    public int getCount(){return tracks.size();}
    public Object getItem(int p){return tracks.get(p);}
    public Track getItemTrack(int p){return tracks.get(p);}
    public long getItemId(int p){return tracks.get(p).id;}
    public View getView(int p,View v,ViewGroup parent){
        Track t=tracks.get(p);
        LinearLayout row=new LinearLayout(context);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(7),dp(12),dp(7),dp(12));
        TextView number=new TextView(context);number.setText(String.format("%02d",p+1));number.setTextColor(0xFF78828D);number.setTextSize(11);number.setGravity(Gravity.CENTER);
        GradientDrawable tile=new GradientDrawable();tile.setColor(0xFF20262D);tile.setCornerRadius(dp(9));number.setBackground(tile);row.addView(number,new LinearLayout.LayoutParams(dp(38),dp(38)));
        LinearLayout meta=new LinearLayout(context);meta.setOrientation(LinearLayout.VERTICAL);meta.setPadding(dp(13),0,dp(8),0);
        TextView title=new TextView(context);title.setText(t.title);title.setTextColor(0xFFE8EBEF);title.setTextSize(14);title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);title.setSingleLine(true);title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        TextView sub=new TextView(context);sub.setText((t.artist==null||t.artist.trim().isEmpty()?"未知艺术家":t.artist)+"  ·  "+(t.album==null?"":t.album));sub.setTextColor(0xFF89939E);sub.setTextSize(10);sub.setSingleLine(true);sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        meta.addView(title);meta.addView(sub);row.addView(meta,new LinearLayout.LayoutParams(0,-2,1));
        TextView duration=new TextView(context);duration.setText(Track.formatTime(t.duration));duration.setTextColor(0xFF89939E);duration.setTextSize(11);row.addView(duration);
        return row;
    }
    private int dp(float v){return (int)(v*context.getResources().getDisplayMetrics().density+0.5f);}
}
