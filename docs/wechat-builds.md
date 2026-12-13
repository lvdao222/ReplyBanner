# 微信 8.0.80 构建差异

以下对比基于本机安装包与国内版 APK `微信-8.0.80.apk` 的静态分析。

| 项目 | Play 商店构建 | 国内版 APK |
| --- | --- | --- |
| versionName | 8.0.80 | 8.0.80 |
| versionCode | 3202 | 3220 |
| targetSdk | 35 | 34 |
| AutoLogic 类 | `bu1.a` | `ys1.a` |
| 签名证书 SHA-256 | `0fe4ff85c215918396dadc7cd8ce6963339af33d37751a56e54c7206b63a3c7c` | 同左 |
| 模块状态 | 已验证 | 回复入口已在主用户真机验证；已适配 Tinker 补丁 classloader |

## 结论

- 同为 `8.0.80`，但 `versionCode` 不同；不能用 `versionName` 判断兼容性。
- 两者签名相同，理论上国内版 3220 可以直接覆盖安装 3202，数据不会因为签名不同而丢失。
- 但 3220 的 `versionCode` 更高；装回 3202 可能无法直接降级，必要时需要卸载重装。
- 国内版 3220 的 AUTO 门禁类从 `bu1.a` 变成了 `ys1.a`；模块现在会依次探测
  `bu1.a` / `ys1.a`，诊断页会显示实际命中的类。
- `MMAutoMessageReplyReceiver`、`car_conversation`、`key_voice_reply_text`
  在 3220 中仍然存在，发送通道结构未变。
- 3220 会从 Tinker 补丁目录
  `/data/user/0/com.tencent.mm/tinker/.../tinker_classN.apk` 加载
  `DelegateLastClassLoader`。只在 `lpparam.classLoader` 上挂钩会漏掉实际运行的
  通知类；模块现在会在应用启动后用 `context.getClassLoader()` 补挂一轮。

## FCM

国内版微信不支持 FCM，通知走腾讯自有/厂商推送；Play 商店构建的实际推送
行为取决于地区和分发。两个 APK 的 manifest 中都没有直接暴露
`FirebaseMessagingService` 组件，因此不能用 APK 内容单独证明 FCM 是否启用。

## “非 Play 商店版本”

Android 记录的 `安装来源: com.android.vending` 只表示安装/更新渠道，不是
Play 商店的正版校验结果。Play 商店可能因为以下原因显示“非 Play 商店版本”：

- 设备上安装的 `versionCode` 与 Play 商店当前分发的构建不同；
- APK 曾被非 Play 渠道覆盖更新；
- 地区/账号对应的 Play 商店分发包不同；
- Play 商店缓存或安装来源记录异常。

诊断页显示 `versionCode` 和签名 SHA-256，可以用来区分构建，但不能替代
Play 商店的验证。
