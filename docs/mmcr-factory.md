# MMCR 工厂扩展

适用 Minecraft 1.21.1、NeoForge 21.1.265、MMCR 0.2.6+dev-9b20979ad。

## 新机器先查 MMCR

1. 用原生机器定义配置配方池、线程总数、并行、控制器和结构。Java 接口提供 `MachineDraft.factory`、`FactoryOptions.threadLimit`、`FactoryOptions.thread`。原生 `Machine.factoryThreads()` 有值时，Extra 始终沿用它。
2. 本版的 KubeJS `MachineBuilderJS.factoryThreads(int)` 只接收总数。结构提交把定义转为 `MachineRegistration`，再由 `MachineStructureRegistry.toRuntimeMachine` 创建具名线程列表为空的运行机器。Extra 在公开定义阶段通过 `MachineDefinitionProvider` 读取具名声明。优先使用原生运行时列表，然后使用捕获的正式声明，最后才考虑显式注册的 `fallbackThreads`。只在公开接口和运行时均没有具名声明时提供后备定义。直接创建的 `DynamicMachine` 可以保有具名线程。
3. 已有外置调度器沿用 MMCR。需要内置调度器时，用 `dev.mmcrextra.factory.IntegratedControllers.dedicated` 或 `shared` 选择一种。控制器命名、注册时机和原脚本不变。仅登记工厂规则不会创建调度器。

## 注册一台机器

在模组初始化或 KubeJS 启动阶段注册一次。每个机器 ID 对应一份注册，多个池分别调用 `pool`。这里的 ID 仅供说明。

```java
var machine = ResourceLocation.parse("example:kiln");
var pool = ResourceLocation.parse("example:kiln_jobs");
var main = ResourceLocation.parse("example:kiln_jobs/main");
var fuel = ResourceLocation.parse("example:kiln_jobs/fuel");

FactoryRules.machine(machine)
    .fallbackThreads(List.of(new FactoryThreadSpec("fuel", List.of(fuel))))
    .limit(2)
    .pool(pool, FactoryPolicy.builder()
        .baseRecipes(Set.of(main), false)
        .pattern((controller, recipe) -> !fuel.equals(recipe.id()))
        .build())
    .register();
```

上例的原生声明需提供两个线程，基础线程为 `base`，具名线程为 `core-fuel`。同一机器的所有池共用线程名称和顺序。按池列出对应配方 ID，MMCR 只从当前池的目录恢复真实配方。不要把基础线程放进 `fallbackThreads`，也不要改变已发布的名称和次序。

| 入口 | 调用时机与规则 |
| --- | --- |
| `limit` | 只收紧线程总数。原生结果、集成控制器所声明的上限和注册上限取最小值。外置控制器未配置上限时保留原值。 |
| `baseRecipes` | 指定基础线程白名单。第二个参数允许或禁止 MMCR 的动态线程。设为 `false` 后，预检时不能把尚未安装的空余线程容量当作可用的动态线程。具名线程的白名单由 MMCR 的 `FactoryThreadSpec` 应用。 |
| `select` | 接收控制器，返回 `new FactoryPolicy.Selection(laneId, recipeId)`。返回 `null` 会停止发现和准入。可以预建仅含 ID 的不可变选项。 |
| `discover` | 仅在普通发现阶段过滤。共享模式先依完整目录轮换同优先级条目，再应用过滤，保留轮转顺序。 |
| `candidates(test)` | 继续筛选 MMCR 已认可的实际线程。只有空位时，不能用未知的线程对象判断可接单。样板预检要求已有可匹配线程，忙碌不影响缓冲。 |
| `candidates(fixed, dynamic)` | 基础和具名线程用第一项。动态线程以及尚未分配的空位用第二项，参数为控制器和配方。只要声明了固定选择、仅限现有线程或更严格的白名单，空位不得越权。 |
| `require` | 各线程独立的额外启动条件。普通、样板以及延迟复核都要经过。 |
| `automatic` | 仅在普通提交、直接续作和付款前的复核时判断。 |
| `pattern` | 在样板预留和上游的预留所有者复核时判断。不能仅凭 `startEligible` 的布尔值判定来源。 |
| `pauseWhen` | 额外的整机停机条件。物理红石信号始终生效。 |
| `wakeOnOutputWhen` | 空闲机器输出容量变化时，按需唤醒原生发现。已付款任务仍收到原有输出通知。 |

控制器的设置由模组自己的授权菜单和存档协议处理。校验权限、位置、机器和命令后，只有设置确实变化才写入数据，并调用 `((FactoryControl) controller).mmcrExtra$settingsChanged(discardWork, refreshSignal)`。需要保留在途工作时传入 `false` 作为第一个参数。仅在停机条件影响原生时钟时刷新红石状态。

## 约束和验收

所有回调只读，必须允许重复调用，不得扣费、创建订单或写入世界。不要捕获控制器、世界、区块或可重载配方实例。目录版本、成型状态、资源、预算、预留、付款和重试仍由 MMCR 管理。阶段内多个谓词按逻辑与组合。不要通过新增逐机器 Mixin 重复这些入口。

适配新 MMCR 时先检查 `MachineDefinitionConverter`、`MachineStructureRegistry` 和原生工厂是否已经保留具名配置。复查 `FactoryRuntime.syncCoreLanes`、`load`、`startEligible`、最内层 `reservePatternStart`、`RecipeThread.submit/current`、`FactoryRecipeThread.candidatesFor` 与 `ControllerRecipeRuntime.collect`。尤其注意新建动态线程有一条先预留再绑定的路径，使用 `FactoryRuntime.contains` 区分。

运行 `gradlew.bat test --tests "dev.mmcrextra.api.factory.*" --tests "dev.mmcrextra.factory.*"`。实机还需在独立存档检查重载、断电、堵塞、共享预算、直接续作、样板失败退回、区块重载和双端一致性。

## 验证预留和重载

优先让 MMCR 自己管理 `base`、`core-<name>` 和玩家线程。重新读取具名列表使用同一条优先顺序。注册上限与原生、集成控制器的有效上限取最小值。缩容后再扩容要允许上游重建已移除的具名线程。切换为外置控制器时，不得伪造物理线程或从单机模式强行创建工厂。

在 0.2.6，托管及精确样板本来就附带 `PatternStartReservation.guard`。普通、待支付、批量三种入口仅在工厂分支加上相同的 `factory.patternStartCurrent(lane)` 验证，条件为机器已注册策略。这不会取消忙碌机器的缓冲排队资格。更换模式使已预留的工作失效时，实际付款和所有权移交都必须被拒绝。升级时检查三处 `PatternLane.laneId()` 后的工厂预留调用、原生绑定时序及重复守卫。

## 只有空余容量时的样板预检

在此版本的上游，`supportsPatternRecipe` 与 `hasHostedPatternLane` 可能以尚未分配的线程位置通过初筛。通过 `select` 选择的线程必须存在。单参数 `candidates` 针对实际线程，不能在试算时构造模拟线程，因为构造器会向控制器登记文字状态。需要支持新建动态线程时，选择 `baseRecipes(ids, true)` 或使用双参数策略。

```java
var policy = FactoryPolicy.builder()
        .candidates((lane, recipe) -> lane.isBaseThread() && main.equals(recipe.id()),
                    (controller, recipe) -> secondary.equals(recipe.id()))
        .build();
```

示例允许基础线程处理 main，动态线程处理 secondary。两条路径都继续经过原生资源、模式、上限、占用和支付检查。让模式和其他临时条件在付款阶段实时验证，不要将某条线程的忙碌状态写入静态白名单。
