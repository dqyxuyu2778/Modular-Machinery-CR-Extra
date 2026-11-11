# 可选 KubeJS 示例

示例独立于发行 JAR。仅安装 MMCR Extra 不会注册测试机或示例配方。

## 安装

将此目录下的 `kubejs/` 合并复制到实例的 `kubejs/`，保留已有文件，然后重启游戏。需要 KubeJS 和 MMCR，以及配方所列联动模组。三个 JS 文件使用专有文件名，不修改已有脚本。

- `startup_scripts/mmcr_extra_example.js`：注册机器定义及配方池。
- `server_scripts/mmcr_extra_structure.js`：通过 MMCR 原生 KubeJS API 注册 5×5×5 结构。
- `server_scripts/mmcr_extra_recipes.js`：通过 `ServerEvents.recipes` 注册九条独立配方，按模组是否安装决定是否启用。
- `data/`、`assets/`：示例机允许的神化方块标签及名称。

为兼容旧示例存档，机器/配方池继续使用 `eotp_core:integration_example`，控制器仍为 `mmcr:integration_example_controller`，九个配方 ID 仍为 `eotp_core:examples/*`。这不依赖 EOTP_core。已有示例存档升级时请同时安装这些脚本；新实例不需要示例时可完全省略。

实现参考[MMCR KubeJS 教程](https://www.mcmod.cn/post/6854.html)，具体接口按 MMCR 0.1.7 核对：机器定义调用 `.register()`，结构声明调用 `.build()`。单次并行、无多线程；缺少可选联动的舱室位置替换为普通机壳。

## 移除

先移除世界中的示例控制器并保存，再从实例删除此示例包的专有脚本、示例语言文件及 `data/eotp_core/tags/block/apotheosis_structure_blocks.json`，然后重启。不要删除实例中其余 KubeJS 文件。
