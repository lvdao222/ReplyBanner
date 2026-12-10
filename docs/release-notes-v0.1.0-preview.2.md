# ReplyBanner v0.1.0-preview.2

预览版更新：新增诊断页，并补充国内版微信/国际版 WeChat 的兼容性说明。

## 新增

- 诊断页：模块/设备/微信版本、安装来源、Hook 状态、`car_conversation` 捕获
- 一键复制诊断信息
- 新应用图标

## 兼容性

- Android 17 + ColorOS 17.0.1（一加 13）：已验证
- Android 17 + 澎湃OS 4：已验证
- Android 17 + vivo/OriginOS：未验证
- 微信 8.0.80 (3202) 构建（Play 商店安装）：已验证
- 其他微信 8.0.80 / 其他 versionCode：未验证

国内版微信不支持 FCM，通知走腾讯自有/厂商推送；国际版可能使用 FCM。
模块只复用通知里的 AUTO 回复通道，推送链路不同时可能没有回复按钮或发送失败。
安装来源 `com.android.vending` 只表示 Android 记录的渠道，不等于 Play 商店正版校验。

## 安装

1. 安装 `ReplyBanner.apk`
2. LSPosed → 模块 → ReplyBanner → 启用
3. 作用域只勾选微信 `com.tencent.mm`
4. 强制停止微信后重新打开

## 注意

- 这是预览版，不是稳定版；微信更新后 hook 可能失效。
- APK 使用本地预览密钥签名；后续换签名可能需要卸载重装。
- 修改微信可能违反其服务条款，存在账号风控风险。
