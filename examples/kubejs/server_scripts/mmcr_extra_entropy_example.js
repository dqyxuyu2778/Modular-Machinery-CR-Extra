// Optional demonstration. Copy all three example scripts and the mmcr_enchant_example language folder.
// Never included in the released JAR. The eotp_core data pack provides the sample stat and receiver.
MMCREvents.server(event => {
  if (!['mmcr_extra', 'apothic_enchanting', 'eotp_core'].every(id => Platform.isLoaded(id))) return
  const a = event.getAPI()
  event.createStructure('mmcr_extra:entropy_example')
    .pattern('ECE').pattern('IPO').pattern('BQB')
    .controller('C')
    .set('E', a.anyOf(a.block('mmcr_extra:mmcr_entropy_sensor'), a.block('mmcr_extra:mmcr_apotheosis_sensor'), a.block('minecraft:iron_block')))
    .set('I', a.anyOfItemInput())
    .set('O', a.anyOfItemOutput())
    .set('Q', a.block('minecraft:obsidian'))
    .set('P', a.block('mmcr:parallel_controller_normal'))
    .set('B', a.anyOf(a.block('minecraft:amethyst_block'), a.block('minecraft:iron_block'), a.block('minecraft:bookshelf')))
    .build()
})

ServerEvents.recipes(event => {
  if (!['mmcr_extra', 'apothic_enchanting', 'eotp_core'].every(id => Platform.isLoaded(id))) return
  function gate(id, input, sensor, output) {
    event.custom({
      type: 'mmcr:machine_recipe',
      recipe_pool: 'mmcr_extra:entropy_example',
      tick_time: 80, parallelized: true,
      requirements: [
        {type: 'minecraft:item', item: {item: input}, count: 1},
        sensor,
        {type: 'minecraft:item', io: 'output', stack: {id: output, count: 1}}
      ]
    }).id('mmcr_extra:examples/entropy/' + id)
  }
  gate('entropy_gate', 'minecraft:coal', {
    type: 'mmcr_extra:apotheosis', requirements: {'eotp_core:entropy': {min: 4.5, max: 5.5}}
  }, 'minecraft:diamond')
  gate('legacy', 'minecraft:iron_ingot', {
    type: 'mmcr_extra:apotheosis', stat: 'eterna', min: 0, max: 100
  }, 'minecraft:emerald')
})
