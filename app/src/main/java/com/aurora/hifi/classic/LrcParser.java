package com.aurora.hifi.classic;

import java.util.*;
import java.util.regex.*;

public final class LrcParser {
    private static final Pattern TIME=Pattern.compile("\\[(\\d{1,3}):(\\d{1,2})(?:[.,:](\\d{1,6}))?\\]");
    private static final Pattern OFFSET=Pattern.compile("\\[offset\\s*:\\s*([+-]?\\d+)\\]",Pattern.CASE_INSENSITIVE);
    private static final Pattern META=Pattern.compile("\\[(?:ar|al|ti|au|by|re|ve|length|kana|la)\\s*:[^\\]]*\\]",Pattern.CASE_INSENSITIVE);
    private static final Pattern INLINE=Pattern.compile("<\\d{1,3}:\\d{1,2}(?:[.,: ]\\d{1,6})?>");
    private LrcParser(){}

    public static List<LrcLine> parse(String source){
        List<LrcLine> parsed=new ArrayList<LrcLine>();
        if(source==null||source.trim().isEmpty())return parsed;
        String normalized=source.replace("\uFEFF","").replace("\r\n","\n").replace('\r','\n');
        long offsetMs=0L;
        Matcher offsetMatcher=OFFSET.matcher(normalized);
        while(offsetMatcher.find()){
            try{offsetMs=Long.parseLong(offsetMatcher.group(1));}catch(NumberFormatException ignored){}
        }
        for(String raw:normalized.split("\n")){
            Matcher tm=TIME.matcher(raw);
            List<Long> stamps=new ArrayList<Long>();
            int end=0;
            while(tm.find()){
                long min,sec;
                try{min=Long.parseLong(tm.group(1));sec=Long.parseLong(tm.group(2));}
                catch(NumberFormatException bad){continue;}
                if(sec>59)continue;
                String fraction=tm.group(3);
                long ms=0L;
                if(fraction!=null){
                    try{
                        String digits=(fraction+"000").substring(0,3);
                        ms=Long.parseLong(digits);
                    }catch(NumberFormatException ignored){}
                }
                stamps.add(Math.max(0L,(min*60L+sec)*1000L+ms+offsetMs));
                end=Math.max(end,tm.end());
            }
            if(stamps.isEmpty())continue;
            String text=raw.substring(end);
            text=META.matcher(text).replaceAll("");
            text=INLINE.matcher(text).replaceAll("");
            text=text.replaceAll("\\s+"," ").trim();
            if(text.isEmpty())continue;
            for(Long stamp:stamps)parsed.add(new LrcLine(stamp,text));
        }
        Collections.sort(parsed,new Comparator<LrcLine>(){
            public int compare(LrcLine a,LrcLine b){return Long.compare(a.timeMs,b.timeMs);}
        });

        // Many Japanese/Chinese LRC files store the original, romaji and translation
        // as separate rows with an identical timestamp. Keep them together as one
        // synchronized lyric block so the player can render them as a stacked group.
        List<LrcLine> grouped=new ArrayList<LrcLine>();
        for(LrcLine line:parsed){
            if(!grouped.isEmpty()&&grouped.get(grouped.size()-1).timeMs==line.timeMs){
                LrcLine previous=grouped.remove(grouped.size()-1);
                String combined=previous.text.contains("\n"+line.text)
                    ?previous.text:previous.text+"\\n"+line.text;
                grouped.add(new LrcLine(line.timeMs,combined));
            }else{
                grouped.add(line);
            }
        }
        return grouped;
    }
}
