package com.aurora.hifi.classic;

public class Track {
    public final long id, duration;
    public final String title, artist, album, uri;
    public Track(long id, String title, String artist, String album, long duration, String uri) {
        this.id=id; this.title=title; this.artist=artist; this.album=album; this.duration=duration; this.uri=uri;
    }
    public String subtitle() {
        String a = artist == null || artist.trim().isEmpty() || "<unknown>".equals(artist) ? "未知艺术家" : artist;
        return a + "  •  " + formatTime(duration);
    }
    public static String formatTime(long ms) {
        long s=Math.max(0,ms/1000); return String.format("%d:%02d",s/60,s%60);
    }
}
