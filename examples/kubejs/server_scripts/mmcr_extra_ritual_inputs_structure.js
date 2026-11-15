// Independent 7x7x7 native-input example. No structures are bundled in the mod JAR.
MMCREvents.server(event => {
 if (!['mmcr_extra','goety','neovitae'].every(id => Platform.isLoaded(id))) return;
 const a=event.getAPI();
 const ids=['mmcr_extra:mmcr_soul_energy_input','mmcr_extra:mmcr_meteor_output','mmcr:basic_casing','mmcr:energy_input_hatch','mmcr:fluid_input_hatch','mmcr:item_input_bus','mmcr:item_output_bus',
 'mmcr:ae2_me_pattern_interface','mmcr:pneumaticcraft_air_input_interface','mmcr:create_stress_input_interface',
 'mmcr_extra:mmcr_biome_sensor','mmcr_extra:mmcr_radiation_sensor','mmcr_extra:mmcr_apotheosis_sensor','mmcr_extra:mmcr_spiritus_input',
 'mmcr_extra:mmcr_me_essentia_input','mmcr_extra:mmcr_essentia_input','ae2effects:me_effect_input_hatch',
 'mmcr_extra:mmcr_lumen_input','mmcr_extra:mmcr_element_input','mmcr_extra:mmcr_ember_input',
 'mmcr_extra:mmcr_weather_sensor','mmcr_extra:mmcr_dimension_sensor','mmcr_extra:mmcr_moon_phase_sensor','mmcr_extra:mmcr_time_sensor'];
 let shell=a.anyOf(a.tag('mmcr_extra:apotheosis_structure_blocks'),a.anyOfSourceInput(),a.anyOfItemInput(),a.anyOfItemOutput());
 for(let i=0;i<ids.length;i++)shell=a.anyOf(shell,a.block(ids[i]));
 const s=event.createStructure('mmcr_extra:ritual_inputs_example');
 s.pattern('KKKKKKK','KKKKKKK','KKKKKKK','KKKCKKK','KKKKKKK','KKKKKKK','KKKKKKK');
 for(let i=0;i<5;i++)s.pattern('KKKKKKK','K.....K','K.....K','K.....K','K.....K','K.....K','KKKKKKK');
 s.pattern('KKKKKKK','KKKKKKK','KKKKKKK','KKKKKKK','KKKKKKK','KKKKKKK','KKKKKKK')
 .controller('C').set('K',shell).set('.',a.block('minecraft:air')).build();
});
