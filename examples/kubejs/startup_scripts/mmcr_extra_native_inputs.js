MMCREvents.startup(event => {
 if (!Platform.isLoaded('mmcr_extra')) return;
 event.createMachine('mmcr_extra:native_inputs_example').recipePool('mmcr_extra:native_inputs_example')
 .displayNameKey('machine.mmcr_extra.native_inputs_example').allowMultithreading(false).maxParallelAmount(1).register();
});
