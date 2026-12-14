# 扫雷 (MineSweeper)

一个用 Java Swing 实现的经典扫雷游戏，支持三档难度 + 自定义难度。

---

## 运行环境

| 项目 | 要求 |
|------|------|
| **JDK 版本** | JDK 1.8（最低），已在 JDK 8 / 11 / 17 / 21 上验证通过 |
| **文件编码** | UTF-8 |
| **构建方式** | 普通 IntelliJ IDEA Java 工程（非 Maven / Gradle） |
| **第三方依赖** | 无，仅使用 JDK 自带的 `java.awt` + `javax.swing` |
| **操作系统** | Windows / Linux / macOS（跨平台，需有 GUI 环境） |

---

## 目录结构

```
SHAOLEI/
├── .idea/                  # IDEA 工程配置（misc.xml / modules.xml）
├── src/                    # Java 源代码
│   └── minesweeper/
│       ├── MineSweeper.java    # 程序入口 + 难度菜单
│       ├── BoardPanel.java     # 界面面板 + 交互处理
│       ├── Board.java          # 核心逻辑模型（纯逻辑，无 Swing 依赖）
│       └── BoardTest.java      # 单元测试（不依赖 JUnit）
├── docs/                   # 工程文档
│   ├── SPEC_设计文档.md        # 需求规格与系统架构设计
│   └── CHANGELOG.md           # 版本演进记录
├── SHAOLEI.iml             # IDEA 模块配置
├── AGENTS.md               # AI 协同规约
├── .gitignore              # Git 忽略规则
└── README.md               # 本文件
```

---

## IDEA 导入与运行步骤（必看）

### 1. 打开项目
`File → Open`，选择 `SHAOLEI` 项目根目录，点击 **OK**。

### 2. 确认 JDK 配置
`File → Project Structure → Project`：
- **Project SDK**：选择本机已安装的 JDK（1.8 或更高均可）；若列表为空，点击 `Add SDK → JDK` 指到你的 JDK 安装目录。
- **Project language level**：选择 **`8 - Lambdas, type annotations etc.`**。

### 3. 确认 Sources Root
`File → Project Structure → Modules → SHAOLEI → Sources`：
- 确保 `src` 目录标记为蓝色 **Sources** 根目录（IDEA 打开后一般自动识别）。

### 4. 启动游戏
在 `Project` 面板中展开 `src → minesweeper → MineSweeper.java`，右键 → **Run 'MineSweeper.main()'**。

### 5. 运行单元测试（可选）
右键 `src → minesweeper → BoardTest.java` → **Run 'BoardTest.main()'**，控制台将逐条输出 `PASS` / `FAIL`，全部通过显示 `ALL PASS`。

---

## 命令行编译运行

不依赖 IDEA，任何装了 JDK 8+ 的电脑都能跑：

```bash
# 编译
javac -encoding UTF-8 -d out src/minesweeper/*.java

# 跑单元测试
java -cp out minesweeper.BoardTest

# 启动游戏
java -cp out minesweeper.MineSweeper
```

> **注意**：Windows 下 javac 不在 PATH 时，用完整路径替换，例如：
> `& "C:\Program Files\Java\jdk1.8.0_221\bin\javac" -encoding UTF-8 -d out src\minesweeper\*.java`

---

## 操作指南

| 操作 | 方式 | 效果 |
|------|------|------|
| **翻开格子** | 左键单击 | 翻开未翻开的格子；数字显示周围雷数 |
| **首次点击** | 左键单击任意格 | **必安全**——首击格及其周围 3×3 范围内不会布雷，同时启动计时 |
| **插旗 / 取消** | 右键单击 | 在未翻开格上标记 🚩，剩余雷数计数器相应减少 |
| **快速展开** | 双击已翻开的数字格 | 当周围插旗数 = 该数字时，自动翻开其余未插旗格（经典 chord 操作） |
| **重新开始** | 点击笑脸按钮 🙂 | 按当前难度开新局，重置计时 |
| **切换难度** | 菜单栏 → 难度 | 初级 9×9 / 中级 16×16 / 高级 16×30 / 自定义 |

### 胜负判定

- **胜利**：所有非雷格都被翻开（插旗不等于翻开）
- **失败**：翻开了一颗雷 💣，所有雷同时揭示
- 笑脸状态：🙂 游戏中 / 😵 失败 / 😎 胜利

---

## 已知限制

- 不支持存档，每次关闭窗口即重置。
- 自定义难度上限为 40×40 格，雷数不得超过 `rows × cols - 9`（保证首击 3×3 安全区）。
- 没有排行榜或计时记录功能。

---

## 技术亮点

- **MVC 解耦**：`Board`（模型，纯逻辑无 Swing 依赖）与 `BoardPanel`（视图 + 控制器）分离，业务逻辑可独立测试。
- **首次点击安全**：所有雷在首次点击时才随机放置，且自动避开首击格周围 3×3 范围。
- **空白扩散**：点到 0 数字格时自动用栈式 flood fill 向外扩散翻开所有相连的空白区。
- **资源安全**：`BoardPanel.dispose()` 确保切换难度或关闭窗口时计时器被正确停止，无资源泄漏。
- **深色主题**：slate 配色 + 数字 1~8 彩虹色，在深色底上保证对比度。