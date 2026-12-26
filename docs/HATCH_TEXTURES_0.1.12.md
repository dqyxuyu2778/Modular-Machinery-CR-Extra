# 舱室材质覆盖层 · 0.1.12-dev

本轮把 25 个 Extra 舱室/样板接口接入独立透明覆盖层。改动仅限客户端模型、贴图和版本号。

## 渲染方式

- 普通舱室：6×6 中央图案置于 16×16 RGBA 透明贴图内，之后叠加原版 mmcr:block/overlay/direction/input 或 output；原版动画继续独立加载。
- ME 舱室：先使用原版 ae2_input / ae2_output 框架，再叠加中央联动图案。
- 样板接口：9 槽沿用原版样板框架，36/144 槽沿用原版扩展框架；独立透明层表示超级/二型区别。
- 底纹仍由 MachineAppearanceSpec.defaults().formedPortTextureSource() 提供，使用 MMCR 原有 dynamic_port_overlay 加载器。
- 未指定固定底纹，未覆盖 assets/mmcr 资源，未修改 Athena。连接后的机壳外观继续由 MMCR 的 PORT_TEXTURE_SOURCE / PORT_LINKED 路径处理。
- 自定义机器原有底纹选择、舱室渲染面数、UI、Jade、能力、资源发配及配方逻辑均未修改。

## 资源

正式纹理位于 src/main/resources/assets/mmcr_extra/textures/block/overlay/port/。
第二版 imagegen 预览用于图案来源；制作时仅整理中央图案的像素规格，不使用 AI 绘制的机壳。
方向框、ME 框架均运行时引用 MMCR 原资源，不随本包复制。

## 验证

2026-11-18 执行离线 Gradle build 成功；24 项已有测试通过。
逐项检查 25 个方块模型对应纹理、16×16 尺寸、二值透明度及透明边界，所有原版纹理引用均可在当前 MMCR 0.1.7 JAR 中解析。
与 0.1.11-dev JAR 比较，变化的类仅为 CorePortModels 和 ExtraPatternModels。

本轮未安装到整合包、未启动游戏。因此不能将静态叠层预览或上述测试作为实际游戏中的 CTM、资源重载和渲染验收结果。
候选包与校验记录：dist/0.1.12-dev-hatch-textures/。
