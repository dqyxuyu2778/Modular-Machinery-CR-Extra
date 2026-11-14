# 灵魂能量、陨星与腾炎仪式（0.1.9）

普通灵魂能量输入仓仅在 Goety 存在时注册。在仓正下方放置 Goety 诅咒之笼，按 Goety 原生方式放入灵魂图腾或绑定的供能物品。仓直接读取笼子并通过 `decreaseSouls` 消耗原生灵魂；多个仓引用同一玩家供能时使用同一预留标识，避免重复计算储量。JEI 使用数值行，UI/Jade 显示可用灵魂及下方连接状况。

配方输入：`{"type":"mmcr_extra:soul_energy","amount":100}`。按 MMCR 一次性资源扣料，资源不足时不发配。

陨星仓仅在 Neo Vitae 存在时注册。配方输出需求：`{"type":"mmcr_extra:meteor","catalyst":"minecraft:iron_block"}`。催化剂标识选择 Neo Vitae 原生陨星配方；若希望消耗催化剂，应另写物品输入。落点在仓正上方 `1 + 原生陨星最大半径`，原生落区检查、陨星实体、下落和矿物生成均复用 Neo Vitae。不自动添加 LP/EV 消耗；其他配方资源可独立声明。每仓同时一颗陨星，落区未清空时等待。原生世界陨星并非 AE 可编码物品产物，示例以物品输入仓启动。

独立机器和配方在 `examples/kubejs`，不打进 JAR。包含灵魂转泥土、无 LP 的铁陨星，以及七类传感条件的原生发配对照配方。

腾炎仪式脚本归属 EOTP_core：`examples/kubejs/server_scripts/eotp_tengyan_ritual.js`。使用已安装 KubeJS Goety 的 `GoetyEvents.registerRitual` 注册结构类型 `eotp_tengyan`（中文通过语言键显示），配方使用原生 `goety:craft` 与 `.craftType('eotp_tengyan')`，祭坛周围 3 格内需 8 块腾炎块。可将 8 块搭成周围四根两格高的柱子；祭坛、下方诅咒之笼和原生祭台仍使用 Goety 方块。示例消耗燧石作为激活物、煤/烈焰粉/火药作为祭台材料、每秒 100 灵魂能量，持续 5 秒，共 500，生成 1 火焰弹。

七类传感条件沿用 0.1.8 的新规则：未满足时不接受样板发配，运行期间仍保留原生检查，四种世界传感器仍每 6000 tick 采样。
