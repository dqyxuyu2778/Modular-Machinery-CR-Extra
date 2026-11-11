# Modular Machinery CR Extra

Minecraft 1.21.1 / NeoForge 21.1.265。独立的 Modular Machinery CR 附属，mod ID：`mmcr_extra`，Java 包：`dev.mmcrextra`。不依赖 EOTP_core。

## 安装

安装 MMCR 0.1.7 和本模组。JEI、Jade 与各联动均可选。原整合包升级时，同时将旧 EOTP_core 0.0.1 替换为配套的 EOTP_core 0.0.2；旧版包含同名舱室，不能与本附属并用。

为兼容已放置方块、方块实体、配方、控制器及已编码样板，已发布内容继续使用 `eotp_core:mmcr_*` 和既有需求标识。这些舱室内容由本附属注册，保留标识不代表依赖 core。新创造栏、网络协议、菜单和模组标识使用 `mmcr_extra`，Jade 显示 Modular Machinery CR Extra。

## 条件启用

| 舱室 | 需要的联动模组 |
|---|---|
| 群系传感接口 | 无 |
| 普通源质输入、输出仓 | Thaumaturge |
| ME 源质输入、输出仓 | AE2、Thaumaturge、Thaumic Energistics CE |
| ME 流明输入仓 | AE2、Astral Sorcery、Applied Astralsorcery |
| 辐射传感接口 | NuclearCraft Neohaul |
| 法术释放、持续法术释放仓 | Iron’s Spells ’n Spellbooks |
| 灵质输入仓 | Neo Vitae |
| 神化传感接口 | Apothic Enchanting |

各原模组自身的前置也必须安装。未满足依赖的舱室不注册。发行 JAR 不注册示例机器或示例配方；可选的 5×5×5 示例在 [examples](examples/README.md) 中，由 KubeJS 独立注册。

## 原生行为

ME 输入沿用 AE InterfaceLogic、MMCR 的九槽界面和 AE 库存量编辑；标记后才拉取。普通舱室没有 JEI 标记槽。ME 在线提示复用 AE 原生提供器且去重，普通舱室没有在线或多方块组成提示。配方条件保留 MMCR 原生耗时与运行检查，不阻止样板发配。条件条目只显示在配方 JEI 中，不进入搜索或 AE 样板材料。

灵质直接读取并消耗 Neo Vitae 的区块存储。神化数据从已形成结构的实际方块读取原生附魔数据，先累计正负值，再限制在 0～100，保留一位小数。

## 开发与验证

原模组 JAR 只作只读依赖。源码、临时文件、缓存、构建和测试均保存在 D 盘。当前开发环境复用相邻 EOTP_core/tools/environment.ps1 与现有 Gradle。`assemble` 构建发行包；`src/probe` 仅用于独立依赖测试，不打入发行 JAR。完整整合包仍是功能验收环境。

## 0.1.1 神化展示更新

神化属性条件使用 Apothic Enchanting 本体的贴图、属性条长度计算、颜色及悬停文本，显示在 MMCR 的配方详情中；仅声明神化属性条件的配方出现该面板。原神化虚拟 JEI 条目已移除。Jade 使用“当前机械属性”标题，并按本体颜色显示机器绝对数值，不使用“+”贡献量格式。其他舱室、core 与配方运行逻辑保持原样。

## 0.1.2 条件条目归属修正

群系条件和辐射条件的 JEI 资源标识、唯一标识、插件标识及翻译键迁入 mmcr_extra，悬停显示 Modular Machinery CR Extra。已有配方的条件类型标识保留以兼容；这两类条目仍只在配方中显示，不进入 JEI 搜索或样板材料。其他机器和 core 不改。

## 0.1.3 灵域仪表与外置示例

灵域配方 JEI 改用 Neo Vitae 灵域测量仪的原生五色仪表贴图与顺序，表示配方需要的灵质数量，悬停读取精确数值。仅声明灵质需求的配方显示；不再注册灵质虚拟条目。神化属性条同时存在时使用原生 MMCR 详情分页，保留原生耗时。

发行 JAR 已删除测试多方块、九条示例配方及示例专用标签。它们改为可选 KubeJS 示例，见 [安装说明](examples/README.md)。

## 从源码构建

需要 JDK 21。提供包含所有编译联动依赖的合法本地 `mods` 目录：MMCR、AE2、NeoEcoAE、Applied Astralsorcery、Thaumic Energistics CE、Singularity Iteration、Thaumaturge、NuclearCraft Neohaul、Iron’s Spells、JEI、AE2 JEI Integration、Astral Sorcery、Jade、Applied Effect、Ars Nouveau、Neo Vitae、Apothic Enchanting 和 Placebo。运行时联动仍按需启用；编译需要相应 API。原模组文件不包含在本仓库中。

```sh
./gradlew assemble -PmodsDir=/absolute/path/to/mods
```

Windows 使用 `gradlew.bat`。也可设置 `MMCR_EXTRA_MODS_DIR`。缓存位置可用 `GRADLE_USER_HOME` 指定。产物位于 `build/libs/`，仅安装非 `sources` 的 JAR。项目不附带整合包、存档、凭证或第三方模组 JAR。
