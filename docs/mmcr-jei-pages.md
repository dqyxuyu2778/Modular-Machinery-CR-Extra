# MMCR JEI 自定义页面

适用版本为 Minecraft 1.21.1、NeoForge 21.1.265、MMCR 0.2.6+dev-9b20979ad 和 JEI 19.64.0.455。JEI 保持可选。以下类型全部位于 `dev.mmcrextra.api.client.jei`，仅从客户端 JEI 插件引用。

## 先选上游接口

| 需求 | 首选入口 |
|---|---|
| 选择 SMALL、MEDIUM、BIG | MMCR `RegisterJeiRecipeLayoutsEvent.setCategoryForRecipePool` 或原有 KubeJS 客户端声明 |
| 增加材料、产物、数量和实际可转移的槽 | MMCR `JeiIngredientAdapter` 及其注册表 |
| 增加详情行、悬停、索引 | MMCR `RecipeDetails` SPI 的 `handles`、`collect`、`append`、`index` |
| 完整自定义页面 | `RecipePages.Registration.recipe` 或 `pool` |
| 同一分类的宽、高、背景或 BIG 几何 | `RecipePages.Registration.layout` |
| 仅为 JEI 展开输入候选或显示运行中的资源 | `RecipePages.Registration.projection` |

MMCR 保留同一个 `MachineRecipeCategory`。该类是 final，上游书签、页面背景和分页代码都会检查其实际类型。保留这个分类可以继续使用原有的配方类型、图标、书签和转移处理器。

## 注册示例

将注册放在独立客户端类中。现有 JEI 插件的 `registerIngredients` 先检查 `mmcr`、`mmcr_extra` 以及每个联动模组，再调用该类。JEI 在所有插件完成此阶段后才注册分类。插件的 `onRuntimeUnavailable` 使用相同的模组判断调用 `close`。

```java
final class ExamplePages {
    private static final ResourceLocation OWNER = ResourceLocation.parse("example:recipe_pages");

    static void install() {
        RecipePages.register(OWNER, pages -> {
            pages.recipe(ResourceLocation.parse("example:mill/grind"), new GrindPage());
            pages.layout(ResourceLocation.parse("example:mill"), new RecipePageLayout() {
                @Override public int height(int original) { return Math.max(120, original); }
            });
        });
    }

    static void close() {
        RecipePages.unregister(OWNER);
    }
}

final class GrindPage implements RecipePage {
    @Override public boolean matches(ResourceLocation pool, MachineRecipeDisplay view, int w, int h) {
        return w >= 120 && h >= 60 && view.itemInputs().size() == 1 && view.itemOutputs().size() == 1;
    }

    @Override public void setRecipe(IRecipeLayoutBuilder builder, MachineRecipeDisplay view,
                                    IFocusGroup focuses, int w, int h) {
        var input = builder.addInputSlot(20, 20).setStandardSlotBackground();
        view.itemInputs().getFirst().baseStacks().forEach(input::addItemStack);
        builder.addOutputSlot(w - 36, 20).setOutputSlotBackground()
                .addItemStack(view.itemOutputs().getFirst().stack().copy());
        builder.moveRecipeTransferButton(w - 16, h - 16);
    }
}
```

此示例针对示例模组自己声明的单输入、单输出配方。真实页面还须校验对应的数量、概率、组件、耗时、条件和可用尺寸。依赖 Extra 的类应在判断已安装后才首次加载。不要把可选类型放入通用注册类的父类、接口、字段、事件方法签名或静态初始化器。

## 路由和生命周期

- 每个 owner 在一次注册中提交全部规则。重复注册同一 owner 将原子替换其旧规则，其他插件不受影响。重复声明同一种路由的同一 ID 会抛出异常，旧快照仍然有效。释放插件时调用 `unregister`。
- 查表先找精确配方 ID，再找 JEI 分类池。选中的页面若 `matches` 返回 false，整页走原生路径。匹配函数必须稳定，避免同一帧的槽位、额外组件、绘制和悬停选择不同页面。
- 页面匹配成功时，`setRecipe` 设置槽、索引和转移按钮，`createRecipeExtras` 增加控件，`draw` 绘制背景和动画，`getTooltip` 负责区域提示。后三项默认留空，JEI 仍然处理已声明槽的组件和提示。完整接管会跳过 MMCR 的 `indexRecipe` 与原生详情行，需要的索引和信息须由页面显式加入。
- 宽、高和背景按分类池实时计算。BIG 的 `layout` 根据展示数据的真实配方池调用，发生在 MMCR 与 Extra 完成元数据分页后。若多个物理池共用一个标签，应确保分类外框与每个物理池的槽位布局兼容。
- `RecipePageLayout.metadataTooltip` 在原生详情前按物理池调用。仅当指针命中这套布局自己占用的区域时返回 `true`，其余返回 `false` 让原生详情、魔力行及扩展仪表处理。它与完整自定义页面的 `getTooltip` 分开。
- `projection` 仅在构建 JEI 展示副本前执行。必须返回相同 ID、相同配方池的非空配方，原登记配方保持不变。不能将世界效果或虚拟样品加入实际可转移物品。
- 注册表仅存静态 ID 与无状态处理器。重载后使用传入的新配方、实时 GUI 缩放与当前数据映射。不得长期持有 Level、控制器、配方实例、玩家或构建器。

## 升级与验收

新增页面前先核对锁定版 MMCR 的布局事件和 SPI，再查上述接口。不要重复注入 `MachineRecipeCategory` 四个入口、尺寸返回值、`MachineRecipeDisplay.from` 或 `MachineRecipeLayout.forDisplay`。版本变动时检查实际 JAR 中带 `MachineRecipeDisplay` 的重载，避开 Object 桥接方法和内部布局重载。Extra 仅在 client 列表与 `OptionalMixins` 的 JEI 门槛同时满足时启用这些 Mixin。

离线运行 `RecipePagesTest` 检查索引、冲突、替换、卸载、尺寸和展示身份。客户端还需检查原生页面、自定义页面、无 JEI、仅安装 Extra、GUI 缩放、运行时重载、书签、提示、转移和交互。独服检查客户端类加载及 Mixin 日志。单元测试无法证明运行时注入和像素级外观。
