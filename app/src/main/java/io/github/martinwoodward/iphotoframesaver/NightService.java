package io.github.martinwoodward.iphotoframesaver;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

/**
 * Keeps the CPU awake while the screen is off overnight. Some frame Wi-Fi drivers (AIC8800 on RK3326)
 * stop answering the network after deep sleep, which would cut off remote management.
 */
public final class NightService extends Service {
    private PowerManager.WakeLock lock;

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (manager != null) manager.createNotificationChannel(
                    new NotificationChannel("night", "Night schedule", NotificationManager.IMPORTANCE_MIN));
            builder = new Notification.Builder(this, "night");
        } else {
            builder = new Notification.Builder(this);
        }
        startForeground(2, builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("Screen off for the night").setOngoing(true).build());
        if (lock == null) {
            lock = ((PowerManager) getSystemService(POWER_SERVICE))
                    .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "frame:night");
            lock.acquire();
        }
        return START_STICKY;
    }

    @Override public void onDestroy() {
        if (lock != null && lock.isHeld()) lock.release();
        lock = null;
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
