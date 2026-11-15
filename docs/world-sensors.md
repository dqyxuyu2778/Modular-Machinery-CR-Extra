# 天气、维度、月相与时间传感仓（0.1.6）

新增方块：`mmcr_extra:mmcr_weather_sensor`、`mmcr_extra:mmcr_dimension_sensor`、`mmcr_extra:mmcr_moon_phase_sensor`、`mmcr_extra:mmcr_time_sensor`。无需联动模组；沿用 MMCR 原生舱室外观和只读菜单，Jade 显示缓存读数，没有 ME 在线或多方块组成提示。

每个仓室首次加载后的服务器 tick 先采样，随后每 **6000 游戏 tick** 更新一次（正常 20 TPS 下 5 分钟）。采样读取仓室/多方块所在 ServerLevel 的原生天气、维度 ID、月相与日内时间。右键、Jade 和配方验证读取同一份缓存，不额外触发采样。区块卸载期间不计逐 tick 工作；重新加载会重新采样。更改 `/time` 不会提前触发采样。

配方使用 MMCR 原生 `MachineRequirement` / `RequirementPlan` / `InputValidationOperation`。这些条件不扣除资源；从 0.1.8 起移除样板接收阶段的条件放行，条件未满足时由 MMCR 原生启动检查拒绝发配，运行阶段仍按原生流程检查。条件满足后是否运行由缓存值决定，因此自然状态变化最长需要等待 6000 tick 才反映到机器。既有群系仓及其他仓室的采样逻辑不变。

## 配方字段

在原生 `mmcr:machine_recipe` 的 `requirements` 中添加：

```json
[
  {"type":"mmcr_extra:weather","values":["rain","thunder"]},
  {"type":"mmcr_extra:dimension","values":["minecraft:overworld"]},
  {"type":"mmcr_extra:moon_phase","values":["0","4"]},
  {"type":"mmcr_extra:time","min":18000,"max":6000},
  {"type":"mmcr_extra:biome","key":"minecraft:plains"}
]
```

同一项 `values` 内为“或”，不同 requirement 之间为“且”。天气值为 `clear` / `rain` / `thunder`；`rain` 不包含雷暴，需要时同时列出。月相使用原版编号字符串：0 满月、1 亏凸月、2 下弦月、3 残月、4 新月、5 娥眉月、6 上弦月、7 盈凸月。维度必须使用完整注册 ID。

时间范围为闭区间 0～23999；`min > max` 表示跨午夜，如 18000～6000。时间不读取现实时间，也不使用累计游戏天数。不要在其他三种条件中填写时间范围。新条件只支持输入，可使用 MMCR 原生 `tags` 路由。

## JEI

只有配方实际声明的条件才显示。顺序为群系、天气、维度、月相、时间；同类多个需求合并为一项悬停列表。每行最多四项，第五项另起一行；群系仍用草方块图标。“四项一行”只应用于这五类条件，不改动辐射、神化、灵域、流明或 MMCR 原有耗时等排布。无虚拟物品或搜索条目。悬停范围按各项单独计算，详情仍由 MMCR 原生分页。

外置示例见 `examples/world-sensors-recipe.json`，需为目标机器添加对应五种仓室并使用相应配方池；文件不打入发行 JAR，也不自动安装到正在运行的整合包。

## 本轮验证状态

编译和打包通过；15 项单元测试通过，覆盖采样周期边界、时间跳变、跨午夜范围、天气/月相/维度匹配、四列换行及悬停边界。已检查 JAR 版本、四种方块资源和中英文翻译，示例及测试类不在发行包内。旧版已备份，0.1.6 已安装到 EOTP。尚未启动游戏验证原生条件运行、Jade/菜单与 JEI 实际排布；单元测试不等同于整包验收。

## 全条件配方 JEI 展示检查

用户随后授权仅查看配方 JEI。外置 KubeJS 配方 `mmcr_extra:examples/all_conditions_dirt` 已在完整整合包中加载：50 项声明，14 种运行时可用辉光（与注册表逐项匹配，排除空值）、六种源质、三个群系、五种灵质、三种药水效果及四种新条件。原生 JEI 两页均已截图，五类条件按四项一行排布，群系/天气/维度/月相/时间的悬停内容已检查。未提交订单、未执行合成或测试传感仓对实际配方运行的控制。截图与日志位于 `verification/all-conditions-showcase`。
