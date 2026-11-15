// Optional examples, deliberately outside the mod JAR.
ServerEvents.recipes(event => {
  if (!Platform.isLoaded("mmcr_extra")) return;
  const examples = [
  {
    "id": "mmcr_extra:examples/apotheosis",
    "mods": [
      "apothic_enchanting"
    ],
    "recipe": {
      "type": "mmcr:machine_recipe",
      "recipe_pool": "mmcr_extra:integration_example",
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
          "type": "mmcr_extra:apotheosis",
          "stat": "eterna",
          "min": 10,
          "max": 20
        },
        {
          "type": "mmcr_extra:apotheosis",
          "stat": "arcana",
          "min": 9.9,
          "max": 10.1
        },
        {
          "type": "mmcr_extra:apotheosis",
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
    "id": "mmcr_extra:examples/biome",
    "mods": [],
    "recipe": {
      "type": "mmcr:machine_recipe",
      "recipe_pool": "mmcr_extra:integration_example",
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
          "type": "mmcr_extra:biome",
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
    "id": "mmcr_extra:examples/continuous_spell",
    "mods": [
      "irons_spellbooks"
    ],
    "recipe": {
      "type": "mmcr:machine_recipe",
      "recipe_pool": "mmcr_extra:integration_example",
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
          "type": "mmcr_extra:spell",
          "io": "output",
          "key": "irons_spellbooks:cone_of_cold",
          "spell_level": 1,
          "continuous": true
        }
      ]
    }
  },
  {
    "id": "mmcr_extra:examples/essentia",
    "mods": [
      "thaumaturge"
    ],
    "recipe": {
      "type": "mmcr:machine_recipe",
      "recipe_pool": "mmcr_extra:integration_example",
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
          "type": "mmcr_extra:essentia",
          "key": "thaumaturge:aer",
          "amount": 4
        },
        {
          "type": "mmcr_extra:essentia",
          "io": "output",
          "key": "thaumaturge:aer",
          "amount": 4
        }
      ]
    }
  },
  {
    "id": "mmcr_extra:examples/lumen",
    "mods": [
      "ae2",
      "astralsorcery",
      "appliedas"
    ],
    "recipe": {
      "type": "mmcr:machine_recipe",
      "recipe_pool": "mmcr_extra:integration_example",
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
          "type": "mmcr_extra:lumen",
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
    "id": "mmcr_extra:examples/mixed_order",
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
      "recipe_pool": "mmcr_extra:integration_example",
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
          "type": "mmcr_extra:essentia",
          "key": "thaumaturge:aer",
          "amount": 4
        },
        {
          "type": "mmcr_extra:biome",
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
          "type": "mmcr_extra:radiation",
          "min": 0.001,
          "max": 1000000
        },
        {
          "type": "mmcr_extra:lumen",
          "key": "astralsorcery:aevitas",
          "amount": 100
        },
        {
          "type": "mmcr_extra:spiritus",
          "spiritus": "raw",
          "amount": 1.25
        },
        {
          "type": "mmcr_extra:apotheosis",
          "stat": "eterna",
          "min": 10,
          "max": 20
        },
        {
          "type": "mmcr_extra:apotheosis",
          "stat": "arcana",
          "min": 9.9,
          "max": 10.1
        },
        {
          "type": "mmcr_extra:apotheosis",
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
    "id": "mmcr_extra:examples/radiation",
    "mods": [
      "nuclearcraftneohaul"
    ],
    "recipe": {
      "type": "mmcr:machine_recipe",
      "recipe_pool": "mmcr_extra:integration_example",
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
          "type": "mmcr_extra:radiation",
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
    "id": "mmcr_extra:examples/spell",
    "mods": [
      "irons_spellbooks"
    ],
    "recipe": {
      "type": "mmcr:machine_recipe",
      "recipe_pool": "mmcr_extra:integration_example",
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
          "type": "mmcr_extra:spell",
          "io": "output",
          "key": "irons_spellbooks:firebolt",
          "spell_level": 1
        }
      ]
    }
  },
  {
    "id": "mmcr_extra:examples/spiritus",
    "mods": [
      "neovitae"
    ],
    "recipe": {
      "type": "mmcr:machine_recipe",
      "recipe_pool": "mmcr_extra:integration_example",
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
          "type": "mmcr_extra:spiritus",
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
