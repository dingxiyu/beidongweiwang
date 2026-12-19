# 被动为王 Android 工程源码包（SQLite 版）

- 应用名称：**被动为王**
- 桌面图标：深绿渐变圆角背景 + 递增柱状图 + 金色 `¥` 收益徽章（矢量自适应图标）
- 本地数据库：**Android 原生 SQLite (`shouxidaren.db`)**
  - `app_meta`：视图偏好与年度收息目标
  - `holdings`：股票/ETF/港股/美股/存款持仓与派息月份
  - `dividends`：实际到账收息记录
  - `liabilities`：负债与持续维护支出（车辆、房贷物业、分期、订阅等）

## 出包方式
1. **Android Studio**：直接打开解压后的根目录 → 等待 Sync → **Build → Build Bundle(s) / APK(s) → Build APK(s)**。
2. **GitHub Actions**：确保根目录直接包含 `.github/workflows/build-apk.yml`，提交后到 **Actions → Artifacts** 下载 `beidongweiwang-debug-apk`。
