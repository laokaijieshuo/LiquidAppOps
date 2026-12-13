# Liquid AppOps

Android 13+ 的 AppOps 权限管理器，**液态玻璃**界面 + 全屏动效，基于 Root（KernelSU / Magisk / `su`）。

> **本项目是 [AppOpsNext](https://github.com/1zumiii/AppOpsNext) 的衍生作品**，遵循 GPL-3.0。
> 上游作者：**1zumiii**。本仓库在其数据层与操作字典的基础上，重做了整套界面、动效与交互，
> 并把权限操作改为 Root 直连 `cmd appops`（上游走 Shizuku）。

## 特性

- **液态玻璃**：预先算一张「整屏模糊壁纸」，每张卡片按自己的屏幕位置裁一块 —— 滚动和转场时磨砂跟着走，
  不依赖 `RenderEffect` 实时模糊（更省 GPU，也不会出现"糊块定住"）。
- **自定义壁纸**：相册选图、4 套内置极光主题、压暗与模糊强度可调（实时重建底图）。
- **自适应配色**：按「压暗后的背景亮度」自动切换深/浅文字，亮壁纸也不怕。
- **权限优先浏览**：分类 → 权限 → 哪些应用把它设成了允许/忽略/拒绝。
- **行为监测**：AppOps 访问时间线、后台偷跑排行、TCP 连接探针、前台服务。
- **诚实的写入校验**：写完回读 `cmd appops get`，成功失败如实报告；未注册的厂商 op（自启动等）折叠成一个入口。
- **体积**：R8 压缩后 release APK ≈ **2 MB**。

## 构建

需要 JDK 17、Android SDK（API 34）。

```properties
# local.properties
sdk.dir=/path/to/android-sdk
```

```bash
gradle assembleRelease   # 使用调试密钥签名，便于侧载升级
```

产物：`app/build/outputs/apk/release/app-release.apk`

## 安装

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

首次启动后在 KernelSU / Magisk 里给 **Liquid AppOps** 授予 Root，再点顶栏的 `无 SU` 标签重新检测。

## 已知限制

- 自启动、关联启动、锁屏显示等 **不是 AppOp**，由 MIUI / 澎湃OS 安全中心维护，任何 AppOps 工具都改不了；
  应用会把它们折叠成一个入口，点了直接去系统应用详情页。
- 运行需要 Root；没有 Root 时只能查看，写入会明确报错。

## 免责声明

修改其他应用的权限存在风险（可能导致应用异常、被系统策略覆盖），请自行评估并承担后果。
本项目与小米、Google 均无关联。

## License

GPL-3.0，见 [LICENSE](LICENSE)。衍生自 [AppOpsNext](https://github.com/1zumiii/AppOpsNext)（GPL-3.0）。
