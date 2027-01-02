# 云海高铁

面向 Minecraft Java 1.20.1 的现代中国高铁扩展。当前主线是 **Fabric Mod**，提供 CRH380A 八编组列车、模块化线路、乘坐、手动驾驶、自动运行和道岔调度。早期 Python 数据包生成器仅作为旧版保留。

## Mod 功能

- 独立“云海高铁”创造模式物品栏。
- CRH 标准轨道、双线高架桥、接触网和车站轨道。
- 直接逐格放置，或使用线路规划器选择起点与终点自动铺线。
- 地面／高架模式、直线、L 形线路及坡道。
- CRH380A 八辆编组，每节约 25 格；流线车头、蓝色腰线、车窗、车门、转向架和受电弓。
- 空手右键车厢乘坐；用“道岔与调度控制器”右键列车切换自动／手动模式。
- 自动寻路、提前制动、车站停靠、终点换端折返和列车安全间隔。
- 道岔控制器右键轨道切换进路，选择结果随世界保存。

## 构建

从仓库根目录执行，需要 JDK 17：

```bash
.\gradlew -p highspeed build
```

如需重新生成模型、贴图和物品图标：

```bash
cd highspeed
python -m pip install -r requirements.txt
python generate_mod_assets.py
```

## 安装到当前实例

先完成 Gradle 构建，再在 `highspeed/` 中执行：

```bash
python install_mod.py --instance "C:\Users\ASUS\AppData\Local\Programs\Shanghai-651-Prism\instances\Shanghai-651-LAN\minecraft" --world "新的世界"
```

安装器会复制最新 Mod JAR，备份 `options.txt`，移除旧美化包的启用状态，并通过改名保留、停用旧数据包。若游戏仍占用存档，请先关闭世界再运行安装器。

局域网主机和所有客户端都必须安装同一个 Mod 与 Fabric API 0.92.6。安装后重启 Minecraft。

## 使用

1. 在创造模式物品栏打开“云海高铁”。
2. 直接放置轨道，或使用线路规划器右键起点和终点。右键空气切换地面／高架模式。
3. 将车站轨道替换进线路，列车会自动停靠。
4. 用 CRH380A 列车物品右键轨道生成八编组。生成点后方需要至少 175 格连续轨道。
5. 空手右键任意车厢乘坐。用调度控制器右键列车切换驾驶模式。
6. 手动驾驶：W 加速、S 制动；停车后再次按 S 换端。A／D 在当前道岔切换进路。
7. 自动模式：列车根据轨道连接和已保存的道岔进路运行，并自动停站、折返。

## 验证

```bash
.\gradlew -p highspeed test
cd highspeed
python validate_mod.py
```

当前测试覆盖直线／L 形／坡道铺线、道岔 NBT 持久化和制动速度；共 6 项 JUnit 测试。`validate_mod.py` 检查全部 JSON、方块状态模型引用、物品贴图、入口类、八编组声明及最终 JAR 内容。

Mod 已在隔离的 Fabric Loader 0.16.14 服务器中完成初始化，并成功生成、加载测试世界。游戏内乘坐、渲染、多人同步和调度仍需在目标客户端中验收。

## 已知行为

- 车站使用“云海站 X / Z”默认名称，当前版本尚未提供车站更名界面。
- 两点斜向铺线采用 L 形连接，不是平滑曲线；换向时以另一端驾驶室为控制端。
- 列车沿轨道节点运行，不自由驶离线路；非连续轨道会被视为终点。
- 旧版 `generate_hsr.py`、`install_hsr.py`、`validate_hsr.py` 属于数据包实现，不是新版 Mod 的构建入口。
