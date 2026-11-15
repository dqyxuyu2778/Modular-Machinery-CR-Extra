// Standalone examples and native admission checks. Does not replace other machines.
ServerEvents.recipes(event => {
 if (!['mmcr_extra','goety','neovitae','apothic_enchanting','nuclearcraftneohaul'].every(id=>Platform.isLoaded(id))) return;
 event.custom({
  "type": "mmcr:machine_recipe",
  "recipe_pool": "mmcr_extra:ritual_inputs_example",
  "tick_time": 40,
  "requirements": [
    {
      "type": "minecraft:item",
      "item": {
        "item": "minecraft:coal"
      },
      "count": 1
    },
    {
      "type": "mmcr_extra:soul_energy",
      "amount": 100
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
}).id('mmcr_extra:examples/soul_energy_dirt');
 event.custom({
  "type": "mmcr:machine_recipe",
  "recipe_pool": "mmcr_extra:ritual_inputs_example",
  "tick_time": 40,
  "requirements": [
    {
      "type": "minecraft:item",
      "item": {
        "item": "minecraft:iron_block"
      },
      "count": 1
    },
    {
      "type": "mmcr_extra:meteor",
      "catalyst": "minecraft:iron_block"
    }
  ]
}).id('mmcr_extra:examples/iron_meteor');
 event.custom({
  "type": "mmcr:machine_recipe",
  "recipe_pool": "mmcr_extra:ritual_inputs_example",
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
      "type": "mmcr_extra:biome",
      "key": "minecraft:plains"
    },
    {
      "type": "mmcr_extra:radiation",
      "min": 0,
      "max": 1
    },
    {
      "type": "mmcr_extra:apotheosis",
      "stat": "eterna",
      "min": 0,
      "max": 100
    },
    {
      "type": "mmcr_extra:weather",
      "values": [
        "clear",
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
        "1",
        "2",
        "3",
        "4",
        "5",
        "6",
        "7"
      ]
    },
    {
      "type": "mmcr_extra:time",
      "min": 0,
      "max": 23999
    },
    {
      "type": "minecraft:item",
      "io": "output",
      "stack": {
        "id": "minecraft:brick",
        "count": 1
      }
    }
  ]
}).id('mmcr_extra:examples/all_sensors_satisfied');
 event.custom({
  "type": "mmcr:machine_recipe",
  "recipe_pool": "mmcr_extra:ritual_inputs_example",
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
      "type": "mmcr_extra:biome",
      "key": "minecraft:the_end"
    },
    {
      "type": "mmcr_extra:radiation",
      "min": 0,
      "max": 1
    },
    {
      "type": "mmcr_extra:apotheosis",
      "stat": "eterna",
      "min": 0,
      "max": 100
    },
    {
      "type": "mmcr_extra:weather",
      "values": [
        "clear",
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
        "1",
        "2",
        "3",
        "4",
        "5",
        "6",
        "7"
      ]
    },
    {
      "type": "mmcr_extra:time",
      "min": 0,
      "max": 23999
    },
    {
      "type": "minecraft:item",
      "io": "output",
      "stack": {
        "id": "minecraft:flint",
        "count": 1
      }
    }
  ]
}).id('mmcr_extra:examples/blocked_biome');
 event.custom({
  "type": "mmcr:machine_recipe",
  "recipe_pool": "mmcr_extra:ritual_inputs_example",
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
      "type": "mmcr_extra:biome",
      "key": "minecraft:plains"
    },
    {
      "type": "mmcr_extra:radiation",
      "min": 1000,
      "max": 2000
    },
    {
      "type": "mmcr_extra:apotheosis",
      "stat": "eterna",
      "min": 0,
      "max": 100
    },
    {
      "type": "mmcr_extra:weather",
      "values": [
        "clear",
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
        "1",
        "2",
        "3",
        "4",
        "5",
        "6",
        "7"
      ]
    },
    {
      "type": "mmcr_extra:time",
      "min": 0,
      "max": 23999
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
}).id('mmcr_extra:examples/blocked_radiation');
 event.custom({
  "type": "mmcr:machine_recipe",
  "recipe_pool": "mmcr_extra:ritual_inputs_example",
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
      "type": "mmcr_extra:biome",
      "key": "minecraft:plains"
    },
    {
      "type": "mmcr_extra:radiation",
      "min": 0,
      "max": 1
    },
    {
      "type": "mmcr_extra:apotheosis",
      "stat": "eterna",
      "min": 100,
      "max": 100
    },
    {
      "type": "mmcr_extra:weather",
      "values": [
        "clear",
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
        "1",
        "2",
        "3",
        "4",
        "5",
        "6",
        "7"
      ]
    },
    {
      "type": "mmcr_extra:time",
      "min": 0,
      "max": 23999
    },
    {
      "type": "minecraft:item",
      "io": "output",
      "stack": {
        "id": "minecraft:amethyst_shard",
        "count": 1
      }
    }
  ]
}).id('mmcr_extra:examples/blocked_apotheosis');
 event.custom({
  "type": "mmcr:machine_recipe",
  "recipe_pool": "mmcr_extra:ritual_inputs_example",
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
      "type": "mmcr_extra:biome",
      "key": "minecraft:plains"
    },
    {
      "type": "mmcr_extra:radiation",
      "min": 0,
      "max": 1
    },
    {
      "type": "mmcr_extra:apotheosis",
      "stat": "eterna",
      "min": 0,
      "max": 100
    },
    {
      "type": "mmcr_extra:weather",
      "values": [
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
        "1",
        "2",
        "3",
        "4",
        "5",
        "6",
        "7"
      ]
    },
    {
      "type": "mmcr_extra:time",
      "min": 0,
      "max": 23999
    },
    {
      "type": "minecraft:item",
      "io": "output",
      "stack": {
        "id": "minecraft:redstone",
        "count": 1
      }
    }
  ]
}).id('mmcr_extra:examples/blocked_weather');
 event.custom({
  "type": "mmcr:machine_recipe",
  "recipe_pool": "mmcr_extra:ritual_inputs_example",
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
      "type": "mmcr_extra:biome",
      "key": "minecraft:plains"
    },
    {
      "type": "mmcr_extra:radiation",
      "min": 0,
      "max": 1
    },
    {
      "type": "mmcr_extra:apotheosis",
      "stat": "eterna",
      "min": 0,
      "max": 100
    },
    {
      "type": "mmcr_extra:weather",
      "values": [
        "clear",
        "rain",
        "thunder"
      ]
    },
    {
      "type": "mmcr_extra:dimension",
      "values": [
        "minecraft:the_end"
      ]
    },
    {
      "type": "mmcr_extra:moon_phase",
      "values": [
        "0",
        "1",
        "2",
        "3",
        "4",
        "5",
        "6",
        "7"
      ]
    },
    {
      "type": "mmcr_extra:time",
      "min": 0,
      "max": 23999
    },
    {
      "type": "minecraft:item",
      "io": "output",
      "stack": {
        "id": "minecraft:ender_pearl",
        "count": 1
      }
    }
  ]
}).id('mmcr_extra:examples/blocked_dimension');
 event.custom({
  "type": "mmcr:machine_recipe",
  "recipe_pool": "mmcr_extra:ritual_inputs_example",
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
      "type": "mmcr_extra:biome",
      "key": "minecraft:plains"
    },
    {
      "type": "mmcr_extra:radiation",
      "min": 0,
      "max": 1
    },
    {
      "type": "mmcr_extra:apotheosis",
      "stat": "eterna",
      "min": 0,
      "max": 100
    },
    {
      "type": "mmcr_extra:weather",
      "values": [
        "clear",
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
        "7"
      ]
    },
    {
      "type": "mmcr_extra:time",
      "min": 0,
      "max": 23999
    },
    {
      "type": "minecraft:item",
      "io": "output",
      "stack": {
        "id": "minecraft:lapis_lazuli",
        "count": 1
      }
    }
  ]
}).id('mmcr_extra:examples/blocked_moon_phase');
 event.custom({
  "type": "mmcr:machine_recipe",
  "recipe_pool": "mmcr_extra:ritual_inputs_example",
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
      "type": "mmcr_extra:biome",
      "key": "minecraft:plains"
    },
    {
      "type": "mmcr_extra:radiation",
      "min": 0,
      "max": 1
    },
    {
      "type": "mmcr_extra:apotheosis",
      "stat": "eterna",
      "min": 0,
      "max": 100
    },
    {
      "type": "mmcr_extra:weather",
      "values": [
        "clear",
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
        "1",
        "2",
        "3",
        "4",
        "5",
        "6",
        "7"
      ]
    },
    {
      "type": "mmcr_extra:time",
      "min": 6000,
      "max": 6000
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
}).id('mmcr_extra:examples/blocked_time');
});
