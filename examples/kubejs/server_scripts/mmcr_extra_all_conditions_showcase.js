// Owner-requested all-resource JEI showcase. Runtime crafting is NOT part of this verification.
ServerEvents.recipes(event => {
  if (!["mmcr_extra", "astralsorcery", "thaumaturge", "ae2effects", "neovitae", "apothic_enchanting", "nuclearcraftneohaul", "ars_nouveau", "pneumaticcraft", "create"].every(id => Platform.isLoaded(id))) return;
  event.custom({
  "type": "mmcr:machine_recipe",
  "recipe_pool": "mmcr_extra:integration_example",
  "tick_time": 100,
  "requirements": [
    {
      "type": "minecraft:item",
      "item": {
        "item": "minecraft:iron_ingot"
      },
      "count": 2
    },
    {
      "type": "minecraft:item",
      "item": {
        "item": "minecraft:copper_ingot"
      },
      "count": 4
    },
    {
      "type": "minecraft:item",
      "item": {
        "item": "minecraft:redstone"
      },
      "count": 8
    },
    {
      "type": "minecraft:item",
      "item": {
        "item": "minecraft:diamond"
      },
      "count": 1
    },
    {
      "type": "minecraft:fluid",
      "fluid": {
        "fluid": "minecraft:water"
      },
      "amount": 1000
    },
    {
      "type": "minecraft:fluid",
      "fluid": {
        "fluid": "minecraft:lava"
      },
      "amount": 250
    },
    {
      "type": "mmcr_extra:essentia",
      "key": "thaumaturge:aer",
      "amount": 8
    },
    {
      "type": "mmcr_extra:essentia",
      "key": "thaumaturge:terra",
      "amount": 8
    },
    {
      "type": "mmcr_extra:essentia",
      "key": "thaumaturge:aqua",
      "amount": 8
    },
    {
      "type": "mmcr_extra:essentia",
      "key": "thaumaturge:ignis",
      "amount": 8
    },
    {
      "type": "mmcr_extra:essentia",
      "key": "thaumaturge:ordo",
      "amount": 8
    },
    {
      "type": "mmcr_extra:essentia",
      "key": "thaumaturge:perditio",
      "amount": 8
    },
    {
      "type": "mmcr_extra:lumen",
      "key": "astralsorcery:aevitas",
      "amount": 100
    },
    {
      "type": "mmcr_extra:lumen",
      "key": "astralsorcery:armara",
      "amount": 100
    },
    {
      "type": "mmcr_extra:lumen",
      "key": "astralsorcery:discidia",
      "amount": 100
    },
    {
      "type": "mmcr_extra:lumen",
      "key": "astralsorcery:evorsio",
      "amount": 100
    },
    {
      "type": "mmcr_extra:lumen",
      "key": "astralsorcery:vicio",
      "amount": 100
    },
    {
      "type": "mmcr_extra:lumen",
      "key": "astralsorcery:virel",
      "amount": 100
    },
    {
      "type": "mmcr_extra:lumen",
      "key": "astralsorcery:solyn",
      "amount": 100
    },
    {
      "type": "mmcr_extra:lumen",
      "key": "astralsorcery:nullae",
      "amount": 100
    },
    {
      "type": "mmcr_extra:lumen",
      "key": "astralsorcery:caldor",
      "amount": 100
    },
    {
      "type": "mmcr_extra:lumen",
      "key": "astralsorcery:hyle",
      "amount": 100
    },
    {
      "type": "mmcr_extra:lumen",
      "key": "astralsorcery:dynamis",
      "amount": 100
    },
    {
      "type": "mmcr_extra:lumen",
      "key": "astralsorcery:aion",
      "amount": 100
    },
    {
      "type": "mmcr_extra:lumen",
      "key": "astralsorcery:akasha",
      "amount": 100
    },
    {
      "type": "mmcr_extra:lumen",
      "key": "astralsorcery:prismatic",
      "amount": 100
    },
    {
      "type": "ae2effects:effect",
      "io": "input",
      "effect": "minecraft:speed",
      "amplifier": 0,
      "seconds": 30
    },
    {
      "type": "ae2effects:effect",
      "io": "input",
      "effect": "minecraft:jump_boost",
      "amplifier": 0,
      "seconds": 20
    },
    {
      "type": "ae2effects:effect",
      "io": "input",
      "effect": "minecraft:strength",
      "amplifier": 0,
      "seconds": 10
    },
    {
      "type": "mmcr_extra:spiritus",
      "spiritus": "raw",
      "amount": 2.5
    },
    {
      "type": "mmcr_extra:spiritus",
      "spiritus": "ruina",
      "amount": 5.0
    },
    {
      "type": "mmcr_extra:spiritus",
      "spiritus": "invictus",
      "amount": 7.5
    },
    {
      "type": "mmcr_extra:spiritus",
      "spiritus": "nihilum",
      "amount": 10.0
    },
    {
      "type": "mmcr_extra:spiritus",
      "spiritus": "vindicta",
      "amount": 12.5
    },
    {
      "type": "mmcr_extra:biome",
      "key": "minecraft:plains"
    },
    {
      "type": "mmcr_extra:biome",
      "key": "minecraft:forest"
    },
    {
      "type": "mmcr_extra:biome",
      "key": "minecraft:river"
    },
    {
      "type": "mmcr_extra:weather",
      "values": [
        "rain",
        "thunder"
      ]
    },
    {
      "type": "mmcr_extra:dimension",
      "values": [
        "minecraft:overworld"
      ]
    },
    {
      "type": "mmcr_extra:moon_phase",
      "values": [
        "0",
        "4"
      ]
    },
    {
      "type": "mmcr_extra:time",
      "min": 18000,
      "max": 6000
    },
    {
      "type": "mmcr_extra:radiation",
      "min": 0.001,
      "max": 0.1
    },
    {
      "type": "mmcr_extra:apotheosis",
      "stat": "eterna",
      "min": 40,
      "max": 80
    },
    {
      "type": "mmcr_extra:apotheosis",
      "stat": "quanta",
      "min": 15,
      "max": 30
    },
    {
      "type": "mmcr_extra:apotheosis",
      "stat": "arcana",
      "min": 60,
      "max": 100
    },
    {
      "type": "neoforge:energy",
      "fe_per_tick": 120
    },
    {
      "type": "ars_nouveau:source",
      "amount": 500
    },
    {
      "type": "pneumaticcraft:air",
      "io": "input",
      "air_per_tick": 2,
      "min_pressure": 2
    },
    {
      "type": "create:stress",
      "io": "input",
      "stress": 64,
      "min_rpm": 32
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
}).id("mmcr_extra:examples/all_conditions_dirt");
});
