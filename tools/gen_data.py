"""Lang, recipe, tags, loot table, default feeds and ponder structure for Create Compacted Farms. argv[1] = src/main/resources."""
import json, os, sys
import nbtlib
from nbtlib import Compound, List, Int, String

R = sys.argv[1]
M = 'createcompactedfarms'
HEIGHT = 4  # keep equal to CoopShape.HEIGHT
A = os.path.join(R, 'assets', M)
D = os.path.join(R, 'data')
def w(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f: json.dump(data, f, indent=2, ensure_ascii=False); f.write('\n')

PONDER = {
    'compacted_coop': (
        ("Farming Eggs with the Compacted Coop", "Produire des œufs avec le Poulailler compacté"),
        [("The Compacted Coop keeps up to 1024 chickens as a simple number: no entities, no lag",
          "Le Poulailler compacté garde jusqu'à 1024 poules sous forme d'un simple nombre : aucune entité, aucun lag"),
         ("It takes a 3x3 area, %d blocks tall. Placing it needs all %d blocks free" % (HEIGHT, 9 * HEIGHT),
          "Il occupe une surface de 3x3 sur %d blocs de haut. Pour le poser, les %d blocs doivent être libres" % (HEIGHT, 9 * HEIGHT)),
         ("Power it with a shaft into the centre of the bottom, at 32 RPM or more. 64 RPM lays twice as fast",
          "Alimentez-le par un arbre au centre du dessous, à 32 RPM ou plus. À 64 RPM, la ponte est deux fois plus rapide"),
         ("Use Chicken Spawn Eggs on it to add chickens, one per egg. Funnels and hoppers can feed any part too",
          "Utilisez des œufs d'apparition de poule dessus pour ajouter des poules, une par œuf. Entonnoirs et trémies peuvent aussi l'alimenter par n'importe quelle partie"),
         ("With Soul Science, a Soul ARN Phial of Chicken adds 16 at once. Modpacks can change feeds with datapacks",
          "Avec Soul Science, une fiole d'ARN d'âme de poule en ajoute 16 d'un coup. Les modpacks peuvent changer les aliments par datapack"),
         ("Eggs and shed feathers are pushed into any inventory touching the sides of the bottom layer or below it: depots, chests, belts...",
          "Les œufs et les plumes perdues sont poussés dans tout inventaire touchant les côtés de la couche du bas ou placé dessous : dépôts, coffres, tapis..."),
         ("Use it with an empty hand to see its state. Sneak to take the eggs waiting inside. Breaking it keeps the chickens",
          "Utilisez-le main vide pour voir son état. Accroupi, vous prenez les œufs en attente. Le casser conserve les poules")]),
}

en = {
    "itemGroup.createcompactedfarms": "Create Compacted Farms",
    "block.createcompactedfarms.compacted_coop": "Compacted Coop",
    "block.createcompactedfarms.coop_part": "Compacted Coop",
    "farm.createcompactedfarms.chicken.animals": "Chickens",
    "tooltip.createcompactedfarms.animals": "%s: %s / %s",
    "tooltip.createcompactedfarms.coop_hint": "3x3x%d multiblock. Power from below at 32 RPM or more" % HEIGHT,
    "message.createcompactedfarms.no_room": "Not enough room: the coop needs a free 3x3 area, %d blocks tall" % HEIGHT,
    "message.createcompactedfarms.full": "Full: %2$s / %2$s %1$s",
    "message.createcompactedfarms.status": "%s: %s / %s | %s | Buffer: %s / %s",
    "message.createcompactedfarms.rate": "%s %s/min",
    "goggles.createcompactedfarms.compacted_coop": "Compacted Coop:",
    "goggles.createcompactedfarms.animals": "%s: %s / %s",
    "goggles.createcompactedfarms.per_minute": "%s per minute: %s",
    "goggles.createcompactedfarms.buffer": "Buffer: %s / %s",
    "goggles.createcompactedfarms.needs_rpm": "Needs %s RPM",
    "emi.category.createcompactedfarms.compacted_farm_feeding": "Compacted Farm Feeding",
    "emi.createcompactedfarms.feed_info": "+%s %s (rates at %s RPM)",
    "emi.createcompactedfarms.product_info": "%s: %s/h per animal",
}
fr = {
    "itemGroup.createcompactedfarms": "Create Compacted Farms",
    "block.createcompactedfarms.compacted_coop": "Poulailler compacté",
    "block.createcompactedfarms.coop_part": "Poulailler compacté",
    "farm.createcompactedfarms.chicken.animals": "Poules",
    "tooltip.createcompactedfarms.animals": "%s : %s / %s",
    "tooltip.createcompactedfarms.coop_hint": "Multibloc 3x3x%d. Alimenter par le dessous à 32 RPM ou plus" % HEIGHT,
    "message.createcompactedfarms.no_room": "Pas assez de place : le poulailler demande une zone libre de 3x3 sur %d blocs de haut" % HEIGHT,
    "message.createcompactedfarms.full": "Plein : %2$s / %2$s %1$s",
    "message.createcompactedfarms.status": "%s : %s / %s | %s | Réserve : %s / %s",
    "message.createcompactedfarms.rate": "%s %s/min",
    "goggles.createcompactedfarms.compacted_coop": "Poulailler compacté :",
    "goggles.createcompactedfarms.animals": "%s : %s / %s",
    "goggles.createcompactedfarms.per_minute": "%s par minute : %s",
    "goggles.createcompactedfarms.buffer": "Réserve : %s / %s",
    "goggles.createcompactedfarms.needs_rpm": "Requiert %s RPM",
    "emi.category.createcompactedfarms.compacted_farm_feeding": "Alimentation des fermes compactées",
    "emi.createcompactedfarms.feed_info": "+%s %s (débits à %s RPM)",
    "emi.createcompactedfarms.product_info": "%s : %s/h par animal",
}
for scene, ((he, hf), texts) in PONDER.items():
    en["%s.ponder.%s.header" % (M, scene)] = he
    fr["%s.ponder.%s.header" % (M, scene)] = hf
    for i, (te, tf) in enumerate(texts, 1):
        en["%s.ponder.%s.text_%d" % (M, scene, i)] = te
        fr["%s.ponder.%s.text_%d" % (M, scene, i)] = tf
w(os.path.join(A, 'lang', 'en_us.json'), en)
w(os.path.join(A, 'lang', 'fr_fr.json'), fr)

# ---- recipe: mechanical crafting, moderately cheap ----
w(os.path.join(D, M, 'recipes', 'compacted_coop.json'), {
    "type": "create:mechanical_crafting", "acceptMirrored": False,
    "pattern": [" PBP ", "PHAHP", "ASGSA"],
    "key": {"P": {"tag": "minecraft:planks"}, "B": {"item": "create:brass_sheet"}, "H": {"item": "minecraft:hay_block"},
            "A": {"item": "create:andesite_casing"}, "S": {"item": "create:shaft"}, "G": {"item": "create:cogwheel"}},
    "result": {"item": M + ":compacted_coop"}})

# ---- default farm type: eggs, and shed feathers (1 per 5 eggs). No meat. ----
w(os.path.join(D, M, 'compacted_farm_types', 'chicken.json'), {"entity": "minecraft:chicken", "products": [
    {"item": "minecraft:egg", "count": 1, "ticks_per_animal": 9000},
    {"item": "minecraft:feather", "count": 1, "ticks_per_animal": 45000}]})

# ---- default feeds ----
FD = os.path.join(D, M, 'compacted_farm_feeds')
w(os.path.join(FD, 'chicken_spawn_egg.json'),
  {"farm": M + ":chicken", "item": "minecraft:chicken_spawn_egg", "animals": 1})
w(os.path.join(FD, 'soulscience_chicken_phial.json'),
  {"farm": M + ":chicken", "item": "soulscience:filled_arn_phial", "nbt": {"Entity": "minecraft:chicken"}, "animals": 16,
   "remainder": "soulscience:arn_phial", "requires_mod": "soulscience"})

# ---- tags & loot ----
for tool in ('axe', 'pickaxe'):
    w(os.path.join(D, 'minecraft', 'tags', 'blocks', 'mineable', tool + '.json'),
      {"replace": False, "values": [M + ":compacted_coop", M + ":coop_part"]})
w(os.path.join(D, M, 'loot_tables', 'blocks', 'compacted_coop.json'), {
    "type": "minecraft:block",
    "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": M + ":compacted_coop", "functions": [
        {"function": "minecraft:copy_nbt", "source": "block_entity",
         "ops": [{"source": "Animals", "target": "BlockEntityTag.Animals", "op": "replace"}]}]}],
               "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

# ---- ponder structure 7x(2+HEIGHT)x7 ----
palette = [Compound({'Name': String('minecraft:white_concrete')}), Compound({'Name': String('minecraft:snow_block')}),
           Compound({'Name': String('create:creative_motor'), 'Properties': Compound({'facing': String('up')})}),
           Compound({'Name': String(M + ':compacted_coop')}),
           Compound({'Name': String('create:depot')})]
blocks = []
def put(x, y, z, state):
    blocks.append(Compound({'pos': List[Int]([Int(x), Int(y), Int(z)]), 'state': Int(state)}))
for x in range(7):
    for z in range(7):
        put(x, 0, z, (x + z) % 2)
put(3, 1, 3, 2)
put(3, 2, 3, 3)
put(5, 2, 3, 4)
for px in range(3):
    for py in range(HEIGHT):
        for pz in range(3):
            if (px, py, pz) == (1, 0, 1): continue
            palette.append(Compound({'Name': String(M + ':coop_part'), 'Properties': Compound(
                {'x': String(str(px)), 'y': String(str(py)), 'z': String(str(pz))})}))
            put(2 + px, 2 + py, 2 + pz, len(palette) - 1)
root = Compound({'size': List[Int]([Int(7), Int(2 + HEIGHT), Int(7)]), 'palette': List[Compound](palette),
                 'blocks': List[Compound](blocks), 'entities': List[Compound]([]), 'DataVersion': Int(3465)})
p = os.path.join(A, 'ponder', 'compacted_coop.nbt'); os.makedirs(os.path.dirname(p), exist_ok=True)
nbtlib.File(root, gzipped=True).save(p)
print('ok', len(en), len(fr))
