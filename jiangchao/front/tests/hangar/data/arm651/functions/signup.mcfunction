execute as @a[tag=jc_test_red,tag=!jc_here] at @s if dimension minecraft:overworld if predicate jc:mounted run ride @s dismount
execute as @a[tag=jc_test_red,tag=!jc_here,team=] at @s if dimension minecraft:overworld unless predicate jc:mounted run scoreboard players set @s jc 31
execute as @a[tag=jc_test_blue,tag=!jc_here] at @s if dimension minecraft:overworld if predicate jc:mounted run ride @s dismount
execute as @a[tag=jc_test_blue,tag=!jc_here,team=] at @s if dimension minecraft:overworld unless predicate jc:mounted run scoreboard players set @s jc 32
schedule function arm651:ready 1s replace
