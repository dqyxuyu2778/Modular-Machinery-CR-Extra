# 可选 KubeJS 示例

示例独立于发行 JAR。仅安装 MMCR Extra 不会注册测试机或示例配方。

## 安装

将此目录下的 `kubejs/` 合并复制到实例的 `kubejs/`，保留已有文件，然后重启游戏。需要 KubeJS 和 MMCR，以及配方所列联动模组。四个 JS 文件使用专有文件名，不修改已有脚本。

- `startup_scripts/mmcr_extra_example.js`：注册机器定义及配方池。
- `server_scripts/mmcr_extra_structure.js`：通过 MMCR 原生 KubeJS API 注册 5×5×5 结构。
- `server_scripts/mmcr_extra_recipes.js`：通过 `ServerEvents.recipes` 注册九条独立配方，按模组是否安装决定是否启用。
- `server_scripts/mmcr_extra_multi_resource.js`：新增一条多资源泥土配方，需全部相关联动安装。
- `data/`、`assets/`：示例机允许的神化方块标签及名称。

0.1.11 起，机器/配方池使用 `mmcr_extra:integration_example`，控制器仍为 `mmcr:integration_example_controller`，九个配方 ID 为 `mmcr_extra:examples/*`。这不依赖 EOTP_core。本测试版不提供旧 eotp_core ID 的存档映射，安装脚本后需按新标识重建示例；新实例不需要示例时可完全省略。

实现参考[MMCR KubeJS 教程](https://www.mcmod.cn/post/6854.html)，具体接口按 MMCR 0.1.7 核对：机器定义调用 `.register()`，结构声明调用 `.build()`。单次并行、无多线程；缺少可选联动的舱室位置替换为普通机壳。

## 移除

先移除世界中的示例控制器并保存，再从实例删除此示例包的专有脚本、示例语言文件及 `data/mmcr_extra/tags/block/apotheosis_structure_blocks.json`，然后重启。不要删除实例中其余 KubeJS 文件。

## 多资源泥土示例（0.1.5）

配方 ID：`mmcr_extra:examples/multi_resource_dirt`，耗时 40 tick，输出 1 个泥土。

| 类型 | 要求 |
|---|---|
| 物品 | 铁锭 1、铜锭 1 |
| 流体 | 水 250 mB、岩浆 100 mB |
| 辉光 | 生息 100、攻烈 50 |
| 源质 | 气（aer）8、地（terra）4 |
| 意志/灵质 | 原生 1.25、刚毅 2.5 |
| 药水效果 | 速度 I 10 秒、跳跃提升 I 5 秒 |
| 群系 | 传感范围同时具有平原、森林 |
| 辐射 | 0.001～0.1 Rad（显示为 1～100 mRad） |
| 神化 | 位阶 10～20、阿卡那 9.9～10.1、量子化 10～20 |
| FE | 20 FE/t，共 800 FE |
| 魔源 | 100 |
| 气压 | 至少 1 bar，消耗 1 mL/t，共 40 mL |
| 应力 | 原生 stress 参数 32、最低 16 RPM，JEI 按原生换算显示 512 SU |

结构机壳位置允许放入 MMCR 原生能量输入仓、气压输入接口、应力输入接口及额外流体输入仓。需要外部供能、供气及 Create 旋转来源；示例脚本不自动放置机器或添加资源。新增舱室后按 MMCR 原生方式重新检查结构连接。

AE 处理样板编码十项材料：铁、铜、水、岩浆、两种效果、两种辉光和两种源质；输出泥土。区块灵质、条件、FE、魔源、气压和应力由机器侧提供，不作为 AE 样板物品编码。
