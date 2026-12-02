package com.cyberquest.android;

import android.content.Context;
import android.opengl.GLSurfaceView;
import android.view.MotionEvent;

import com.cyberquest.android.engine.TouchController;

public class GameGLSurfaceView extends GLSurfaceView {
    private final TouchController touchController;
    private final GameRenderer renderer;

    public GameGLSurfaceView(Context context, Runnable onExitRequested) {
        super(context);
        setEGLContextClientVersion(3);
        setEGLConfigChooser(8, 8, 8, 8, 16, 0);
        setPreserveEGLContextOnPause(true);

        this.touchController = new TouchController();
        this.renderer = new GameRenderer(touchController, onExitRequested);
        setRenderer(renderer);
        setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        touchController.onTouchEvent(event);
        return true;
    }

    public void handleBackPressed() {
        queueEvent(renderer::onSystemBackPressed);
    }
}
