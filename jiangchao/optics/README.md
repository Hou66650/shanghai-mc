# 江潮枪械 2.0

适用于上海 6.5.1、Minecraft Java 1.20.1、Fabric、Fabric API 和 Java 17。主机数据包管理选队、命中、血量、弹量和换弹计时。两端客户端根据主机发来的状态显示枪模、准星和动画。

## 操作

下车后在快捷栏留一格空位，输入 `/trigger jc`，按 T 打开聊天并选择队伍和出生点。出生点前有试射靶。输入 `/trigger jc set 9` 退出并回到上海站。

| 模拟枪 | 镜片 | 弹量 | 标称装填时间 |
| --- | --- | --- | --- |
| 赤电 | 1.5 倍环形红点 | 24 | 1.60 秒 |
| 蓝脉 | 2.5 倍环形分划 | 12 | 1.95 秒 |
| 白隼 | 5 倍刻线镜 | 5 | 2.60 秒 |

- 左键开火，按住右键开镜，松开复原。修改过原版键位时，攻击键负责开火，使用键负责开镜。
- 潜行时点一下左键切枪。按 R 提前装填，打空自动装填。也可以输入 `/trigger jc set 5`。
- 仅手持配发的模拟枪时接管操作，普通胡萝卜钓竿保持原样。游戏卡顿时实际换弹时间可能延长。

## 从源码构建

在本目录使用 Python 3.11 或 3.12、支持 `--release 17` 的 JDK 和已启动过一次的 Fabric 1.20.1 实例。该实例需已加载 Fabric API。构建脚本只读取本地游戏依赖，所有产物写入本目录的 `build/`。以下示例在 PowerShell 中运行，将示例路径换成本机目录。JDK 的 bin 目录已在 PATH 中时可省略 `--jdk`。

```powershell
python -m pip install -r requirements.txt
python build.py --game-dir "X:\Prism\instances\MyInstance\minecraft" --libraries "X:\Prism\libraries" --jdk "X:\Java\jdk-17"
```

`--game-dir` 指向含 `.fabric` 的游戏目录，`--libraries` 指向启动器共享的依赖目录。若启动器的缓存结构不同，可将环境变量 `JC_CLASSPATH` 设为完整的绝对类路径，再运行 `python build.py`。类路径需要 1.20.1 intermediary 客户端、Fabric Loader、Fabric API 模块、Mixin、JOML 及其依赖。

构建会运行 [主机数据包生成器](../game.py)、[模型和镜片生成器](mesh.py)、[音效生成器](sounds.py)，编译 [Java 源码](src/)，再由 [打包脚本](pack.py) 检查音效引用。[CheckHUD.java](CheckHUD.java) 在启用断言时检查三套弹量、装填进度和模型加载。测试通过后输出以下文件。

| 文件 | 安装位置 |
| --- | --- |
| `build/Jiangchao-Optics-2.0.jar` | 主机和每位访客实例的 `mods/` |
| `build/jiangchao.zip` | 仅主机世界的 `datapacks/` |

## 构建验证

开发环境使用 JDK 25 的 `--release 17` 目标编译，并在 Java 17 中验证。比较不同时间生成的包时，请比较解包后的文件。ZIP 时间戳和 Ogg 流编号可能变化，音效应比较解码后的采样率和采样数据。

## 更新与验证

1. 正常退出游戏，在存档目录外备份现有数据包。新世界先按[演习岛说明](../README.md)生成地形，只装一份数据包。
2. 已有演习岛的世界无需重建地形。如果原来使用 `jiangchao-open.zip` 覆盖旧版，将新数据包改名为 `jiangchao-open.zip` 替换该文件，保留旧包和原有加载顺序。
3. 两端启动装有模组的实例。选队后分别检查三种镜片、手动和自动换弹、对方的枪模、近处与远处的音效，以及退出后普通物品的操作。缺少客户端模组的玩家会看到原版道具。
4. 回退时先正常退出游戏，移走两端新增的 JAR，主机恢复备份的数据包。

客户端从物品标签 `JcDemo` 和 `JcType` 识别演习枪，并读取主机的动作栏消息。若修改 [game.py](../game.py) 中的消息格式，请同步更新 [Kit.java](src/Kit.java) 和 [CheckHUD.java](CheckHUD.java)。
