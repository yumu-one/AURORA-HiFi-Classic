package com.aurora.hifi.classic;

import android.annotation.TargetApi;
import android.graphics.Canvas;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.RecordingCanvas;
import android.graphics.Shader;
import android.view.View;

/**
 * API-31-only renderer for the shared live glass backdrop.
 * Kept in its own class so Android 7 can load MainActivity without resolving
 * RenderNode / RenderEffect framework classes that do not exist on API 24/25.
 */
@TargetApi(31)
final class Api31GlassBackdrop {
    private Api31GlassBackdrop() {}

    static Object capture(View root, Object existing, int width, int height) {
        RenderNode node = existing instanceof RenderNode
            ? (RenderNode) existing : new RenderNode("MORWEN-Live-Backdrop");
        node.setPosition(0, 0, width, height);
        RecordingCanvas recording = node.beginRecording(width, height);
        root.draw(recording);
        node.endRecording();
        return node;
    }

    static Object updateBlurredNode(Object shared, Object existing, int width, int height, float radius) {
        if (!(shared instanceof RenderNode)) return null;
        RenderNode blurred = existing instanceof RenderNode
            ? (RenderNode) existing : new RenderNode("MORWEN-Glass-Blur");
        blurred.setPosition(0, 0, width, height);
        RecordingCanvas recording = blurred.beginRecording(width, height);
        recording.drawRenderNode((RenderNode) shared);
        blurred.endRecording();
        blurred.setRenderEffect(RenderEffect.createBlurEffect(
            Math.max(1f, radius), Math.max(1f, radius), Shader.TileMode.CLAMP));
        return blurred;
    }

    static void draw(Canvas canvas, Object node, int offsetX, int offsetY) {
        if (!(node instanceof RenderNode)) return;
        int save = canvas.save();
        canvas.translate(-offsetX, -offsetY);
        canvas.drawRenderNode((RenderNode) node);
        canvas.restoreToCount(save);
    }
}
