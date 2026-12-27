# MMCR 共享工厂的发现、预算和公平分配

适用于 Minecraft 1.21.1、NeoForge 21.1.265 和 MMCR 0.2.6+dev-9b20979ad。通用机器和线程定义见 [工厂扩展](mmcr-factory.md)。

## 选择扩展点

| 分类 | 上游能力及限制 | 推荐实现 |
| --- | --- | --- |
| A 稳定公共 API 足够 | `publicapi.machine.MachineDraft.factory`、`FactoryOptions.hasFactory`、`threadLimit` 和 `thread` 能表达工厂开关、总数、固定名称及配方列表 | 优先在定义中声明。原生机器能够返回完整列表时直接使用，不增加逐机注入 |
| B 依赖部分公共 API | `FactoryOptions.thread` 经适配器进入 `FactorySpec.ThreadSpec`。动态转换会生成 `FactoryThreadSpec`，但启动注册的 `MachineRegistration` 只有 `factoryThreadLimit`，KubeJS 的 `factoryThreads(int)` 也只设置数量 | 仅当运行时 `Machine.factoryThreads()` 为空时由 Extra 提供具名线程后备定义。保持新建和加载使用同一份定义 |
| C 调用阶段有别 | 控制器的原生空槽计数只看线程，搜索只证明 1 单位。原生结束后的立即重启可以让相同配方再次占满共享预算 | 空槽返回点附加预算上限，在已验证候选提交时询价。共享工厂在交付后走原生合并发现，其他控制器保留原有重启资格判断 |
| D 复用 Extra | `IntegratedControllers`、`FactoryRules`、`FactoryBudget`、`ParallelLimits` 和批量加工已各有职责 | 使用已有机器注册、发现筛选、实时账本、分阶段并行限制及批量计价。新增机器不再拦截相同调用点 |
| E 额外通用能力 | 原生未提供跨多个已验证候选按需求分摊、余数轮转的稳定公共 API | `FactoryOffers` 仅处理一次已返回主线程的批次，`FairShare` 只处理数值。调度、证据、库存、支付和产物仍由 MMCR 负责 |

`cn.howxu.mmcr.internal` 中的公开 Java 方法属于锁定版本的实现细节。`FactoryThreadSpec` 和 `MachineRegistration` 也是转换链中的类型，不能据此假定所有注册途径都能传递具名线程。

注册共享模式时调用既有的启动期接口，例如 `IntegratedControllers.shared("example:shared_mill")`。机器本身仍要声明线程数、并行能力和上限。未注册共享模式的控制器，以及只有一个匹配结果的批次，直接走原生提交。

## 必须保留的时序

1. 共享工厂在 `ControllerRecipeRuntime.collect` 中先调用 `RecipeRegistry.orderedCandidatesForPool`。锁定版本按优先级数值升序、输入需求项数降序、配方 ID 排序。只在上次启动的同优先级连续区间内轮转，随后调用 `FactoryRules.filter`。原生接着筛选配方池和占用。目录原表不变，外部传入的子列表可能由上游重新排序并复制。普通工厂不添加这次排序和轮转。
2. 原生异步搜索以 1 单位证明可行性。回到服务器线程后仍由原生校验取消标志、生命周期、可用性、目录版本、槽位和配方占用。扩展只包裹 `Round` 内唯一一次 `submitRecipeCandidate` 调用，匹配精确的调用描述符并要求恰好 1 次，避免依赖编译器生成的方法名。
3. 第一次需要分摊时，对每个尚未占用且支持并行的匹配，在相同输入范围执行 `planInputs(recipe, capacity)` 和 `Sampling.nominalInputs()`。维持每配方独立的实际最大可行量试算。非并行配方和只剩 1 单位时直接按 1 计。相邻的相同 `InputScope` 复用一个构造期局部 `CraftingContext`。锁定上游的 `planSelected` 和 `planningContext` 每次新建 `RequirementPlanner` 和 `PlanningReservations`。输入范围变化即更换上下文。不同批次不共享上下文、库存、预留或报价结果。
4. 匹配使用对象身份和批次中的顺序游标。原生顺序下，跳过的新占用项和提交项最多各读一次。显式重访可以从头回查。候选顺序决定不可分割余量的归属。
5. 将剩余额度按未饱和需求均分，先扣除能全额满足的较小需求，再分配剩余量。只在候选相邻、原生实测余额恰为前一报价全额生效后的余额时，才沿用算出的均分量和未分配余数。跳项、拒绝、部分支付或其他扣款改变余额时按剩余序列重新计算。所有扣款按剩余额度逐笔比较，不累加可能溢出的总需求。
6. 临时额度只在同步提交的 `try/finally` 内可见。拒绝时交还一次 `done(false)`。延迟付款回调、失败重试和后续批次都不持有上次额度。实际开始时仍由原生复核库存、并行、有效性及事务。
7. 以原生控制器的身份占用表为唯一事实来源。每条运行时按活跃量、待付款量和样板预留量的最大值计一次。输出堵塞期间仍占预算。撤销、解除结构、存档加载和重新绑定均使用原生状态，不增加 NBT 或跨世界缓存。相同槽和配方的支付量可以改变，不能按 Tick、槽数、配方 ID 或 `updateSlot` 消息缓存剩余预算。

## 更新 MMCR 时

核对启动转换是否仍丢失具名线程、`collect` 的筛选顺序、`Round` 的唯一提交调用和 `SearchBatch` 局部变量、`track` 最后一个返回点、`Process.ended` 的资格调用以及样板预留时机。若上游提供等价的稳定原生入口，移除对应薄注入。不得为适配编译器命名变化而降低 `require` 或放宽 `allow`。

运行 `FairShareTest`、`SharedOffersDifferentialTest`、`FactoryOffersTest`、`FactoryRotationTest` 和 `FactoryRulesTest` 后，再检查存在真实服务器、物品输入和堵塞输出时的并行占用、失效回调、样板、取消、重载和结构重组。微基准不代替服务端 Tick 和存档实测。

## 版本相关细节

- 0.2.6 会在异步搜索快照阶段再次排序。共享工厂先用上游 `orderedCandidatesForPool` 确定顺序，只在优先级相同时轮转，再以相同的上游捕获器保留已确定的顺序。普通机器继续走原生入口。重新检查 `OrderedSearchAccess` 的静态方法签名、取消条件与排序标志。
- 共享多配方试算还须读取实际 `Parallelized` 修饰器。真实并行由物理能力、内置预算、单条配方资格、批量时间、请求和执行报价共同决定。读取基础并行时屏蔽批量倍率，乘法溢出按上限饱和。启动回调可能调整时间、要求或已经产生其他预留，需在回调后重新定价。只有真实预取通过才能替换执行快照。
- 不缓存余额或输入可用量。拒绝、换批、切换输入作用域或动态资源改变都不能沿用旧试算的支付结果。
