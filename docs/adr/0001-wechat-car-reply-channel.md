# 0001 微信快捷回复复用 AUTO 车机通道

- 状态：Accepted（微信 8.0.80 / ColorOS 17 已验证）
- 日期：2026-12-10
- 目标版本：微信 8.0.80 (3202)

## 背景

微信 8.0.80 的普通消息通知没有标准 `RemoteInput` 回复 action。继续挖发现
微信仍保留一条 **AUTO 车机回复通道**：

- 通知 extras 里的 `car_conversation` Bundle 携带 `remote_input` 与
  `on_reply`。
- 回复结果键是 `key_voice_reply_text`。
- `on_reply` 指向 `com.tencent.mm.permission.MM_AUTO_REPLY_MESSAGE`，
  由 `com.tencent.mm.plugin.auto.service.MMAutoMessageReplyReceiver` 接收。
- 接收器最终调用微信内部发送方法 `ru5.d5.Sj(username, text, type, 0)`。

这条路径被三个车机门禁挡住：`bu1.a.c()`（车机模式设置）、
`bu1.a.d()`（UI 车机模式 + USB AOAP）、`bu1.a.b()`（Android Auto 已安装
且签名匹配）。普通手机上三者都为 false，所以通知里看不到回复入口。

## 决策

不自己实现发送通道，改为复用微信自带的 AUTO 通道：

1. 在 `com.tencent.mm` 进程 hook `bu1.a.b/c/d`，让三个门禁返回 true。
2. hook `NotificationManager.notify`，读取 `car_conversation`。
3. 把其中的 `remote_input` 与 `on_reply` 包装成普通
   `Notification.Action`，追加到原通知。
4. 用户提交后，由微信自己的 `MMAutoMessageReplyReceiver` 发送。

`PendingIntent` 在微信进程内创建/复用，因此虽然接收器
`exported=false`，同 UID 的广播仍然可达。

## 备选方案

- **直接 hook 微信内部发送方法**：更直接，但版本绑定更深，还要自己处理
  会话类型、登录态与发送失败。
- **根桥**：模块 APK 接收文本，root 唤醒微信后再调用内部发送。链路更长，
  失败点更多。
- **无障碍/UI 自动化**：兼容性看似好，但慢、会打开界面，不是 iOS 式体验。

## 后果

- 强绑定微信 8.0.80；升级后 `bu1.a` 混淆名或门禁逻辑可能变化。
- 8.0.80 的国内版和国际版不是同一构建；国内版无 FCM，国际版未验证。
- 门禁在微信进程内全局返回 true，可能让 AUTO 插件认为当前处于车机模式；
  目前只观察到通知路径使用这些判断，仍需真机回归。
- 如果微信未来移除 AUTO 回复接收器，需要退回内部发送 hook 或根桥方案。
- 模块仍然本地运行，不联网，不保存消息内容。
