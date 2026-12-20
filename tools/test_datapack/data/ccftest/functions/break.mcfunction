clear @s
ccf break 3 6 3
ccf status 2 5 2
execute store result score @s ccf_x if entity @e[type=item,nbt={Item:{id:"createcompactedfarms:compacted_coop"}}]
tellraw @a [{"text":"CCFTEST break coop_items="},{"score":{"name":"@s","objective":"ccf_x"}},{"text":" item="},{"nbt":"Item","entity":"@e[type=item,limit=1,nbt={Item:{id:\"createcompactedfarms:compacted_coop\"}}]"}]
kill @e[type=item,nbt=!{Item:{id:"createcompactedfarms:compacted_coop"}}]
