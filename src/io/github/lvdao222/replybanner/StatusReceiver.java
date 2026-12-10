package io.github.lvdao222.replybanner;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public final class StatusReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !StatusContract.ACTION_STATUS.equals(intent.getAction())) {
            return;
        }

        SharedPreferences prefs = context.getSharedPreferences(
                StatusContract.PREFS, Context.MODE_PRIVATE);
        boolean carSeen = prefs.getBoolean(StatusContract.KEY_CAR_SEEN, false)
                || intent.getBooleanExtra(StatusContract.EXTRA_CAR_SEEN, false);

        SharedPreferences.Editor editor = prefs.edit()
                .putLong(StatusContract.KEY_LAST_STATUS, System.currentTimeMillis())
                .putString(StatusContract.KEY_PROCESS,
                        intent.getStringExtra(StatusContract.EXTRA_PROCESS))
                .putInt(StatusContract.KEY_HOOKS,
                        intent.getIntExtra(StatusContract.EXTRA_HOOKS, 0))
                .putBoolean(StatusContract.KEY_CAR_SEEN, carSeen)
                .putString(StatusContract.KEY_GATE_CLASS,
                        intent.getStringExtra(StatusContract.EXTRA_GATE_CLASS))
                .putString(StatusContract.KEY_WECHAT_VERSION_NAME,
                        intent.getStringExtra(StatusContract.EXTRA_WECHAT_VERSION_NAME))
                .putLong(StatusContract.KEY_WECHAT_VERSION_CODE,
                        intent.getLongExtra(StatusContract.EXTRA_WECHAT_VERSION_CODE, 0));
        String channel = intent.getStringExtra(StatusContract.EXTRA_CHANNEL);
        if (channel != null && !channel.isEmpty()) {
            editor.putString(StatusContract.KEY_CHANNEL, channel);
        }
        editor.apply();
    }
}
