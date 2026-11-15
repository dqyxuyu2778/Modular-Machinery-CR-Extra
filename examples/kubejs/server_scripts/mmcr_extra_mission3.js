// All positions are south-facing offsets from the controller. Native MMCR handles rotation.
MMCREvents.server(event => {
 if (!Platform.isLoaded('mmcr_extra') || !Platform.isLoaded('ae2')) return;
 const api=event.getAPI();
 let pattern=api.anyOf(api.block('mmcr:ae2_me_pattern_interface'),
  api.block('mmcr_extra:pattern_interface_144'),
  api.block('mmcr_extra:pattern_interface_ii_9'),api.block('mmcr_extra:pattern_interface_ii_36'),api.block('mmcr_extra:pattern_interface_ii_144'));
 if (Platform.isLoaded('extendedae')) pattern=api.anyOf(pattern,api.block('mmcr:eae_me_extended_pattern_interface'));
 event.createStructure('mmcr_extra:mission3_example')
  .pattern('KIK','PCK','KOK').controller('C')
  .set('K',api.anyOf(api.block('mmcr:basic_casing'),api.block('mmcr_extra:mmcr_batch_processing')))
  .set('I',api.anyOfItemInput()).set('O',api.anyOfItemOutput()).set('P',pattern).build();
 const Attachments=Java.loadClass('dev.mmcrextra.attachment.ExtraAttachments');
 Attachments.replace('mmcr_extra:mission3_example',JSON.stringify([
  {id:'storage_extension',requires:['main'],blocks:[
   {x:2,y:0,z:0,block:'mmcr:basic_casing'},
   {x:3,y:0,z:0,block:'mmcr:item_input_bus_reinforced'}]},
  {id:'speed_extension',requires:['storage_extension'],blocks:[
   {x:2,y:1,z:0,block:'minecraft:iron_block'},
   {x:3,y:1,z:0,block:'minecraft:redstone_block'}],
   modifiers:[{target:'duration',value:0.5,operation:'multiply'}]}
 ]));
});
ServerEvents.recipes(event => {
 if (!Platform.isLoaded('mmcr_extra') || !Platform.isLoaded('ae2')) return;
 event.custom({type:'mmcr:machine_recipe',recipe_pool:'mmcr_extra:mission3_example',tick_time:20,
  requirements:[{type:'minecraft:item',item:{item:'minecraft:cobblestone'},count:1},
   {type:'minecraft:item',io:'output',stack:{id:'minecraft:stone',count:1}}]
 }).id('mmcr_extra:examples/mission3_stone');
});
