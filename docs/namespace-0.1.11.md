# 0.1.11 命名空间迁移

本版将 Extra 拥有的旧 eotp_core 舱室、物品、方块实体关联、配方需求、资源和示例标识统一为 mmcr_extra。按照测试版要求，不提供旧存档 remap。

- 舱室示例：eotp_core:mmcr_biome_sensor → mmcr_extra:mmcr_biome_sensor。
- 需求示例：eotp_core:lumen → mmcr_extra:lumen；eotp_core:biome → mmcr_extra:biome。
- 示例机器和配方脚本随 examples 同步更新；安装者应同步替换脚本并重建旧实例和已编码样板。
- 依赖检测、舱室配方判断、库存拉取、发配和耗时逻辑保持原实现。

验证：24项已有单元测试通过；1.21.1 / NeoForge 21.1.265 指定完整整合包成功启动并进入独立测试存档；确认旧 eotp_core:mmcr_* 方块未注册、新群系仓标识注册成功。发行 JAR 315项，不含 assets/data/screens 下的旧 eotp_core 目录，不包含示例多方块、临时探针或第三方依赖。

JAR SHA256：5ecd72f04e6d4ace273ecd30d21d127af4e8b202441fd0d4a9b8cdd340f6de0f。
本轮是标识迁移验收，没有重新穷举全部舱室组合与自动合成配方。
