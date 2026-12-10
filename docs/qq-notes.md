# QQ 9.1.25 快捷回复调研笔记

状态：**未实现**，仅记录已定位的入口，方便后续适配。

## 已确认

- `com.tencent.qqnt.notification.NotificationFacade` 中存在
  `addReplyButton` 逻辑。
- 回复 action 使用 `NotificationCompat.Action.Builder` +
  `RemoteInput`，结果键是 `notification_reply_content`。
- 回复 `PendingIntent` 来自
  `com.tencent.qqnt.notification.struct.d.i()`，字段是 `d.m`。
- `addReplyButton` 还会检查
  `injector.c().l(chatType)`；不通过时直接返回。
- `NotificationFacade` 通过 `NotificationBroadcastReceiver` 处理通知点击/删除。

## 待验证

1. `d.m` 在普通私聊通知里是否非空；为空时要找到 QQ 的回复接收器或自己构造。
2. `inject.b.l(chatType)` 的真实条件（设置开关、会话类型、版本灰度）。
3. `notification_reply_content` 最终由哪个接收器消费，是否和
   `MMAutoMessageReplyReceiver` 一样有额外门禁。
4. ColorOS 17 是否正常渲染 QQ 的 action。

## 下一步

- 先 hook `inject.b.l(int)` 返回 true，观察 action 是否出现；
- 如果 `replyPendingIntent` 为空，再追 `struct.d.v(PendingIntent)` 的调用方；
- 用 QQ 小号/测试群验证，避免向真实联系人发送测试消息。
