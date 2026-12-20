tellraw @a [{"text":"CCFTEST hopper_left="},{"nbt":"Items","block":"1 7 1"}]
setblock 1 7 1 air
ccf feed 1 6 1 minecraft:chicken_spawn_egg 64
ccf feed 3 6 3 minecraft:potion{Entity:"minecraft:cow"} 1
ccf feed 3 6 3 minecraft:potion{Entity:"minecraft:chicken"} 100
ccf feed 1 5 3 minecraft:chicken_spawn_egg 20
ccf feed 1 5 3 minecraft:chicken_spawn_egg 5
item replace entity @s weapon.mainhand with minecraft:chicken_spawn_egg 1
ccf use 2 6 2
ccf status 2 5 2
item replace entity @s weapon.mainhand with create:goggles 1
item replace entity @s armor.head with create:goggles 1
tp @s -2.5 4 -2.5 -45 25
