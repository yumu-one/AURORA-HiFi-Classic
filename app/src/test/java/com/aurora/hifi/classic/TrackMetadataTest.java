package com.aurora.hifi.classic;

import org.junit.Test;
import static org.junit.Assert.*;

public class TrackMetadataTest {
    @Test public void emptyAndroidMediaStoreTitleFallsBackToFileName() {
        Track track = new Track(1, "", "<unknown>", "", 120000, "content://media/external/audio/media/1", "夜明け前.flac");
        assertEquals("夜明け前", track.title);
        assertNull(track.artist);
        assertNull(track.album);
    }

    @Test public void unknownMetadataFallsBackToFileNameWithoutExtension() {
        Track track = new Track(1, "<unknown>", "Artist", null, 0, "content://media/1", "folder/Blue Hour.m4a");
        assertEquals("Blue Hour", track.title);
    }

    @Test public void validEmbeddedTitleIsPreserved() {
        Track track = new Track(1, "Embedded Song Title", "Artist", "Album", 0, "content://media/1", "Different Name.mp3");
        assertEquals("Embedded Song Title", track.title);
    }
}
