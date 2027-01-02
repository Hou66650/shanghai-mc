# 云海高铁

Minecraft Java 1.20.1 的现代中国高铁实建扩展。由数据包一次性生成线路、三座车站和两列八编组列车，随后自动执行停站、发车与终点站折返。配套资源包提供银红涂装、蓝黑车窗、现代站场材质、纪念车票和线路图。

## 文件

- `generate_hsr.py`：生成完整数据包、资源包及 ZIP 安装包。
- `install_hsr.py`：安装到指定 Prism／Minecraft 实例，保留现有资源包并备份 `options.txt`。
- `validate_hsr.py`：检查 JSON、函数引用、填块体积、模型数量和 ZIP 完整性。
- `requirements.txt`：生成贴图所需的 Python 依赖。

生成结果写入本地 `highspeed/build/`；该目录和 ZIP 文件不会提交到仓库。

## 构建与验证

```bash
python -m pip install -r requirements.txt
python generate_hsr.py
python validate_hsr.py
```

目标环境：Minecraft Java 1.20.1，数据包和资源包格式均为 15。列车运行只使用原版命令与显示实体，不要求现成铁路 Mod；已有 Fabric 和其他 Mod 可以保留。

## 安装

先完成构建，再执行：

```bash
python install_hsr.py --instance "C:\Users\ASUS\AppData\Local\Programs\Shanghai-651-Prism\instances\Shanghai-651-LAN\minecraft" --world "新的世界"
```

如果世界已经打开，安装后执行一次 `/reload`。若游戏正在运行，资源包需重启游戏后生效，也可在“选项 → 资源包”中手动启用 `Yunhai-HSR-Beauty-v1.zip`。

## 游戏内内容

- 线路：一条双线高架铁路，东西向布置。
- 车站：西云站、中央枢纽站、东海站。
- 列车：G701 与 G702，均为八编组，自动停站约 100 tick 后发车。
- 控制：`/function hsr:train/stop` 暂停；`/function hsr:train/start` 恢复。
- 帮助：`/function hsr:help`。

## 坐标占用

- 建筑清障范围：X = -280…280，Y = 149…166，Z = -15…15。
- 桥梁支柱向下延伸至 Y = 64。
- 强制加载范围：X = -288…288，Z = -16…16。
- 首次生成会将世界出生点设为 `(0, 151, 0)`，并将在线玩家传送至中央枢纽站。

在新世界中使用时也应先备份存档。数据包只会自动建设一次，避免 `/reload` 重复生成。

## 验证记录

当前版本已通过静态检查：21 个函数、1,661 条命令、162 个列车显示部件、12 个车站文本显示器、2 个列车控制器；所有函数引用均可解析，所有 `fill` 均不超过 32,768 方块，ZIP CRC 检查通过。

游戏内实建与自动运行仍需要在目标客户端中复核。

## 已知行为

- 列车由 `block_display` 组成，可自动运行，但当前不提供乘客乘坐功能。
- 美化包会调整数种混凝土和铁块的原版贴图，因此同样使用这些方块的已有建筑也会呈现新材质。
- 未加载实例不会运行；目标线路已通过 `forceload` 保持加载。
