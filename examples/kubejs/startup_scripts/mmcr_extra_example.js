// Optional example. Restart after changing startup registrations.
// Tutorial: https://www.mcmod.cn/post/6854.html
MMCREvents.startup(event => {
  if (!Platform.isLoaded('mmcr_extra')) return;
  event.createMachine('mmcr_extra:integration_example')
    .recipePool('mmcr_extra:integration_example')
    .displayNameKey('machine.mmcr_extra.integration_example')
    .allowMultithreading(false).maxParallelAmount(1).register();
});
