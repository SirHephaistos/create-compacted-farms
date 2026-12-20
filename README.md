# Create Compacted Farms

Lag-free animal farms for [Create](https://modrinth.com/mod/create-fabric) on Fabric 1.20.1.

**Compacted Coop**: a 3x3x4 multiblock that stores up to 1024 chickens as a number, without any
entities. You power it with a shaft into the centre of its bottom face, at 32 RPM or more; at 64 RPM it
produces twice as fast. It pushes its products into any inventory touching the sides of its bottom
layer, or placed below it (depots, chests, belts, hoppers...). Funnels and hoppers can also insert
feed into any part of it, or pull products out of any part.

## Config: `config/createcompactedfarms.json`

| key | default | meaning |
|---|---|---|
| `maxAnimals` | 1024 | animals one farm can hold |
| `minRpm` | 32 | minimum speed. Rates are given at this speed; the farm runs faster up to x2 at twice this speed |
| `stress` | 8 | stress impact per RPM (read at startup) |
| `bufferSize` | 64 | total items (all products together) held inside; production stops when full |
| `animations` | true | client: draw the moving parts (collector, belt, needle, vane). `false` leaves only the static model and the counter |
| `animationDistance` | 24 | client: moving parts are drawn only within this many blocks of the camera |
| `renderBeltItems` | false | client: draw the products riding the belt (costs one item render per egg, per coop, per frame) |

The counter on the gauge is drawn within 16 blocks. Everything static is an ordinary block model, meshed with the chunk.
A built-in resource pack, **Compacted Farms: 64x**, halves the coop textures (128 to 64 px); enable it in the Resource
Packs menu. Regenerate it after art changes with `python tools/gen_texture_pack_64.py`.

## Datapacks

### Farm types: `data/<namespace>/compacted_farm_types/<id>.json`

The farm id is `<namespace>:<id>`. The Compacted Coop uses `createcompactedfarms:chicken`, and this
mod ships this file for it:

```json
{
  "entity": "minecraft:chicken",
  "products": [
    { "item": "minecraft:egg",     "count": 1, "ticks_per_animal": 9000 },
    { "item": "minecraft:feather", "count": 1, "ticks_per_animal": 45000 }
  ]
}
```

Each product has its own counter. At the minimum speed, one animal yields `count` items every
`ticks_per_animal` ticks on average (vanilla chickens lay an egg every 6000 to 12000 ticks). Optional
fields are `"chance"` (0..1, default 1, rolled for each production event) and `"requires_mod"` (the
product is skipped when that mod is not loaded). The feathers are shed feathers, 1 for every 5 eggs.
Nothing is ever slaughtered.

To change the defaults, override the file from your own datapack at the same path,
`data/createcompactedfarms/compacted_farm_types/chicken.json`.

- **Eggs only, no feathers**: delete the feather line.

  ```json
  { "entity": "minecraft:chicken",
    "products": [ { "item": "minecraft:egg", "count": 1, "ticks_per_animal": 9000 } ] }
  ```
- **More feathers, but only half the time**: one roll every 12000 ticks per chicken.

  ```json
  { "item": "minecraft:feather", "count": 1, "ticks_per_animal": 12000, "chance": 0.5 }
  ```

### Feeds: `data/<namespace>/compacted_farm_feeds/<name>.json`

Feeds are the items that add animals to a farm. The mod ships two feeds:

```json
{ "farm": "createcompactedfarms:chicken", "item": "minecraft:chicken_spawn_egg", "animals": 1 }
```

```json
{ "farm": "createcompactedfarms:chicken", "item": "soulscience:filled_arn_phial",
  "nbt": { "Entity": "minecraft:chicken" }, "animals": 16,
  "remainder": "soulscience:arn_phial", "requires_mod": "soulscience" }
```

- `nbt` (optional): it must be contained in the item's tag. You can write it as a JSON object or as an
  SNBT string.
- `remainder` (optional): you get it back for each item consumed. A player feeding by hand gets it in
  their inventory. With automated feeding, it is pushed out together with the products.
- `requires_mod` (optional): the feed is skipped when that mod is not loaded.

The farm refuses feed that would take it past `maxAnimals`. To disable a shipped feed, override its
file with a feed that has `"requires_mod"` set to a mod that does not exist.

## Using the coop

- Right-click it with a feed item to feed the whole held stack, as far as there is room.
- Right-click it with an empty hand to see its state. Sneak and right-click with an empty hand to
  also take the items waiting inside.
- Breaking any part drops the coop with its animals stored inside. The item tooltip shows how many.
- Engineer's Goggles show the animals, each product per minute, the buffer and any missing RPM.

## License

Code under MIT (`LICENSE`). Art assets (textures, models, icons) are not licensed for reuse (`LICENSE-ASSETS`).

## About AI use

This mod is free and free to use. It was made with AI assistance, code and art alike.

I support everyone using AI to build their own projects, as long as those projects are non-commercial. Once a project becomes commercial and earns money, one of the first things it should do is pay an artist. For a mod, that means having an artist draw its textures and build its 3D models.
