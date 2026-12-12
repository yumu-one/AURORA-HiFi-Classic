package com.aurora.hifi.classic;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;

public class TrackAdapter extends BaseAdapter {
    private final Context context;
    private final List<Track> tracks;
    public TrackAdapter(Context c,List<Track> t){context=c;tracks=t;}
    public int getCount(){return tracks.size();}
    public Object getItem(int p){return tracks.get(p);}
    public long getItemId(int p){return tracks.get(p).id;}
    public View getView(int p,View v,ViewGroup parent){
        LinearLayout row=new LinearLayout(context); row.setOrientation(1); row.setPadding(18,14,18,14); row.setBackgroundColor(Color.rgb(20,23,29));
        TextView title=new TextView(context); title.setText(tracks.get(p).title); title.setTextColor(Color.rgb(238,241,246)); title.setTextSize(16); title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        TextView sub=new TextView(context); sub.setText(tracks.get(p).subtitle()); sub.setTextColor(Color.rgb(145,154,168)); sub.setTextSize(12);
        row.addView(title); row.addView(sub); return row;
    }
}