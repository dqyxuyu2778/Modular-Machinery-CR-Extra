// Optional single-order integration example. Not included in the mod JAR.
ServerEvents.recipes(event => {
  if (!["mmcr_extra", "ae2", "astralsorcery", "appliedas", "thaumaturge", "thaumicenergistics_ce", "ae2effects", "neovitae", "apothic_enchanting", "nuclearcraftneohaul", "ars_nouveau", "pneumaticcraft", "create"].every(id => Platform.isLoaded(id))) return;
  event.custom({
  "type": "mmcr:machine_recipe",
  "recipe_pool": "eotp_core:integration_example",
  "tick_time": 40,
  "requirements": [
    {"type": "eotp_core:essentia", "key": "thaumaturge:aer", "amount": 8},
    {"type": "eotp_core:essentia", "key": "thaumaturge:terra", "amount": 4},
    {
      "type": "minecraft:item",
      "item": {
        "item": "minecraft:iron_ingot"
      },
      "count": 1
    },
    {
      "type": "minecraft:item",
      "item": {
        "item": "minecraft:copper_ingot"
      },
      "count": 1
    },
    {
      "type": "minecraft:fluid",
      "fluid": {
        "fluid": "minecraft:water"
      },
      "amount": 250
    },
    {
      "type": "minecraft:fluid",
      "fluid": {
        "fluid": "minecraft:lava"
      },
      "amount": 100
    },
    {
      "type": "eotp_core:lumen",
      "key": "astralsorcery:aevitas",
      "amount": 100
    },
    {
      "type": "eotp_core:lumen",
      "key": "astralsorcery:discidia",
      "amount": 50
    },
    {
      "type": "ae2effects:effect",
      "io": "input",
      "effect": "minecraft:speed",
      "amplifier": 0,
      "seconds": 10
    },
    {
      "type": "ae2effects:effect",
      "io": "input",
      "effect": "minecraft:jump_boost",
      "amplifier": 0,
      "seconds": 5
    },
    {
      "type": "eotp_core:spiritus",
      "spiritus": "raw",
      "amount": 1.25
    },
    {
      "type": "eotp_core:spiritus",
      "spiritus": "invictus",
      "amount": 2.5
    },
    {
      "type": "eotp_core:biome",
      "key": "minecraft:plains"
    },
    {
      "type": "eotp_core:biome",
      "key": "minecraft:forest"
    },
    {
      "type": "eotp_core:radiation",
      "min": 0.001,
      "max": 0.1
    },
    {
      "type": "eotp_core:apotheosis",
      "stat": "eterna",
      "min": 10,
      "max": 20
    },
    {
      "type": "eotp_core:apotheosis",
      "stat": "arcana",
      "min": 9.9,
      "max": 10.1
    },
    {
      "type": "eotp_core:apotheosis",
      "stat": "quanta",
      "min": 10,
      "max": 20
    },
    {
      "type": "neoforge:energy",
      "fe_per_tick": 20
    },
    {
      "type": "ars_nouveau:source",
      "amount": 100
    },
    {
      "type": "pneumaticcraft:air",
      "io": "input",
      "air_per_tick": 1,
      "min_pressure": 1
    },
    {
      "type": "create:stress",
      "io": "input",
      "stress": 32,
      "min_rpm": 16
    },
    {
      "type": "minecraft:item",
      "io": "output",
      "stack": {
        "id": "minecraft:dirt",
        "count": 1
      }
    }
  ]
}).id("eotp_core:examples/multi_resource_dirt");
});
