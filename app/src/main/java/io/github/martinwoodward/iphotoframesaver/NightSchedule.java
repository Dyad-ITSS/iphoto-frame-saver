package io.github.martinwoodward.iphotoframesaver;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.PowerManager;
import io.github.martinwoodward.iphotoframesaver.core.PlaybackPolicy;
import java.util.Calendar;

/**
 * Screen off between night_off and night_on (prefs, "HH:MM"; blank disables), slideshow on at night_on.
 * No device admin: at night the slideshow steps aside to Home and FrameDreamService finishes itself,
 * so the normal screen timeout turns the screen off.
 */
public final class NightSchedule extends BroadcastReceiver {
    private static final String ACTION = "io.github.martinwoodward.iphotoframesaver.NIGHT";

    @Override public void onReceive(Context context, Intent intent) {
        apply(context, true, ACTION.equals(intent.getAction()));
    }

    /** act: turn the screen off if it is night now. alarm: this is a scheduled change, so wake at the on time. */
    static boolean isNight(Context context) {
        int[] window = window(context);
        Calendar cal = Calendar.getInstance();
        return PlaybackPolicy.night(cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE), window[0], window[1]);
    }

    private static int[] window(Context context) {
        SharedPreferences prefs = FrameApp.repo(context).settings.prefs;
        return new int[] {PlaybackPolicy.minutes(prefs.getString("night_off", "22:00")),
                PlaybackPolicy.minutes(prefs.getString("night_on", "06:30"))};
    }

    static void apply(Context context, boolean act, boolean alarm) {
        int[] window = window(context);
        int off = window[0], on = window[1];
        if (off < 0 || on < 0 || off == on) return;
        Calendar cal = Calendar.getInstance();
        int now = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
        boolean night = PlaybackPolicy.night(now, off, on);
        Intent service = new Intent(context, NightService.class);
        if (!night) context.stopService(service);
        else if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(service);
        else context.startService(service);
        if (act && night) sleep(context);
        if (alarm && !night && ((now - on) % 1440 + 1440) % 1440 < 10) wake(context);
        int wait = PlaybackPolicy.untilChange(now, off, on);
        if (night) wait = Math.min(wait, 30); // turn it off again if someone woke it at night
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        cal.add(Calendar.MINUTE, wait);
        PendingIntent pending = PendingIntent.getBroadcast(context, 0,
                new Intent(context, NightSchedule.class).setAction(ACTION),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        try {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pending);
        } catch (SecurityException e) {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pending);
        }
    }

    private static void sleep(Context context) {
        PowerManager power = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        // Leave the slideshow (it keeps the screen on); the screensaver then refuses to run, so the screen times out.
        if (power.isInteractive()) context.startActivity(new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    @SuppressWarnings("deprecation")
    private static void wake(Context context) {
        PowerManager power = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        power.newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "frame:morning").acquire(10_000);
        context.startActivity(new Intent(context, SlideshowActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }
}
