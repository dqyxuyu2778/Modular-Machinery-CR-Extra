// Optional Mission3 example: never registered inside the distributable JAR.
MMCREvents.startup(event => {
 if (!Platform.isLoaded('mmcr_extra') || !Platform.isLoaded('ae2')) return;
 const Definition=Java.loadClass('cn.howxu.mmcr.api.machine.definition.ModifierDefinition');
 event.registerModifier('mmcr_extra:attachment/speed_extension',Definition.of('duration','input',0.5,'multiply',false));
 event.createMachine('mmcr_extra:mission3_example').recipePool('mmcr_extra:mission3_example')
  .localizedName('Extra 批处理与缓存示例机').allowModifier('mmcr_extra:attachment/speed_extension')
  .allowMultithreading(false).maxParallelAmount(1).register();
});
