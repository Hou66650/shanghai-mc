# Shanghai Private Army

面向 Minecraft Java 1.20.1 / Fabric 的独立私人军队扩展。模组 ID 为 `shanghai_army`，不覆盖现有车辆、导航或城市模组。

完整需求、平衡设计和后续设想见 [REQUIREMENTS.md](REQUIREMENTS.md)。

## 功能

- 士兵归属部署者 UUID：1000 点生命、120 发弹药，每个所有者最多 200 名。
- 无人战车：5000 点生命、80 发炮弹，每个所有者最多 500 辆，不需要驾驶员。
- 士兵耗尽弹药后快速突进并近战；战车耗尽炮弹后切换为近战高达机甲状态。
- 所有者为附近单位补给后，单位恢复满弹药和远程模式。
- 持久化名册跨维度统计单位，区块卸载不会释放数量名额。
- 脉冲步枪和小范围脉冲炮共用伤害限制器。
- 地形破坏是服务端可选项，默认关闭，仅管理员可切换。

## 固定安全约束

- 所有自制武器和单位攻击的单次伤害不超过目标最大生命值的 25%，满血目标至少需要 4 次有效命中。
- 范围武器最多影响 24 个目标，实体爆炸半径不超过 3.5 格。
- `terrainDestruction` 默认关闭，关闭时不破坏方块、不产生火焰。
- 即使开启地形破坏，每次攻击最多处理半径 3 格内的 64 个方块，不破坏不可破坏方块，不产生掉落物。
- 所有者及其单位之间关闭友军伤害；自动索敌只针对敌对生物和其他所有者的军队单位。

## 游戏内命令

```text
/sh_army spawn soldier          部署自己的士兵
/sh_army spawn vehicle          部署自己的无人战车
/sh_army weapon rifle           获取脉冲步枪
/sh_army weapon cannon          获取小范围脉冲炮
/sh_army status                 查看本单位数量和地形开关状态
/sh_army resupply               为 32 格内自己的已加载单位补满弹药
/sh_army mode follow            自己的已加载单位跟随所有者
/sh_army mode hold              自己的已加载单位原地驻守
/sh_army dismiss soldiers       撤编自己的已加载士兵
/sh_army dismiss vehicles       撤编自己的已加载战车
/sh_army terrain on             管理员开启地形破坏
/sh_army terrain off            管理员关闭地形破坏
/sh_army terrain status         管理员查询地形开关
```

## 安装

### 房主与访客都需要

1. 使用 Minecraft Java 1.20.1、Fabric Loader 0.16.14、Fabric API 0.92.6。
2. 正常关闭游戏或服务器，备份主地图及当前 `mods` 目录。
3. 将同一个 `shanghai-army-0.1.0.jar` 放入房主端和访客的 `mods` 目录。
4. 同名旧版本只能保留一个；两端核对 jar 的 SHA-256。
5. 启动后检查 `[ShanghaiArmy] ready soldiers=200 vehicles=500 terrainDestruction=false`。
6. 先使用独立测试世界验收，再进入正式主地图。

自定义实体、物品和最大生命属性兼容补丁需要两端使用同一构建。仅在访客端安装不能创建全服军队。

### 地形破坏配置

服务端配置文件：`config/shanghai-army.json`。

```json
{
  "terrainDestruction": false,
  "blockBreaksPerShot": 64,
  "terrainRadius": 3.0
}
```

管理员可以在游戏内使用 `/sh_army terrain on|off`，配置会保存。即使手工修改配置，半径和方块数也会被截断到安全上限。

## 回退

1. 正常关闭房主端和访客客户端。
2. 从两端 `mods` 移除本模组 jar，恢复原有模组集合。
3. 如果只撤掉功能，保留安装前的地图备份作为回退点。
4. 如果开启过地形破坏并影响了主地图，必须恢复安装前的世界备份，不能只删除 jar。

## 构建

在仓库根目录执行，目标字节码为 Java 17：

```powershell
$env:JAVA_HOME = 'C:\path\to\JDK'
.\gradlew.bat -p army clean build --no-daemon
```

产物位于 `army/build/libs/shanghai-army-0.1.0.jar`。源码、配置和说明进入仓库；jar、日志、存档、测试世界和构建缓存不进入仓库。

## 已完成的验证

- Gradle `clean build` 和 JUnit 测试通过。
- 独立 Fabric 服务器使用 Minecraft 1.20.1 / Loader 0.16.14 成功加载模组。
- 实测士兵生命值为 1000、战车生命值为 5000，初始弹药分别为 120 和 80。
- 修复了原版最大生命属性将战车截断为 1024 的问题，并复测通过。
- 持久化名册测试覆盖 200/500 上限、独立所有者、重复注册、释放名额和 NBT 重载。
- 地形开关默认关闭，管理员开启、关闭和保存正常。
- 强制加载测试区块后，远程士兵消耗弹药并造成伤害，零弹药士兵接近并伤害敌方士兵，零弹药战车进入高达近战状态并使目标受伤。

## 尚未验收

- 当前只使用原型渲染：士兵采用僵尸外观，战车/高达采用铁傀儡外观；独立模型与转换动画留待后续补丁。
- 实时客户端画面、玩家右键武器、双人联机和正式军事基地部署尚未验收。
- 200 名士兵加 500 辆战车的满编性能尚未完成压力测试。
- 本模组不包含主地图建筑修改，不占用房主地图坐标。
