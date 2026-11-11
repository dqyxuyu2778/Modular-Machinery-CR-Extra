// Optional example. Restart after changing startup registrations.
// Tutorial: https://www.mcmod.cn/post/6854.html
MMCREvents.startup(event => {
  if (!Platform.isLoaded('mmcr_extra')) return;
  event.createMachine('eotp_core:integration_example')
    .recipePool('eotp_core:integration_example')
    .displayNameKey('machine.eotp_core.integration_example')
    .allowMultithreading(false).maxParallelAmount(1).register();
});
