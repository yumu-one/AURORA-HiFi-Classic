package com.aurora.hifi.classic;

public class Track {
    public final long id, duration;
    public final String title, artist, album, uri;

    public Track(long id, String title, String artist, String album, long duration, String uri) {
        this(id, title, artist, album, duration, uri, null);
    }

    /**
     * The optional file name is important on older Android releases where MediaStore
     * can return an empty TITLE even though the audio file itself is present.
     */
    public Track(long id, String title, String artist, String album, long duration, String uri, String fileName) {
        this.id=id;
        this.uri=uri;
        this.duration=duration;
        this.title=resolveTitle(title, fileName);
        this.artist=cleanMetadata(artist);
        this.album=cleanMetadata(album);
    }

    private static String resolveTitle(String metadataTitle, String fileName) {
        String value=cleanMetadata(metadataTitle);
        if(value!=null)return value;
        value=cleanMetadata(fileName);
        if(value==null)return "未知曲目";
        value=value.replace('\\','/');
        int slash=value.lastIndexOf('/');
        if(slash>=0&&slash<value.length()-1)value=value.substring(slash+1);
        int query=value.indexOf('?');
        if(query>=0)value=value.substring(0,query);
        int dot=value.lastIndexOf('.');
        if(dot>0)value=value.substring(0,dot);
        value=value.trim();
        return value.isEmpty()?"未知曲目":value;
    }

    private static String cleanMetadata(String value) {
        if(value==null)return null;
        String normalized=value.trim();
        if(normalized.isEmpty()||"<unknown>".equalsIgnoreCase(normalized)||
            "unknown".equalsIgnoreCase(normalized)||"null".equalsIgnoreCase(normalized))return null;
        return normalized;
    }

    public String subtitle() {
        String a = artist == null ? "未知艺术家" : artist;
        return a + "  •  " + formatTime(duration);
    }
    public static String formatTime(long ms) {
        long s=Math.max(0,ms/1000); return String.format("%d:%02d",s/60,s%60);
    }
}
