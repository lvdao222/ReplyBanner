# ReplyBanner v0.1.0-preview.6

微信 3220 / Tinker classloader 修复。

## 修复

- 国内版微信 3220 会加载 Tinker 补丁 dex，实际通知类位于
  `DelegateLastClassLoader`，而不是 LSPosed 初始注入的 `PathClassLoader`
- 模块现在会在应用启动后检测 `context.getClassLoader()`，并在其上补挂：
  - AutoLogic 车机门禁
  - 微信通知工厂
  - AUTO 回复接收器
- 修正主进程 / Push 进程诊断状态互相覆盖的问题
- Hook 计数更新为 6/6

## 验证

- 微信 8.0.80 (3202)：回复入口与 action 注入已验证
- 微信 8.0.80 (3220)：主用户真机回复入口已验证
- ColorOS 17 / Android 17：已验证
- 澎湃OS 4 / Android 17：由用户反馈验证

## 注意

- 这是预览版，不是稳定版；微信更新后 hook 可能失效。
- 3220 的发送链路与 3202 相同，但仍建议用微信团队做连续回复回归。
- 国内版微信不支持 FCM；其他构建的推送行为取决于分发/地区。
- 修改微信可能违反其服务条款，存在账号风控风险。
