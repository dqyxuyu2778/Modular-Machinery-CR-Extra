# 工业附魔环境属性

适用 Minecraft 1.21.1、NeoForge 21.1.265、MMCR 0.2.6+dev-9b20979ad、MMCR Extra 0.1.28-dev。神化适配以 Apothic Enchanting 1.6.4 为准，工业灌注适配 Create 6.0.10 和 Create Enchantment Industry 2.5.4b。神化与 CEI 的适配按模组存在性启用。Extra 不依赖 EOTP Core。未接入的机器与所有普通附魔台不读取这些规则。

## 从哪里开始

- [可运行的示例包](../examples/industrial-enchanting/README.md) 放进测试存档 datapacks 后重载。示例修改了接收策略，不能和正式规则混用。
- [MMCR 传感仓和 KubeJS](mmcr-enchant-sensors.md) 介绍现有需求语法、错误信息和专属传感仓，另有 [测试脚本](../examples/kubejs/)。
- CEI 灌注机只接收神化的位阶、量子化和阿卡纳。可在 `infusions` 中为这些属性加严格区间。自定义属性供 MMCR 传感仓及其他主动接入的设备使用。
- 所有赋值、筛选、扣料前验证均在服务端。客户端读取定义和已同步的读数，显示的精度不参与配方判定。

## 数据目录

```text
pack.mcmeta
data/<namespace>/mmcr_extra/
  attributes/<name>.json       属性注册，ID 为 <namespace>:<name>
  providers/<name>.json        方块贡献
  consumers/<name>.json        接收规则
  infusions/<name>.json        仅工业灌注使用的配方条件
data/<namespace>/tags/block/<name>.json
data/<namespace>/recipe/<name>.json
assets/<namespace>/lang/zh_cn.json
assets/<namespace>/lang/en_us.json
```

命名空间和路径必须使用完整的小写资源标识。每个属性一个文件，不须 Java 注册。1.21.1 数据包格式为 48。语言文件由资源包提供，单独加载服务端数据包时缺译名会显示 ID。服务端在本轮标签解析后展开方块标签，整批校验和索引完成才发布新快照。登录和重载按代次发送完整定义，只有已支持的读数进入设备同步。单批定义压缩前最多 32 MiB，压缩后最多 900 KiB。多资源包提供同一路径时按原生优先级取最高层并记录警告。单文件重复键、覆盖原生属性、重复绑定同一配方、无效 ID、无穷数、NaN、反向区间或不合法默认值会报错。引用未定义属性的配方不能通过验证。

## 定义与贡献

`data/industrial_demo/mmcr_extra/attributes/resonance.json`

```json
{
  "min": -100, "max": 100, "default": 0,
  "color": "#54CFC3", "translation_key": "attribute.industrial_demo.resonance",
  "unit": "%", "precision": 1, "order": 20
}
```

`color` 接受六位十六进制 `#RRGGBB`，字母不区分大小写，未设置时取白色。区间、悬停读数与颜色分开计算。MMCR 的 JEI 扩展条可用任意 `#RRGGBB` 色号为图标、槽底、实心段和半透明区间着色，保留神化原生属性条的轮廓和明暗层次。亮度过高的名称在灰底上单独使用同色深色阶。纯黑色会掩盖高光，建议保留一定亮度。

改色时以同路径的完整属性定义覆盖原文件，只改 `color` 字段并执行 `/reload`。定义按文件覆盖，不逐字段合并。三项原生属性始终使用神化自身的美术和配色。

缺少贡献时使用 default。提供方明确给零或正负相抵时结果为零。多源之和使用十进制累加，乘接收倍率后再按定义与接收端区间的交集限制。precision 允许 0 到 15，按 HALF_UP 显示。order 较小的在前，顺序相同按 ID 排序。原生属性在工业侧映射到 `apothic_enchanting:eterna`、`apothic_enchanting:quanta` 和 `apothic_enchanting:arcana`，贡献仍由神化本身提供，工业 providers 不能冒充原生书架值。

```json
{
  "block": "minecraft:quartz_pillar",
  "state": { "axis": "y" },
  "stats": { "industrial_demo:resonance": 2.5 }
}
```

选择器可用 block 或 blocks，tag 或 tags，block_entity_type 或 block_entity_types，另可带 state。方块列表与标签的成员取并集，实体类型和全部状态条件与之取交集。仅给方块实体类型时从其有效方块构建索引。block 和 blocks 等同组单、复数写法要二选一。没有方块实体也可提供静态属性。所有命中 providers 的条目都累加，多个属性可同写在 stats。静态值与动态回调同时命中也会相加。

## 接收端

示例包的 `consumers/infuser.json` 明确列出 CEI 灌注机支持的全部属性。这个上限与是否配置白名单无关。即使数据包选择 `ALL`、列入自定义属性，或 Java 回调返回允许全部，机器也只能读取这三项。规则仍可禁止其中部分或全部属性。

```json
{
  "block": "create_enchantment_industry:infuser",
  "priority": 10,
  "mode": "WHITELIST",
  "attributes": [
    "apothic_enchanting:eterna", "apothic_enchanting:quanta",
    "apothic_enchanting:arcana"
  ]
}
```

要测试自定义属性的来源过滤，可在隔离示例包中用下面的配置替换 `consumers/limited.json`，让普通 MMCR 神化传感仓只接收指定来源的共振。原示例的黑名单会禁止共振，恢复该文件并重载即可对照。

```json
{
  "block": "mmcr_extra:mmcr_apotheosis_sensor",
  "priority": 5,
  "mode": "WHITELIST",
  "attributes": ["industrial_demo:resonance"],
  "rules": {
    "industrial_demo:resonance": {
      "sources": {
        "tag": "industrial_demo:conductors",
        "blocks": ["minecraft:packed_ice", "minecraft:blue_ice", "minecraft:quartz_pillar"]
      },
      "multiplier": 1, "min": -80, "max": 80,
      "allow_negative": true, "allow_dynamic": false
    }
  }
}
```

接收器按机器自身的方块、状态和实例类型匹配。只采用 priority 最大的第一条，平局按资源 ID 排序。在设备支持的范围内，ALL 允许全部，NONE 全部拒绝，WHITELIST 只允许 attributes，BLACKLIST 排除 attributes。ALL 与 NONE 不填 attributes。根级 sources 和每个属性的 sources 都接受相同选择器，两者须同时通过。倍率必须是有限的非负数。禁负值会排除负贡献并将结果下限限制到 0。禁用动态来源会跳过 Java 动态贡献，原生属性的方块实体来源视作动态。数据包指定的固定数值仍按选择器判断。

无规则时，普通神化传感仓默认接受所有已定义属性，专属熵传感仓默认不接收属性，CEI 灌注机只接收原生三项。接收端不支持某项属性时快照无此键，显式条件即使包含 0 也失败。禁止用 getOrDefault(id, 0) 代替 supports。神化工业和水晶按原生书架偏移与透光规则筛选，原生来源过滤和倍率在送入神化 Builder 前处理，保留各档位阶上限、基础量子化和原生附加信息。MMCR 继续使用实际成型结构、原有十分位精度与归属检查。

## 灌注配方

`data/industrial_demo/recipe/lower.json`

```json
{
  "type": "create_enchantment_industry:infusing",
  "ingredients": [{ "item": "minecraft:white_dye" }],
  "results": [{ "id": "minecraft:yellow_dye", "count": 1 }],
  "stats": { "eterna": 2, "quanta": 0, "arcana": 0 }
}
```

`data/industrial_demo/mmcr_extra/infusions/lower.json`

```json
{
  "recipe": "industrial_demo:lower",
  "requirements": {
    "apothic_enchanting:quanta": { "min": 5, "max": 15 }
  }
}
```

`mmcr_extra/infusions` 按配方 ID 绑定工业条件。省略 `recipe` 时，以绑定文件的资源 ID 为目标。同一配方只能绑定一次。区间包含端点，可单写 `min` 或 `max`，精确值写成 `{"exact":15}`，不可与区间混用。多项条件必须全部满足。不支持的属性即使要求为零也不匹配。原生配方解码后无法区分缺省的 0 和显式的 0，要强制要求支持某个零值，请在工业绑定中写明条件。

CEI 自有的 `create_enchantment_industry:infusing` 和 CEI 转入的 `apothic_enchanting:infusion` 采用同一规则。绑定的 `requirements` 只允许以下键。

| 神化属性 | 工业标识 |
| --- | --- |
| 位阶 | `apothic_enchanting:eterna` |
| 量子化 | `apothic_enchanting:quanta` |
| 阿卡纳 | `apothic_enchanting:arcana` |

旧数据包必须删除 `special` 字段，包括值为 `false` 的写法。绑定中出现该字段或任何扩展属性都会导致加载失败。若产物应仅由工业机器制作，请用 CEI 自有配方类型。绑定本身不会创建配方，也不会修改普通附魔台的匹配规则。

两种路径都复用 CEI 的候选顺序、盆内容模拟和实际扣料。工业条件不符时继续查找后续配方，更换书架或重载数据后在支付前复验。CEI 对神化原配方最高值的兼容处理保持不变，绑定文件中另写的上限始终严格执行。环境读数不随加工消耗。

## Java 接口

在模组装载完成后注册一次，不要每次进入世界或重载时注册。包名为 `dev.mmcrextra.api.enchant`。下例在隔离示例中以箱子模拟动态提供端，以木桶演示同一类型不同实体的白名单。接收器必须由实际工业设备主动调用扫描才产生效果。

```java
var id = ResourceLocation.parse("industrial_demo:resonance");
IndustrialEnchanting.registerProvider(BlockEntityType.CHEST, (level, pos, state, be, sink) -> {
    if (be instanceof Container box && sink.accepts(id))
        sink.add(id, box.getItem(0).getCount() * 1.25);
});
IndustrialEnchanting.registerReceiver(BlockEntityType.BARREL, (level, pos, state, be, policy) -> {
    if (!(be instanceof Container box) || box.isEmpty()) return ReceiverPolicy.NONE;
    if (!policy.allows(id)) return ReceiverPolicy.NONE;
    return policy.withFilter(ReceiverPolicy.Mode.WHITELIST, Set.of(id));
});
```

同样支持按 Block 注册。也可在方块或实体上直接实现 StatProvider、StatReceiver。回调只可读取服务端当前实例，不可保存世界引用、修改库存、强制加载区块或长期持有 Sink。配置策略先经过方块回调，再经过实体回调。只支持神化三项的设备可在公共初始化阶段调用 `IndustrialEnchanting.restrictToNative(type)`，其中 `type` 为设备的 `BlockEntityType<?>`。CEI 灌注机已注册此限制。它在两种回调后生效，保留原生三项中仍被允许的属性。

上例的箱子要给 MMCR 神化传感仓贡献共振，应在前述传感仓白名单的 `rules` 中将 `minecraft:chest` 加进 `sources.blocks`，并启用 `allow_dynamic`。要在自己的机器采用原生书架范围，可按以下方式接入。

```java
// 仅在安装神化时从隔离的兼容类调用。center 是书架检测中心。
StatSnapshot sample = NativeShelfScanner.scan(serverLevel, machinePos, center).snapshot();
var request = new StatRequirements(Map.of(id, new StatRange(5d, 15d)));
if (sample.valid() && request.matches(sample)) {
    // 可以考虑这条配方。实际扣料前仍须在服务端核对当前状态。
}
```

自有结构可用 `IndustrialEnchanting.begin(level, receiver)`，检查 valid 后对每个有效位置调用一次 add(pos, state)，最后一次 finish(eterna, quanta, arcana) 生成不可变结果。必须先确认整个作用区域已载入，原生来源筛选用 acceptsNative 与 nativeContribution 后再按机器原来方式聚合。只将 StatSnapshot 提交给异步规划。不要让工作线程读方块、实体或世界。保留缓存时应比对数据代次、结构版本、当前接收策略和有效期，动态条件在支付前复核。

## 兼容入口与维护

工业附魔新增的三个 Mixin 都只作用于 CEI。神化原生附魔台保持原有行为。InfuserBlockEntityMixin 在收集候选时保留实际 RecipeHolder ID，复用原生属性采样并补充护目镜。InfusingRecipeMixin 在 process 模拟成功时过滤候选，在实际执行前复验。CEI 没有公开的等价配方准入回调。

仅在安装 JEI 的客户端加载 InfusingCategoryMixin。CEI 在灌注分类以原始配方 ID 登记神化的展示副本，JEI 读取收藏和浏览记录时会从游戏配方管理器取回原始对象。该适配沿用 JEI 的 ID 编码，只在读回神化灌注配方时调用 CEI 的 InfusingRecipe.createDisplayRecipe，保证类型及输入输出正确。CEI 自有灌注配方直接沿用原对象。未改存档格式和书签键。

CEI 保留 177×66 的原灌注动画和原料槽坐标，下面用 JEI 部件分行绘制神化属性条，原界面下方增加三行各 10 像素的属性条和 2 像素留白，总尺寸为 177×98。CEI 仅展示位阶、量子化和阿卡纳。若工业上限低于原配方的最低要求，悬停同一行可看到冲突的两项限制，该配方无法匹配。MMCR 和 CEI 共用神化原版图集、填充宽度和悬停格式。MMCR 扩展条按定义的最小值和最大值映射，负值和零均为有效读数。

其余逻辑通过 Create 的 BlockEntityBehaviourEvent、NeoForge 数据包和网络事件、原有 MMCR Requirement、JEI 部件及 Jade 提供者接入。

不要为了新增一个属性修改神化原生统计记录、为每个属性加入独立 Mixin 或网络消息，也不要向 Extra 的生产代码写入整合包专属 ID。
