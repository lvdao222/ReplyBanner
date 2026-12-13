package io.github.lvdao222.replybanner;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;

public final class StatusStore {

    private StatusStore() {
    }

    public static void apply(Context context, Bundle extras) {
        if (context == null || extras == null) {
            return;
        }
        SharedPreferences prefs = context.getSharedPreferences(
                StatusContract.PREFS, Context.MODE_PRIVATE);
        boolean carSeen = prefs.getBoolean(StatusContract.KEY_CAR_SEEN, false)
                || extras.getBoolean(StatusContract.EXTRA_CAR_SEEN, false);
        String process = extras.getString(StatusContract.EXTRA_PROCESS);
        String prefix = StatusContract.MAIN_PROCESS.equals(process)
                ? StatusContract.PREFIX_MAIN
                : (StatusContract.PUSH_PROCESS.equals(process)
                        ? StatusContract.PREFIX_PUSH : null);

        SharedPreferences.Editor editor = prefs.edit()
                .putLong(StatusContract.KEY_LAST_STATUS, System.currentTimeMillis())
                .putString(StatusContract.KEY_PROCESS, process)
                .putInt(StatusContract.KEY_HOOKS,
                        extras.getInt(StatusContract.EXTRA_HOOKS, 0))
                .putBoolean(StatusContract.KEY_CAR_SEEN, carSeen)
                .putString(StatusContract.KEY_GATE_CLASS,
                        extras.getString(StatusContract.EXTRA_GATE_CLASS))
                .putString(StatusContract.KEY_WECHAT_VERSION_NAME,
                        extras.getString(StatusContract.EXTRA_WECHAT_VERSION_NAME))
                .putLong(StatusContract.KEY_WECHAT_VERSION_CODE,
                        extras.getLong(StatusContract.EXTRA_WECHAT_VERSION_CODE, 0));
        String channel = extras.getString(StatusContract.EXTRA_CHANNEL);
        if (channel != null && !channel.isEmpty()) {
            editor.putString(StatusContract.KEY_CHANNEL, channel);
        }
        if (prefix != null) {
            String oldChannel = prefs.getString(prefix + StatusContract.SUFFIX_CHANNEL, null);
            boolean oldCar = prefs.getBoolean(prefix + StatusContract.SUFFIX_CAR_SEEN, false);
            editor.putLong(prefix + StatusContract.SUFFIX_LAST_STATUS,
                            System.currentTimeMillis())
                    .putInt(prefix + StatusContract.SUFFIX_HOOKS,
                            extras.getInt(StatusContract.EXTRA_HOOKS, 0))
                    .putString(prefix + StatusContract.SUFFIX_GATE_CLASS,
                            extras.getString(StatusContract.EXTRA_GATE_CLASS))
                    .putBoolean(prefix + StatusContract.SUFFIX_CAR_SEEN, oldCar || carSeen);
            if (channel != null && !channel.isEmpty()) {
                editor.putString(prefix + StatusContract.SUFFIX_CHANNEL, channel);
            } else if (oldChannel != null) {
                editor.putString(prefix + StatusContract.SUFFIX_CHANNEL, oldChannel);
            }
        }
        editor.apply();
    }
}
