# 江潮战争 4.1 · 风暴前线

适用于 Minecraft Java 1.20.1 和 Fabric。两位玩家各守一座核心，派出步兵和载具进攻，建造塔防并争夺首领技能。按 **B** 打开指挥面板。战斗时右上角显示实时地图，白色箭头表示自己，菱形表示载具。详见[操作卡和兵种表](CONTROLS.md)。

## 找到要改的代码

| 功能 | 入口 |
| --- | --- |
| 双方入场、单位同步、基地结算 | [Front.java](src/cn/shanghai/army/front/Front.java) |
| 经济、路线、部队和首领 | [Match.java](src/cn/shanghai/army/front/Match.java) |
| 塔防、武器、技能、特效 | [Combat.java](src/cn/shanghai/army/front/Combat.java) 和 [Fx.java](src/cn/shanghai/army/front/Fx.java) |
| 右上角小地图和指挥面板 | [FieldMap.java](src/cn/shanghai/army/front/FieldMap.java) 和 [Board.java](src/cn/shanghai/army/front/Board.java) |
| 战斗快捷键和输入拦截 | [BattleKey.java](src/cn/shanghai/army/front/BattleKey.java) 和 [Controls.java](opt/Controls.java) |
| 模型、瞄准、弹匣与音效 | [mesh.py](mesh.py)、[opt](opt/) 和 [音效生成器](../optics/sounds.py) |
| 场地、血条、命中和重生 | [arena.py](arena.py)、[hud](hud/) 和 [pack.py](pack.py) |

## 从仓库构建

在本目录运行。使用 Python 3.11 或 3.12，安装上级目录和 Optics 的依赖。构建在临时目录中完成，不需要正式存档、玩家资料或旧版模组。

```sh
python -m pip install -r ../requirements.txt -r ../optics/requirements.txt
python build.py --data-only
```

完整构建还需 JDK 17 或更新版本，以及启动过一次的 Prism 实例。目标为 Fabric Loader 0.16.14、Fabric API 0.92.6+1.20.1。使用 Fabric Maven 的 [Tiny Remapper 0.10.4 fat jar](https://maven.fabricmc.net/net/fabricmc/tiny-remapper/0.10.4/tiny-remapper-0.10.4-fat.jar) 和 [Yarn 1.20.1 build 10 v2](https://maven.fabricmc.net/net/fabricmc/yarn/1.20.1+build.10/yarn-1.20.1+build.10-v2.jar)。把下列路径替换为自己的路径。

```powershell
./build.ps1 -Game "./Prism/instances/Shanghai/minecraft" `
  -PrismLibraries "./Prism/libraries" -Jdk "./jdk-17" `
  -Remapper "./tools/tiny-remapper-0.10.4-fat.jar" `
  -Yarn "./tools/yarn-1.20.1+build.10-v2.jar"
```

也可以用 `python build.py --help` 查看等价参数。脚本复用仓库中的 [Army 资源](../../army/src/main/resources/) 和 [Optics 工具](../optics/)，只打包本项目代码和资源。完整构建会运行 [TestFront](TestFront.java) 与 [TestKeys](TestKeys.java)，检查 76 个单位、经济与技能、塔防、首领、11 个字母键、界面状态和组合键。场地生成会检查 228 条路径，血条生成会检查 6,002 种生命值。

## 在测试世界部署

1. 两端使用相同的 `build/Jiangchao-Front-4.1.jar`。它包含军队和枪械模块，同一实例中只装这一份，另保留 Fabric API。旧的独立军队、Optics 和 Front 模组应先移到备份目录。
2. 主机退出世界，复制测试存档。把 `build/r.27.-6.mca` 放进副本的 `region/`。这个文件覆盖主世界 X 13824 至 14335、Z -3072 至 -2561 的区域，已有同名文件时务必先备份。若还需要旧演习岛和返回点，请用[演习岛生成器](../README.md)或现有上海测试地图。
3. 将 `build/example/datapacks/` 的四个包放到副本的 `datapacks/`。依次启用 `jiangchao-open.zip`、`sh651-unit-bars.zip`、`zz-sh651-impact.zip`、`jc3-front.zip`，后面的包覆盖前面的同名函数。旧版同名包勿重复加载。
4. 在副本根目录创建空文件 `jc3.enabled`，与 `level.dat` 同级。正式对战请勿创建 `jc3.qa`，它会触发自动演练。进入世界后检查日志中的 `FRONT ready. QA=false`，确认双方有空快捷栏位。
5. 主机开放局域网，访客连接。若未自动入队，在步行状态下分别输入 `/jc3 red` 和 `/jc3 blue`。两人到位后验证计时、部队移动和双方血条。访客加入会重置进行中的单人演练。

## 可选测试

- [tests/hangar](tests/hangar/) 是旧演习岛 C 机库双人测试数据包，只在隔离副本使用。给两位测试玩家分别设置唯一标签 `jc_test_red` 和 `jc_test_blue`，红方执行 `/function arm651:start`。
- [hud/commissioning.py](hud/commissioning.py) 用环境变量 `JC_TEST_RED` 和 `JC_TEST_BLUE` 指定两位测试玩家，生成独立的战车验收包。正式构建不会运行它。
- [hud/build_impact.py](hud/build_impact.py) 支持用 `WORLD651` 指向含基础包的测试目录。只有显式配置 `JC_TEST_OWNER` 和 `JC_TEST_OTHER` 两个测试 UUID 才会自动安排靶测。参与者需带 `jc_qa` 标签。
- [tests/optics_trial.py](tests/optics_trial.py) 从本机原版单人世界复制旧演习岛的四个区域，生成相邻的临时 QA 世界。仅用于旧枪械回归，不会打包或上传该世界。

源码历史依次为 [3.0](https://github.com/Hou66650/shanghai-mc/tree/08e6bb256d8c86052fe43c348b11b385d0f6c80f/jiangchao/front)、[4.0](https://github.com/Hou66650/shanghai-mc/tree/fe6b694591776add2ede9cf20367c46736854ac7/jiangchao/front) 和 4.1。旧提交用于比较规则演进，完整构建请使用当前分支。
