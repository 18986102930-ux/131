# 口算训练 (MentalMathTrainer) — 零本地环境云端打包 APK 指南

本压缩包已内置 GitHub Actions 自动构建配置（`.github/workflows/build-apk.yml`），无需安装 Android Studio，几分钟即可在云端免费生成 `.apk` 安装包。

## 云端生成 APK 步骤

1. 登录 [GitHub](https://github.com)（没有账号可免费注册），点击右上角 **`+` → New repository** 新建一个仓库（Public 或 Private 均可）。
2. 解压本压缩包，进入 `MentalMathTrainer` 文件夹内部。
3. 在新建的 GitHub 仓库页面点击 **uploading an existing file**，把 `MentalMathTrainer` 文件夹里的全部文件和子文件夹（包含隐藏文件夹 `.github`）拖进去上传，点击 **Commit changes**。
   > **提示**：如果在电脑上直接拖拽上传看不到 `.github` 文件夹，可以先上传其余文件，再在 GitHub 网页点 **Add file → Create new file**，路径填 `.github/workflows/build-apk.yml`，把本包内 `.github/workflows/build-apk.yml` 的内容粘贴进去并提交。
4. 点击仓库顶部的 **Actions** 标签页，会看到 **Build Android Debug APK** 正在运行（通常 2–4 分钟；如果没有自动触发，点进去点击 **Run workflow**）。
5. 构建变绿完成后，点进该次运行记录，在页面底部的 **Artifacts** 区域点击 **`MentalMathTrainer-debug-apk`** 下载压缩包，解压得到 `app-debug.apk`，传到安卓手机点击安装即可（安装时如提示“未知来源应用”，允许即可）。

## 已实现的全部功能规则

1. 随机生成 `0–100` 的加减乘除口算题，并在乘除法题库中加入了 **1 位数（1–9）与 3 位数（100–999）**及 **2 位数（10–99）与 3 位数（100–999）**的双向乘除题（如 `5 × 210`、`25 ÷ 340`、`340 ÷ 25` 等）；除法排除 `0`，乘除法排除结果为 `0` 的题目。
2. 减法允许负数结果。
3. 答案为整数（加减乘及整除除法）时必须精准输入；答案为小数时四舍五入保留两位小数展示，判分以原始高精度结果为准：结果 ≥ 0.1 时相对误差 ≤ 1% 判绿，结果 < 0.1 的极小数时绝对误差 ≤ 0.005 判绿，否则判红。
4. 展示正确答案与具体相对误差值，答对后默认 1.8 秒自动切换下一题（可点击跳过等待或调整时长）；答错时停留在当前题，核对完正确答案后手动点击「下一题」继续。
5. 顶部可自由勾选只练某几种运算，内置含负号与小数点的专用键盘。
6. 训练统计与弱项诊断自动本地保存，分析耗时最久与最易出错的题型，并支持一键专项训练。
