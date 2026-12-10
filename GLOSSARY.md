# GLOSSARY

本文件只定义术语，不记录实现方案或决策。

## 快捷回复 (Quick Reply)

用户在通知上直接输入文本并发送回原会话的交互。本项目特指 Android 原生
Direct Reply，不是悬浮窗，也不是自动回复机器人。

## Direct Reply

Android 通知的 `RemoteInput` 加回复 `PendingIntent` 机制：SystemUI 负责收集
文本，`PendingIntent` 负责把文本送回应用。

## 回复通道 (Reply Channel)

应用提供的、能够接收 Direct Reply 文本并真正发送到会话的入口。它可以是一个
`PendingIntent` 指向的接收器，也可以是应用内部发送能力的封装。

## 通知增强 (Notification Augmentation)

不替换原通知，只向 `Notification` 追加 Reply action 或修改展示字段。

## 通知替换 (Notification Replacement)

模块拦截并取消原通知，再以自己的通知重新发布。模块拥有回复接收端，但需要
额外把文本送回宿主应用。

## 宿主应用 (Host App)

被 hook 的目标应用。本项目指微信 `com.tencent.mm` 与 QQ
`com.tencent.mobileqq`。

## 模块应用 (Module App)

LSPosed 模块自身的 APK 与进程，负责设置、日志，以及必要时的回复中转。

## 会话锚点 (Conversation Anchor)

一条通知对应的会话标识，例如私聊、群聊或服务号。回复必须送回这个锚点，
不能只按“最后一条消息”猜测。

## 根桥 (Root Bridge)

当宿主没有可复用回复通道时，由模块应用接收回复文本，再通过 root 唤醒宿主
并调用其内部发送能力的兜底路径。

## CarExtender

Android Auto 的通知扩展。`UnreadConversation` 可以携带 `RemoteInput` 与回复
`PendingIntent`。微信旧版本曾用它暴露回复通道，是否保留取决于具体版本。

## 车机门禁 (Car Gate)

微信 AUTO 回复通道的三个前置判断：车机模式设置、UI 车机模式加 USB AOAP、
Android Auto 已安装且签名匹配。任一不通过，微信就不会把回复通道挂到通知上。

## AUTO 回复通道

微信 `com.tencent.mm.permission.MM_AUTO_REPLY_MESSAGE` 广播加
`MMAutoMessageReplyReceiver` 组成的回复路径。接收器读取
`key_voice_reply_text`，再调用微信内部发送能力。

## car_conversation

微信通知 extras 中承载车机会话数据的 Bundle，包含 `remote_input`、
`on_reply`、`participants` 等键。它是通知层与 AUTO 回复通道之间的桥。

## 结果键 (Result Key)

`RemoteInput` 用来在回复结果 Bundle 中定位文本的键。微信 AUTO 通道使用
`key_voice_reply_text`。
