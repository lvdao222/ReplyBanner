# ReplyBanner

给微信通知加上类似 iOS 的原生快捷回复：收到消息后展开通知，直接输入文字并发送回原会话。

> 当前版本是 **v0.1.0-preview.6 微信专用预览版**，面向 **Android 17 通用**。
> 已实测 ColorOS 17（一加 13）和澎湃OS 4；vivo/OriginOS 尚未验证。
> 微信侧已验证 **8.0.80 (3202)** 和 **8.0.80 (3220)** 两个构建；国内版不支持 FCM。
> QQ 还未实现，见下方 Roadmap。

仓库：<https://github.com/lvdao222/ReplyBanner>  
包名：`io.github.lvdao222.replybanner`

## 功能

- 在微信消息通知上追加原生 `RemoteInput` 回复入口
- 提交后由微信自己的 AUTO 回复通道发送，不打开聊天界面
- 发送后重发同一条通知，清除 SystemUI 的“发送中”状态，可以连续回复
- 内置诊断页：微信 versionName/versionCode、安装来源、Hook 状态
- 不改通知内容，不替换原通知
- 无网络权限，不保存消息，不做自动回复

## 兼容性

| 环境 | 状态 |
| --- | --- |
| Android 17 + ColorOS 17（一加 13 `CPH2653`） | 已验证 |
| Android 17 + 澎湃OS 4 | 已验证 |
| Android 17 + vivo/OriginOS | 未验证 |
| Android 16 及以下 | 未验证 |
| 微信 8.0.80 (3202) 构建 | 已验证 |
| 微信 8.0.80 (3220) 国内版构建 | 回复入口已验证；Tinker 补丁 classloader 已适配 |
| 其他微信 8.0.80 / 其他 versionCode | 未验证；versionName 相同也可能不是同一构建 |
| 其他微信版本 | 未验证 |

模块依赖的是微信 8.0.80 的 AUTO 回复通道，以及 Android 17 SystemUI 对标准
`RemoteInput` / `Notification.Action` 的渲染，不是 OPPO 私有适配。因此
Android 17 上理论上通用；vivo 对通知栏有额外定制，暂未验证。

微信升级后 hook 点可能失效。

3202 与 3220 的类名、签名和 targetSdk 差异见
[微信 8.0.80 构建差异](docs/wechat-builds.md)。模块会依次探测
`bu1.a` / `ys1.a`，诊断页会显示实际命中的 AutoLogic 类。

### 国内版微信 vs 国际版 WeChat

国内版微信和国际版 WeChat 都可能显示 `8.0.80`，但 `versionCode`、构建通道和
推送链路并不保证一致；国内版甚至会提示“可更新”。**不要用 `versionName`
判断兼容性**。本项目验证的是 `8.0.80 (3202)` 与 `8.0.80 (3220)` 构建。

诊断页里的 `安装来源: com.android.vending` 只表示 Android 记录的安装/更新
渠道，不等于 Play 商店的正版校验，也不能单独用来判断国内版/国际版。以
`versionCode` 和诊断页的“已验证构建”为准。

国内版微信不支持 FCM，通知走腾讯自有通道或厂商推送；国际版 WeChat 可能使用
FCM/Google 推送。模块本身不依赖 FCM，但它只复用通知里的 AUTO 回复通道：
如果通知是由 OEM 推送代发、微信主进程已被系统杀掉，或者国际版的构建没有
这段 AUTO 数据，就可能出现“没有回复按钮”或“有按钮但发送失败/转圈”。

遇到这种情况先确认：

1. 诊断页显示的是“已验证构建 8.0.80 (3202/3220)”，不是别的 `8.0.80`/versionCode；
2. LSPosed 日志里有 `ReplyBanner: loaded` 和 `hooked bu1.a.*`；
3. 通知 extras 里有 `android.car.EXTENSIONS -> car_conversation`；
4. 微信没有被系统强制停止，电池优化/自启动没有拦截。

## 原理

微信 8.0.80 的普通通知没有标准 `RemoteInput`，但它保留了一条 **AUTO 车机回复通道**：

- 通知 extras 的 `android.car.EXTENSIONS -> car_conversation` 携带
  `remote_input` 和 `on_reply`
- 回复结果键是 `key_voice_reply_text`
- `on_reply` 指向 `MM_AUTO_REPLY_MESSAGE`，由
  `MMAutoMessageReplyReceiver` 接收
- 接收器最终调用微信内部发送方法

普通手机上这条路径被三个车机门禁挡住。模块只做五件事：

1. 在应用 classloader 中 hook `bu1.a.b/c/d` 或 `ys1.a.b/c/d`，让门禁返回 true；
2. 如果微信加载了 Tinker 补丁 dex，用 `context.getClassLoader()` 再挂一轮同样的 hook；
3. hook `NotificationManager.notify`，读取 `car_conversation`；
4. 把 `remote_input` + `on_reply` 包装成普通 `Notification.Action` 追加到原通知；
5. hook `MMAutoMessageReplyReceiver`，发送后用相同 tag/id 重发通知，清除“发送中”状态。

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

## 诊断

安装后打开 **ReplyBanner**（桌面图标，或 LSPosed 模块页的设置入口）：

- 模块版本、设备/ROM、Android 版本
- 微信 `versionName` / `versionCode` / 安装来源
- 是否识别为已验证构建 `8.0.80 (3202/3220)`
- 微信进程是否上报 Hook 状态（`6/6`）
- 是否捕获到 `car_conversation`
- “复制诊断信息”按钮，方便贴到 Issue

诊断状态依赖微信进程上报；如果显示“未收到微信进程上报”，重启微信后再点
“刷新”。国内版和国际版同为 `8.0.80` 时，诊断页会直接显示 `versionCode`，
不要只看 `versionName`。

### 系统分身 / 多用户

- LSPosed 管理器通常只在主用户打开，作用域也建议在主用户配置。
- 诊断页只读取**当前用户**的包信息；主用户读不到系统分身/工作资料里的微信。
- 如果微信在分身用户（例如 user 10），需要把 ReplyBanner APK 也安装到该
  用户，再在该用户里打开诊断页；状态广播同样按用户隔离。
- 诊断页会显示“用户: 10”以及实际命中的 `AutoLogic` 类（3220 为 `ys1.a`）。
- 同一个微信账号在分身登录通常会顶掉主系统微信；没有独立测试账号/备用机时，
  建议在主用户或独立测试账号上验证 3220。

## 已知限制

- 只支持文本回复，不支持图片、语音、表情和引用。
- 只在微信 8.0.80 上验证；其他版本可能直接失效。
- 多个会话同时有通知时，发送后优先刷新最近一条带 Reply action 的通知；
  精确的 username 匹配仍在完善。
- 回复后通知正文是否显示已发送内容由微信/ROM 决定，模块不保证。
- 部分 ROM（实测 ColorOS 17）会以 `sender policy` 丢弃微信发往模块的状态广播，
  诊断页的 Hook 状态可能停留在旧数据；以 LSPosed 日志为准。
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
