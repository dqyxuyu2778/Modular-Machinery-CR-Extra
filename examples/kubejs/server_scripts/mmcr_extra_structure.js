// Optional 5x5x5 example. Existing block/controller IDs are retained for save compatibility.
MMCREvents.server(event => {
  if (!Platform.isLoaded('mmcr_extra')) return;
  const api = event.getAPI();
  const casing = api.block('mmcr:basic_casing');
  const port = (name, mods) => mods.every(id => Platform.isLoaded(id))
    ? api.block('mmcr_extra:mmcr_' + name) : casing;
  const block = (id, mod) => Platform.isLoaded(mod) ? api.block(id) : casing;
  event.createStructure('mmcr_extra:integration_example')
    .pattern('KKKKK','KBILK','KACOK','KRFSK','KTGHK')
    .pattern('KKKKK','K...K','K...K','K...K','KKKKK')
    .pattern('KKKKK','K...K','K...K','K...K','KKKKK')
    .pattern('KKKKK','K...K','K...K','K...K','KKKKK')
    .pattern('KKKKK','KUVWK','KXYZK','KDENK','KKKKK').controller('C')
    .set('K', api.anyOf(casing, port('spiritus_input',['neovitae']),
      port('apotheosis_sensor',['apothic_enchanting']), api.tag('mmcr_extra:apotheosis_structure_blocks'),
      api.anyOfEnergyInput(), Platform.isLoaded('pneumaticcraft') ? api.anyOfAirInput() : casing,
      Platform.isLoaded('create') ? api.anyOfStressInput() : casing, api.anyOfFluidInput()))
    .set('.', api.block('minecraft:air'))
    .set('U', api.anyOfFluidInput()).set('V', api.anyOfFluidOutput())
    .set('W', Platform.isLoaded('ars_nouveau') ? api.anyOfSourceInput() : casing)
    .set('X', Platform.isLoaded('ars_nouveau') ? api.anyOfSourceOutput() : casing)
    .set('Y', block('ae2effects:me_effect_input_hatch','ae2effects'))
    .set('Z', block('ae2effects:me_effect_output_hatch','ae2effects'))
    .set('D', port('me_essentia_input',['ae2','thaumaturge','thaumicenergistics_ce']))
    .set('E', port('me_essentia_output',['ae2','thaumaturge','thaumicenergistics_ce']))
    .set('T', port('continuous_spell_output',['irons_spellbooks']))
    .set('G', block('mmcr:ae2_me_input_interface','ae2'))
    .set('H', block('mmcr:ae2_me_output_interface','ae2'))
    .set('N', block('mmcr:ae2_me_pattern_interface','ae2'))
    .set('I', api.anyOfItemInput()).set('O', api.anyOfItemOutput())
    .set('B', port('biome_sensor',[]))
    .set('A', api.anyOf(port('essentia_input',['thaumaturge']),port('me_essentia_input',['ae2','thaumaturge','thaumicenergistics_ce'])))
    .set('L', port('me_lumen_input',['ae2','astralsorcery','appliedas']))
    .set('R', port('radiation_sensor',['nuclearcraftneohaul']))
    .set('F', api.anyOf(port('essentia_output',['thaumaturge']),port('me_essentia_output',['ae2','thaumaturge','thaumicenergistics_ce'])))
    .set('S', api.anyOf(port('spell_output',['irons_spellbooks']),port('continuous_spell_output',['irons_spellbooks'])))
    .build();
});
