package dev.dozyfj.pulsemessenger;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Поднимает сервер на телефоне после обновления приложения и после перезагрузки, если он был включён. */
public final class HostRestartReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent == null ? null : intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action) && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            return;
        }
        if (PhoneHost.wanted(context)) {
            PhoneHost.get(context).start();
        }
        ChatWatchService.startIfWanted(context); // уведомления о сообщениях — сразу после перезагрузки и обновления
    }
}
