// Optional demonstration. Copy all three example scripts and the mmcr_enchant_example language folder.
// Never included in the released JAR. The eotp_core data pack provides the sample stat and receiver.
MMCREvents.startup(event => {
  if (!['mmcr_extra', 'apothic_enchanting', 'eotp_core'].every(id => Platform.isLoaded(id))) return
  event.createMachine('mmcr_extra:entropy_example')
    .appearance('minecraft:iron_block')
    .displayNameKey('machine.mmcr_extra.entropy_example')
    .recipePool('mmcr_extra:entropy_example')
    .allowMultithreading(false).allowParallelism(true).maxParallelAmount(4)
    .register()
})
