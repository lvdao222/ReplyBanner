package io.github.lvdao222.replybanner;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class StatusReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !StatusContract.ACTION_STATUS.equals(intent.getAction())) {
            return;
        }

        StatusStore.apply(context, intent.getExtras());
    }
}
