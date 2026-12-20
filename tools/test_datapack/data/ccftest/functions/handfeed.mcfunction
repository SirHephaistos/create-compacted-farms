item replace entity @s weapon.mainhand with minecraft:chicken_spawn_egg 64
ccf use 2 6 2
item replace entity @s weapon.mainhand with minecraft:potion{Entity:"minecraft:chicken"} 1
ccf use 3 5 3
execute store result score @s ccf_x run clear @s minecraft:glass_bottle 0
tellraw @a [{"text":"CCFTEST handfeed returned_phials="},{"score":{"name":"@s","objective":"ccf_x"}}]
item replace entity @s weapon.mainhand with minecraft:wheat 3
ccf use 2 6 2
ccf status 2 5 2
