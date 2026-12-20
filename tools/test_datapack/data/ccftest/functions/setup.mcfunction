tag @s add ccf_init
scoreboard objectives add ccf_t dummy
scoreboard objectives add ccf_x dummy
scoreboard players set @s ccf_t 0
gamemode survival @s
effect give @s resistance 99999 255 true
effect give @s saturation 99999 0 true
gamerule doMobSpawning false
gamerule doDaylightCycle false
time set 6000
forceload add -16 -16 48 32
fill -10 3 -10 40 3 20 smooth_stone
fill -10 4 -10 40 14 20 air
kill @e[type=!player]
setblock 2 4 2 create:creative_motor[facing=up]
data merge block 2 4 2 {ScrollValue:64}
setblock 0 5 1 chest[facing=west]
setblock 0 5 2 chest[facing=west]
setblock 0 5 3 chest[facing=west]
setblock 4 5 2 create:depot
setblock 11 6 11 stone
setblock 20 4 2 create:creative_motor[facing=up]
data merge block 20 4 2 {ScrollValue:32}
clear @s
tp @s -3.5 4 -3.5 -45 20
tellraw @a {"text":"CCFTEST setup"}
