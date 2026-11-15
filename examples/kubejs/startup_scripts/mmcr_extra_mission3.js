// Optional Mission3 example: never registered inside the distributable JAR.
MMCREvents.startup(event => {
 if (!Platform.isLoaded('mmcr_extra') || !Platform.isLoaded('ae2')) return;
 event.createMachine('mmcr_extra:mission3_example').recipePool('mmcr_extra:mission3_example')
  .localizedName('Extra 批处理与缓存示例机').allowModifiers(true)
  .allowMultithreading(false).maxParallelAmount(1).register();
});
