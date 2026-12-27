# MMCR 客户端扩展与可选依赖审查

本文对照 Minecraft 1.21.1、NeoForge 21.1.265、MMCR 0.2.6+dev-9b20979ad、JEI 19.64.0.455 和 AE2 19.2.19。文中 MMCR 路径均相对 `cn/howxu/mmcr/`，Extra 路径相对 `src/main/java/dev/mmcrextra/`。混入声明在 `src/main/resources/mmcr_extra.mixins.json`，条件在 `OptionalMixins.java`。自定义整页注册另见 [MMCR JEI 页面](mmcr-jei-pages.md)。

## 先选择原生接口

| 需要 | 上游证据 | 能直接覆盖的范围 |
| --- | --- | --- |
| 静态说明 | `publicapi/client/jei/RecipeInformationRegistrar.java`，`publicapi/event/RegisterJeiRecipeInformationEvent.java`，`compat/jei/JeiPlugin.java#registerCategories` | 配方、配方池的翻译键和快照参数。此窗口不提供绘制坐标、实时值或分单元格命中测试。 |
| 预设页面 | `publicapi/client/jei/RegisterJeiRecipeLayoutsEvent.java`，`publicapi/client/jei/RecipeLayoutSize.java` | 新页面优先通过 NeoForge 事件按池选择 BIG、MEDIUM、SMALL。多次写入以最后一次为准，不能用该事件指定某行的像素高度。 |
| 单行详情 | `compat/jei/RecipeDetails.java#providers,rows`，`compat/jei/MachineRecipeDisplay.java#from` | 现有 SPI 接受 `handles/collect/append/index`。普通行用 `Row` 的图标、文字、renderer 和固定 tooltip。Extra 已在 `src/main/resources/META-INF/services/cn.howxu.mmcr.compat.jei.RecipeDetails` 登记提供者。 |
| 全新输出 | `publicapi/recipe/OutputKinds.java`，`OutputExtension.java`，`OutputKind.java`，`extension/TypePresentation.java` | 可通过原生扩展产生带类型的句柄，保存注册时返回的句柄。展示元数据只包含翻译键和描述键。控制器和 Jade 使用 `client/gui/OutputFormats.java#register,line`，后者属于具体客户端实现。 |
| 端口能力与外观 | `api/port/PortDefinition.java`、`PortDefinitionRegistry.java`，`registry/PortKinds.java#register`，`registry/ModBlocks.java` | 定义注册和按方向、等级解析能力。MMCR 注册方块时冻结定义表。此处没有按任意模组 ID 绑定实体、菜单、动态图层或 ME 过滤器的公共入口。 |
| 控制器显示 | `publicapi/client/render/RendererRegistrar.java`，`publicapi/client/ui/ControllerUiFactory.java` | 控制器渲染及界面创建。仓室、扩展样板菜单、JEI 类别各有独立入口。 |

`api/jei/RecipeLayoutRegistration.java` 是单轮覆盖表，`internal/client/JeiRecipeLayouts.java#collect` 所在实现负责发布事件和制作快照。使用正式事件即可。本文引用 `internal/`、`compat/` 和具体客户端类是为了定位锁定版本的调用时机。不能仅凭 Java 的 public 修饰符将这些实现视为稳定公共 API。

### 为什么仍需输出标签回退

1. `MissionContent.java` 和 `integration/meteor/MeteorRequirement.java` 用 `OutputRegistry` 注册现有的类型。`integration/CoreOutput.java` 的聚合身份包括类型、资源、法术等级与持续标志，`integration/meteor/MeteorOutput.java` 使用催化剂身份且限定单次执行数量。ME 的 `integration/me/ExtraPatternFamily.java` 也直接产生前者。
2. 上游 `publicapi/recipe/OutputKind` 标注了 NonExtendable。`internal/api/facade/recipe/OutputExtensionAdapter.java#register` 将新的类型注册到 `OutputRegistry`，其句柄只解包同一所有者的 Carrier。既有类型没有反查该句柄的接口。重复注册、伪造句柄或换掉既有载体都会引入身份、序列化或数量处理风险。
3. 上游 `client/gui/ControllerRecipeTextLines.java` 和 `compat/jade/RecipeOutputComponentProvider.java` 均调用 `OutputFormats.line`。`mixin/ExtraOutputLabelMixin.java` 只转交其原返回值，`client/ExtraOutputLabels.java` 优先原格式，正数量且缺少格式时才补精华、法术或陨石。保留实际批量数、法术等级、催化剂图标副本和未注册物品的空结果。这个入口无需安装 JEI 或 Jade。

## 原始注入逐项判定

A 表示上游稳定 API 完全覆盖，B 表示部分覆盖并保留薄注入，C 表示职责或时机独立继续保留，D 表示合并到 Extra 现有入口，E 表示为跨项目共用能力新建入口。下表的类名均为 `dev.mmcrextra.mixin` 下的独立源码文件。没有发现仅靠 MMCR 稳定 API 就能完整替代的原始客户端 Mixin。单个成员可以单独迁移。

| 原始客户端 Mixin | 结论 | 依据及处置 |
| --- | --- | --- |
| CorePortModelMixin | D | 与扩展样板同在 `client/model/RuntimeMachineModelRegistry.definition(Block)`，合用一个返回值出口。仅补缺失的自有仓室定义。 |
| ExtraPatternModelMixin | D | 删除，转入 `client/CorePortModels.missing`，有 AE2 才进入 `client/ExtraPatternModels.match`。保留样板专属层。 |
| CoreNativeUpgradePanelMixin | C | AE2 `WidgetContainer.add(String,ICompositeWidget)` 对重复 ID 报错之前，只处理带精华提示的同名原生升级面板。保留其他重复 ID 检查。 |
| ExtraMetadataRecipePresentationMixin | B、D | `RecipeDetails` 负责常规行。变高仪表保留 `MachineRecipeCategory.drawMetadata` 尾部和 `metadataTooltip` 尾部，合入灵气单元格筛选及布局登记的自定义命中区域。 |
| AuraDetailTooltipMixin | D | 删除，筛选转移到上一行的公共类。`metadataTooltip` 第一个 `Row.tooltip()` 才是详情，另两处为原生魔力行。按 `x - durationTextX()` 计算单元格，只有 thaumaturge 启用时改动。 |
| AuraFixedTooltipMixin | C | `compat/jei/recipe/layout/FixedRecipePage.getTooltip` 直接读取 `RecipeText.tooltip()`，横坐标基准为 8。共用 `AuraJei.at`，保持凝缩详情的其余提示。 |
| ExtraMetadataRecipeLayoutMixin | B | `MachineRecipeLayout.metadataRowHeights`、`informationTextY` 和双参数 `forDisplay` 分别控制整行高度、说明起点及最后布局。已有分页直接复用，溢出调用 MMCR 的原生 `metadataPages`。预设事件无法表达这些差异。 |
| ExtraSlotPositionAccessor | C | 只有 `client/ExtraPatternScreen.layout` 使用。复制当前资源包算出的首屏锚点给后续页的 Slot，绑定客户端及 ae2。 |
| PatternPageScreenMixin | C | MMCR `compat/appliedenergistics2/loaded/client/PatternInterfaceScreen` 的构造、布局、渲染前时机分别处理翻页、槽位和标题。只处理 Extra 样板菜单。 |
| PatternRefundTooltipMixin | C | 同目录的 `PatternRefundButton.getTooltipMessage` 需实时读取本地、托管、运行中、返还和不可读状态。原生普通样板不改。 |
| ExtraOutputLabelMixin | C | `OutputFormats.line` 缺省时补旧式输出。使用 `ModifyReturnValue`，保留先前的格式化结果。详见上文。 |
| RevivedClientMixin | C | `Client.invokeBotaniaClientRegistration` 在加载另一套 Botania 类之前进入 Revived 注册。保留液面渲染与魔杖 HUD。 |
| RevivedPortalLineMixin | C | `compat/jei/recipe/EnvironmentRecipeLine` 的构造函数最终把未知条件强转为天气。保留入口保护、提示、`drawBig` 与固定页直接调用的 `draw`，限定传送门条件。 |
| RevivedManaIconMixin | C | `ManaJeiAdapter.detailRow` 读取原 Botania 创造魔力池 ID 时替换为实际 Revived 项。与环境条件的绘制入口不同。 |

新增的通用入口是 `RecipePageMixin` 和 `RecipeDisplayProjectionMixin`，均属 E。前者保留 MMCR 类别和原生回退，统一槽位、组件、尺寸、绘制和提示。后者仅在客户端 `MachineRecipeDisplay.from(MachineRecipe,RegistryAccess)` 解析材料前按已注册规则调整展示。没有新增专门的 Aura、ME 或输出 Mixin。

| 与客户端联动的通用 Mixin | 结论 | 依据及处置 |
| --- | --- | --- |
| CoreInventoryFilterAccessor | B | AE2 19.2.19 的 `GenericStackInv.getFilter()` 可直接读取，已移除只读 Accessor。`ConfigInventory` 继承的 `setFilter(AEKeySlotFilter)` 是 protected，保留写入口。存储仍同时校验原过滤器及家族。 |
| CoreInterfaceMenuPolicyMixin | C | 上游 `compat/appliedenergistics2/loaded/menu/InterfaceMenuSlots.canSetAmount` 只接受内建输入接口。只为支持标记的 Extra 输入端检查槽范围，金额编辑与封包仍走 AE 原逻辑。 |
| CorePatternEssentiaSupportMixin | C | 对接第三方注入的 `PatternProviderLogic.essentiaSupportEnabled`，仅放宽 MMCR 样板主机识别，保留其配置与升级检查。 |
| ExtraPatternTypeMixin | C | `internal/tile/IOPortBlockEntity.typeForKind` 只查 `ModBlockEntities.BES`。Extra 既有注册 ID 及实体类型独立。 |
| ExtraPatternMenuMixin | C | 上游 `compat/appliedenergistics2/loaded/menu/AE2MenuTypes.typeFor` 的内建分支及 ExtendedAE 路径都不接收 Extra 的 kind。 |
| PatternPagesMixin | C | `PatternInterfaceMenu` 在初始化附加页状态，翻页校验当前菜单与距离，返还在原生权限检查后分派。与客户端标题渲染和槽位重排分工独立。 |

## 命中顺序和布局不变量

- `compat/jei/MachineRecipeCategory.java#metadataTooltip` 命中详情和原生魔力后都会提前返回。在入口先允许当前物理布局认领命中区域，其余情况保留详情读取和最终 TAIL 两个时机，避免重叠提示或吞掉原生内容。`MachineRecipeMetadataWidget.java` 在分页时也调用同一组绘制与悬停方法。
- `integration/client/jei/ExtraRecipeMetadata.java` 保持传感器、星辉、Spiritus、灵魂与陨石、附魔、辐射、余烬的行序。计量时只统计传感器掩码、星辉行数、灵魂和陨石行数，避免构造仅为测量的翻译组件和物品查询。实时绘制保留原生渲染器和动态 Tooltip。
- MMCR 0.2.6 的 `informationTextY` 位于原生元数据末端。加上额外行高后，未超过 `metadataViewportY + metadataViewportHeight - 2` 的页面可跳过第二次 `entries()` 投影。已有原生分页不重建。升级时先复核此关系和前述 tooltip 调用顺序。
- 无全局配方或世界缓存。ME 的 `ResourceKeys.Enabled` 延迟读取同一加载器中的端口启用条件，只保存两个布尔值。游戏或配方重载不会复用旧配方、库存、附属资源键或支付结果。

## 侧别、网络、渲染和 ME

| 入口 | 门槛与检查 |
| --- | --- |
| `client/ExtraClient.java`、`client/PortScreen.java`、`menu/PortMenu.java` | 只在 Dist.CLIENT 注册屏幕。普通仓室使用 MMCR 隔离按钮、文字换行与原版菜单操作。批量调整在服务端校验查看者、当前菜单、距离、维度及旁观者。 |
| `menu/PortData.java` | 仍以协议 1、`mmcr_extra:port_readings` 单向发送，只有内容变化才同步。客户端按 menuId 核对后接受，解码保留 0 至 16385 的数量边界。未改包序、Component 编码或菜单语义。 |
| `compat/CorePortJade.java`、`NativeJadeDedup.java`、`ApotheosisJade.java` | 通过 Jade 插件发现。服务端只写现有 `eotpFamily/eotpAmount/eotpDetails/eotpRadiation`，星辉走原生显示。只去掉 Extra 仓室重复的 MMCR 网格行。附魔信息在 apothic_enchanting 存在时加载。 |
| `compat/MEGridTooltip.java`、`integration/me/ExtraPatternFamily.java` | 分别由 AE2 TooltipProvider 与 MMCR 已加载的 AE2 InterfaceFamilyContributor SPI 发现。两者的类型引用限于 AE2 路径。 |
| `integration/MECorePortEntity.java`、`integration/me/MERegistration.java`、`menu/MEOutputMenu.java`、`client/MEOutputScreen.java` | 需要 ae2。输入沿用 AE 的 9 槽、自动库存、数量编辑和过滤逻辑。输出沿用 9 个不可拿取的存储展示槽。保留 `ME`、`NativeInterface` 以及 `StockConfig`、`LegacyME`、`LegacyEssentia` 旧存档读取路径。 |
| `integration/me/ResourceKeys.java` | 与 `Integrations.enabled` 对齐。精华需要 ae2、thaumaturge、thaumicenergistics_ce，星辉需要 ae2、astralsorcery、appliedas。实际版本的两种桥接模组也在 TOML 声明相应基础依赖。额外判断用于路径一致性。 |
| `integration/client/jei/MmcrConditionJeiPlugin.java`、`client/CoreRequirementJei.java` | JEI 发现插件，按元素、神秘时代、法术模组各自条件加载适配器。原生 Aspect 转换另外要求 ae2、thaumaturge、thaumicenergistics_ce、ae2jeiintegration。 |
| `client/CorePortModels.java`、`client/ExtraPatternModels.java`、`botania/RevivedClient.java` | 客户端模型回退优先保留外部已有定义。AE2 样板只在 ae2 存在时触发。Revived 使用类资源识别分支，JEI 两个渲染补丁还要求 jei。 |

### 回归入口

- `src/test/java/dev/mmcrextra/client/ExtraOutputLabelsTest.java` 覆盖原格式优先、数量、译名、等级、图标复制和缺失催化剂。
- `src/test/java/dev/mmcrextra/menu/PortDataCodecTest.java` 覆盖真实 NeoForge 缓冲区读写和非法长度。
- `src/test/java/dev/mmcrextra/integration/client/jei/MetadataRowsTest.java` 覆盖无额外行、同组去重、排序与跨行。测试只在 FML 空测试容器中补齐索引。
- 同目录的 `AuraJeiTest.java` 覆盖单双单元格、边缘、间隙、总量和压缩行提示。所有上述测试都可以在无 JEI 的类路径运行。
- 发布前仍需在客户端检查真实的多页滚动、缩放、悬停、AE 筛选与取放、Jade 展示、资源包重载和 Botania Revived HUD，在独服核对 Mixin 应用、登录、封包同步和重新进区块。普通 Java 类加载及 ASM 检查无法代替这些场景。
