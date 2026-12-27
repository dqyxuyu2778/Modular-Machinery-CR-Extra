# MMCR Extra 扩展入口

此实现面向 Minecraft 1.21.1、NeoForge 21.1.265、MMCR 0.2.6+dev-9b20979ad。扩展可由任意附属注册。仓库没有到整合包核心的依赖。应用新版本先核对 [注入审查](mmcr-audit.md)。

## 接入决策

1. 查 MMCR 的 `publicapi` 和 `api`。跟踪声明到 `MachineRegistration`、目录、需求处理、预留、提交、储存和恢复的真实调用链。使用接口前核对触发线程与阶段。类名相同或方法为 public 不代表等价的稳定 API。
2. 使用已有 [工厂](mmcr-factory.md)、[公平预算](mmcr-shared-factory.md)、[事务](mmcr-settlement.md)、[缓冲接口](mmcr-buffered-patterns.md)、[附件和传感器](mmcr-attachments-and-sensors.md)、[JEI](mmcr-jei-pages.md) 以及 [客户端审计](mmcr-client-extension-audit.md)。注册中仅保存资源 ID 和无状态回调。机器专属内容在调用方声明。
3. 缺少等价扩展点时才增补薄注入。明确被注入类、完整方法描述符、位置、匹配次数和侧别。相同阶段走统一注册，不添加每台机器的 Mixin。附属缺失或索引未命中时保留 MMCR 原行为。不要通过改 priority 定义组合顺序。
4. 在安装和缺少附属的独立环境检查客户端与物理服务端。保留上游调度器、事务、存档 ID、KubeJS、已有 UI 和蓝图行为。

## 入口分工

| 场景 | 首选入口 |
|---|---|
| 单机结构、正式工艺、基础线程、具名线程 | 上游 `MachineDraft.factory`、`FactoryOptions.thread` 和公开注册事件。缺失转换见 [工厂](mmcr-factory.md)。 |
| 模式选择、允许配方、工作线程限制 | `FactoryRules.machine(id).pool(pool, policy).register()`，按机器和池查找。用 `FactoryControl.mmcrExtra$settingsChanged` 刷新。 |
| 预留后条件变化 | `PatternStartReservation.guard` 和原生 `FactoryRuntime.patternStartCurrent`，只为注册工厂补齐旧入口的复验。 |
| 报价和交付 | `ParallelLimits` 逐阶段收窄。已付任务、冻结及外部结算用 `SettlementHook`。 |
| 端口、传感器 | 上游能力快照、`RequirementHandler` 和执行策略。需要物理仓时复用 `SensorPlan` 的验证和提交前实时检查。 |
| 自定义页面 | 先用上游页面预设、展示信息和槽位适配。需要整个页面或配方投影时，仅从 JEI 插件注册 `RecipePages` 并在运行时关闭时注销。 |

## 示例

在调用方初始化阶段各注册一次。下面的数字只演示收窄，真实资源量应从当次合法上下文获取。调用方应在缺少对应模组时跳过整个注册类。

```java
var machine = ResourceLocation.parse("example:mill");
var recipe = ResourceLocation.parse("example:mill/grinding");
ParallelLimits.onRequest(machine, recipe, (host, requested) -> Math.min(requested, 8L));
ParallelLimits.onQuote(machine, recipe, (host, execution, maximum) ->
        Math.min(maximum, execution.duration() > 200 ? 2L : 4L));
```

多个限制器不能放大实参。零表示拒绝。普通样板允许只承接可用的前缀，精确样板不拆单。预览不执行有副作用的启动回调，真实报价、付款和交付由上游再次验证。注册 `SettlementRules` 时必须使用准确的机器和配方 ID，还应给外部操作实现幂等收据。

这些接口中的 `cn.howxu.mmcr.internal.*` 类型是对当前上游版本的适配。升级 MMCR 时同时复核 invoker、shadow、本地变量捕获、存档键、回调、默认值、JEI 物理侧与运行时停止清理。不要把上游的内部方法写成稳定扩展契约。
