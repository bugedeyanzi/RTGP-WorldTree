# RTGP-WorldTree（RTGP-世界树 / RTGP-WT）

[RTGP-SkyRailway](https://github.com/bugedeyanzi/RTGP-SkyRailway) 的联动 mod：**每张存档只生成一棵参天世界树**。

- **只有一棵**：位置 = 世界出生点外 `distance` 格（默认 2000），方向由世界种子决定（每张存档的树位置/形状都不一样）
- **参天**：默认高 260 格 —— 用 RTGP-SkyRailway 的扩展高度（最高到 448）
- 只在 RTGP-SkyRailway 的 RTG 世界（扩展高度世界）里生成
- Minecraft 1.12.2 · Forge · Outlands / Cleanroom
- 依赖：RTGP-SkyRailway ≥ 0.6.6（`rtg`，它依赖 CaveBiomesAPI）

## 配置 `config/rtgwt.cfg`

| 键 | 默认 | 说明 |
|---|---|---|
| `distance` | 2000 | 世界树离世界出生点的距离（格） |
| `height` | 260 | 树高（格）。会自动夹到世界最大高度以内 |
| `glowFruit` | true | 树冠里撒萤石「光果」（晚上会亮） |
| `enabled` | true | 总开关 |

## 命令

| 命令 | 说明 |
|---|---|
| `/rtgwt locate` | 打印世界树的坐标（x, z） |
| `/rtgwt tp` | 传送到世界树旁（权限等级 2：单人开作弊 / 服务器 OP） |

## 状态

0.1.1：第一版 + `/rtgwt locate` / `/rtgwt tp` 命令（未实机）。

设计见 [docs/worldtree-plan.md](docs/worldtree-plan.md)。

## 许可证

**RTGP-WorldTree License 1.1（RTGPWT-1.1）** —— GPL-3.0 骨架 + Section 2a Excluded Parties（同 RTGP-ChinaTerrain License 1.1）。
详见 [LICENSE.txt](LICENSE.txt)。
