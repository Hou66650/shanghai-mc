data modify storage arm651:test done set value 1b
execute as @a[tag=jc_test_red,limit=1] at @s run sh_army spawn soldier
execute positioned 12792.5 13 -2863.5 run tag @e[type=shanghai_army:soldier,distance=..0.6,limit=1,sort=nearest] add arm651_red
execute if entity @e[type=shanghai_army:soldier,tag=arm651_red,limit=1] run data merge entity @e[type=shanghai_army:soldier,tag=arm651_red,limit=1] {ShanghaiArmyMode:"HOLD"}
tp @a[tag=jc_test_red,limit=1] 12790.5 13 -2860.5 -70 5
execute as @a[tag=jc_test_red,limit=1] at @s run sh_army status
execute as @a[tag=jc_test_red,limit=1] at @s unless data entity @s Inventory[{Slot:2b}] run sh_army weapon rifle
execute as @a[tag=jc_test_blue,limit=1] at @s run sh_army spawn soldier
execute positioned 12808.5 13 -2863.5 run tag @e[type=shanghai_army:soldier,distance=..0.6,limit=1,sort=nearest] add arm651_blue
execute if entity @e[type=shanghai_army:soldier,tag=arm651_blue,limit=1] run data merge entity @e[type=shanghai_army:soldier,tag=arm651_blue,limit=1] {ShanghaiArmyMode:"HOLD"}
tp @a[tag=jc_test_blue,limit=1] 12810.5 13 -2860.5 70 5
execute as @a[tag=jc_test_blue,limit=1] at @s run sh_army status
execute as @a[tag=jc_test_blue,limit=1] at @s unless data entity @s Inventory[{Slot:2b}] run sh_army weapon rifle
schedule function arm651:audit 6s replace
