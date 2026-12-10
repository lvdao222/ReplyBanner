# ReplyBanner v0.1.0-preview.4

双构建适配：

- Play 商店微信 8.0.80 (3202)，AutoLogic `bu1.a`
- 国内版微信 8.0.80 (3220)，AutoLogic `ys1.a`

## 新增

- 自动探测 `bu1.a` / `ys1.a`，不用手动选版本
- 诊断页显示命中的 AutoLogic 类
- 诊断页显示微信签名证书 SHA-256
- 记录 3202 / 3220 的 versionCode、targetSdk、签名差异

## 验证状态

- 3202：已验证
- 3220：静态适配完成，`MMAutoMessageReplyReceiver` / `car_conversation` /
  `key_voice_reply_text` 仍在；待真机验证
- 两者签名证书 SHA-256 相同，理论可覆盖安装；但 3220 版本号更高，降回
  3202 可能需要卸载重装

## 注意

- 这是预览版，不是稳定版；微信更新后 hook 可能失效。
- 国内版微信不支持 FCM；其他构建的推送行为取决于分发/地区。
- 修改微信可能违反其服务条款，存在账号风控风险。
