package io.github.lvdao222.replybanner;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.InstallSourceInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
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
import java.security.MessageDigest;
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
        out.append("用户: ")
                .append(android.os.Process.myUid() / 100000)
                .append('\n');
        out.append("ROM: ").append(Build.DISPLAY).append('\n');

        out.append("\n== 微信 ==\n");
        PackageInfo wechat = null;
        try {
            wechat = pm.getPackageInfo("com.tencent.mm",
                    PackageManager.GET_SIGNING_CERTIFICATES);
        } catch (Throwable ignored) {
        }
        if (wechat == null) {
            out.append("当前用户未安装微信。\n");
            out.append("如果使用系统分身/多用户，请在该用户内安装 ReplyBanner 并打开诊断页。\n");
        } else {
            long code = wechat.getLongVersionCode();
            String installer = installerOf(pm, "com.tencent.mm");
            boolean verifiedBuild = "8.0.80".equals(wechat.versionName)
                    && (code == 3202L || code == 3220L);

            out.append("versionName: ").append(wechat.versionName).append('\n');
            out.append("versionCode: ").append(code).append('\n');
            out.append("targetSdk: ").append(wechat.applicationInfo.targetSdkVersion).append('\n');
            out.append("签名 SHA-256: ").append(signatureSha256(wechat)).append('\n');
            out.append("安装来源: ").append(installer == null ? "未知" : installer).append('\n');
            out.append("构建判断: ")
                    .append(verifiedBuild
                            ? "已验证构建 8.0.80 (3202/3220)" : "未验证构建")
                    .append('\n');
            if (!verifiedBuild && "8.0.80".equals(wechat.versionName)) {
                out.append("注意: 同为 8.0.80，versionCode 不同就是另一个构建，未验证。\n");
            }
            if ("com.android.vending".equals(installer)) {
                out.append("提示: 安装来源是 Google Play；安装渠道不等于构建通道。\n");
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
                    .append(prefs.getInt(StatusContract.KEY_HOOKS, 0))
                    .append('/').append(StatusContract.TOTAL_HOOKS).append('\n');
            out.append("car_conversation: ")
                    .append(prefs.getBoolean(StatusContract.KEY_CAR_SEEN, false)
                            ? "已捕获" : "未捕获").append('\n');
            out.append("AutoLogic: ")
                    .append(prefs.getString(StatusContract.KEY_GATE_CLASS, "-")).append('\n');
            out.append("通道: ")
                    .append(prefs.getString(StatusContract.KEY_CHANNEL, "-")).append('\n');
            out.append("上报微信版本: ")
                    .append(prefs.getString(StatusContract.KEY_WECHAT_VERSION_NAME, "-"))
                    .append(" (")
                    .append(prefs.getLong(StatusContract.KEY_WECHAT_VERSION_CODE, 0L))
                    .append(")\n");
        }
        out.append('\n');
        appendProcessStatus(out, prefs, "主进程", StatusContract.PREFIX_MAIN);
        appendProcessStatus(out, prefs, "Push 进程", StatusContract.PREFIX_PUSH);

        out.append("\n== 说明 ==\n");
        out.append("微信 8.0.80 (3202/3220) 构建已验证；其他 versionCode 未验证。\n");
        out.append("国内版不支持 FCM；通知由厂商推送代发或微信进程被强杀时，回复可能不可用。\n");
        out.append("Hook 为空时：确认 LSPosed 已启用、作用域勾选微信，然后重启微信。\n");
        out.append("部分 ROM 会拦截状态广播；数据不更新时以 LSPosed 日志为准。\n");
        return out.toString();
    }

    private static void appendProcessStatus(
            StringBuilder out, SharedPreferences prefs, String label, String prefix) {
        long last = prefs.getLong(prefix + StatusContract.SUFFIX_LAST_STATUS, 0L);
        if (last == 0L) {
            out.append(label).append(": 未上报\n");
            return;
        }
        out.append(label).append(": ").append(formatTime(last))
                .append(" | Hook ")
                .append(prefs.getInt(prefix + StatusContract.SUFFIX_HOOKS, 0))
                .append('/').append(StatusContract.TOTAL_HOOKS)
                .append(" | AutoLogic ")
                .append(prefs.getString(prefix + StatusContract.SUFFIX_GATE_CLASS, "-"));
        if (prefs.getBoolean(prefix + StatusContract.SUFFIX_CAR_SEEN, false)) {
            out.append(" | car 已捕获");
        }
        String channel = prefs.getString(prefix + StatusContract.SUFFIX_CHANNEL, null);
        if (channel != null) {
            out.append(" | ").append(channel);
        }
        out.append('\n');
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

    private static String signatureSha256(PackageInfo info) {
        try {
            Signature[] signatures = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && info.signingInfo != null) {
                SigningInfo signingInfo = info.signingInfo;
                signatures = signingInfo.getApkContentsSigners();
                if (signatures == null || signatures.length == 0) {
                    signatures = signingInfo.getSigningCertificateHistory();
                }
            } else {
                signatures = info.signatures;
            }
            if (signatures == null || signatures.length == 0) {
                return "-";
            }
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(signatures[0].toByteArray());
            StringBuilder out = new StringBuilder(digest.length * 2);
            for (byte value : digest) {
                out.append(String.format(Locale.US, "%02x", value));
            }
            return out.toString();
        } catch (Throwable t) {
            return "读取失败";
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
