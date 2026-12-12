package com.aurora.hifi.classic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Independent playback queue. The library remains owned by MainActivity;
 * this class owns only the ordered playback snapshot and current position.
 *
 * Repeat modes: REPEAT_OFF, REPEAT_ALL, REPEAT_ONE.
 */
public final class PlaybackQueue {
    public static final int REPEAT_OFF = 0;
    public static final int REPEAT_ALL = 1;
    public static final int REPEAT_ONE = 2;

    private final ArrayList<Track> tracks = new ArrayList<Track>();
    private ArrayList<Track> orderBeforeShuffle;
    private int currentIndex = -1;
    private int repeatMode = REPEAT_OFF;
    private boolean shuffleEnabled;

    public void setQueue(List<Track> source, int startIndex) {
        tracks.clear();
        orderBeforeShuffle = null;
        shuffleEnabled = false;
        if (source != null) {
            for (Track track : source) if (track != null) tracks.add(track);
        }
        currentIndex = tracks.isEmpty() ? -1
                : (startIndex >= 0 && startIndex < tracks.size() ? startIndex : 0);
    }

    /** Immutable snapshot: UI code cannot mutate the queue behind this model. */
    public List<Track> getTracks() {
        return Collections.unmodifiableList(new ArrayList<Track>(tracks));
    }

    public int size() { return tracks.size(); }
    public boolean isEmpty() { return tracks.isEmpty(); }

    public Track get(int position) {
        return position >= 0 && position < tracks.size() ? tracks.get(position) : null;
    }

    public int getCurrentIndex() { return currentIndex; }
    public Track getCurrentTrack() { return get(currentIndex); }

    public boolean select(int position) {
        if (position < 0 || position >= tracks.size()) return false;
        currentIndex = position;
        return true;
    }

    public void add(Track track) {
        if (track == null) return;
        tracks.add(track);
        if (currentIndex < 0) currentIndex = 0;
        if (shuffleEnabled && orderBeforeShuffle != null) orderBeforeShuffle.add(track);
    }

    public boolean removeAt(int position) {
        if (position < 0 || position >= tracks.size()) return false;
        Track removed = tracks.remove(position);
        if (shuffleEnabled && orderBeforeShuffle != null) {
            removeByUri(orderBeforeShuffle, removed);
        }
        if (tracks.isEmpty()) currentIndex = -1;
        else if (position < currentIndex) currentIndex--;
        else if (position == currentIndex) currentIndex = Math.min(position, tracks.size() - 1);
        return true;
    }

    public boolean move(int from, int to) {
        if (from < 0 || from >= tracks.size() || to < 0 || to >= tracks.size()) return false;
        if (from == to) return true;
        Track current = getCurrentTrack();
        Track moved = tracks.remove(from);
        tracks.add(to, moved);
        currentIndex = indexOfUri(tracks, current == null ? null : current.uri);
        if (shuffleEnabled && orderBeforeShuffle != null) {
            int old = indexOfUri(orderBeforeShuffle, moved.uri);
            if (old >= 0) {
                orderBeforeShuffle.remove(old);
                orderBeforeShuffle.add(Math.min(to, orderBeforeShuffle.size()), moved);
            }
        }
        return true;
    }

    public void clear() {
        tracks.clear();
        if (orderBeforeShuffle != null) orderBeforeShuffle.clear();
        orderBeforeShuffle = null;
        currentIndex = -1;
        shuffleEnabled = false;
    }

    public boolean isShuffleEnabled() { return shuffleEnabled; }

    public void toggleShuffle() { setShuffleEnabled(!shuffleEnabled); }

    public void setShuffleEnabled(boolean enabled) {
        if (enabled == shuffleEnabled || tracks.size() < 2) return;
        Track current = getCurrentTrack();
        if (enabled) {
            orderBeforeShuffle = new ArrayList<Track>(tracks);
            Collections.shuffle(tracks);
            shuffleEnabled = true;
        } else {
            if (orderBeforeShuffle != null) {
                tracks.clear();
                tracks.addAll(orderBeforeShuffle);
            }
            orderBeforeShuffle = null;
            shuffleEnabled = false;
        }
        currentIndex = current == null ? (tracks.isEmpty() ? -1 : 0)
                : indexOfUri(tracks, current.uri);
    }

    public int getRepeatMode() { return repeatMode; }

    public void setRepeatMode(int mode) {
        if (mode >= REPEAT_OFF && mode <= REPEAT_ONE) repeatMode = mode;
    }

    public int cycleRepeatMode() {
        repeatMode = (repeatMode + 1) % 3;
        return repeatMode;
    }

    /** Returns -1 when playback should stop at the end of the queue. */
    public int getNextIndex() {
        if (tracks.isEmpty() || currentIndex < 0) return -1;
        if (repeatMode == REPEAT_ONE) return currentIndex;
        if (currentIndex + 1 < tracks.size()) return currentIndex + 1;
        return repeatMode == REPEAT_ALL ? 0 : -1;
    }

    public int getPreviousIndex() {
        if (tracks.isEmpty() || currentIndex < 0) return -1;
        if (currentIndex > 0) return currentIndex - 1;
        return repeatMode == REPEAT_ALL && tracks.size() > 1 ? tracks.size() - 1 : 0;
    }

    private static int indexOfUri(List<Track> list, String uri) {
        if (uri == null) return -1;
        for (int i = 0; i < list.size(); i++) {
            Track item = list.get(i);
            if (item != null && uri.equals(item.uri)) return i;
        }
        return -1;
    }

    private static void removeByUri(List<Track> list, Track target) {
        if (target == null) return;
        int index = indexOfUri(list, target.uri);
        if (index >= 0) list.remove(index);
    }
}
