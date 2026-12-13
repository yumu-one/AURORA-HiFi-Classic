package com.aurora.hifi.classic;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;
import java.util.*;
import java.util.regex.*;

public final class JsonLyricParser {
    private static final String[] TEXT_KEYS={"text","words","lyric","content","line","value"};
    private static final String[] TIME_KEYS={"timeMs","timestampMs","startTimeMs","time","timestamp","start","startTime","from","begin"};
    private static final Pattern CLOCK=Pattern.compile("^(\\d{1,3}):(\\d{1,2})(?:[.,:](\\d{1,3}))?$");
    private JsonLyricParser(){}

    public static List<LrcLine> parse(String source){
        List<LrcLine> out=new ArrayList<LrcLine>();
        if(source==null||source.trim().isEmpty())return out;
        try{
            Object root=new JSONTokener(source.replace("\uFEFF","").trim()).nextValue();
            walk(root,out,0);
        }catch(Exception ignored){}
        Collections.sort(out,new Comparator<LrcLine>(){public int compare(LrcLine a,LrcLine b){return Long.compare(a.timeMs,b.timeMs);}});
        List<LrcLine> grouped=new ArrayList<LrcLine>();
        for(LrcLine line:out){
            if(!grouped.isEmpty()&&grouped.get(grouped.size()-1).timeMs==line.timeMs){
                LrcLine prev=grouped.remove(grouped.size()-1);
                grouped.add(new LrcLine(line.timeMs,prev.text+"\n"+line.text));
            }else grouped.add(line);
        }
        return grouped;
    }

    private static void walk(Object value,List<LrcLine> out,int depth){
        if(value==null||depth>20)return;
        if(value instanceof JSONArray){
            JSONArray array=(JSONArray)value;
            for(int i=0;i<array.length();i++)walk(array.opt(i),out,depth+1);
            return;
        }
        if(value instanceof JSONObject){
            JSONObject obj=(JSONObject)value;
            String text=firstString(obj,TEXT_KEYS);
            Object time=firstValue(obj,TIME_KEYS);
            if(text!=null&&time!=null){
                long ms=parseTime(time);
                String translation=firstString(obj,new String[]{"translation","translatedText","translationText","trans"});
                String phonetic=firstString(obj,new String[]{"transliteration","romanization","romaji","phonetic","pinyin","kana"});
                StringBuilder stacked=new StringBuilder(text.trim());
                if(translation!=null&&!translation.trim().isEmpty())stacked.append("\\n").append(translation.trim());
                if(phonetic!=null&&!phonetic.trim().isEmpty())stacked.append("\\n").append(phonetic.trim());
                if(ms>=0&&!text.trim().isEmpty())out.add(new LrcLine(ms,stacked.toString()));
            }
            // Common JSON wrappers: lyrics, lines, data, result, content.
            Iterator<String> keys=obj.keys();
            while(keys.hasNext()){
                String key=keys.next();
                Object child=obj.opt(key);
                if(child instanceof JSONObject||child instanceof JSONArray)walk(child,out,depth+1);
                else if(child instanceof String && ("lrc".equalsIgnoreCase(key)||"lyrics".equalsIgnoreCase(key)||"content".equalsIgnoreCase(key))){
                    out.addAll(LrcParser.parse((String)child));
                }
            }
            return;
        }
        if(value instanceof String)out.addAll(LrcParser.parse((String)value));
    }

    private static String firstString(JSONObject obj,String[] keys){
        for(String key:keys){Object v=obj.opt(key);if(v instanceof String&&!((String)v).trim().isEmpty())return (String)v;}
        return null;
    }
    private static Object firstValue(JSONObject obj,String[] keys){
        for(String key:keys){Object v=obj.opt(key);if(v!=null&&v!=JSONObject.NULL)return v;}
        return null;
    }
    private static long parseTime(Object value){
        if(value instanceof Number){
            double n=((Number)value).doubleValue();
            if(n<0)return -1;
            // Explicit *Ms fields are milliseconds; generic timestamps are usually seconds below 1000.
            return Math.round(n>100000? n : n>1000? n : n*1000d);
        }
        String s=String.valueOf(value).trim();
        try{return Math.max(0,Long.parseLong(s));}catch(Exception ignored){}
        try{
            double n=Double.parseDouble(s);
            return n>1000?Math.round(n):Math.round(n*1000d);
        }catch(Exception ignored){}
        Matcher m=CLOCK.matcher(s);
        if(m.matches()){
            long min=Long.parseLong(m.group(1)),sec=Long.parseLong(m.group(2));
            if(sec>59)return -1;
            String fraction=m.group(3);
            long ms=fraction==null?0:Long.parseLong((fraction+"00").substring(0,3));
            return (min*60+sec)*1000+ms;
        }
        return -1;
    }
}
