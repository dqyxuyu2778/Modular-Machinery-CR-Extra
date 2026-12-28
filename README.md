# Modular Machinery CR Extra

**0.1.28-dev** · Minecraft 1.21.1 · NeoForge 21.1.265 · Java 21 · [GPL-3.0-only](LICENSE)

Modular Machinery CR 的独立附属，提供联动舱室、机器扩展接口和配方展示。模组 ID 为 `mmcr_extra`，Java 包为 `dev.mmcrextra`。

## 安装

安装 MMCR `0.2.6+dev-9b20979ad` 和本模组。Extra 可以独立于 EOTP Core 运行。JEI、Jade 和各联动模组在运行时按需安装。更新已有世界前请备份存档，并确认同一实例中只保留一个 Extra 版本。

## 许可证

本项目的原创代码和资源采用 [GNU GPL 第 3 版](LICENSE)，仅限此版本（SPDX `GPL-3.0-only`）。第三方组件保留各自的许可，详见[第三方声明](THIRD_PARTY_NOTICES.md)。

## 0.1.28-dev 工业附魔与界面

- [工业附魔环境属性](docs/industrial-enchanting.md)支持用数据包定义属性、贡献来源和接收规则。自定义属性的 JEI 条使用定义中的 `color` 色号。
- [神化传感仓与熵传感仓](docs/mmcr-enchant-sensors.md)支持按属性区间检查非消耗条件。通用[数据包示例](examples/industrial-enchanting/README.md)可独立测试。熵的具体定义由 EOTP Core 或提供等价定义的数据包提供。
- Create 附魔工业的灌注机只使用位阶、量子化、阿卡纳。JEI 采用神化属性条，悬停显示配方区间。
- [LDLib2 客户端接口](docs/mmcr-jei-pages.md#ldlib2-可选界面)可以接入控制器和 JEI 自定义页面。

### 0.1.25-dev 扩展接口

[开发入口](docs/mmcr-integration.md) · [具名线程与配方筛选](docs/mmcr-factory.md) · [共享预算](docs/mmcr-shared-factory.md) · [结算与恢复](docs/mmcr-settlement.md) · [JEI 页面](docs/mmcr-jei-pages.md)

优先使用 MMCR 的原生机器定义、事务和展示接口。附属可按机器和配方池注册额外限制，沿用原生线程、订单和支付流程。更新已有世界前备份存档。存在待结算订单时，回退需一并恢复旧存档。

### 0.2.6 联动

- 通过 MMCR 的 InterfaceFamilyContributor 接入 ME 样板。输入使用原生隔离与支付策略，输出按资源身份和数量聚合。所有 ME 预检都在同一计划内按物理仓的槽号逐项模拟，保留九个标记槽与 AE 补货逻辑。
- 普通辉光检测和 ME 辉光消耗使用独立能力。库存变化与网络变化唤醒控制器，群系仓同一世界、区块、游戏刻共用读数。传感仓自己的采样间隔保留。批处理按当前组件快照建立索引，档位仍然实时读取。
- 端口复用原生输入隔离、按钮和文本布局。ME 样板界面保留 AE2 或 ExtendedAE 的样板槽、原生退料按钮与工具栏。仅 Extra 扩容口增加分页状态。II 型显示尚在本地、已托管、关联运行和退回状态。详见 [批处理、附件与样板](docs/mission3.md)。
- JEI 使用 RecipeDetails 与原生材料适配器。SMALL 与 MEDIUM 首行保留原生耗时，附加信息过多时悬停查看。BIG 保留神化、灵质、辉光和环境条件的专用显示。
- 编译使用 Java 21。可用 -PmmcrJar=绝对路径 指向本版 MMCR，或让 Gradle 从整合包 mods 中匹配单个文件。可用 `-PmodsDir=目录` 指向本地联动模组目录，通过 `-PiceAndFireJar=文件` 和 `-PelementalcraftJar=文件` 指定冰火与元素工艺的编译依赖。下文的历史版本记录与旧版测试报告不代表当前版本的实测结果。

0.1.11 测试版将本附属拥有的旧 `eotp_core` 舱室、资源和配方需求标识统一迁移至 `mmcr_extra`，不提供旧存档映射。升级时同时更新 examples 中的 KubeJS 脚本；旧舱室、配方和样板须按新 ID 重建。模组继续独立于 Core。见 [迁移说明与验证](docs/namespace-0.1.11.md)。下方旧版本章节描述历史行为，以本段为准。

## 条件启用

| 舱室 | 需要的联动模组 |
|---|---|
| 群系传感接口 | 无 |
| 天气、维度、月相、时间传感仓 | 无 |
| 普通源质输入、输出仓 | Thaumaturge |
| ME 源质输入、输出仓 | AE2、Thaumaturge、Thaumic Energistics CE |
| ME 流明输入仓 | AE2、Astral Sorcery、Applied Astralsorcery |
| 普通流明输入仓 | Astral Sorcery |
| 元素输入仓 | ElementalCraft |
| 灰烬能量输入仓 | Embers Reignited |
| 灵魂能量输入仓 | Goety |
| 陨星仓 | Neo Vitae（血魔法移植） |
| 辐射传感接口 | NuclearCraft Neohaul |
| 法术释放、持续法术释放仓 | Iron’s Spells ’n Spellbooks |
| 灵质输入仓 | Neo Vitae |
| 神化传感接口、熵传感仓 | Apothic Enchanting |

各原模组自身的前置也必须安装。未满足依赖的舱室不注册。发行 JAR 不注册示例机器或示例配方；可选的 5×5×5 示例在 [examples](examples/README.md) 中，由 KubeJS 独立注册。

## 原生行为

ME 输入沿用 AE InterfaceLogic、MMCR 的九槽界面和 AE 库存量编辑；标记后才拉取。普通舱室没有 JEI 标记槽。ME 在线提示复用 AE 原生提供器且去重，普通舱室没有在线或多方块组成提示。群系、辐射、神化、天气、维度、月相、时间条件参与 MMCR 原生启动检查，未满足时不接受样板发配；运行中的条件检查与原生耗时保留。条件条目只显示在配方 JEI 中，不进入搜索或 AE 样板材料。

灵质直接读取并消耗 Neo Vitae 的区块存储。神化传感仓从已成型结构的实际方块读取数据。原生三项按既有规则累计正负值，限制在 0～100 并保留一位小数。自定义属性使用定义与接收规则指定的范围和显示精度。

## 开发与验证

使用 JDK 21 和仓库内的 Gradle Wrapper。原模组 JAR 由开发者在本地提供，完整编译所需的联动依赖见 [build.gradle](build.gradle)。例如在包含所需编译依赖的 `mods` 目录旁执行以下命令（Windows 使用 `gradlew.bat`）。

```sh
./gradlew test build -PmodsDir=/path/to/mods -PelementalcraftJar=/path/to/elementalcraft.jar
```

- 也可以用环境变量 `MMCR_EXTRA_MODS_DIR` 指定依赖目录。配置阶段要求目录中的 LDLib2、AnvilCraft、Create、AE2 各有且只有一个匹配的运行 JAR。MMCR 也只能有一份匹配文件，或用 `-PmmcrJar` 单独指定。
- 编译全部联动还需要对应的可选模组。包括 Create Optical、Create Enchantment Industry、Create Dragons Plus、Botania Revived、冰火 EOTP 分支及其前置等。可用 `-PiceAndFireJar` 指定冰火文件。ElementalCraft 已放在依赖目录时可省略其单独的参数。
- 普通构建只在 `build/libs/` 生成模组与源码 JAR。不要把示例、集成测试模组、原模组 JAR 或世界放入发行包。

下面的旧版记录保留当时的实现与测试说明。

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

## 0.1.4 配方展示与混合示例

灵域仪表移除右侧说明，只在五行有效条形区域内显示对应灵质需求。流明配方展示直接调用星辉原生 SHORT_BAR 渲染器及数量悬停。辐射配方条件改为详情底部文字，不再注册虚拟条目；辐射 Jade 和舱室界面直接使用 NuclearCraft 的 Rad 单位前缀及辐射颜色。

外置 KubeJS 新增多资源泥土配方，组合两种辉光、两种意志、两种群系、两种流体、两种物品、两种药水效果，以及辐射、神化属性、FE、魔源、气压与应力。完整整合包实际样板编码与单次 CPU 下单已通过，最终产出一个泥土。机器及配方均不打入模组 JAR。

## 0.1.5 群系详情与多源质示例

群系条件移除虚拟 JEI 条目，改用 MMCR 应力/气压文本行同样的字体、缩放与图标比例：草方块图标及“群系要求”。悬停显示“群系仓所属区块内必须包含这些群系”，并列出配方所需群系。未声明群系条件的配方不显示这一行。

群系仓右键界面显示服务器实际扫描到的当前区块群系名称，支持翻页和滚轮；名称悬停可查看完整名称与注册标识。数据随区块扫描更新，Jade 计数和群系条件判断保持原逻辑。

外置多资源泥土配方增加气源质 8、地源质 4，十种 AE 材料共同编码；原有其他需求保留。

## 0.1.6 世界条件传感仓

新增四种每 6000 tick 更新缓存的传感仓，沿用 MMCR 原生配方条件运行逻辑。JEI 将四种新条件与群系条件合并为每行最多四项的分组排布，第五项自动换行。新方块与需求使用 `mmcr_extra` 命名空间；旧仓室 ID 和行为保持兼容。配置、时间区间和月相编号见 [使用说明](docs/world-sensors.md)。

## Native energy input hatches (0.1.7)

Ordinary Astral Sorcery lumen, ElementalCraft container/pipe input and Embers receiver input are optional integrations. See [native input hatches](docs/native-input-hatches.md) for original-mod APIs, JEI presentation and external KubeJS examples.

## 0.1.9 灵魂能量、陨星与原生条件发配

增加 Goety 原生灵魂能量输入仓和使用血魔法坠星实现的陨星仓，包含对应 JEI、Jade 与界面。七类传感条件参与 MMCR 原生启动检查：条件未满足不接受样板发配；原生运行检查和耗时保留。

配置与腾炎仪式见 [灵魂能量和陨星使用说明](docs/soul-meteor-ritual.md)，完整整合包测试结果见 [0.1.9 验收记录](TEST_0.1.9.md)。示例机器与配方仍位于 `examples/kubejs`，不打入发行 JAR。

## 0.1.10 批处理与样板接口

新增批处理仓、可选附属多方块、超级ME样板接口（144 槽），以及 9／36／144 槽的二型样板接口。二型缓存未执行的订单材料，并使用原生返回库存退料。普通 36 槽沿用 MMCR 本体的扩展样板接口，不重复注册。界面复用 AE2/EAE，144 槽分页显示。

配置与 KubeJS 示例见 [使用说明](docs/mission3.md)，实际验收记录见 [测试报告](TEST_0.1.10.md)。示例机器和配方不打入 JAR。
