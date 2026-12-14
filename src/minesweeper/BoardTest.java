package minesweeper;

/**
 * Board 的自测程序（不依赖 JUnit）。
 *
 * 运行后逐条打印 PASS/FAIL，全部通过则输出 ALL PASS。
 * 用途：验证 Board 的布雷安全、数字计算、空白扩散、插旗与胜负判定。
 */
public class BoardTest {

    private static int failures = 0;

    public static void main(String[] args) {
        testFirstClickSafe();
        testAdjacentCounts();
        testMineCount();
        testFloodFill();
        testWinLoseAndFlag();

        if (failures == 0) {
            System.out.println("ALL PASS");
        } else {
            System.out.println("FAIL: " + failures + " 处断言未通过");
        }
    }

    private static void check(boolean cond, String msg) {
        if (cond) {
            System.out.println("PASS: " + msg);
        } else {
            failures++;
            System.out.println("FAIL: " + msg);
        }
    }

    /** 首次点击安全：首击格及其周围 8 格（越界忽略）都不布雷。 */
    private static void testFirstClickSafe() {
        Board b = new Board(9, 9, 10);
        b.firstClick(0, 0);
        check(!b.isMine(0, 0), "首击格 (0,0) 不为雷");

        boolean safe = true;
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) {
                    continue;
                }
                int nr = dr;
                int nc = dc;
                if (nr >= 0 && nr < 9 && nc >= 0 && nc < 9 && b.isMine(nr, nc)) {
                    safe = false;
                }
            }
        }
        check(safe, "首击格周围 8 格无雷");
    }

    /** 数字正确性：每个非雷格的相邻雷数与手动用 isMine 统计的一致。 */
    private static void testAdjacentCounts() {
        Board b = new Board(9, 9, 10);
        b.firstClick(0, 0);
        boolean ok = true;
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                if (b.isMine(r, c)) {
                    continue;
                }
                int expect = 0;
                for (int dr = -1; dr <= 1; dr++) {
                    for (int dc = -1; dc <= 1; dc++) {
                        if (dr == 0 && dc == 0) {
                            continue;
                        }
                        int nr = r + dr;
                        int nc = c + dc;
                        if (nr >= 0 && nr < 9 && nc >= 0 && nc < 9 && b.isMine(nr, nc)) {
                            expect++;
                        }
                    }
                }
                if (b.getAdjacentMines(r, c) != expect) {
                    ok = false;
                }
            }
        }
        check(ok, "每个非雷格的相邻雷数与手动统计一致");
    }

    /** 布雷总数正确。 */
    private static void testMineCount() {
        Board b = new Board(9, 9, 10);
        b.firstClick(4, 4);
        int cnt = 0;
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                if (b.isMine(r, c)) {
                    cnt++;
                }
            }
        }
        check(cnt == 10, "布雷总数等于 10");
    }

    /** 空白扩散：相邻 0 数字格被连带翻开；重复翻开已翻开格返回 0。 */
    private static void testFloodFill() {
        Board b = new Board(9, 9, 10);
        b.firstClick(0, 0);
        if (b.getAdjacentMines(0, 0) == 0) {
            boolean ok = true;
            for (int dr = -1; dr <= 1; dr++) {
                for (int dc = -1; dc <= 1; dc++) {
                    if (dr == 0 && dc == 0) {
                        continue;
                    }
                    int nr = dr;
                    int nc = dc;
                    if (nr >= 0 && nr < 9 && nc >= 0 && nc < 9
                            && !b.isMine(nr, nc) && b.getAdjacentMines(nr, nc) == 0
                            && !b.isRevealed(nr, nc)) {
                        ok = false;
                    }
                }
            }
            check(ok, "空白格扩散：相邻 0 数字格均被翻开");
        } else {
            System.out.println("SKIP: 首击格非空白，跳过扩散断言");
        }
        check(b.reveal(0, 0) == 0, "重复翻开已翻开格返回 0");
    }

    /** 胜负与插旗（使用确定性小棋盘，不依赖随机布雷）。 */
    private static void testWinLoseAndFlag() {
        // 胜利：3x3，唯一雷在 (2,2)，翻开 (0,0) 后扩散翻开全部非雷格
        Board win = new Board(3, 3, 1);
        win.setMine(2, 2);
        win.reveal(0, 0);
        check(win.isWon(), "翻开全部非雷格后判定胜利");
        check(!win.isLost(), "未踩雷不判定失败");

        // 失败：直接翻开雷格
        Board lose = new Board(3, 3, 1);
        lose.setMine(2, 2);
        int r = lose.reveal(2, 2);
        check(r == -1, "翻开雷格返回 -1");
        check(lose.isLost(), "踩雷判定失败");

        // 旗数==雷数但未翻开全部非雷格，不算胜利
        Board flagOnly = new Board(3, 3, 1);
        flagOnly.setMine(2, 2);
        flagOnly.toggleFlag(2, 2);
        check(flagOnly.getFlagsRemaining() == 0, "插 1 旗后剩余雷数为 0");
        check(!flagOnly.isWon(), "仅旗数等于雷数不算胜利");

        // 插旗开关
        int before = flagOnly.getFlagsRemaining();
        flagOnly.toggleFlag(0, 0);
        check(flagOnly.isFlagged(0, 0), "toggleFlag 置为插旗");
        check(flagOnly.getFlagsRemaining() == before - 1, "插旗后剩余雷数减 1");
        flagOnly.toggleFlag(0, 0);
        check(!flagOnly.isFlagged(0, 0), "toggleFlag 再次取消插旗");
        check(flagOnly.getFlagsRemaining() == before, "取消插旗后剩余雷数恢复");
    }
}