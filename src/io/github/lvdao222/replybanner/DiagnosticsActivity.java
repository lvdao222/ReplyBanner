package io.github.lvdao222.replybanner;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.InstallSourceInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class DiagnosticsActivity extends Activity {

    private TextView body;
    private String diagnostics = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(20);
        root.setPadding(padding, padding, padding, padding);

        TextView title = new TextView(this);
        title.setText("ReplyBanner 诊断");
        title.setTextSize(24);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        body = new TextView(this);
        body.setTextSize(13);
        body.setTypeface(Typeface.MONOSPACE);
        body.setTextIsSelectable(true);
        body.setPadding(0, dp(16), 0, dp(16));
        root.addView(body);

        Button refresh = new Button(this);
        refresh.setText("刷新");
        refresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                recreate();
            }
        });
        root.addView(refresh);

        Button copy = new Button(this);
        copy.setText("复制诊断信息");
        copy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copyDiagnostics();
            }
        });
        root.addView(copy);

        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.addView(root);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        diagnostics = buildDiagnostics();
        body.setText(diagnostics);
    }

    private String buildDiagnostics() {
        StringBuilder out = new StringBuilder();
        PackageManager pm = getPackageManager();

        out.append("== 模块 ==\n");
        try {
            PackageInfo self = pm.getPackageInfo(getPackageName(), 0);
            out.append("ReplyBanner ").append(self.versionName)
                    .append(" (").append(self.getLongVersionCode()).append(")\n");
        } catch (Throwable t) {
            out.append("版本读取失败: ").append(t).append('\n');
        }

        out.append("\n== 设备 ==\n");
        out.append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n');
        out.append("Android ").append(Build.VERSION.RELEASE)
                .append(" (SDK ").append(Build.VERSION.SDK_INT).append(")\n");
        out.append("ROM: ").append(Build.DISPLAY).append('\n');

        out.append("\n== 微信 ==\n");
        PackageInfo wechat = null;
        try {
            wechat = pm.getPackageInfo("com.tencent.mm", 0);
        } catch (Throwable ignored) {
        }
        if (wechat == null) {
            out.append("未安装\n");
        } else {
            long code = wechat.getLongVersionCode();
            String installer = installerOf(pm, "com.tencent.mm");
            boolean knownBuild = "8.0.80".equals(wechat.versionName) && code == 3202L;

            out.append("versionName: ").append(wechat.versionName).append('\n');
            out.append("versionCode: ").append(code).append('\n');
            out.append("targetSdk: ").append(wechat.applicationInfo.targetSdkVersion).append('\n');
            out.append("安装来源: ").append(installer == null ? "未知" : installer).append('\n');
            out.append("构建判断: ")
                    .append(knownBuild ? "国内版 8.0.80 (3202)，已验证" : "非已验证构建")
                    .append('\n');
            if (!knownBuild && "8.0.80".equals(wechat.versionName)) {
                out.append("注意: 同为 8.0.80，versionCode 不同就是另一个构建，未验证。\n");
            }
            if ("com.android.vending".equals(installer)) {
                if (knownBuild) {
                    out.append("提示: 来源是 Google Play，但 versionCode=3202，按国内版构建处理；来源不等于构建通道。\n");
                } else {
                    out.append("提示: Google Play 来源且不是 3202，可能是国际版 WeChat。\n");
                }
            }
        }

        out.append("\n== Hook 状态 ==\n");
        SharedPreferences prefs = getSharedPreferences(StatusContract.PREFS, MODE_PRIVATE);
        long last = prefs.getLong(StatusContract.KEY_LAST_STATUS, 0L);
        if (last == 0L) {
            out.append("未收到微信进程上报。\n重启微信后点“刷新”。\n");
        } else {
            out.append("最近上报: ").append(formatTime(last)).append('\n');
            out.append("进程: ")
                    .append(prefs.getString(StatusContract.KEY_PROCESS, "-")).append('\n');
            out.append("Hook: ")
                    .append(prefs.getInt(StatusContract.KEY_HOOKS, 0)).append("/5\n");
            out.append("car_conversation: ")
                    .append(prefs.getBoolean(StatusContract.KEY_CAR_SEEN, false)
                            ? "已捕获" : "未捕获").append('\n');
            out.append("通道: ")
                    .append(prefs.getString(StatusContract.KEY_CHANNEL, "-")).append('\n');
            out.append("上报微信版本: ")
                    .append(prefs.getString(StatusContract.KEY_WECHAT_VERSION_NAME, "-"))
                    .append(" (")
                    .append(prefs.getLong(StatusContract.KEY_WECHAT_VERSION_CODE, 0L))
                    .append(")\n");
        }

        out.append("\n== 说明 ==\n");
        out.append("国内版微信 8.0.80 (3202) 已验证；国际版即使同为 8.0.80 也未验证。\n");
        out.append("国内版不支持 FCM；通知由厂商推送代发或微信进程被强杀时，回复可能不可用。\n");
        out.append("Hook 为空时：确认 LSPosed 已启用、作用域勾选微信，然后重启微信。\n");
        return out.toString();
    }

    private void copyDiagnostics() {
        ClipboardManager manager =
                (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (manager == null) {
            return;
        }
        manager.setPrimaryClip(ClipData.newPlainText("ReplyBanner diagnostics", diagnostics));
        Toast.makeText(this, "已复制诊断信息", Toast.LENGTH_SHORT).show();
    }

    private static String installerOf(PackageManager pm, String packageName) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                InstallSourceInfo info = pm.getInstallSourceInfo(packageName);
                return info.getInstallingPackageName();
            }
            return pm.getInstallerPackageName(packageName);
        } catch (Throwable t) {
            return null;
        }
    }

    private static String formatTime(long timestamp) {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                .format(new Date(timestamp));
    }

    private int dp(int value) {
        return Math.round(getResources().getDisplayMetrics().density * value);
    }
}
