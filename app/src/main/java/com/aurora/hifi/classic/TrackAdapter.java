package com.aurora.hifi.classic;

import android.content.Context;
import android.graphics.Typeface;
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
        LinearLayout row=new LinearLayout(context);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(2),dp(13),dp(3),dp(13));
        TextView number=new TextView(context);number.setText(String.format("%02d",p+1));number.setTextColor(0xFF727C86);number.setTextSize(10);number.setGravity(Gravity.CENTER);
        row.addView(number,new LinearLayout.LayoutParams(dp(34),-2));
        LinearLayout meta=new LinearLayout(context);meta.setOrientation(LinearLayout.VERTICAL);meta.setPadding(dp(10),0,dp(8),0);
        TextView title=new TextView(context);title.setText(t.title);title.setTextColor(0xFFE8EBEF);title.setTextSize(14);title.setTypeface(Typeface.DEFAULT,Typeface.NORMAL);title.setSingleLine(true);title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        TextView sub=new TextView(context);sub.setText((t.artist==null||t.artist.trim().isEmpty()?"未知艺术家":t.artist)+"  —  "+(t.album==null?"":t.album));sub.setTextColor(0xFF89939E);sub.setTextSize(10);sub.setSingleLine(true);sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        meta.addView(title);meta.addView(sub);row.addView(meta,new LinearLayout.LayoutParams(0,-2,1));
        TextView duration=new TextView(context);duration.setText(Track.formatTime(t.duration));duration.setTextColor(0xFF89939E);duration.setTextSize(10);row.addView(duration);
        View divider=new View(context);divider.setBackgroundColor(0x33252B32);
        LinearLayout wrap=new LinearLayout(context);wrap.setOrientation(1);wrap.addView(row);wrap.addView(divider,new LinearLayout.LayoutParams(-1,dp(1)));
        return wrap;
    }
    private int dp(float v){return (int)(v*context.getResources().getDisplayMetrics().density+0.5f);}
}
