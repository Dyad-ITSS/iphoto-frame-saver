package io.github.martinwoodward.iphotoframesaver;

import android.app.admin.DeviceAdminReceiver;

/** Device admin with only force-lock, so the night schedule can turn the screen off. */
public final class NightAdmin extends DeviceAdminReceiver {}
