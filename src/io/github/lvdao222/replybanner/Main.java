package io.github.lvdao222.replybanner;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.app.AndroidAppHelper;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.drawable.Icon;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.service.notification.StatusBarNotification;

import java.util.Arrays;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class Main implements IXposedHookLoadPackage {

    private static final String TAG = "ReplyBanner";
    private static final String WECHAT = "com.tencent.mm";
    private static final String WECHAT_APPLICATION = "com.tencent.mm.app.Application";
    private static final String CAR_EXTENDER = "android.car.EXTENSIONS";
    private static final String CAR_BUNDLE = "car_conversation";
    private static final String REMOTE_INPUT = "remote_input";
    private static final String ON_REPLY = "on_reply";
    private static final String REPLY_RECEIVER =
            "com.tencent.mm.plugin.auto.service.MMAutoMessageReplyReceiver";
    private static final String NOTIFICATION_FACTORY =
            "com.tencent.mm.booter.notification.e0";
    private static final String REPLY_TEXT_KEY = "key_voice_reply_text";
    private static final String USERNAME_KEY = "key_username";
    private static final boolean DEBUG = false;

    private static XC_LoadPackage.LoadPackageParam sLpparam;
    private static int sHooks;
    private static boolean sCarReported;
    private static boolean sStatusScheduled;
    private static boolean sStatusSent;
    private static boolean sClassLoaderChecked;
    private static boolean sActionLogged;
    private static String sGateClass = "-";

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!WECHAT.equals(lpparam.packageName)) {
            return;
        }

        log("loaded in " + lpparam.processName);
        sLpparam = lpparam;
        int gates = hookCarGates(lpparam, lpparam.classLoader);
        boolean notify = hookNotify();
        boolean factory = hookNotificationFactory(lpparam, lpparam.classLoader);
        boolean receiver = hookReplyReceiver(lpparam, lpparam.classLoader);
        sHooks = gates + (notify ? 1 : 0) + (factory ? 1 : 0) + (receiver ? 1 : 0);
        hookApplicationCreate(lpparam);
        scheduleStatus();
        XposedBridge.log(TAG + ": loaded " + lpparam.processName
                + " user=" + (android.os.Process.myUid() / 100000)
                + " gate=" + sGateClass + " hooks=" + sHooks);
    }

    /**
     * WeChat 8.0.80 only builds its AUTO reply payload when all three car-mode
     * checks pass. They live in the obfuscated auto plugin class bu1.a.
     */
    private static int hookCarGates(
            XC_LoadPackage.LoadPackageParam lpparam, ClassLoader classLoader) {
        for (String className : new String[]{"bu1.a", "ys1.a"}) {
            int hooked = hookGateClass(lpparam, className, classLoader);
            if (hooked == 3) {
                sGateClass = className;
                return hooked;
            }
        }
        return 0;
    }

    private static int hookGateClass(
            XC_LoadPackage.LoadPackageParam lpparam,
            String className,
            ClassLoader classLoader) {
        int hooked = 0;
        for (String method : new String[]{"b", "c", "d"}) {
            try {
                XposedHelpers.findAndHookMethod(
                        className,
                        classLoader,
                        method,
                        new XC_MethodReplacement() {
                            @Override
                            protected Object replaceHookedMethod(MethodHookParam param) {
                                return Boolean.TRUE;
                            }
                        });
                hooked++;
                log("hooked " + className + "." + method);
            } catch (Throwable t) {
                log("failed to hook " + className + "." + method + ": " + t);
            }
        }
        return hooked;
    }

    private static boolean hookNotify() {
        try {
            XposedBridge.hookAllMethods(NotificationManager.class, "notify", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    for (Object arg : param.args) {
                        if (arg instanceof Notification) {
                            decorate((Notification) arg, "notify");
                        }
                    }
                }
            });
            log("hooked NotificationManager.notify");
            return true;
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": notify hook failed: " + t);
            return false;
        }
    }

    /**
     * Some vendor ROMs proxy or replace NotificationManager.notify. Decorate the
     * notification as soon as WeChat's own factory returns it, so the RemoteInput
     * action is present even if the framework hook is skipped.
     */
    private static boolean hookNotificationFactory(
            XC_LoadPackage.LoadPackageParam lpparam, ClassLoader classLoader) {
        try {
            Class<?> factory = Class.forName(
                    NOTIFICATION_FACTORY, false, classLoader);
            XposedBridge.hookAllMethods(factory, "b", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Object result = param.getResult();
                    if (result instanceof Notification) {
                        decorate((Notification) result, "factory");
                    }
                }
            });
            log("hooked notification factory");
            return true;
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": notification factory hook failed: " + t);
            return false;
        }
    }

    /**
     * WeChat's AUTO receiver sends the message but never updates the posted
     * notification. SystemUI therefore keeps the RemoteInput in its "sending"
     * state forever. Re-posting the same notification after the send clears the
     * spinner and keeps the reply action available for the next message.
     */
    private static boolean hookReplyReceiver(
            XC_LoadPackage.LoadPackageParam lpparam, ClassLoader classLoader) {
        try {
            XposedHelpers.findAndHookMethod(
                    REPLY_RECEIVER,
                    classLoader,
                    "onReceive",
                    Context.class,
                    Intent.class,
                    new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            refreshNotification((Context) param.args[0], (Intent) param.args[1]);
                        }
                    });
            log("hooked reply receiver");
            return true;
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": reply receiver hook failed: " + t);
            return false;
        }
    }

    private static void hookApplicationCreate(XC_LoadPackage.LoadPackageParam lpparam) {
        String process = lpparam.processName;
        if (!WECHAT.equals(process) && !(WECHAT + ":push").equals(process)) {
            return;
        }
        try {
            XposedHelpers.findAndHookMethod(
                    WECHAT_APPLICATION,
                    lpparam.classLoader,
                    "attachBaseContext",
                    Context.class,
                    new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            Application application = (Application) param.thisObject;
                            sendStatusOnce(application);
                        }
                    });
            log("hooked WeChat Application.attachBaseContext");
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": WeChat Application.attachBaseContext hook failed: " + t);
        }
    }

    private static void scheduleStatus() {
        if (sStatusScheduled) {
            return;
        }
        sStatusScheduled = true;
        Handler handler = new Handler(Looper.getMainLooper());
        for (int attempt = 1; attempt <= 5; attempt++) {
            final int delay = attempt * 1000;
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (!sStatusSent) {
                        sendStatusOnce(AndroidAppHelper.currentApplication());
                    }
                    hookApplicationClassLoader();
                }
            }, delay);
        }
    }

    private static void hookApplicationClassLoader() {
        if (sClassLoaderChecked) {
            return;
        }
        String process = sLpparam.processName;
        if (!WECHAT.equals(process) && !(WECHAT + ":push").equals(process)) {
            sClassLoaderChecked = true;
            return;
        }
        Context context = AndroidAppHelper.currentApplication();
        if (context == null || sLpparam == null) {
            return;
        }
        sClassLoaderChecked = true;
        ClassLoader appLoader = context.getClassLoader();
        try {
            Class<?> baseFactory = Class.forName(
                    NOTIFICATION_FACTORY, false, sLpparam.classLoader);
            Class<?> appFactory = Class.forName(NOTIFICATION_FACTORY, false, appLoader);
            if (baseFactory == appFactory) {
                return;
            }
            XposedBridge.log(TAG + ": Tinker classloader detected in "
                    + sLpparam.processName);
            hookCarGates(sLpparam, appLoader);
            hookNotificationFactory(sLpparam, appLoader);
            hookReplyReceiver(sLpparam, appLoader);
            XposedBridge.log(TAG + ": hooked app classloader in "
                    + sLpparam.processName);
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": app classloader hook failed: " + t);
        }
    }

    private static void sendStatusOnce(Context context) {
        if (sStatusSent) {
            return;
        }
        if (context == null) {
            XposedBridge.log(TAG + ": status context not ready in " + sLpparam.processName);
            return;
        }
        sStatusSent = true;
        sendStatus(context, false, null);
    }

    private static void sendStatus(Context context, boolean carSeen, String channel) {
        if (sLpparam == null || context == null) {
            return;
        }
        try {
            PackageInfo info = context.getPackageManager()
                    .getPackageInfo(sLpparam.packageName, 0);
            Intent intent = new Intent(StatusContract.ACTION_STATUS);
            intent.setClassName(StatusContract.MODULE_PACKAGE,
                    StatusContract.MODULE_PACKAGE + ".StatusReceiver");
            intent.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES
                    | Intent.FLAG_RECEIVER_FOREGROUND);
            intent.putExtra(StatusContract.EXTRA_PROCESS, sLpparam.processName);
            intent.putExtra(StatusContract.EXTRA_HOOKS, sHooks);
            intent.putExtra(StatusContract.EXTRA_CAR_SEEN, carSeen);
            intent.putExtra(StatusContract.EXTRA_CHANNEL, channel);
            intent.putExtra(StatusContract.EXTRA_GATE_CLASS, sGateClass);
            intent.putExtra(StatusContract.EXTRA_WECHAT_VERSION_NAME, info.versionName);
            intent.putExtra(StatusContract.EXTRA_WECHAT_VERSION_CODE,
                    info.getLongVersionCode());
            context.sendBroadcast(intent);
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": status broadcast failed: " + t);
        }
    }

    private static void reportCarSeen(String channel) {
        if (sCarReported) {
            return;
        }
        sCarReported = true;
        Context context = AndroidAppHelper.currentApplication();
        if (context != null) {
            sendStatus(context, true, channel);
        }
    }

    private static void refreshNotification(Context context, Intent intent) {
        try {
            Bundle results = RemoteInput.getResultsFromIntent(intent);
            CharSequence text = results == null ? null : results.getCharSequence(REPLY_TEXT_KEY);
            if (text == null || text.length() == 0) {
                return;
            }

            NotificationManager manager =
                    (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager == null) {
                return;
            }

            String username = intent.getStringExtra(USERNAME_KEY);
            StatusBarNotification target = chooseNotification(manager, username);
            if (target == null) {
                log("no active notification to refresh");
                return;
            }

            Notification notification = target.getNotification();
            appendReplyHistory(notification, text);
            notification.flags |= Notification.FLAG_ONLY_ALERT_ONCE;
            manager.notify(target.getTag(), target.getId(), notification);
            log("notification refreshed after reply, id=" + target.getId()
                    + ", tag=" + target.getTag());
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": refresh notification failed: " + t);
        }
    }

    private static StatusBarNotification chooseNotification(
            NotificationManager manager, String username) {
        StatusBarNotification[] active = manager.getActiveNotifications();
        StatusBarNotification newest = null;
        for (StatusBarNotification item : active) {
            Notification notification = item.getNotification();
            if (!hasReplyAction(notification)) {
                continue;
            }
            Bundle car = carBundle(notification);
            if (car != null && username != null && containsParticipant(car, username)) {
                return item;
            }
            if (newest == null || item.getPostTime() > newest.getPostTime()) {
                newest = item;
            }
        }
        return newest;
    }

    private static boolean containsParticipant(Bundle car, String username) {
        String[] participants = car.getStringArray("participants");
        if (participants == null) {
            return false;
        }
        for (String participant : participants) {
            if (username.equals(participant)) {
                return true;
            }
        }
        return false;
    }

    private static void appendReplyHistory(Notification notification, CharSequence text) {
        Bundle extras = notification.extras;
        if (extras == null) {
            return;
        }
        CharSequence[] old = extras.getCharSequenceArray(
                Notification.EXTRA_REMOTE_INPUT_HISTORY);
        if (old == null) {
            old = new CharSequence[0];
        }
        CharSequence[] history = Arrays.copyOf(old, old.length + 1);
        history[old.length] = text;
        if (history.length > 10) {
            history = Arrays.copyOfRange(history, history.length - 10, history.length);
        }
        extras.putCharSequenceArray(Notification.EXTRA_REMOTE_INPUT_HISTORY, history);
    }

    private static void decorate(Notification notification, String source) {
        try {
            sendStatusOnce(AndroidAppHelper.currentApplication());
            Bundle extras = notification.extras;
            if (extras == null) {
                return;
            }

            Bundle car = carBundle(notification);
            if (car == null) {
                log(source + " without car payload, channel="
                        + notification.getChannelId() + ", keys=" + extras.keySet());
                return;
            }
            reportCarSeen(notification.getChannelId());
            if (hasReplyAction(notification)) {
                return;
            }

            RemoteInput input = car.getParcelable(REMOTE_INPUT);
            PendingIntent reply = car.getParcelable(ON_REPLY);
            if (input == null || reply == null) {
                XposedBridge.log(TAG + ": car payload incomplete, input=" + input + " reply=" + reply);
                return;
            }

            Notification.Action action = new Notification.Action.Builder(
                    Icon.createWithResource("android", android.R.drawable.ic_menu_send),
                    "回复",
                    reply)
                    .addRemoteInput(input)
                    .build();

            Notification.Action[] oldActions = notification.actions;
            Notification.Action[] actions;
            if (oldActions == null || oldActions.length == 0) {
                actions = new Notification.Action[]{action};
            } else {
                actions = Arrays.copyOf(oldActions, oldActions.length + 1);
                actions[oldActions.length] = action;
            }
            notification.actions = actions;
            if (!sActionLogged) {
                sActionLogged = true;
                XposedBridge.log(TAG + ": reply action added via " + source
                        + ", channel=" + notification.getChannelId());
            }
            log("reply action added, channel=" + notification.getChannelId()
                    + ", actions=" + actions.length);
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": decorate failed: " + t);
        }
    }

    private static Bundle carBundle(Notification notification) {
        Bundle extras = notification.extras;
        if (extras == null) {
            return null;
        }
        Bundle car = extras.getBundle(CAR_EXTENDER);
        if (car != null) {
            car = car.getBundle(CAR_BUNDLE);
        }
        if (car == null) {
            car = extras.getBundle(CAR_BUNDLE);
        }
        return car;
    }

    private static boolean hasReplyAction(Notification notification) {
        Notification.Action[] actions = notification.actions;
        if (actions == null) {
            return false;
        }
        for (Notification.Action action : actions) {
            RemoteInput[] inputs = action.getRemoteInputs();
            if (inputs != null && inputs.length > 0) {
                return true;
            }
        }
        return false;
    }

    private static void log(String message) {
        if (DEBUG) {
            XposedBridge.log(TAG + ": " + message);
        }
    }

}
