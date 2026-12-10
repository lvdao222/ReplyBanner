# ReplyBanner v0.1.0-preview.3

诊断页措辞修正版。功能与 preview.2 相同。

## 修正

- 不再把 `versionCode=3202` 直接标成“国内版”
- 改为“已验证构建 8.0.80 (3202)” / “未验证构建”
- 安装来源与构建通道分开显示：`com.android.vending` 只是 Android 记录的渠道，
  不等于 Play 商店正版校验
- 当前实测的 3202 构建来自 Google Play 安装

## 兼容性

- Android 17 + ColorOS 17.0.1（一加 13）：已验证
- Android 17 + 澎湃OS 4：已验证
- Android 17 + vivo/OriginOS：未验证
- 微信 8.0.80 (3202) 构建：已验证
- 其他微信 8.0.80 / 其他 versionCode：未验证

国内版微信不支持 FCM，通知走腾讯自有/厂商推送；其他构建可能使用 FCM。
模块只复用通知里的 AUTO 回复通道，推送链路不同时可能没有回复按钮或发送失败。

## 安装

1. 安装 `ReplyBanner.apk`
2. LSPosed → 模块 → ReplyBanner → 启用
3. 作用域只勾选微信 `com.tencent.mm`
4. 强制停止微信后重新打开

## 注意

- 这是预览版，不是稳定版；微信更新后 hook 可能失效。
- APK 使用本地预览密钥签名；后续换签名可能需要卸载重装。
- 修改微信可能违反其服务条款，存在账号风控风险。
