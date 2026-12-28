// One input, one output and one condition fit the native medium grid.
MMCREvents.client(event => {
  if (!['mmcr_extra', 'apothic_enchanting', 'eotp_core'].every(id => Platform.isLoaded(id))) return
  event.setCategoryForRecipePool('mmcr_extra:entropy_example', 'MEDIUM')
})
