package com.aurora.hifi.classic;

import java.util.*;
import java.util.regex.*;

public final class LrcParser {
    private static final Pattern TIME = Pattern.compile("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?\\]");
    private LrcParser() {}
    public static List<LrcLine> parse(String source) {
        List<LrcLine> out = new ArrayList<LrcLine>();
        if (source == null) return out;
        for (String row : source.replace("\uFEFF", "").split("\\r?\\n")) {
            Matcher m = TIME.matcher(row);
            List<Long> times = new ArrayList<Long>();
            int end = 0;
            while (m.find()) {
                long min = Long.parseLong(m.group(1)), sec = Long.parseLong(m.group(2));
                String f = m.group(3);
                long ms = f == null ? 0 : Long.parseLong(f) * (f.length() == 1 ? 100 : f.length() == 2 ? 10 : 1);
                times.add((min * 60 + sec) * 1000 + ms);
                if (m.start() == end) end = m.end();
            }
            String lyric = row.substring(end).trim();
            for (Long t : times) out.add(new LrcLine(t, lyric));
        }
        Collections.sort(out, new Comparator<LrcLine>() {
            public int compare(LrcLine a, LrcLine b) { return Long.compare(a.timeMs, b.timeMs); }
        });
        return out;
    }
}
