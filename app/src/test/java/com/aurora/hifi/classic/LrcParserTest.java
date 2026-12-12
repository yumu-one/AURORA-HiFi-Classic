package com.aurora.hifi.classic;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class LrcParserTest {
    @Test public void appliesPositiveOffset() {
        List<LrcLine> lines=LrcParser.parse("[offset:+250]\n[00:01.00]A");
        assertEquals(1,lines.size());
        assertEquals(1250L,lines.get(0).timeMs);
    }

    @Test public void appliesNegativeOffset() {
        List<LrcLine> lines=LrcParser.parse("[offset:-100]\n[00:01.00]A");
        assertEquals(1,lines.size());
        assertEquals(900L,lines.get(0).timeMs);
    }

    @Test public void combinesSameTimestampTranslations() {
        List<LrcLine> lines=LrcParser.parse("[00:01.20]日本語\n[00:01.20]Nihongo\n[00:01.20]日文");
        assertEquals(1,lines.size());
        assertEquals("日本語\\nNihongo\\n日文",lines.get(0).text);
    }

    @Test public void expandsMultipleTimestampsAndFractionDigits() {
        List<LrcLine> lines=LrcParser.parse("[00:01.5][00:02.25]Hello");
        assertEquals(2,lines.size());
        assertEquals(1500L,lines.get(0).timeMs);
        assertEquals(2250L,lines.get(1).timeMs);
    }
}
