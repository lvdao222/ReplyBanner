# ReplyBanner

给微信通知加上类似 iOS 的原生快捷回复：收到消息后展开通知，直接输入文字并发送回原会话。

> 当前版本是 **v0.1.0-preview.1 微信专用预览版**，只在微信 8.0.80 + ColorOS 17 的一加 13 上验证过。
> QQ 还未实现，见下方 Roadmap。

仓库：<https://github.com/lvdao222/ReplyBanner>  
包名：`io.github.lvdao222.replybanner`

## 功能

- 在微信消息通知上追加原生 `RemoteInput` 回复入口
- 提交后由微信自己的 AUTO 回复通道发送，不打开聊天界面
- 发送后重发同一条通知，清除 SystemUI 的“发送中”状态，可以连续回复
- 不改通知内容，不替换原通知
- 无网络权限，不保存消息，不做自动回复

## 已验证环境

| 项目 | 版本 |
| --- | --- |
| 设备 | 一加 13 `CPH2653` |
| 系统 | ColorOS 17.0.1 / Android 17 (SDK 37) |
| Root | KernelSU |
| 框架 | LSPosed 2.2.1 (7912) |
| 微信 | 8.0.80 (3202) |

其他 ROM、Android 版本或微信版本可能可用，但未验证。微信升级后 hook 点可能失效。

## 原理

微信 8.0.80 的普通通知没有标准 `RemoteInput`，但它保留了一条 **AUTO 车机回复通道**：

- 通知 extras 的 `android.car.EXTENSIONS -> car_conversation` 携带
  `remote_input` 和 `on_reply`
- 回复结果键是 `key_voice_reply_text`
- `on_reply` 指向 `MM_AUTO_REPLY_MESSAGE`，由
  `MMAutoMessageReplyReceiver` 接收
- 接收器最终调用微信内部发送方法

普通手机上这条路径被三个车机门禁挡住。模块只做四件事：

1. hook `bu1.a.b/c/d`，让门禁返回 true；
2. hook `NotificationManager.notify`，读取 `car_conversation`；
3. 把 `remote_input` + `on_reply` 包装成普通 `Notification.Action` 追加到原通知；
4. hook `MMAutoMessageReplyReceiver`，发送后用相同 tag/id 重发通知，清除“发送中”状态。

详细取舍见 [ADR 0001](docs/adr/0001-wechat-car-reply-channel.md)。

## 安装

1. 从 Releases 下载 `ReplyBanner.apk`，或自行构建。
2. 安装 APK。
3. 打开 LSPosed → 模块 → ReplyBanner → 启用。
4. 作用域勾选微信 `com.tencent.mm`。
5. 强制停止微信后重新打开。

> APK 只是一个 LSPosed 模块，不需要做成 Magisk 模块。

## 使用

1. 让微信在后台，收到一条消息；
2. 展开通知，点“回复”；
3. 输入文字并发送；
4. 消息会回到对应会话。

文件传输助手属于自聊，微信本来就不发通知，不能用它测试通知。

回复发送后，通知正文仍由微信原生决定；模块只清除发送状态并保留 Reply
action，不重写通知文案，也不伪造聊天历史。

## 已知限制

- 只支持文本回复，不支持图片、语音、表情和引用。
- 只在微信 8.0.80 上验证；其他版本可能直接失效。
- 多个会话同时有通知时，发送后优先刷新最近一条带 Reply action 的通知；
  精确的 username 匹配仍在完善。
- 回复后通知正文是否显示已发送内容由微信/ROM 决定，模块不保证。
- 微信更新可能改变混淆类名和门禁逻辑，需要重新适配。

## 构建

依赖：

- JDK 17+
- Android SDK Platform 36（`android.jar`）
- Android Build-Tools 36（`aapt2`、`d8`、`zipalign`、`apksigner`）
- Xposed API 82（`api-82.jar`）
- `zip`、`keytool`

标准 SDK 布局：

```text
$REPLYBANNER_SDK/
├── build-tools/36.0.0/
├── platforms/android-36/android.jar
└── api-82.jar
```

也支持扁平布局（`android-16/` 下放 build-tools，`android-36/` 下放 platform）。

`api-82.jar` 可从以下地址下载：

```text
https://api.xposed.info/de/robv/android/xposed/api/82/api-82.jar
```

构建：

```sh
export REPLYBANNER_SDK=/path/to/android-sdk
./build.sh
```

产物：`build/ReplyBanner.apk`。

首次构建会生成 `keystore/replybanner.keystore`。这是本地调试密钥，不要提交，也不要用于正式发布。

## Roadmap

- [x] 微信 8.0.80 文本快捷回复
- [ ] QQ 9.1.25 快捷回复（已定位到 `notification_reply_content` / `replyPendingIntent` 路径，见 [调研笔记](docs/qq-notes.md)）
- [ ] 模块内总开关 / 分应用开关
- [ ] 更多微信版本适配
- [ ] 群聊、引用、@ 等边界行为

QQ 或微信新版本的适配需要真机日志和对应 APK，欢迎提 Issue 附版本号与 LSPosed 日志。

## 隐私与风险

- 模块没有网络权限，不上传消息，不持久化消息内容。
- 只处理通知对象，不读取聊天数据库。
- 修改微信/QQ 可能违反其服务条款，存在账号风控风险；请自行判断。
- 这是逆向互操作实现，与腾讯无关。

## License

Apache License 2.0，见 [LICENSE](LICENSE)。
