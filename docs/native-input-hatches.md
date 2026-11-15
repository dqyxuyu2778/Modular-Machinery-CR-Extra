# 原生能量输入仓（0.1.7）

- `mmcr_extra:mmcr_lumen_input`：仅需 Astral Sorcery。使用本体 `LumenHandlerView`、`LumenRequestHelper.requestRelayed`、`LumenUtil.tryChainTransfer` 和传输特效。按当前配方需求请求，采用本体结晶器每 80 tick、每种最多 200 L 的节奏；每种容量 10,000 L。无需 AE2 或 Applied Astralsorcery。必须满足原版网络距离、连线与视线条件。
- `mmcr_extra:mmcr_element_input`：仅需 ElementalCraft。使用本体 `DynamicSingleElementStorage`，容量与标准容器一致为 100,000，一仓一种元素。原版元素导管抽取端朝来源容器、插入端朝本仓。四种元素需要四个仓。原版元素能力在服务端和客户端同步，外部导管不能从输入仓抽出。
- `mmcr_extra:mmcr_ember_input`：仅需 Embers。使用本体 `DefaultEmberCapability`，容量 32,000，支持原版接收器贴附注入，保留本体小数能量。配方消耗正整数 Ember。

三个方块按对应模组是否安装分别注册。普通流明与已有 ME 流明仓共享 `mmcr_extra:lumen` 配方类型；能力族分开，使普通仓作为原生外部供能，不要求 AE 样板发配辉光。已有 ME 仓仍保留原生标记、库存量和材料隔离。

配方需求示例：
```json
{"type":"mmcr_extra:lumen","key":"astralsorcery:aevitas","amount":100}
{"type":"mmcr_extra:element","key":"elementalcraft:fire","amount":1000}
{"type":"mmcr_extra:ember","key":"embers:ember","amount":800}
```
元素键：`elementalcraft:fire`、`water`、`earth`、`air`（后面三项同一命名空间）。三类资源通过 MMCR 原生计划、预留和提交扣除，每次配方仅支付一次；保留原生耗时和运行条件流程。

JEI：辉光沿用星辉原版短条；元素使用 ElementalCraft 原生 JEI ingredient 和 renderer；Ember 在元数据底部显示一行所需数值。均不注册虚拟物品。新增行只影响含新需求的配方。

外置示例位于 `examples/kubejs/` 的三个 `mmcr_extra_native_inputs*` 脚本及 `assets/mmcr_extra/lang` 翻译，注册独立 7×7×7 示例机和泥土配方。包含三种辉光、两种源质、三种群系、四类世界条件、辐射、三项神化属性、魔源、FE、气压、应力、两种物品、两种流体、五种灵质、两种药水效果、Ember 和四种元素。AE 原生处理样板只编码八种可发配材料，其余由机器供给。测试机器和配方不包含在发行 JAR 中。

运行验收记录位于 verification/native-inputs-runtime.log、native-jei-runtime.log、native-order-runtime.log；这些诊断工具和测试世界不属于发行内容。
