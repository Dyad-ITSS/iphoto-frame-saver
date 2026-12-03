package io.github.martinwoodward.iphotoframesaver;

import android.os.Handler;
import android.service.dreams.DreamService;

public final class FrameDreamService extends DreamService {
    private SlideshowController slideshow;
    private final Handler handler = new Handler();
    // Ending the dream by itself lets the screen turn off; checked each minute so it stops at night_off.
    private final Runnable nightCheck = new Runnable() {
        @Override public void run() {
            if (NightSchedule.isNight(FrameDreamService.this)) finish();
            else handler.postDelayed(this, 60_000);
        }
    };
    @Override public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setInteractive(false);
        setFullscreen(true);
        setScreenBright(true);
        slideshow = new SlideshowController(this, "dream");
        setContentView(slideshow.view());
    }
    @Override public void onDreamingStarted() {
        super.onDreamingStarted();
        if (slideshow != null) slideshow.start();
        nightCheck.run();
        DreamStateProvider.setDreaming(this, true);
    }
    @Override public void onDreamingStopped() {
        handler.removeCallbacks(nightCheck);
        DreamStateProvider.setDreaming(this, false);
        if (slideshow != null) slideshow.stop();
        super.onDreamingStopped();
    }
    @Override public void onDetachedFromWindow() {
        DreamStateProvider.setDreaming(this, false);
        if (slideshow != null) slideshow.close();
        slideshow = null;
        super.onDetachedFromWindow();
    }
}
