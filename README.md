# BG8LNG CW 训练（Android）

一个受 [LCWO — Learn CW Online](https://lcwo.net/) 训练方法启发的离线摩尔斯电码训练 Android 应用，由业余无线电爱好者 **BG8LNG** 独立开发。界面、音频、评分、数据存储全部在本机完成，不需要账号、服务器或网络。LCWO 是 Fabian Kurz（DJ5CW）等人维护的优秀在线平台，欢迎前往原站体验；本项目是 BG8LNG 的个人非官方项目。

> **v1.1.1 更新**：「模拟真实 CW 通联」的屏幕单键/双键发报改为按下即响的实时侧音。声音由 `AudioTrack` 逐采样合成正弦波，不使用任何录音素材；单键按当前 WPM 的 CW 时序判定并补足最短点/划长度，双键按下即触发对应点/划，连续输入按 CW 时序排队发声。
>
> **v1.1.0 更新**：新增「模拟真实 CW 通联」训练——模拟台自动发报；抄错会降低速度，连续失败会更换呼号；可设置模拟干扰台；回复支持屏幕单键/双键发报或文字输入发报。Koch 学习练习改为答对自动播放下一个字符、答错提示并重播，与 Morse Machine 的操作方式一致。Koch 听抄检测、代码组听抄和文本抄收新增「本次字符候选 / 键盘输入」两种输入方式。听抄检测、代码组/文本抄收、单词/呼号听写、Morse Machine 和模拟通联均支持背噪与音调随机强弱变化。
>
> **v1.0.5 更新**：Android 包名改为 `com.bg8lng.cwtrainer`；由于包名变更，旧版无法直接覆盖升级，请先卸载旧版再安装 v1.0.5，应用内训练记录会重新开始。应用名称与功能同 v1.0.4。
>
> **v1.0.4 更新（首个公开版本）**：应用名称改为「BG8LNG CW 训练」，以更清楚地表明这是 BG8LNG 的独立项目；公开仓库不包含任何发布签名密钥；补充第三方组件与图标许可证声明；发布构建支持在本机私有签名配置下完成。v1.0.3 的 Koch 学习模式、多选听音辨认与学习时长累计功能均保留。

## 功能

| 模块 | 说明 |
| --- | --- |
| Koch 课程 | 按 LCWO 的 41 字符 Koch 顺序设置 40 课。每课默认进入「学习练习」：新字符电码与试听、本课字符试听、随机听音辨认练习。听音辨认会列出本课所有可能字符选项；答对后自动播放下一个字符，答错会提示并自动重播（不计入课程成绩）。学完后切换到「听抄检测」，随机生成 5 字符组，1/2/3/5 分钟可选，准确率达到 90% 可进入下一课，下一课自动回到学习模式。检测输入可选择本次字符候选或键盘输入。 |
| Morse Machine | 听单个字符并作答；按 `错误权重²` 自适应出题，答对降低权重，答错/跳过提高权重。支持课程 ±、速度 ±、重置权重、字符点选，以及背噪/音调随机强弱等高级听抄选项。 |
| 代码组听抄 | 字母、数字、混合或自定义字符集；按设定时长生成完整字符组，听完后输入核对；输入可选择本次字符候选或键盘输入，并支持高级听抄选项。 |
| 模拟真实通联 | 模拟台以 CQ 呼叫并隐藏呼号，用户用屏幕 CW 发报（单键或双键）或文字输入回复对方呼号。单键/双键按下即响，侧音由 `AudioTrack` 实时合成（不使用录音）；单键按当前 WPM 判定点/划并补足最短时长，双键按点/划时长排队发声。抄错会降低对方发报速度，连续失败后对方更换呼号；可设置初始速度、降速步进、换呼号阈值和模拟干扰台强度。 |
| 单词听写 | 常用英语词或业余无线电词库，10/20/30 题；即时反馈，结束后显示错题并支持「重练错词」，支持高级听抄选项。 |
| 呼号听写 | 生成类似 `DL1ABC`、`K7XYZ` 的模拟呼号，同样支持错题重练。 |
| 文本抄收 | 输入自己的文本，先听后写；答案忽略空格，自动按 Levenshtein 对齐显示错误位置；支持候选/键盘输入与高级听抄选项。 |
| 文本转 CW | 预填 `CQ CQ DE BG8LNG K`；实时显示 `. -` 电码、字符数、预计时长，可播放并复制电码。 |
| Morse 字符表 | 字母、数字、标点分类速查；点击任意字符试听当前音调和速度。 |
| 统计与今日目标 | 累计时长与今日目标来自训练页面实际停留学习时间（Koch 学习/听抄、代码组、听写、Morse Machine、模拟通联），不再只在完成一次听抄检测后才计入；另有字符/准确率、连续打卡、近 7 天柱状图、最弱字符掌握度、最近 30 条练习历史。 |
| 设置 | 字符速度、有效速度（Farnsworth）、音调、音量、CQ 试听、每日目标、屏幕常亮、触觉反馈、浅色/深色/跟随系统主题、数据重置。 |

## 参照 LCWO 的关键规则

- **Koch 顺序**：`K M U R E S N A P T L W I . J Z = F O Y , V G 5 / Q 9 2 H 3 8 B ? 4 7 C 1 D 6 0 X`；第 1 课为 K、M，第 2–40 课每课增加一个字符。
- **默认发报参数**：字符速度 20 WPM，有效速度 15 WPM，音调 800 Hz（与 LCWO 默认值一致）。
- **时序**：dit = 1.2 / 字符速度 秒；dah = 3 dit；字符内间隔 1 dit；字符之间 3 个间距单位；单词之间 7 个间距单位。Farnsworth 间距单位使用 LCWO/jscwlib 的拟合公式：
  `unit = (1.2 / 有效速度) × (2.5 − 1.5 / (字符速度 / 有效速度)^1.25)`，有效速度等于字符速度时退化为标准间隔。
- **评分**：空格不参与错误统计，发送与接收字符用编辑距离对齐，因此漏掉一个字符不会导致后面全部错位；错误位置在对照区用红底标出。逐组结果按发送分组统计错误数。
- **Morse Machine 权重**：初始 100；首次答对乘以 0.9 向下取整（下限 10），答错 +3、跳过 +5（上限 100）；下一次字符按权重平方加权抽取。
- **未实现**：LCWO 的账号、论坛、聊天、排行榜、在线课程进度同步、QTC 交换等联网/社区功能。呼号与词库为应用内置的离线模拟数据。
- **示例呼号**：设置页试听与「文本转 CW」的初始示例统一使用 `CQ CQ DE BG8LNG K`。

## BG8LNG 二次开发简介

LCWO（Learn CW Online）是由 Fabian Kurz（DJ5CW）等业余无线电爱好者开发的在线摩尔斯电码学习平台，采用 Koch 方法，提供系统课程、代码组、单词/呼号训练、Morse Machine、Text2CW 等工具，源码以 GNU AGPL 3.0 开源发布。

本应用由业余无线电爱好者 BG8LNG 在 LCWO 的训练理念和公开算法基础上，面向 Android 手机与平板进行离线二次开发：重新实现了 Morse 音频合成、Koch 40 课（学习练习与听抄检测）、Morse Machine、单词/呼号听写、文本抄收、文本转 CW、字符表、统计与设置，全部数据保存在本机，无需账号或网络。「关于」页面内有同样的介绍。

## 手机 / 平板自适应

- 导航：`sw600dp` 以下使用底部导航栏，`sw600dp` 及以上使用 Material 3 `NavigationRail`。
- 首页顶部 Koch 蓝色大卡片：点击「继续练习」进入该课的「学习练习」模式；学习新字符后可在页内切换到「听抄检测」。检测通过后「下一课」会先进入下一课的学习模式。
- 内容：首页、统计、学习总览在 `w840dp` 及以上改为双栏；练习页（Koch、代码组、听写、Morse Machine、模拟通联、文本转 CW、设置）在 `sw720dp` 及以上改为左右双栏。
- 网格：课程和字符表分别为 3 列（手机）/ 5–6 列（平板）；训练方式卡片为 1 列/2 列自动切换。
- 横屏/竖屏：练习 Activity 处理配置变化，旋转时不会打断已生成的听抄内容；返回主界面时自适应布局按新宽度重新加载。
- 所有内容支持浅色/深色主题、系统字体缩放与横屏软键盘弹出（`adjustResize`）。

## 技术栈

- Java 17 + AndroidX（AppCompat、Material Components 1.12、RecyclerView、ConstraintLayout）
- 最低 Android 8.0（API 26），目标 API 34
- `AudioTrack` 实时合成正弦波音频，按采样点写入点划与间隔；播放进度读取实际播放头位置
- SharedPreferences + JSON 持久化（无需 Room / 网络权限）

## 项目结构

```
app/src/main/java/com/bg8lng/cwtrainer/
  core/         Morse 表、时序、评分、分组生成、Koch 课程、Morse Machine、词库/呼号
  audio/        MorsePlayer（AudioTrack 音频引擎）
  data/         SettingsStore、ProgressStore、SessionRecord
  ui/           Activity、Fragment、Adapter、自定义 View
  util/         Haptics
app/src/main/res/
  layout/ layout-sw720dp/ layout-w840dp/   手机/平板布局
  values/ values-night/ values-sw600dp/ values-sw720dp/
app/src/test/java/...                       核心算法单元测试
```

## 构建

```bash
# JDK 17 + Android SDK（platforms;android-34、build-tools;34.0.0）
git clone https://github.com/bg8lng/bg8lng-cw-trainer.git
cd bg8lng-cw-trainer
./gradlew assembleDebug        # 调试包：app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease      # 发布包：app/build/outputs/apk/release/app-release.apk
./gradlew testDebugUnitTest    # 核心算法测试
```

`local.properties` 中的 `sdk.dir` 指向本机 Android SDK。当前开发机是 arm64 Linux，Android 官方 Maven 的 `aapt2` 只有 x86_64，因此在 `~/.gradle/gradle.properties` 中设置了
`android.aapt2FromMavenOverride=/opt/android-sdk/arm64-tools/aapt2-extract/aapt2`，并将 SDK `build-tools/34.0.0/zipalign` 指向系统 arm64 `zipalign`；在普通 x86_64 开发机上可移除这两项本地设置，直接用标准 Android SDK 构建。

**仓库不包含签名密钥。** 需要签名发布时，自行生成 keystore 并准备本地 `keystore.properties`（该文件及 `keystore/` 已被 `.gitignore` 排除，`storeFile` 相对该 properties 文件所在目录解析；也可用环境变量 `LCWO_KEYSTORE_PROPERTIES` 或 Gradle 属性 `-PlcwoSigningProperties=...` 指向仓库外的私有配置）：

```properties
storeFile=keystore/release.jks
storePassword=你的口令
keyAlias=你的别名
keyPassword=你的口令
```

未提供签名配置时 `assembleRelease` 生成未签名 APK。调试包与发布包的包名分别为 `com.bg8lng.cwtrainer.debug` 和 `com.bg8lng.cwtrainer`。v1.0.4 及更早版本使用不同包名，无法直接覆盖升级；v1.0.5 及之后包名一致，可直接覆盖升级。

### 验证

- 47 项单元/界面测试全部通过：23 项核心算法测试（Morse 时序、Farnsworth、评分对齐、Koch/Morse Machine/词库/呼号生成、单键发报点划时序）、10 项 Robolectric 界面启动测试（手机底部导航、平板 NavigationRail、全部练习页面、双栏布局与首页快捷入口、模拟通联页面）和 14 项流程行为测试（Koch 学习模式与自动推进、候选输入、高级听抄选项、Koch 判分/升级/回到学习模式、代码组保存、Morse Machine 作答、模拟通联答错降速/换呼号、单键按下即响与点划时序、双键按下即触发、Text2CW 实时转换与默认 BG8LNG 示例、设置回显）。
- Android Lint：0 error；仅有未使用资源、性能提示等 warning。
- 发布 APK（v1.1.1，versionCode 8）约 5.0 MB，minSdk 26 / targetSdk 34，使用 APK Signature Scheme v2 签名并通过 `zipalign` 校验。

## 许可与致谢

本应用为独立实现，参考了 LCWO 的 Koch 课程、Morse Machine 思路、训练模式与 Farnsworth 参数，以及 jscwlib 的间距经验公式。LCWO 由 Fabian Kurz（DJ5CW）及贡献者开发，以 GNU AGPL 3.0 发布；本应用同样以 **GNU AGPL 3.0** 发布，详见 [LICENSE](LICENSE)。

第三方组件、来源说明和许可证见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) 及 `third_party/` 目录。应用名称、Logo 与界面设计由 BG8LNG 创作；部分操作图标采用或改写自 Google Material Icons（Apache-2.0）。LCWO 的名称及相关权利归其作者与贡献者所有，本项目感谢 LCWO 与 jscwlib 带来的启发。
