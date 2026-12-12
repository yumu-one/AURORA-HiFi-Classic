package com.aurora.hifi.classic;

import org.junit.Test;
import static org.junit.Assert.*;

import java.util.Arrays;
import java.util.List;

public class PlaybackQueueTest {
    private Track track(String name) {
        return new Track(name.hashCode(), name, "Artist", "Album", 180000,
                "content://music/" + name);
    }

    private PlaybackQueue queue(Track... tracks) {
        PlaybackQueue queue = new PlaybackQueue();
        queue.setQueue(Arrays.asList(tracks), 0);
        return queue;
    }

    @Test public void selectionAndNavigationRespectRepeatMode() {
        PlaybackQueue q = queue(track("A"), track("B"), track("C"));
        assertEquals(1, q.getNextIndex());
        assertEquals(0, q.getPreviousIndex());
        q.select(2);
        assertEquals(-1, q.getNextIndex());
        q.setRepeatMode(PlaybackQueue.REPEAT_ALL);
        assertEquals(0, q.getNextIndex());
        assertEquals(1, q.getPreviousIndex());
        q.setRepeatMode(PlaybackQueue.REPEAT_ONE);
        assertEquals(2, q.getNextIndex());
    }

    @Test public void movingItemsKeepsTheSameCurrentTrackSelected() {
        Track a = track("A"), b = track("B"), c = track("C");
        PlaybackQueue q = queue(a, b, c);
        q.select(1);
        assertTrue(q.move(1, 2));
        assertSame(b, q.getCurrentTrack());
        assertEquals(2, q.getCurrentIndex());
        assertSame(b, q.get(2));
    }

    @Test public void removingItemsKeepsCurrentIndexValid() {
        Track a = track("A"), b = track("B"), c = track("C");
        PlaybackQueue q = queue(a, b, c);
        q.select(1);
        assertTrue(q.removeAt(0));
        assertSame(b, q.getCurrentTrack());
        assertEquals(0, q.getCurrentIndex());
        assertTrue(q.removeCurrent());
        assertSame(c, q.getCurrentTrack());
        assertTrue(q.removeCurrent());
        assertTrue(q.isEmpty());
        assertEquals(-1, q.getCurrentIndex());
        assertNull(q.getCurrentTrack());
    }

    @Test public void shuffleKeepsCurrentTrackAndRestoresOrder() {
        Track a = track("A"), b = track("B"), c = track("C"), d = track("D");
        PlaybackQueue q = queue(a, b, c, d);
        q.select(2);
        q.setShuffleEnabled(true);
        assertTrue(q.isShuffleEnabled());
        assertSame(c, q.getCurrentTrack());
        q.setShuffleEnabled(false);
        assertFalse(q.isShuffleEnabled());
        assertSame(a, q.get(0));
        assertSame(b, q.get(1));
        assertSame(c, q.get(2));
        assertSame(d, q.get(3));
        assertSame(c, q.getCurrentTrack());
    }

    @Test public void manualReorderWhileShuffledIsNotDiscarded() {
        Track a = track("A"), b = track("B"), c = track("C");
        PlaybackQueue q = queue(a, b, c);
        q.setShuffleEnabled(true);
        Track current = q.getCurrentTrack();
        assertTrue(q.move(0, 2));
        assertSame(current, q.getCurrentTrack());
        List<Track> manuallyOrdered = q.getTracks();
        q.setShuffleEnabled(false);
        assertEquals(manuallyOrdered, q.getTracks());
    }

    @Test public void addAllIgnoresNullAndClearResetsQueue() {
        PlaybackQueue q = new PlaybackQueue();
        q.addAll(Arrays.asList(null, track("A"), track("B")));
        assertEquals(2, q.size());
        assertEquals(0, q.getCurrentIndex());
        try {
            q.getTracks().clear();
            fail("Queue snapshot must be immutable");
        } catch (UnsupportedOperationException expected) {
            // Expected.
        }
        q.clear();
        assertTrue(q.isEmpty());
        assertEquals(-1, q.getCurrentIndex());
        assertEquals(-1, q.getNextIndex());
    }
}
