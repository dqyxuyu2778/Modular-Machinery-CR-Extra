# MMCR Extra 注入与原生扩展点审计

基准为 NeoForge 21.1.265、Minecraft 1.21.1、MMCR 0.2.6+dev-9b20979ad（SHA-256 `970e4b04c545a924972f8b5985e1ea5d1898dbc7914b8a03e8c2d9d7797b1de9`）。包名以下相对 `cn.howxu.mmcr`。以启动时真实进入的路径为准。普通 Java public 可见性不构成稳定 API。

本次检查了 `api`、`publicapi`、`internal.runtime`、`internal.registration`、`internal.tile`、`compat.appliedenergistics2`、`compat.kubejs` 和 `compat.jei`。旧版 24 个通用、14 个客户端注册。合并 2 个整类后新增 9 个通用和 2 个客户端，合计 33 个通用、14 个客户端。含依赖存在时才生效的入口。各项目一起统计时还要排除互斥的后备实现。

## 原生能力与边界

| 分级 | 判断 |
|---|---|
| A | 稳定上游 API 完全等价，可删除注入。逐项追踪后本版没有整类可照此删除。已有 AE2 `GenericStackInv.getFilter` 取代了原读访问器。公开的 MMCR `FactoryOptions.thread` 已是线程声明的首选。 |
| B | 部分复用，保留协议或时序需要的少量适配。 |
| C | 相似的接口处于不同阶段，或不能表示原功能，保留。 |
| D | 通过已有能力或共享入口消除重复。 |
| E | 上游无足够的公开能力，由附属提供可复用机制。 |

1. **声明与运行**。公开声明经 `FactoryOptions.thread` 形成 `FactorySpec.ThreadSpec`。启动用 `MachineRegistration` 只携带线程数。锁定版本的 `MachineDefinitionConverter` 暂不接受带名字的启动定义，`MachineStructureRegistry.toRuntimeMachine` 给出空列表。动态转换存在不代表启动走该方法。通过公开定义提供者在正常注册期保留缺失的 `FactoryThreadSpec`，实际机器返回的非空定义始终优先。新建和读档都走同一解析。详见 [工厂](mmcr-factory.md)。
2. **资源与结算**。优先用 `RecipeHooks`、`RequirementHandler`、`RequirementExecutionPolicy`、原生快照与预留。beforeStart 能改需求，beforeFinish 能改产出。前者在实际扣料之前，后者会早于输出堵塞，且堵塞后可能复用已准备的交付清单。两者均不能证明外部资源已到账。只在真实付款、恢复和交付边界使用 [结算入口](mmcr-settlement.md)。原生 `PlanningReservations` 预占持续输出仓，防止同批多个请求占用同一仓。
3. **环境与传感**。`EnvironmentSnapshot`、`EnvironmentCondition` 可以表示无仓环境条件。上游维度、群系、天气和时间条件以机器为观察点，不能等价替代实体仓位置、标签与多值匹配。传感器按 `SensorPlan.Admission` 声明，在计划和提交前检查。传送门按维度、区块查询。原生 `perTickRequirements` 排除了环境条件，需要保留持续检查。详见 [传感与附件](mmcr-attachments-and-sensors.md)。
4. **样板**。`api.compat.appliedenergistics2.BulkPatternProvider` 提供份数建议。预检不等于预留。无材料的 `probeHostedPattern` 不会走输入规划，有材料的 `previewHostedPattern` 不允许已忙的生产线。II 型排队须检查仓和控制器双向绑定、`supportsPatternRecipe`、`effectivePatternRecipe`、`patternOutputsMatch`、模式和传感器。入队时不缓存有效配方或资源支付结果。出队实际付款仍由原生托管接口处理。详见 [缓冲样板](mmcr-buffered-patterns.md)。
5. **展示**。`RecipeInformationRegistrar`、`RecipeLayoutRegistration`、`OutputKind`、`OutputExtension` 和 `TypePresentation` 用于静态信息、预设尺寸、原生输出描述。现有 `RecipeDetails` SPI 已提供详情行。动态图层、条件悬停、跨槽背景及旧式输出的控制器和 Jade 标签仍需要客户端适配。端口优先用 `PortDefinitionRegistry`，能力注册不等于自定义菜单、动态选区和 ME 过滤。见 [客户端边界](mmcr-client-extension-audit.md) 和 [页面注册](mmcr-jei-pages.md)。
6. **脚本**。现有 `requireAlfheimPortal` 最终委托给 `MachineRecipeBuilderJS.addRequirement`。KubeJS 2101.7.2-build.377 的绑定能增加全局对象和类型包装器，不能使现有上游 builder 原地获得相同的链式成员、重载和返回类型。直接换全局函数会破坏老脚本。

## 全部 38 个原始类

| 侧别 | 原始类 | 目标 | 判定 | 理由 |
| --- | --- | --- | --- | --- |
| 通用 | `SpellStartGateMixin` | `CraftingRuntime` | C | 自动准备与样板 planStartInputs 的整机互锁。原生 checkStart 只遍历相应要求，不能覆盖同机另一份配方。仅铁魔法加载。 |
| 通用 | `CoreInventoryFilterAccessor` | `GenericStackInv` | B | AE2 公开 getFilter，已移除读访问器。现存实例 setFilter 为 protected，保留写入口。 |
| 通用 | `CoreInterfaceMenuPolicyMixin` | `InterfaceMenuSlots` | C | canSetAmount 只认内建 InputInterfaceBlockEntity。额外接受支持标记的 ME 输入仓，数量和封包由原菜单处理。 |
| 通用 | `CorePatternEssentiaSupportMixin` | `PatternProviderLogic` | C | 桥接模组注入 essentiaSupportEnabled()Z 后补主机资格，保留配置和卡。要求 AE2、Thaumaturge 及其桥。 |
| 通用 | `ExtraPatternTypeMixin` | `IOPortBlockEntity` | C | typeForKind 只查内建 BES，final 样板实体构造必须经过这里。 |
| 通用 | `ExtraPatternMenuMixin` | `AE2MenuTypes` | C | typeFor 需同时覆盖打开及子菜单返回。原分支只接收内建和专有扩展。 |
| 通用 | `BufferedCraftingMixin` | `PatternInterfaceCraftingMachine` | C | pushPattern、suggestPatternCopies 继续委托 MMCR 真正调度及托管。二型增加繁忙排队、真实端口反向链接、即时传感条件复查与 FIFO，资源族 SPI 只转换材料。 |
| 通用 | `BufferedPatternEntityMixin` | `PatternInterfaceBlockEntity` | C | 事件唤醒、存档和携带物处理。第三方 ME 存储插入回调内拆仓时，延后该仓的实体掉落，根据退款返回后的实际余额写回托管材料。 |
| 通用 | `IntegratedControllerMixin` | `MachineControllerBlockEntity` | D | effectiveFactoryThreadLimit 的统一返回值上限合并固定线程和集成控制器。合并红石暂停、输出空间唤醒和设置刷新。三种非精确样板入口通过上游 guard 在交付给引擎前复查工作模式。 |
| 通用 | `IntegratedComponentsMixin` | `ComponentRuntime` | D | 统一 maxParallelism 返回值，区分共享物理预算与批量时长。保留 hasFactoryScheduler。原物理上限和集成上限先组合，基础预算不乘批量倍率。 |
| 通用 | `SharedFactoryLedgerMixin` | `ControllerRecipeRuntime` | D | collect 同点合并机器准入与同优先级轮换。共享工厂经上游的有序捕获路径，避免异步再排序。原生 occupied、track 和 freeSlots 仍归上游。 |
| 通用 | `SharedFactoryRoundMixin` | `ControllerRecipeRuntime$Round` | C | 唯一 submitRecipeCandidate 调用临时约束本轮报价，不绑定 javac 合成方法编号。 |
| 通用 | `SharedFactoryQuoteMixin` | `CraftingRuntime` | D | 合并 submitCandidate 请求、输入定价前上限。样板确认另走 reservePatternStart，按阶段收窄，临近提交再校验共享剩余额度。 |
| 通用 | `SharedFactoryRestartMixin` | `ControllerRecipeRuntime$Process` | C | ended 只协调共享调度重新竞争的时机，不改普通任务资格。 |
| 通用 | `BatchParallelismMixin` | `ComponentRuntime` | D | 移走重复 maxParallelism。保留组件变化索引和 modifierList 的动态批量修饰器。 |
| 通用 | `BatchCraftingMixin` | `CraftingRuntime` | B | 沿用原生 EffectiveRecipe 及 PreparedStart。需在样板预取与普通报价分别绑定时长。 |
| 通用 | `AttachmentControllerMixin` | `MachineControllerBlockEntity` | B | 使用上游结构候选和修饰器定义。只补附加结构选择、计数及结构变动唤醒。 |
| 通用 | `CandidateViewMixin` | `MachineControllerBlockEntity$CandidatePattern` | C | 读取候选 pattern、compiled 和 rollFacing。公开的结构定义没有这一轮动态候选。 |
| 通用 | `PatternPagesMixin` | `PatternInterfaceMenu` | C | 菜单初始化、合法翻页、余额及权限检查后的返还。已核实新回调是实例方法。 |
| 通用 | `SensorAdmissionMixin` | `MachineControllerBlockEntity` | B | 复用原生输入规划，补 probeHostedPattern 无输入快照时的只读条件。 |
| 通用 | `RevivedBridgeMixin` | `BotaniaBridgeBootstrap` | C | 在原 Botania 分支类链接之前选择 Revived。 |
| 通用 | `RevivedPortalPoolsMixin` | `AlfheimPortalBlockEntity` | C | 游戏实体的底座、魔力与关闭事件。原生配方 API 无这些事件。 |
| 通用 | `PortalRuntimeMixin` | `CraftingRuntime` | C | timerOnly 与 beginTickAttempt 时机分离，持续传送门条件需要逐 tick 检查。 |
| 通用 | `RevivedPortalScriptMixin` | `MachineRecipeBuilderJS` | C | 保留 MachineRecipeBuilderJS.requireAlfheimPortal 的已有 KubeJS 入口和签名。 |
| 客户端 | `CorePortModelMixin` | `RuntimeMachineModelRegistry` | D | 一个 definition(Block) 返回点补普通仓与 AE 样板图层。外部已有定义优先。 |
| 客户端 | `CoreNativeUpgradePanelMixin` | `WidgetContainer` | C | 仅在两个同名升级面板且已有源质提示时避免重复添加。 |
| 客户端 | `ExtraMetadataRecipePresentationMixin` | `MachineRecipeCategory` | B/D | 保留 RecipeDetails SPI。入口按物理池保留自定义命中区，命中详情时选择灵气单元格，尾部给动态仪表追加绘制与悬停。 |
| 客户端 | `AuraFixedTooltipMixin` | `FixedRecipePage` | C | 固定页读取 RecipeText，左边距 8 像素，详情命中不经过标准大页。 |
| 客户端 | `AuraDetailTooltipMixin` | `MachineRecipeCategory` | D | 删除独立类。第一处 Row.tooltip 是详情，后两处为魔力。 |
| 客户端 | `ExtraMetadataRecipeLayoutMixin` | `MachineRecipeLayout` | B | 原生 metadataPages 负责分页，行高、说明起点和可变页面调整仍需薄注入。 |
| 客户端 | `ExtraSlotPositionAccessor` | `Slot` | C | 按资源包实际首屏锚点定位后续槽位，Slot.x/y 无稳定写接口，仅 AE2 客户端。 |
| 客户端 | `ExtraPatternModelMixin` | `RuntimeMachineModelRegistry` | D | 删除独立类。AE2 可用才进入 ExtraPatternModels.match。 |
| 客户端 | `PatternPageScreenMixin` | `PatternInterfaceScreen` | C | 客户端页按钮、init 后布局及标题刷新与服务端菜单分开。 |
| 客户端 | `PatternRefundTooltipMixin` | `PatternRefundButton` | C | 原生返还按钮读取本地、托管、运行、返还和不可读状态。 |
| 客户端 | `ExtraOutputLabelMixin` | `OutputFormats` | C | 原生 OutputFormats.line 缺省才补旧式输出。在控制器与 Jade 使用，独立于 JEI。 |
| 客户端 | `RevivedClientMixin` | `Client` | C | 原 Botania 客户端入口前选择 Revived 液面与 HUD。 |
| 客户端 | `RevivedPortalLineMixin` | `EnvironmentRecipeLine` | C | 环境行未知类型会强转为天气，保留构造保护、大页及固定页绘制与悬停。 |
| 客户端 | `RevivedManaIconMixin` | `ManaJeiAdapter` | C | 只替换 Revived 的创造魔力池图标引用。 |

## 新增的通用路径

| 类 | 判定 | 为什么保留 |
|---|---|---|
| FactoryRuntimeMixin | E | 初始同步和恢复共享原生优先的定义查询。在 `startEligible` 收窄资格。缩容再扩容时使同步标记失效。 |
| FactoryCandidatesMixin | E | 原生线程过滤后追加按机器与池索引的白名单和当前模式，未命中返回原列表。 |
| FactoryAutomaticMixin | E | 区分自动调度与样板调度。两种来源都继续走原生合法性检查。 |
| SettlementMixin | E | 绑定原生支付、准备、输出实付、后续结算及读档恢复。不在报价阶段扣外部资源。 |
| SettlementRetryMixin | E | 已注册外部条件缺少普通物品仓变更信号时，用原生计划器安排后续检查。 |
| SettlementControllerMixin | E | 结构跨区块时保留允许恢复的任务，终端欠额只补外部动作，绝不重放输出。 |
| OrderedSearchAccess | C | 仅为共享模式调用引擎已经存在的有序捕获，防止默认排序冲掉同优先级轮换。不另建搜索器。 |
| BufferedReturnMixin | C | 只包围 MMCR 返回槽的 AE2 回网调用。实际扣量晚于储存端回调，必须在其后核对拆仓载体，否则 4 件会变成 5 件或 8 件。以网络节点归属、当前槽身份和 II 型端口三项同时匹配为前提。 |
| LoadedControllerMixin | C | 上游网络心跳遍历已登记坐标。避免为已卸载或停止 ticking 的控制器续加临时区块票。 |
| RecipePageMixin | E | 仅 JEI 客户端，统一槽位、附加部件、绘制、提示、尺寸和背景。不匹配则继续原生方法。 |
| RecipeDisplayProjectionMixin | E | 仅 JEI 客户端，在原生页面建立前转换展示数据，与运行目录分开。 |

## 兼容红线

- 不依赖整合包核心，不注册特定机器和配方 ID。保留发布过的历史内容命名空间和数据键。客户端类只在客户端加载，AE2、其源质桥、铁魔法、Revived、KubeJS、JEI 依赖按 `OptionalMixins` 和注册入口分别启用。
- 普通控制器、外置工厂和其他附属的物理端口保持原生上限。共享预算、并行报价、批量缩时和样板预约处于不同阶段，参阅 [额度与轮转](mmcr-shared-factory.md)。
- MMCR 升级时重新比对完整描述符、静态或实例、ordinal、切片和运行时匹配次数。分别在无可选附属、存在 AE2、KubeJS 重载以及 JEI 客户端中加载。不要用注入优先级掩盖重复分派。
