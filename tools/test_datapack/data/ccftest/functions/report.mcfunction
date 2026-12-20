ccf status 30 5 2
execute store result score @s ccf_x if entity @e[type=item,x=16,y=2,z=-2,dx=8,dy=8,dz=8,nbt={Item:{id:"createcompactedfarms:compacted_coop"}}]
tellraw @a [{"text":"CCFTEST removed coop2_items="},{"score":{"name":"@s","objective":"ccf_x"}},{"text":" nbt="},{"nbt":"Item","entity":"@e[type=item,limit=1,x=16,y=2,z=-2,dx=8,dy=8,dz=8,nbt={Item:{id:\"createcompactedfarms:compacted_coop\"}}]"}]
execute store result score @s ccf_x if entity @e[type=item,x=26,y=2,z=-2,dx=8,dy=8,dz=8,nbt={Item:{id:"createcompactedfarms:compacted_coop"}}]
tellraw @a [{"text":"CCFTEST exploded coop3_items="},{"score":{"name":"@s","objective":"ccf_x"}},{"text":" nbt="},{"nbt":"Item","entity":"@e[type=item,limit=1,x=26,y=2,z=-2,dx=8,dy=8,dz=8,nbt={Item:{id:\"createcompactedfarms:compacted_coop\"}}]"}]
execute store result score @s ccf_x if entity @e[type=chicken]
tellraw @a [{"text":"CCFTEST chicken_entities="},{"score":{"name":"@s","objective":"ccf_x"}}]
tellraw @a {"text":"CCFTEST done"}
