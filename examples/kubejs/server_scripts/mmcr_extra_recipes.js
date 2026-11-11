// Optional examples, deliberately outside the mod JAR.
ServerEvents.recipes(event => {
  if (!Platform.isLoaded("mmcr_extra")) return;
  const examples = [
  {
    "id": "eotp_core:examples/apotheosis",
    "mods": [
      "apothic_enchanting"
    ],
    "recipe": {
      "type": "mmcr:machine_recipe",
      "recipe_pool": "eotp_core:integration_example",
      "tick_time": 100,
      "requirements": [
        {
          "type": "minecraft:item",
          "item": {
            "item": "minecraft:lapis_lazuli"
          },
          "count": 1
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
          "type": "minecraft:item",
          "io": "output",
          "stack": {
            "id": "minecraft:experience_bottle",
            "count": 1
          }
        }
      ]
    }
  },
  {
    "id": "eotp_core:examples/biome",
    "mods": [],
    "recipe": {
      "type": "mmcr:machine_recipe",
      "recipe_pool": "eotp_core:integration_example",
      "tick_time": 20,
      "requirements": [
        {
          "type": "minecraft:item",
          "item": {
            "item": "minecraft:wheat_seeds"
          },
          "count": 1
        },
        {
          "type": "eotp_core:biome",
          "key": "minecraft:plains"
        },
        {
          "type": "minecraft:item",
          "io": "output",
          "stack": {
            "id": "minecraft:wheat",
            "count": 1
          }
        }
      ]
    }
  },
  {
    "id": "eotp_core:examples/continuous_spell",
    "mods": [
      "irons_spellbooks"
    ],
    "recipe": {
      "type": "mmcr:machine_recipe",
      "recipe_pool": "eotp_core:integration_example",
      "tick_time": 20,
      "requirements": [
        {
          "type": "minecraft:item",
          "item": {
            "item": "minecraft:blaze_powder"
          },
          "count": 1
        },
        {
          "type": "eotp_core:spell",
          "io": "output",
          "key": "irons_spellbooks:cone_of_cold",
          "spell_level": 1,
          "continuous": true
        }
      ]
    }
  },
  {
    "id": "eotp_core:examples/essentia",
    "mods": [
      "thaumaturge"
    ],
    "recipe": {
      "type": "mmcr:machine_recipe",
      "recipe_pool": "eotp_core:integration_example",
      "tick_time": 20,
      "requirements": [
        {
          "type": "minecraft:item",
          "item": {
            "item": "minecraft:glass_bottle"
          },
          "count": 1
        },
        {
          "type": "eotp_core:essentia",
          "key": "thaumaturge:aer",
          "amount": 4
        },
        {
          "type": "eotp_core:essentia",
          "io": "output",
          "key": "thaumaturge:aer",
          "amount": 4
        }
      ]
    }
  },
  {
    "id": "eotp_core:examples/lumen",
    "mods": [
      "ae2",
      "astralsorcery",
      "appliedas"
    ],
    "recipe": {
      "type": "mmcr:machine_recipe",
      "recipe_pool": "eotp_core:integration_example",
      "tick_time": 20,
      "requirements": [
        {
          "type": "minecraft:item",
          "item": {
            "item": "minecraft:amethyst_shard"
          },
          "count": 1
        },
        {
          "type": "eotp_core:lumen",
          "key": "astralsorcery:aevitas",
          "amount": 100
        },
        {
          "type": "minecraft:item",
          "io": "output",
          "stack": {
            "id": "minecraft:quartz",
            "count": 1
          }
        }
      ]
    }
  },
  {
    "id": "eotp_core:examples/mixed_order",
    "mods": [
      "ae2",
      "thaumaturge",
      "thaumicenergistics_ce",
      "astralsorcery",
      "appliedas",
      "nuclearcraftneohaul",
      "irons_spellbooks",
      "neovitae",
      "apothic_enchanting",
      "ars_nouveau",
      "ae2effects"
    ],
    "recipe": {
      "type": "mmcr:machine_recipe",
      "recipe_pool": "eotp_core:integration_example",
      "tick_time": 40,
      "requirements": [
        {
          "type": "minecraft:item",
          "item": {
            "item": "minecraft:iron_ingot"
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
          "type": "ars_nouveau:source",
          "amount": 100
        },
        {
          "type": "eotp_core:essentia",
          "key": "thaumaturge:aer",
          "amount": 4
        },
        {
          "type": "eotp_core:biome",
          "key": "minecraft:plains"
        },
        {
          "type": "ae2effects:effect",
          "io": "input",
          "effect": "minecraft:speed",
          "amplifier": 0,
          "seconds": 10
        },
        {
          "type": "eotp_core:radiation",
          "min": 0.001,
          "max": 1000000
        },
        {
          "type": "eotp_core:lumen",
          "key": "astralsorcery:aevitas",
          "amount": 100
        },
        {
          "type": "eotp_core:spiritus",
          "spiritus": "raw",
          "amount": 1.25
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
          "type": "minecraft:item",
          "io": "output",
          "stack": {
            "id": "minecraft:echo_shard",
            "count": 1
          }
        }
      ]
    }
  },
  {
    "id": "eotp_core:examples/radiation",
    "mods": [
      "nuclearcraftneohaul"
    ],
    "recipe": {
      "type": "mmcr:machine_recipe",
      "recipe_pool": "eotp_core:integration_example",
      "tick_time": 20,
      "requirements": [
        {
          "type": "minecraft:item",
          "item": {
            "item": "minecraft:redstone"
          },
          "count": 1
        },
        {
          "type": "eotp_core:radiation",
          "min": 0.001,
          "max": 1000000
        },
        {
          "type": "minecraft:item",
          "io": "output",
          "stack": {
            "id": "minecraft:glowstone_dust",
            "count": 1
          }
        }
      ]
    }
  },
  {
    "id": "eotp_core:examples/spell",
    "mods": [
      "irons_spellbooks"
    ],
    "recipe": {
      "type": "mmcr:machine_recipe",
      "recipe_pool": "eotp_core:integration_example",
      "tick_time": 20,
      "requirements": [
        {
          "type": "minecraft:item",
          "item": {
            "item": "minecraft:snowball"
          },
          "count": 1
        },
        {
          "type": "eotp_core:spell",
          "io": "output",
          "key": "irons_spellbooks:firebolt",
          "spell_level": 1
        }
      ]
    }
  },
  {
    "id": "eotp_core:examples/spiritus",
    "mods": [
      "neovitae"
    ],
    "recipe": {
      "type": "mmcr:machine_recipe",
      "recipe_pool": "eotp_core:integration_example",
      "tick_time": 40,
      "requirements": [
        {
          "type": "minecraft:item",
          "item": {
            "item": "minecraft:copper_ingot"
          },
          "count": 1
        },
        {
          "type": "eotp_core:spiritus",
          "spiritus": "invictus",
          "amount": 2.5
        },
        {
          "type": "minecraft:item",
          "io": "output",
          "stack": {
            "id": "minecraft:prismarine_crystals",
            "count": 1
          }
        }
      ]
    }
  }
];
  examples.forEach(example => {
    if (example.mods.every(id => Platform.isLoaded(id))) event.custom(example.recipe).id(example.id);
  });
});
