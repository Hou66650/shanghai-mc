tp @a[tag=jc_test_red,limit=1] 12790.5 13 -2863.5 -90 6
tp @a[tag=jc_test_blue,limit=1] 12810.5 13 -2863.5 90 6
execute positioned 12800 13 -2863 unless entity @e[type=shanghai_army:soldier,distance=..25] run function arm651:deploy
