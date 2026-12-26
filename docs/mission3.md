# 批处理、附属结构与扩展样板仓（0.1.10）

## 新方块

| 注册名（`mmcr_extra:`） | 功能 |
| --- | --- |
| `mmcr_batch_processing` | 批处理仓，默认最长批处理时间 600 tick |
| `pattern_interface_144` | 超级ME样板接口，144 槽，4 页 |
| `pattern_interface_ii_9` | ME样板接口二型，9 槽 |
| `pattern_interface_ii_36` | ME扩展样板接口二型，36 槽 |
| `pattern_interface_ii_144` | 超级ME样板接口二型，144 槽，4 页 |

样板仓需要 AE2。未安装 AE2 时不注册这些方块。普通 9 槽和 36 槽直接使用本体的 ME样板接口、ME扩展样板接口，不重复注册。没有新增线程仓。

## 批处理仓

在机器结构中允许并放置批处理仓后，扩展该机器单次可处理的数量，并按实际批数延长运行时间。复用 MMCR 原生配方规划、扣料、输出和存档，不创建额外执行线程。

右键可按 20 或 200 tick 调整最长批处理时间，范围 1～72000 tick。多个批处理仓取最大设置，不连乘。倍率上限为 1024。以原始并行为 1、单次耗时 20 tick、设置 600 tick 为例，上限为 30 次；只有 2 次材料时按 2 批计算耗时。原生配方修饰器先参与单次耗时计算。

安装批处理仓后应让多方块重新成形，确认控制器已绑定该组件；仅把一个仍符合结构要求的机壳替换为仓室时，原生结构快速检查可能沿用旧组件列表。该功能只作用于结构中实际绑定了批处理仓的机器。未添加批处理仓的机器保持原版行为。持续消耗类需求仍通过 MMCR 原生并行需求执行，编写配方时应一并检查单位时间消耗。

## 普通与二型样板仓

普通扩展仓只增加样板槽位，启动条件和发配仍走 MMCR 原生逻辑：条件不满足时不接受材料。

二型仓在 AE 网络有效、输入符合样板时先接收订单原料，并按先入先出方式缓存，待原生 MMCR 启动检查通过后交给原生执行逻辑。按接口与控制器的就绪变化唤醒，等候中每 20 tick 兜底重试，每刻最多向原生 MMCR 交接 4 笔。仍按 FIFO 顺序，队首无法解码时保留原始记录。每仓最多缓存 64 笔请求；每笔最多 256 个资源条目。缓存不替代 AE2 CPU 的订单记录。

界面直接使用 MMCR 同款 AE2/EAE 样板接口资源：9 槽使用原生 9 槽界面，36 槽与 144 槽使用原生扩展界面。144 槽只增加翻页按钮，每页 36 槽；退料按钮悬停分别显示本地队列、MMCR 托管、关联机器运行与待退状态。关联机器运行数不能用作订单计数。未安装 ExtendedAE 时改用 AE2 原生 9 槽界面分页，避免引入缺失资源。二型仓左侧返回按钮仅请求本接口退料，本地队列与 MMCR 托管各自处理其持有的未执行材料，送入原生返回库存，再由 AE2 返回网络。正在执行或已消耗的原料不会撤回。网络不可用或返回库存放不下时，余料保留，恢复后继续退回。退料未完成时暂停接受新请求，避免混入新订单。取消 AE2 CPU 订单本身不会自动退掉仓内缓存，请同时使用此按钮。

缓存写入方块存档，拆除掉落携带缓存数据；无法解码的资源数据保留原始记录，避免静默丢弃。实际验收范围见 `TEST_0.1.10.md`。

## KubeJS 附属多方块

完整可复制示例在 `examples/kubejs/startup_scripts/mmcr_extra_mission3.js` 和对应 `server_scripts` 文件。示例机器及配方不包含在发行 JAR；按目录复制到整合包 KubeJS 后重启。

通过 MMCR 原生 API 注册主结构，再声明附属结构：

```js
const Attachments = Java.loadClass('dev.mmcrextra.attachment.ExtraAttachments')
Attachments.replace('yourpack:machine', JSON.stringify([
  {
    id: 'storage_extension',
    requires: ['main'],
    blocks: [
      {x: 2, y: 0, z: 0, block: 'mmcr:basic_casing'},
      {x: 3, y: 0, z: 0, block: 'mmcr:item_input_bus_reinforced'}
    ]
  },
  {
    id: 'speed_extension',
    requires: ['storage_extension'],
    blocks: [
      {x: 2, y: 1, z: 0, block: 'minecraft:iron_block'},
      {x: 3, y: 1, z: 0, block: 'minecraft:redstone_block'}
    ],
    modifiers: [{target: 'duration', operation: 'multiply', value: 0.5}]
  }
]))
```

坐标相对控制器，使用 MMCR 主结构的基准朝向与旋转方式。`block` 支持 `#命名空间:方块标签`；也可以用 `any_of: ['id1', 'id2']`。`tags` 可附加原生结构位置标签。主结构和依赖结构的重叠坐标继承原有定义，不覆盖其方块要求；每个附属结构必须有自己的非重叠位置。

`requires` 声明前置附属结构，`main` 代表主结构。`conflicts` 声明互斥结构，同时匹配时双方都不启用，依赖它们的结构也停用。拒绝循环依赖和未知引用。每台机器最多 64 个附属结构，每个 1～4096 个方块，坐标各轴不超过 ±128。

附属结构每 20 tick 重新检查一次，采用原生结构匹配、舱室分类、占用检查和绑定逻辑；缺失时主结构仍可成立，附属舱室不再参加机器执行。不会强制加载未加载区块。修饰器的 `scope` 默认 `input`；并行或线程等其他目标需按本体声明对应作用域。修饰器使用 MMCR 原生实现，需要主机器启用 `allowModifiers(true)`。

`Attachments.clear('yourpack:machine')` 删除声明；`replace` 原子替换指定机器的全部声明。只有明确声明了附属结构的机器受影响。当前不添加独立附属结构控制器，也不增加 JEI 结构预览页。

## 参考与归属

参考 MMCE-Complement 的批处理时间计算及附属结构依赖/互斥语义，本版适配到 MMCR 0.2.6 的原生接口。参考版本：`647d629490e60fe6457f21c0f575ef5af98dc395`，仓库：https://github.com/Greediest-Studio/MMCE-Complement 。许可副本见 `docs/licenses/MMCE-Complement-LICENSE.txt`。

样板资源存储、网络回送、原生返回槽、输入隔离、模型与执行事务均尽量复用已安装 MMCR/AE2；未修改原模组 JAR。示例、诊断工具与存档不进入模组 JAR。
