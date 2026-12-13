package io.github.lvdao222.replybanner;

public final class StatusContract {

    public static final String MODULE_PACKAGE = "io.github.lvdao222.replybanner";
    public static final String ACTION_STATUS = MODULE_PACKAGE + ".STATUS";
    public static final String PREFS = "diagnostics";
    public static final String MAIN_PROCESS = "com.tencent.mm";
    public static final String PUSH_PROCESS = MAIN_PROCESS + ":push";
    public static final String PREFIX_MAIN = "main_";
    public static final String PREFIX_PUSH = "push_";
    public static final int TOTAL_HOOKS = 6;
    public static final String SUFFIX_LAST_STATUS = "last_status";
    public static final String SUFFIX_HOOKS = "hooks";
    public static final String SUFFIX_GATE_CLASS = "gate_class";
    public static final String SUFFIX_CAR_SEEN = "car_seen";
    public static final String SUFFIX_CHANNEL = "channel";

    public static final String EXTRA_PROCESS = "process";
    public static final String EXTRA_HOOKS = "hooks";
    public static final String EXTRA_CAR_SEEN = "car_seen";
    public static final String EXTRA_CHANNEL = "channel";
    public static final String EXTRA_GATE_CLASS = "gate_class";
    public static final String EXTRA_WECHAT_VERSION_NAME = "wechat_version_name";
    public static final String EXTRA_WECHAT_VERSION_CODE = "wechat_version_code";

    public static final String KEY_LAST_STATUS = "last_status";
    public static final String KEY_PROCESS = "process";
    public static final String KEY_HOOKS = "hooks";
    public static final String KEY_CAR_SEEN = "car_seen";
    public static final String KEY_CHANNEL = "channel";
    public static final String KEY_GATE_CLASS = "gate_class";
    public static final String KEY_WECHAT_VERSION_NAME = "wechat_version_name";
    public static final String KEY_WECHAT_VERSION_CODE = "wechat_version_code";

    private StatusContract() {
    }
}
