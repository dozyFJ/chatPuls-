package dev.dozyfj.pulsemessenger;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** После перезагрузки и обновления приложения снова включает фоновые уведомления о сообщениях. */
public final class HostRestartReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent == null ? null : intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action) && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            return;
        }
        ChatWatchService.startIfWanted(context); // уведомления о сообщениях — сразу после перезагрузки и обновления
    }
}
