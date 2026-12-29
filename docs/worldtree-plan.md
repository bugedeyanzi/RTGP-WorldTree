# RTGP-WorldTree · 设计 / 计划（0.1.0）

## 目标

- 每张存档**只有一棵**参天世界树。
- 位置：世界出生点外 `distance` 格（默认 2000），方向由世界种子决定。
- 高度：默认 260 格（可调，最高吃满 RTGP-SkyRailway 的 448）。
- 只在 RTGP-SkyRailway 的扩展高度世界（`SkyRailwaySupport.isActive(world)`）里生成。

## 怎么挂进世界生成

1. `preInit`：`GameRegistry.registerWorldGenerator(new WorldTreeGenerator(), 0)`
2. 1.12.2 的 Forge 在 `Chunk.populate(...)` 里调 `GameRegistry.generateWorld(...)` → 每个区块的 populate 都会调我们的
   `IWorldGenerator`（RTG 的 `ChunkGeneratorRTG` 也是走 Chunk.populate，一样生效）。
3. 每个区块：
   - 先看 `PLANS` 里有没有这个种子的 `WorldTreePlan`（没有就建）；
   - 建 plan：出生点 + 种子角度 × `distance` → (cx, cz)；`world.getChunkFromChunkCoords(cx>>4, cz>>4)`
     拿中心区块（没生成会顺手生成一次 —— 用 ThreadLocal 挡递归），从上往下扫出地表 → `baseY`；
   - `intersectsChunk` 不在包围盒里就直接跳过；否则 `WorldTreePainter.paintChunk(...)` 画该区块的那部分。
4. 画的坐标全是「世界坐标 + 同一份 plan」→ 区块不管按什么顺序加载，画出来都是同一棵树。

## 形状（0.1.0）

- 主干：y = baseY .. baseY+height；半径 `1.4 + trunkR0 * (1-t)^1.6`（`trunkR0 = clamp(height/26, 5, 12)`），
  根部 5% 高度内向外扩（+0.5×trunkR0）。
- 枝条：6 层（t = 0.30 .. 0.82），每层 2~3 根，黄金角 2.39996 分布；二次贝塞尔（中段略上翘）拆成 4 段圆柱；
  长 = (0.12~0.22)×height，抬升 = (0.40~0.65)×长。
- 叶球：枝梢一个扁椭球（半径 = min(11, 枝长×0.30+2)，ry=0.65rx）；顶冠 1 大（0.11×height）+ 3 小。
- 叶球里 12.5% 的伪随机空洞（坐标 hash）→ 树冠更毛。
- 光果：`hash & 0x7FF == 77` 的位置换成萤石（`glowFruit`）。
- 方块：`Blocks.LOG`（橡木原木）、`Blocks.LEAVES`（橡树叶，CHECK_DECAY/DECAYABLE=false 不凋零）、`Blocks.GLOWSTONE`。
- 只往「空气 / 树叶」里写（不动地形、水、雪）。

## 已知限制 / 待验证

- 0.1.0 未实机。
- 树在区块 populate 阶段用 `world.setBlockState(pos, state, 2)` 写 → 光照随世界更新。
- 树根/树干碰到山坡会被地形挡住（只在空气/树叶处落子）——「要不要破山」待实机看效果。
- `distance` 决定离出生点多远，方向随机（种子）→ 要找到它得朝大概方向走 / 开地图。
- 世界出生点如果被 `/setworldspawn` 改过，树的位置会变（按当时的 spawn 算）。

## 命令（0.1.1 起）

- `/rtgwt locate` —— 打印世界树中心坐标（`WorldTreeGenerator.treeCenter(world)`，跟生成用的是同一个公式）。
- `/rtgwt tp` —— 传送到世界树旁（x=中心+32）；需要权限等级 2（单人开作弊 / 服务器 OP）。
