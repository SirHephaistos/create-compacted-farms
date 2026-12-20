execute as @a[tag=!ccf_init] at @s run function ccftest:setup
scoreboard players add @a[tag=ccf_init] ccf_t 1
execute as @a[tag=ccf_init,scores={ccf_t=15}] run ccf mspt
execute as @a[tag=ccf_init,scores={ccf_t=20}] run function ccftest:place
execute as @a[tag=ccf_init,scores={ccf_t=30}] run function ccftest:handfeed
execute as @a[tag=ccf_init,scores={ccf_t=40}] run function ccftest:hopper
execute as @a[tag=ccf_init,scores={ccf_t=80}] run ccf status 2 5 2
execute as @a[tag=ccf_init,scores={ccf_t=90}] run function ccftest:autofeed
execute as @a[tag=ccf_init,scores={ccf_t=100}] run function ccftest:measure
execute as @a[tag=ccf_init,scores={ccf_t=150}] run function ccftest:view_ne
execute as @a[tag=ccf_init,scores={ccf_t=400}] run function ccftest:view_gauge
execute as @a[tag=ccf_init,scores={ccf_t=650}] run function ccftest:view_belt
execute as @a[tag=ccf_init,scores={ccf_t=900}] run function ccftest:view_end
execute as @a[tag=ccf_init,scores={ccf_t=1300}] run function ccftest:measure
execute as @a[tag=ccf_init,scores={ccf_t=2500}] run function ccftest:measure
execute as @a[tag=ccf_init,scores={ccf_t=2490}] run ccf mspt
execute as @a[tag=ccf_init,scores={ccf_t=2520}] run function ccftest:break
execute as @a[tag=ccf_init,scores={ccf_t=2525}] run tp @s 2.5 5 2.5
execute as @a[tag=ccf_init,scores={ccf_t=2535}] run function ccftest:replace
execute as @a[tag=ccf_init,scores={ccf_t=2560}] run function ccftest:remove
execute as @a[tag=ccf_init,scores={ccf_t=2600}] run function ccftest:report
execute as @a[tag=ccf_init,scores={ccf_t=2700}] run function ccftest:bench
execute as @a[tag=ccf_init,scores={ccf_t=2720}] run function ccftest:bench_view
execute as @a[tag=ccf_init,scores={ccf_t=3320}] run function ccftest:bench_away
execute as @a[tag=ccf_init,scores={ccf_t=3920}] run function ccftest:bench_end
