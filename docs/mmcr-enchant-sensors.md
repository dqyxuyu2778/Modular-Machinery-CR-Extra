# 工业附魔属性与 MMCR 传感仓

本文针对 Minecraft 1.21.1、NeoForge、MMCR 0.2.6+dev-9b20979ad、Extra 0.1.28 和 Apothic Enchanting 1.6.4。这里的缓存规则更新了旧文档中神化属性小节的说明。

两个仓在安装 Apothic Enchanting 时注册，复用 MMCR 的端口模型、输入路由、传感器菜单和调度。Extra 可以独立运行。EOTP Core 只在整合包内提供熵的定义、贡献方块和专属仓白名单。

| 端口 | 未指定数据包规则时 | 配置示例 |
| --- | --- | --- |
| `mmcr_extra:mmcr_apotheosis_sensor` | 接受全部已定义属性 | 适用于三项原生属性和多属性条件 |
| `mmcr_extra:mmcr_entropy_sensor` | 不接受任何属性 | EOTP 用白名单仅允许 `eotp_core:entropy` |

同一台机器上两种仓都属于 `mmcr_extra:apotheosis` 能力族，遵守物理端口、方向、标签、结构及独占归属。仓内没有待扣除的属性库存。并行 4 次只检查同一环境的读数，不会要求 4 倍的属性。

## 直接试用

只在隔离测试实例中按相对目录复制以下内容并重启，因为示例含有启动期机器注册。它们全部位于仓库的 `examples/kubejs/` 目录，未放入模组资源。

- `startup_scripts/mmcr_extra_entropy_example.js`
- `server_scripts/mmcr_extra_entropy_example.js`
- `client_scripts/mmcr_extra_entropy_example.js`
- `assets/mmcr_enchant_example/lang/zh_cn.json`
- `assets/mmcr_enchant_example/lang/en_us.json`

示例需要 MMCR、Extra、KubeJS、Apothic Enchanting 和提供熵定义的 EOTP Core。缺少 Core 时示例跳过注册。若只安装 Extra，可将脚本中的属性替换为测试数据包中的标识，并对应更改示例的模组检查和接收规则。

示例机器及配方池标识都是 `mmcr_extra:entropy_example`。水平一层，按 MMCR 预览朝向查看，下面每一行是一个 `pattern` 切片。

```text
E C E
I P O
B Q B
```

| 符号 | 方块 |
| --- | --- |
| C | 示例机控制器 |
| E | 任一传感仓或铁块 |
| I / O | 物品输入仓和输出仓 |
| P | `mmcr:parallel_controller_normal` |
| Q | 黑曜石 |
| B | 铁块、书架或紫水晶块 |

1. 先在一侧放熵传感仓，另一侧放铁块。两个 B 位放铁块和书架。黑曜石贡献 +10%，超过煤炭加工的 5.5% 上限，煤炭应留在仓内。
2. 将 B 位铁块换成紫水晶块，其贡献为 −5%。合计 5% 落在 4.5% 至 5.5% 之间。正常并行上限为 4 时，4 个煤炭一次加工得到 4 个钻石。
3. 清空输出。只有熵传感仓时，铁锭配方所需的原生位阶属性不受支持，即使下限写为 0 也不能通过。将另一个 E 位的铁块换为普通神化传感仓，铁锭配方即可运行。

## 配方格式

沿用原生 `ServerEvents.recipes` 的 `event.custom` 或者 MMCR 数据包的 `mmcr:machine_recipe`。以下是放在其中 `requirements` 数组内的单条条件，奖励物品和加工时间由机器配方另行声明。

```json
{
  "type": "mmcr_extra:apotheosis",
  "requirements": {
    "eotp_core:entropy": {"min": -25.5, "max": -5},
    "apothic_enchanting:eterna": {"min": 2},
    "apothic_enchanting:quanta": {"max": 15},
    "apothic_enchanting:arcana": {"exact": 0}
  }
}
```

同一个映射中的全部条件必须由同一个合格端口同时满足。若不同条件需要分配给不同的仓，拆成多条条件，按需各自指定 `tags`。多个仓不会相加，一个要求也不会被拆成若干个仓的部分读数。属性区间包含两端。`exact` 与 `min`、`max` 互斥。未知或不受支持的标识不会被解释为数值零。

既有声明仍采用以下格式，`stat` 可为 `eterna`、`quanta` 或 `arcana`。旧格式仍限定 0 至 100 并保留至多一位小数。单条条件不能混用旧字段和新映射。

```json
{"type":"mmcr_extra:apotheosis","stat":"arcana","min":5.5,"max":20,"tags":["north"]}
```

Java 集成可将下列条件传给已有的 `addRequirement`，不需要额外的脚本注入。

```java
ResourceLocation id = ResourceLocation.parse("eotp_core:entropy");
var condition = new ApotheosisRequirement(
        new StatRequirements(Map.of(id, new StatRange(4.5D, 5.5D))), List.of());
builder.addRequirement(condition);
```

## 采样和复验

- 范围由 MMCR 当前控制器的已旋转结构决定，只统计结构中实际列出的位置。传感仓不扫描普通附魔台周围的固定半径，也不会强制加载区块。
- 接收策略在传感仓自身位置求值。候选状态只遍历一次，自定义贡献交给 `IndustrialEnchanting.begin` 返回的 `EnchantScan`。原生读数使用 `EnchantingStatRegistry`。筛选和倍率在求和前作用于各个允许的来源。原仓仍按十进制精确求和，最终限制在 0 至 100，HALF_UP 保留一位小数。
- 主线程按控制器弱键和不可变接收策略分组，检查数据包版本、结构版本、区块可用性和成型状态。缓存值不持有世界、控制器或方块实体。卸载时清空每个仓发布的视图。异步报价只读取当前版本的不可变 `StatSnapshot`。
- 原有端口的常规检测间隔为 20 tick。纯静态、无原生属性的仓可在结构和策略未改变时复用至下一次检测。动态值的报价仅在同一 tick 内共享。原生环境可由按位置计算属性的第三方方块提供，仍保留原先的运行阶段实时验证。
- `SensorPlan.Observation` 保留 MMCR 的 `PREFLIGHT_INPUT`。结算前的两轮 `checkStart` 分别采样，只有同一轮、同一控制器和策略中的后续条件可复用。普通报价和预取前检查均不能代替最后一次预检。提交阶段沿用只读 `InputValidationOperation`。
- JEI 用 MMCR 原生整行分页展示多个属性，原生与扩展属性共用神化图集中的图标、槽底和帧纹，悬停可读完整的名称和值域。同一配方中的多条同名传感仓条件各画一行，避免跨仓合并区间。Jade 和菜单读取已发布的快照。失败状态携带属性标识及对应的值和界限，客户端可区分缺仓、不支持、环境未就绪、太低和太高。
- 普通附魔台、附魔结果、原配方 ID 和现有存档格式均不参与这些扩展。

## 显示与屏幕尺寸

MMCR 的自定义属性条沿用神化原生样式。将属性定义里的 `color` 设为任意六位十六进制 `#RRGGBB`（如 `#54CFC3`）并执行 `/reload`，图标与条纹就按该颜色显示。原生三项保留神化配色。CEI 灌注机只接收这三项，不能把 MMCR 的自定义条件复制到灌注绑定中。详见[属性定义与灌注规则](industrial-enchanting.md)。

示例使用原生 MEDIUM，每项输入与输出都在固定格中。小型和中型布局的附魔属性较多时，底部汇总行可用鼠标滚轮翻页。需要显示完整图形时可使用原生 BIG 格式。已有 BIG 配方池只要包含新式属性条件且画布过高，Extra 就按当前窗口可用高度给 MMCR 设上限，沿用原生整行分页和转移按钮。按 MMCR 不可变目录对象识别换代，不持有旧配方。已由其他附属指定自定义版框的池、只有旧条件的池不改尺寸。
