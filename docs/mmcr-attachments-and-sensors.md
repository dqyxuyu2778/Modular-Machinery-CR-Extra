# MMCR 动态附件与传感器

适用于 Minecraft 1.21.1、NeoForge 和 MMCR 0.2.6+dev-9b20979ad。实现归属 Extra，无需安装 EOTP Core。

## 先判断需要的上游能力

优先查阅 MMCR 的 publicapi。publicapi.recipe.requirement.RequirementExtension 与 RequirementExecution 可以表达通用资源需求和规划。当前版本没有与 PREFLIGHT_INPUT、两次 checkStart 以及 InputValidationOperation 完全一致的公开契约。已有实体传感器继续复用 Extra 的 SensorPlan。cn.howxu.mmcr.api 下的实现接口和 internal 下的公开 Java 方法均需按锁定版本复查。

| 条件 | 上游环境条件的行为 | Extra 保留的行为 |
| --- | --- | --- |
| 维度 | DimensionRequirement 支持多值及黑名单 | 需匹配有方向和标签的实体仓，读取仓体样本 |
| 群系 | EnvironmentSnapshot 以控制器所在位置捕获一个群系和标签 | BiomeSamples 读取传感器所在区块的所有群系 |
| 天气 | WeatherRequirement 允许无天气维度直接通过 | 要求实体仓已采样，读取明确的天气值并匹配允许列表 |
| 时间 | TimeRequirement 使用闭区间列表和跨日归并规则 | 保留 0 到 23999 的 min/max、端点相等的单刻和跨午夜窗口 |
| 月相 | EnvironmentSnapshot 无月相字段 | 允许 0 到 7 的多值条件 |

世界条件的 6000 游戏刻采样由 WorldSensorPort 和 WorldSensorCache 管理。规划、预检和提交均读取此时仓体公开的样本，查询本身不提前重采样。群系、辐射、光束和龙息各保留原有检测来源与有效期。

## 新增实体传感条件

1. 注册原生 RequirementType，保留 io、tags、Codec 和可选模组加载条件。
2. 对于任一物理仓满足即可通过的只读需求，使用 SensorPlan.Observation。sensor 返回物理仓的稳定身份，matches 实时检查，failureDetails 仅在失败时创建诊断字段。示意实现沿用现有光束端口所在的包。

~~~java
final class BeamCheck extends SensorPlan.Observation<OpticalRequirement, OpticalPort> {
    @Override protected OpticalPort sensor(MachineCapability capability) {
        return SensorPlan.port(capability, OpticalPort.class);
    }

    @Override protected boolean matches(OpticalRequirement value, OpticalPort port) {
        return port.accepts(value);
    }

    @Override protected Map<String, String> failureDetails(OpticalRequirement value) {
        return Map.of("condition", OpticalRequirement.ID.getPath(), "beam_type", value.beamType());
    }
}
~~~

3. 无材料快照的样板探测需要检查此需求时，在需求记录上显式实现 SensorPlan.Admission。多用途记录可重写 checksPatternAdmission()。CoreRequirement 只有群系与辐射返回真。未标记需求不会触发额外探测。
4. 付款或容量占用继续使用各自的原生处理器。AuraRequirement 和 GridRequirement 只添加 Admission 标记。匹配条件按原顺序交给一次 RequirementPlanner，同一电网或灵气池中的重复需求保留各自预留。探测只做规划，不执行 commit。
5. 光束的真实接触仍由 OpticalPortBlock.transformProperties 和 OpticalPort 接收。可选的透镜属性继续经 OpticalPortBlock.attributes 进入，Extra 无需引用其他整合包的类。

SensorAdmission.passes、SensorAdmission.canBuffer、SensorPlan.Handler、SensorPlan.preflight 和 SensorPlan.deferred 均保留。新的 Observation 优先使用 MMCR 的 matchingCapabilities 进行预检路由。规划结果只保存本次操作的物理仓身份。提交时重新读取，失败保留原索引、原因与业务字段。部分可支付并行仍通过 deferredPlan 在实际数量确定后构造只读验证操作。

## 神化属性

仅读取已加载、已成型且包含该传感器的单个控制器结构。沿已旋转的位置读取原生附魔属性。每个值先检查是否有限，零值跳过十进制转换，正负非零值按 Float.toString 的十进制含义求和。最终限定在 0 到 100，并按 HALF_UP 保留一位小数。负值、相消、临界值及超过上限后回落的行为均应保留。

原有弱键缓存按控制器身份、游戏刻和结构版本共享成功读数。值中只存整数读数与版本，不持有世界、控制器或配方。失败不缓存。读取的区块引用仅存在于本次扫描。ApotheosisPort 在读数发生变化时才发送变更通知。

同一刻内，结构方块可能已经变化，原生结构版本和 dirty 标记却还未更新。显示和报价可以共享本刻读数。实际付款的 checkStart 每一轮首次命中该控制器时重新采样。只允许同一份 PlanningReservations 中后续的属性检查命中本轮读数，且要求控制器对应同一个读数实例、结构版本和当前游戏刻。复制试算、第二遍预检、重复检查同一序号和延后提交都不能继承上一轮的权限。MMCR 会在预取回调后新建 PlanningReservations，两轮共用的 Sampling 不能用作验证标识。

## 动态附件

- KubeJS 仍使用 ExtraAttachments.replace(machineId, json) 和 clear(machineId)。声明上限 64，各附件上限 4096 个位置。解析、依赖验证和冲突预计算完成后才发布新快照，失败保留旧声明。
- 编译依赖闭包，先检查自身及依赖匹配，再对同一快照处理双向禁用，最后移除失去依赖的附件。位置与标签重叠时主结构优先，随后按声明顺序取首个值。对外活动名仍按字典序。
- 每个控制器保留当前声明、基础结构、朝向、滚转与原点对应的探测几何。每轮按实际触及的区块去重，先检查 hasChunkAt 与 getChunkNow，再调用原生 StructureMatcher.matchesRotated。区块状态、方块内容、材料支付结果都不会跨轮缓存。
- 成型时沿用 MMCR 的原始方块计数，额外遍历仅覆盖去重后的附件位置。结构展开组合使用 MachinePatternCompiler.compileStages(view, Map.of())，防止每次组合变化都把临时图案写入上游全局旋转缓存。声明图案仍使用原生 BlockArrayCache 和滚转逻辑。
- serverTick 入口在原生空闲提前返回前执行。无附件且声明版本未变化时立即退出。正常 ticking 的控制器按维度和位置分配固定相位，每 20 游戏刻探测一次。声明变更只对相关机器请求原生复查。脏事件及旋转仍直接走原生成型流程，未加载区域不主动唤醒。
- Extra 无额外持久化字段，未改变机器、配方、端口、结构阶段或网络协议。长期状态仍由 MMCR 管理。

## 注入保留依据

本次没有新增 Mixin 类。A 表示稳定 API 能完全替代，B 表示部分复用，C 表示所需时机不同而保留，D 表示内部合并，E 表示新增通用入口。下列两个既有 Mixin 无完整的 A 类替代。

| Mixin 和时机 | 分类 | 原因 |
| --- | --- | --- |
| AttachmentControllerMixin 在 validateAndFormMachine 外层及候选 pattern、compiled 取值处 | B | 原生旋转、匹配、编译、端口和组件验证均可复用。公开结构声明无法在已完成状态扫描后动态补充同一候选的图案、编译结果与计数 |
| AttachmentControllerMixin 在 collectFoundModifiers 返回处 | B | 复用白名单与 ModifierRegistry，补入当前启用的附件标识，保留原生优先级 |
| AttachmentControllerMixin 在 serverTick 入口 | C | 上游 tickStructure 由到期队列调度，默认安全检查周期 120 刻并带位置相位。再要求当前刻整除 20 可能长期漏检。机器行为回调还受本地工作状态及红石门控 |
| 既有 CandidateViewMixin 的三个只读访问器 | C | 上游私有 CandidatePattern 持有本次扫描的基础图案、编译结果和滚转方向 |
| SensorAdmissionMixin 在 probeHostedPattern 的 patternOutputsMatch 后 | C | inputs 为空时原生仅做槽位及输出匹配，跳过材料规划。保留原始匹配结果并只附加限制。具有输入快照时走原生规划 |
| 共用的 SensorPlan.Observation 和 Admission | D | 整合重复的仓体投影、身份去重、预检和失败诊断，保留每种传感器的独立数据与业务判断 |

## 升级与回归

升级 MMCR 后先核对 validateAndFormMachine、collectFoundModifiers、serverTick 及六参数 probeHostedPattern 的实际描述符和调用位置。核对最新公开接口能否覆盖上述必要时机，再决定是否保留注入。

~~~powershell
.\gradlew.bat test --tests '*AttachmentMatcherTest' --tests '*AttachmentChunkTest' --tests '*Mission3Tests' --tests '*SensorObservationTest' --tests '*SensorAdmissionTest' --tests '*ApotheosisTotalsTest' --tests '*SensorPlanTest' --tests '*WorldSensorTests' --tests '*GridInputTest' --tests '*AuraInputTest' --tests '*OpticalInputTest' --tests '*BreathWindowCheck'
~~~

还应在独立游戏环境验证控制器空闲与红石暂停、附件在区域边界加载和拆除、配方重载、多个神化传感器同机读数、光束切换，以及样板已占用和下单突变。单元测试无法替代 Mixin 运行时应用和实际世界验收。
