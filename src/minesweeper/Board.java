package minesweeper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 扫雷核心逻辑模型（纯逻辑，不依赖 Swing）。
 *
 * 职责：
 * - 布雷：首次点击时布雷，并保证首击格及其周围 8 格无雷（首次点击安全）。
 * - 翻开：翻开格，空白格向四周扩散（flood fill）。
 * - 插旗：标记/取消标记地雷。
 * - 胜负判定：所有非雷格翻开即胜利；踩雷即失败。
 */
public class Board {

    private final int rows;
    private final int cols;
    private final int mineCount;

    private boolean[][] mines;    // 是否为雷
    private boolean[][] revealed; // 是否已翻开
    private boolean[][] flagged;  // 是否已插旗

    private boolean started = false;       // 是否已首次点击（决定何时布雷）
    private boolean lost = false;          // 是否踩雷失败
    private int revealedNonMine = 0;       // 已翻开的非雷格数量
    private int flaggedCount = 0;          // 已插旗数（避免每次 O(n) 重扫）

    public Board(int rows, int cols, int mineCount) {
        this.rows = rows;
        this.cols = cols;
        this.mineCount = mineCount;
        this.mines = new boolean[rows][cols];
        this.revealed = new boolean[rows][cols];
        this.flagged = new boolean[rows][cols];
    }

    public int getRows() {
        return rows;
    }

    public int getCols() {
        return cols;
    }

    public int getMineCount() {
        return mineCount;
    }

    public boolean isRevealed(int r, int c) {
        return revealed[r][c];
    }

    public boolean isFlagged(int r, int c) {
        return flagged[r][c];
    }

    public boolean isMine(int r, int c) {
        return mines[r][c];
    }

    /** 返回 (r,c) 周围 8 格内的雷数（0~8），仅对非雷格有意义。 */
    public int getAdjacentMines(int r, int c) {
        int count = 0;
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) {
                    continue;
                }
                int nr = r + dr;
                int nc = c + dc;
                if (inBounds(nr, nc) && mines[nr][nc]) {
                    count++;
                }
            }
        }
        return count;
    }

    /** 首次点击：若尚未布雷，则在避开 (r,c) 及其周围 8 格的前提下布雷，然后翻开。 */
    public void firstClick(int r, int c) {
        if (started) {
            reveal(r, c);
            return;
        }
        started = true;
        placeMinesSafe(r, c);
        reveal(r, c);
    }

    /** 翻开 (r,c)。返回本次翻开的非雷格数量；若踩雷返回 -1。 */
    public int reveal(int r, int c) {
        if (!inBounds(r, c) || isGameOver() || revealed[r][c] || flagged[r][c]) {
            return 0;
        }
        if (mines[r][c]) {
            lost = true;
            return -1;
        }
        return floodReveal(r, c);
    }

    /** 切换 (r,c) 的插旗状态。 */
    public void toggleFlag(int r, int c) {
        if (!inBounds(r, c) || isGameOver() || revealed[r][c]) {
            return;
        }
        if (flagged[r][c]) {
            flagged[r][c] = false;
            flaggedCount--;
        } else {
            flagged[r][c] = true;
            flaggedCount++;
        }
    }

    /** 剩余雷数 = 总雷数 - 已插旗数（允许为负，经典行为）。 */
    public int getFlagsRemaining() {
        return mineCount - flaggedCount;
    }

    /** 所有非雷格均已翻开即胜利。 */
    public boolean isWon() {
        return revealedNonMine == rows * cols - mineCount;
    }

    public boolean isLost() {
        return lost;
    }

    public boolean isGameOver() {
        return isWon() || lost;
    }

    /** 仅供测试：直接放置一颗雷，用于构造确定性的胜负场景（不对外暴露）。 */
    void setMine(int r, int c) {
        mines[r][c] = true;
    }

    /** 在避开 (safeR, safeC) 及其周围 8 格的前提下随机布雷。 */
    private void placeMinesSafe(int safeR, int safeC) {
        List<int[]> candidates = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (Math.abs(r - safeR) <= 1 && Math.abs(c - safeC) <= 1) {
                    continue;
                }
                candidates.add(new int[]{r, c});
            }
        }
        Collections.shuffle(candidates);
        for (int i = 0; i < mineCount && i < candidates.size(); i++) {
            int[] p = candidates.get(i);
            mines[p[0]][p[1]] = true;
        }
    }

    /** 从 (r,c) 起做空白扩散，返回本次翻开的非雷格数量。 */
    private int floodReveal(int r, int c) {
        List<int[]> stack = new ArrayList<>();
        stack.add(new int[]{r, c});
        int count = 0;
        while (!stack.isEmpty()) {
            int[] cur = stack.remove(stack.size() - 1);
            int cr = cur[0];
            int cc = cur[1];
            if (!inBounds(cr, cc) || revealed[cr][cc] || flagged[cr][cc] || mines[cr][cc]) {
                continue;
            }
            revealed[cr][cc] = true;
            revealedNonMine++;
            count++;
            if (getAdjacentMines(cr, cc) == 0) {
                for (int dr = -1; dr <= 1; dr++) {
                    for (int dc = -1; dc <= 1; dc++) {
                        if (dr == 0 && dc == 0) {
                            continue;
                        }
                        int nr = cr + dr;
                        int nc = cc + dc;
                        if (inBounds(nr, nc) && !revealed[nr][nc] && !flagged[nr][nc]) {
                            stack.add(new int[]{nr, nc});
                        }
                    }
                }
            }
        }
        return count;
    }

    private boolean inBounds(int r, int c) {
        return r >= 0 && r < rows && c >= 0 && c < cols;
    }
}