# 鹿了吗 · LuLeMe

原生 Android 私人生活日志。无需账号或网络，手动记录、可选感受、年月日统计与个人目标。

- 记录：点击一次即保存时间，弹窗选填情绪标签与文字（可跳过），可编辑感受和删除记录。
- 统计：日、月、年切换，前后时段切换，柱条分布、总次数、按固定规则评价。月目标设为自选上限，0 表示不设定。
- 我的：用户名、系统照片选择器选取头像、每月目标、清除全部日志。
- 隐私：无 INTERNET 权限、应用私有 SharedPreferences 和头像文件、禁用备份、截屏保护。无独立加密或身份验证；卸载不可恢复。

Kotlin 2.0.21、Jetpack Compose、Material 3、AndroidX ViewModel、Material Icons、自绘双色鹿头 adaptive icon。Android 8.0+，SDK 35、JDK 17、AGP 8.7.3、Gradle 8.9。

## 构建
GitHub Actions 自动测试、Lint 和编译。成功后下载 Artifacts 中的 lulema-debug-apk（ZIP 内包含 app-debug.apk）。本地安装 SDK 35 和 Gradle 8.9 后执行 gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug。调试签名版，非正式发布版。
