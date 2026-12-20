execute as @a[tag=!ccf_init] at @s run function ccftest:setup
scoreboard players add @a[tag=ccf_init] ccf_t 1
execute as @a[tag=ccf_init,scores={ccf_t=15}] run ccf mspt
execute as @a[tag=ccf_init,scores={ccf_t=20}] run function ccftest:place
execute as @a[tag=ccf_init,scores={ccf_t=30}] run function ccftest:handfeed
execute as @a[tag=ccf_init,scores={ccf_t=40}] run function ccftest:hopper
execute as @a[tag=ccf_init,scores={ccf_t=80}] run ccf status 2 5 2
execute as @a[tag=ccf_init,scores={ccf_t=90}] run function ccftest:autofeed
execute as @a[tag=ccf_init,scores={ccf_t=100}] run function ccftest:measure
execute as @a[tag=ccf_init,scores={ccf_t=110}] run tp @s 2.5 4 -2.5 0 -22
execute as @a[tag=ccf_init,scores={ccf_t=200}] run item replace entity @s armor.head with air
execute as @a[tag=ccf_init,scores={ccf_t=200}] run tp @s 7.0 4 0.5 60 -8
execute as @a[tag=ccf_init,scores={ccf_t=700}] run tp @s 6.2 4.4 3.6 90 8
execute as @a[tag=ccf_init,scores={ccf_t=1300}] run function ccftest:measure
execute as @a[tag=ccf_init,scores={ccf_t=2500}] run function ccftest:measure
execute as @a[tag=ccf_init,scores={ccf_t=2490}] run ccf mspt
execute as @a[tag=ccf_init,scores={ccf_t=2520}] run function ccftest:break
execute as @a[tag=ccf_init,scores={ccf_t=2525}] run tp @s 2.5 5 2.5
execute as @a[tag=ccf_init,scores={ccf_t=2535}] run function ccftest:replace
execute as @a[tag=ccf_init,scores={ccf_t=2560}] run function ccftest:remove
execute as @a[tag=ccf_init,scores={ccf_t=2600}] run function ccftest:report
