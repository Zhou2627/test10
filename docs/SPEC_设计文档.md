# SPEC 设计文档 — 扫雷 (MineSweeper)

> 版本：v1.0  
> 最后更新：2026-12-08

---

## 1. 需求规格说明书

### 1.1 MVP 核心功能（必须实现）

| # | 功能 | 描述 |
|---|------|------|
| F1 | 三档难度 | 初级 9×9 / 10 雷，中级 16×16 / 40 雷，高级 16×30 / 99 雷 |
| F2 | 自定义难度 | 玩家输入行数、列数、雷数，程序校验合法性后开新局 |
| F3 | 首次点击安全 | 首次点击的格子及其周围 8 格绝对无雷 |
| F4 | 翻开格子 | 左键翻开，非雷格显示周围雷数（0~8） |
| F5 | 空白扩散 | 点到数字 0 的格子时，自动翻开所有相连的空白区（flood fill） |
| F6 | 插旗标记 | 右键在未翻开格上插 🚩 或取消，剩余雷数 = 总雷数 − 旗数 |
| F7 | Chord 快速展开 | 双击已翻开的数字格，若周围旗数 = 数字，自动翻开其余未插旗格 |
| F8 | 胜负判定 | 所有非雷格翻开即胜；翻开雷格即败，失败后揭示全部雷 |
| F9 | 计时 | 首次点击启动计时器，显示三位数秒数（000~999） |
| F10 | 剩余雷数 | 顶栏实时显示剩余雷数（允许为负，经典行为） |
| F11 | 重置 | 点击笑脸按钮按当前难度重新开始 |
| F12 | 自适应窗口 | 切换难度时自动调整棋盘格子大小（20~40px）和窗口尺寸 |

### 1.2 扩展亮点

| # | 功能 | 描述 |
|---|------|------|
| E1 | 深色主题 UI | slate 配色 + 数字 1~8 彩虹色 + emoji 图标 |
| E2 | 单元测试 | 自带 `BoardTest.java`，16 个测试用例覆盖核心逻辑 |

### 1.3 明确不做的功能

- 存档与读档
- 排行榜 / 最佳成绩记录
- 多种主题切换
- 触屏支持（仅支持鼠标）
- 网络对战

---

## 2. 系统架构与模块划分

### 2.1 架构总览

本项目采用 **MVC（Model-View-Controller）** 架构，业务逻辑与界面渲染完全解耦。

```
┌──────────────────────────────────────────────────┐
│              MineSweeper（程序入口）               │
│   难度菜单 · 自定义弹窗 · JFrame 生命周期管理      │
└──────────────┬───────────────────────────────────┘
               │ 创建 / 销毁
┌──────────────▼───────────────────────────────────┐
│             BoardPanel（View + Controller）        │
│   顶栏 UI · 棋盘网格 · 鼠标事件处理 · Timer 计时    │
│                                                    │
│   ┌──────────────────────────────────────────┐    │
│   │        Board（Model，纯逻辑）              │    │
│   │   布雷 · 翻开 · 插旗 · 胜负判定 · 数字计算  │    │
│   └──────────────────────────────────────────┘    │
└──────────────────────────────────────────────────┘
```

### 2.2 类职责边界

| 类 | 角色 | 职责 | 依赖 |
|----|------|------|------|
| `MineSweeper` | 入口 + 顶层控制 | 创建 JFrame、管理菜单栏、难度切换时重建 BoardPanel、窗口生命周期 | `BoardPanel`、Swing |
| `BoardPanel` | 视图 + 控制器 | 构建界面（顶栏 + 网格）、处理鼠标事件、驱动 Board 状态变更、Timer 计时、刷新 UI | `Board`、Swing |
| `Board` | 模型（纯逻辑） | 维护棋盘状态（雷、翻开、插旗）、布雷算法、flood fill、胜负判定、相邻雷数计算 | **无**（只依赖 `java.util.ArrayList` / `Collections`） |
| `BoardTest` | 测试 | 逐条测试 Board 的核心方法，不依赖 JUnit | `Board` |

### 2.3 关键设计决策

1. **Board 不依赖 Swing**：`Board` 类只包含 `boolean[][]` 数组和纯数学计算，完全不 import `javax.swing`。这样可以独立测试，也方便未来替换 UI 框架（如 JavaFX、LibGDX）。
2. **延迟布雷**：构造 Board 时不布雷，在玩家第一次调用 `firstClick(r, c)` 时才执行 `placeMinesSafe()`，确保首击安全。
3. **静态边框缓存**：`BoardPanel` 中 `BORDER_COVERED` 和 `BORDER_REVEALED` 是 `static final`，避免每次刷新为每个格子 `new Border()` 造成 GC 压力。
4. **BoardPanel.dispose()**：切换难度时显式调用 `timer.stop()`，防止旧计时器继续运行（Swing Timer 在 EDT 上存活，不 stop 不会自动消失）。

---

## 3. 核心模型与流程设计

### 3.1 状态机

```mermaid
stateDiagram-v2
    [*] --> READY: 创建 BoardPanel
    READY --> PLAYING: 首次点击（firstClick）
    PLAYING --> WON: isWon() == true
    PLAYING --> LOST: isLost() == true
    WON --> READY: newGame() / 切换难度
    LOST --> READY: newGame() / 切换难度
    READY --> READY: 切换难度（重建 Board + BoardPanel）
```

### 3.2 核心类图

```mermaid
classDiagram
    class Board {
        -int rows
        -int cols
        -int mineCount
        -boolean[][] mines
        -boolean[][] revealed
        -boolean[][] flagged
        -boolean started
        -boolean lost
        -int revealedNonMine
        -int flaggedCount
        +Board(int rows, int cols, int mineCount)
        +int getRows()
        +int getCols()
        +int getMineCount()
        +boolean isRevealed(int r, int c)
        +boolean isFlagged(int r, int c)
        +boolean isMine(int r, int c)
        +int getAdjacentMines(int r, int c)
        +void firstClick(int r, int c)
        +int reveal(int r, int c)
        +void toggleFlag(int r, int c)
        +int getFlagsRemaining()
        +boolean isWon()
        +boolean isLost()
        +boolean isGameOver()
        -void placeMinesSafe(int safeR, int safeC)
        -int floodReveal(int r, int c)
        -boolean inBounds(int r, int c)
    }

    class BoardPanel {
        -Board board
        -JButton[][] buttons
        -Timer timer
        -int elapsed
        -boolean firstClickDone
        +BoardPanel(int rows, int cols, int mineCount)
        +void dispose()
        +void newGame()
        -refresh()
        -chord(int r, int c)
    }

    MineSweeper --> BoardPanel : 创建/销毁
    BoardPanel --> Board : 持有并调用
    BoardTest ..> Board : 测试
```

### 3.3 核心算法流程

#### 布雷安全算法 (placeMinesSafe)

```
1. 遍历棋盘所有格子，跳过 (safeR±1, safeC±1) 范围内的格子
2. 将剩余格子坐标加入候选列表 candidates
3. Collections.shuffle(candidates) 随机打乱
4. 取前 mineCount 个候选位置设为雷
```

#### 空白扩散算法 (floodReveal)

```
输入：起始坐标 (r, c)
栈 = [(r, c)]
count = 0

while 栈非空:
    cur = 栈.pop()
    if cur 越界 or 已翻开 or 已插旗 or 是雷: continue

    revealed[cur] = true
    count++

    if getAdjacentMines(cur) == 0:      // 空白格，向四周扩散
        for dr in [-1, 0, 1]:
            for dc in [-1, 0, 1]:
                if dr=0 and dc=0: continue
                nr, nc = cur + (dr, dc)
                if inBounds(nr, nc) and !revealed and !flagged:
                    栈.push((nr, nc))

return count
```

使用**栈**（DFS）而非递归，避免大棋盘上 StackOverflowError。

#### Chord 快速展开

```
输入：已翻开的数字格 (r, c)
n = board.getAdjacentMines(r, c)
if n == 0: return

// 统计周围已插旗数
flags = count( board.isFlagged(nr, nc) for 8 邻居 )

if flags == n:
    for each 8 邻居 (nr, nc):
        if !flagged and !revealed:
            board.reveal(nr, nc)    // 会触发 floodReveal
```

---

## 4. 数据格式与接口规范

### 4.1 棋盘数据结构

```java
boolean[][] mines;     // [rows][cols]  true = 该位置有雷
boolean[][] revealed;  // [rows][cols]  true = 已翻开
boolean[][] flagged;   // [rows][cols]  true = 已插旗
```

所有数组在构造时一次性分配，后续无扩容操作，性能稳定。

### 4.2 Board 公共方法接口

| 方法 | 签名 | 返回值 / 副作用 |
|------|------|----------------|
| 构造器 | `Board(int rows, int cols, int mineCount)` | 初始化空棋盘，**不布雷** |
| 首次点击 | `void firstClick(int r, int c)` | 延迟布雷（避开 3×3 安全区），然后翻开 |
| 翻开 | `int reveal(int r, int c)` | 返回本次翻开的非雷格数；踩雷返回 **−1**；游戏结束/已翻开/已插旗返回 **0** |
| 插旗切换 | `void toggleFlag(int r, int c)` | 翻转该格插旗状态，维护 flaggedCount |
| 相邻雷数 | `int getAdjacentMines(int r, int c)` | 0~8 |
| 剩余雷数 | `int getFlagsRemaining()` | `mineCount − flaggedCount` |
| 胜利判定 | `boolean isWon()` | `revealedNonMine == rows × cols − mineCount` |
| 失败判定 | `boolean isLost()` | `lost` 标志位 |
| 游戏结束 | `boolean isGameOver()` | `isWon() \|\| isLost()` |

### 4.3 常量与约束

| 约束 | 值 | 位置 |
|------|----|------|
| 最小棋盘 | 10 格（`rows × cols ≥ 10`） | `MineSweeper.startCustomGame()` |
| 最大棋盘 | 40 × 40 | `MineSweeper.startCustomGame()` |
| 首击安全区 | 3 × 3 范围（首击格 + 周围 8 格） | `Board.placeMinesSafe()` |
| 格子边长范围 | 20 ~ 40 px | `BoardPanel` 构造器 |
| 计时器间隔 | 1000 ms | `BoardPanel` 构造器 |
| 计时上限 | 999 秒（三位数显示） | `BoardPanel.refresh()` |

---

## 5. 线程安全说明

- 所有 Swing 组件（`JFrame`、`JButton`、`Timer`）的创建和操作均在 **EDT（Event Dispatch Thread）** 上执行，符合 Swing 线程模型。
- `Board` 类本身不做线程安全同步，但**只在 EDT 上被 BoardPanel 调用**（鼠标事件回调和 Timer ActionListener 都在 EDT），不存在并发问题。
- `MineSweeper.main()` 入口使用 `SwingUtilities.invokeLater()` 确保首帧渲染在 EDT 上。