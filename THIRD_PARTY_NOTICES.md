# 第三方组件与来源声明

本项目以 GNU AGPL 3.0 发布（见 [LICENSE](LICENSE)）。除本项目自行编写的代码外，
还使用或参考了下列第三方作品。完整许可证文本保存在 `third_party/` 目录。

## 运行时依赖与界面资源

| 名称 | 用途 | 许可证 | 版权/来源 |
| --- | --- | --- | --- |
| AndroidX（Core、AppCompat、Activity、Fragment、RecyclerView、ConstraintLayout） | Android 基础组件 | Apache-2.0 | The Android Open Source Project，https://developer.android.com/jetpack/androidx |
| Material Components for Android | Material 3 界面组件 | Apache-2.0 | The Android Open Source Project / Google，https://github.com/material-components/material-components-android |
| Material Design Icons | 部分操作图标（采用或改写） | Apache-2.0 | Google，https://github.com/google/material-design-icons |

Apache-2.0 全文见 `third_party/Apache-2.0.txt`。

## 参考或改写的开源项目

| 名称 | 方式 | 许可证 | 版权/来源 |
| --- | --- | --- | --- |
| LCWO — Learn CW Online | 参考其 Koch 课程顺序、Morse Machine、训练模式与 Farnsworth 参数；本项目为 BG8LNG 独立开发的非官方实现 | GNU AGPL 3.0 | Fabian Kurz（DJ5CW）及贡献者，https://github.com/dj1yfk/lcwo · https://lcwo.net/ |
| jscwlib | 采用其 Farnsworth 间距经验公式 | MIT | © 2020 Fabian Kurz, DJ1YFK，https://github.com/dj1yfk/jscwlib |

jscwlib 的 MIT 许可证全文见 `third_party/jscwlib-MIT.txt`。
LCWO 是 Fabian Kurz（DJ5CW）及贡献者维护的项目；本应用是 BG8LNG 独立开发的非官方项目，感谢 LCWO 的启发。

## 仅用于测试的依赖

| 名称 | 许可证 | 来源 |
| --- | --- | --- |
| Robolectric | MIT（部分文件 Apache-2.0） | https://github.com/robolectric/robolectric · 许可证见 `third_party/Robolectric-LICENSE.txt` |
| JUnit 4 | Eclipse Public License 1.0 | https://github.com/junit-team/junit4 |
| AndroidX Test | Apache-2.0 | https://developer.android.com/jetpack/androidx |

Android SDK、Gradle 与 Android Gradle Plugin 仅作为构建工具使用，未包含在本仓库的
源代码分发中；其各自许可证以官方发布为准。
