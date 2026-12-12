package com.aurora.hifi.classic;

import java.util.*;
import java.util.regex.*;

public final class LrcParser {
    private static final Pattern TIME=Pattern.compile("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?\\]");
    private static final Pattern META=Pattern.compile("\\[(?:ar|al|ti|au|by|re|ve|length|offset|kana|la|la)\\s*:[^\\]]*\\]",Pattern.CASE_INSENSITIVE);
    private static final Pattern INLINE=Pattern.compile("<\\d{1,3}:\\d{2}(?:[.:]\\d{1,3})?>");
    private LrcParser(){}
    public static List<LrcLine> parse(String source){
        List<LrcLine> out=new ArrayList<LrcLine>();
        if(source==null)return out;
        String normalized=source.replace("\uFEFF","").replace("\r\n","\n").replace('\r','\n');
        for(String raw:normalized.split("\n")){
            Matcher tm=TIME.matcher(raw);
            List<Long> stamps=new ArrayList<Long>();
            int end=0;
            while(tm.find()){
                long min=Long.parseLong(tm.group(1)),sec=Long.parseLong(tm.group(2));
                if(sec>59)continue;
                String fraction=tm.group(3);
                long ms=fraction==null?0:Long.parseLong(fraction)*(fraction.length()==1?100:fraction.length()==2?10:1);
                stamps.add((min*60+sec)*1000+ms);
                end=Math.max(end,tm.end());
            }
            if(stamps.isEmpty())continue;
            String text=raw.substring(end);
            text=META.matcher(text).replaceAll("");
            text=INLINE.matcher(text).replaceAll("");
            text=text.replaceAll("\\s+"," ").trim();
            for(Long stamp:stamps)out.add(new LrcLine(stamp,text));
        }
        Collections.sort(out,new Comparator<LrcLine>(){
            public int compare(LrcLine a,LrcLine b){return Long.compare(a.timeMs,b.timeMs);}
        });
        return out;
    }
}
