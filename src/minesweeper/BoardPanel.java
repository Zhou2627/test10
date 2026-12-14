package minesweeper;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.Border;

/**
 * 扫雷界面面板：顶部信息栏（剩余雷数、笑脸重置、计时）+ 棋盘网格。
 *
 * 交互规则：
 * - 左键翻开；首次点击启动计时。
 * - 右键插旗/取消。
 * - 双击已翻开的数字格：若周围旗数等于该数字，则快速展开周围未插旗格（chord）。
 */
public class BoardPanel extends JPanel {

    // —— 配色（深色复古主题，参考 ui-ux-pro-max 的「游戏/像素」风格）——
    private static final Color BG_TOP = new Color(0x1E293B);        // 顶栏背景 slate-800
    private static final Color CELL_COVERED = new Color(0x334155);  // 未翻开格 slate-700
    private static final Color CELL_REVEALED = new Color(0x0F172A); // 已翻开格 slate-900
    private static final Color COUNTER_MINE = new Color(0xF87171);  // 剩余雷数 红
    private static final Color COUNTER_TIME = new Color(0x22D3EE);  // 计时 青
    private static final Color TEXT = new Color(0xE2E8F0);          // 通用文字 slate-200

    // 缓存两种边框，避免每次刷新为每个格子新建对象
    private static final Border BORDER_COVERED = BorderFactory.createRaisedBevelBorder();
    private static final Border BORDER_REVEALED = BorderFactory.createLoweredBevelBorder();

    private final int rows;
    private final int cols;
    private final int mineCount;
    private final int cellSize; // 格子边长，随棋盘大小自适应

    private Board board;
    private JButton[][] buttons;

    private JLabel mineLabel;   // 剩余雷数
    private JLabel timeLabel;   // 计时
    private JButton faceButton; // 笑脸重置

    private Timer timer;
    private int elapsed;             // 已用时（秒）
    private boolean firstClickDone;  // 是否已首次点击（决定是否启动计时）

    public BoardPanel(int rows, int cols, int mineCount) {
        this.rows = rows;
        this.cols = cols;
        this.mineCount = mineCount;
        // 让整块棋盘尽量不超过约 900×650 像素，格子边长限制在 20~40px 之间
        this.cellSize = Math.max(20, Math.min(40, Math.min(900 / cols, 650 / rows)));
        this.board = new Board(rows, cols, mineCount);
        this.buttons = new JButton[rows][cols];

        setLayout(new BorderLayout());
        add(buildTopBar(), BorderLayout.NORTH);
        add(buildGrid(), BorderLayout.CENTER);

        this.timer = new Timer(1000, e -> {
            elapsed++;
            timeLabel.setText(String.format("%03d", elapsed));
        });
        this.elapsed = 0;
        this.firstClickDone = false;

        refresh();
    }

    /** 停止内部计时器。切换难度或关闭窗口前调用，避免旧计时器继续运行（资源泄漏）。 */
    public void dispose() {
        timer.stop();
    }

    /** 重新开始：重建棋盘、重置计时与笑脸。 */
    public void newGame() {
        board = new Board(rows, cols, mineCount);
        firstClickDone = false;
        elapsed = 0;
        timer.stop();
        timeLabel.setText("000");
        refresh();
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(BG_TOP);
        bar.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        mineLabel = new JLabel("000");
        timeLabel = new JLabel("000");
        faceButton = new JButton("🙂");

        // 等宽数字字体 + 高亮色，营造经典数字计数器观感
        mineLabel.setFont(new Font(Font.MONOSPACED, Font.BOLD, 24));
        mineLabel.setForeground(COUNTER_MINE);
        timeLabel.setFont(new Font(Font.MONOSPACED, Font.BOLD, 24));
        timeLabel.setForeground(COUNTER_TIME);

        faceButton.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 20));
        faceButton.setMargin(new Insets(4, 10, 4, 10));
        faceButton.setBackground(CELL_COVERED);
        faceButton.setBorder(BORDER_COVERED);
        faceButton.setFocusable(false);
        faceButton.addActionListener(e -> newGame());

        bar.add(mineLabel, BorderLayout.WEST);
        bar.add(faceButton, BorderLayout.CENTER);
        bar.add(timeLabel, BorderLayout.EAST);
        return bar;
    }

    private JPanel buildGrid() {
        JPanel grid = new JPanel(new GridLayout(rows, cols));
        grid.setBackground(CELL_REVEALED);
        MouseAdapter cellListener = createCellListener();

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                JButton b = new JButton();
                b.setPreferredSize(new Dimension(cellSize, cellSize));
                b.setMargin(new Insets(0, 0, 0, 0));
                int fontSize = Math.max(11, cellSize * 18 / 40);
                b.setFont(new Font(Font.MONOSPACED, Font.BOLD, fontSize));
                b.setBackground(CELL_COVERED);
                b.setBorder(BORDER_COVERED);
                b.setFocusable(false);
                b.putClientProperty("row", r);
                b.putClientProperty("col", c);
                b.addMouseListener(cellListener);
                buttons[r][c] = b;
                grid.add(b);
            }
        }
        return grid;
    }

    private MouseAdapter createCellListener() {
        return new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) {
                    handleRightClick(e);
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    handleLeftClick(e);
                }
            }
        };
    }

    private void handleRightClick(MouseEvent e) {
        if (board.isGameOver()) {
            return;
        }
        JButton b = (JButton) e.getSource();
        int r = (Integer) b.getClientProperty("row");
        int c = (Integer) b.getClientProperty("col");
        board.toggleFlag(r, c);
        refresh();
    }

    private void handleLeftClick(MouseEvent e) {
        if (board.isGameOver()) {
            return;
        }
        JButton b = (JButton) e.getSource();
        int r = (Integer) b.getClientProperty("row");
        int c = (Integer) b.getClientProperty("col");

        if (!board.isRevealed(r, c)) {
            if (!firstClickDone) {
                board.firstClick(r, c);
                firstClickDone = true;
                timer.start();
            } else {
                board.reveal(r, c);
            }
        } else if (e.getClickCount() >= 2) {
            chord(r, c);
        }
        refresh();
    }

    /** 双击已翻开数字格：周围旗数等于该数字时，翻开周围未插旗格。 */
    private void chord(int r, int c) {
        int n = board.getAdjacentMines(r, c);
        if (n == 0) {
            return;
        }
        int flags = 0;
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) {
                    continue;
                }
                int nr = r + dr;
                int nc = c + dc;
                if (inBounds(nr, nc) && board.isFlagged(nr, nc)) {
                    flags++;
                }
            }
        }
        if (flags == n) {
            for (int dr = -1; dr <= 1; dr++) {
                for (int dc = -1; dc <= 1; dc++) {
                    if (dr == 0 && dc == 0) {
                        continue;
                    }
                    int nr = r + dr;
                    int nc = c + dc;
                    if (inBounds(nr, nc) && !board.isFlagged(nr, nc) && !board.isRevealed(nr, nc)) {
                        board.reveal(nr, nc);
                    }
                }
            }
        }
    }

    /** 根据 Board 状态刷新所有按钮文字/颜色/边框、剩余雷数与笑脸。 */
    private void refresh() {
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                JButton b = buttons[r][c];
                if (board.isFlagged(r, c)) {
                    b.setText("🚩");
                    b.setForeground(TEXT);
                    b.setBackground(CELL_COVERED);
                    b.setBorder(BORDER_COVERED);
                } else if (board.isRevealed(r, c)) {
                    b.setBackground(CELL_REVEALED);
                    b.setBorder(BORDER_REVEALED);
                    if (board.isMine(r, c)) {
                        b.setText("💣");
                        b.setForeground(TEXT);
                    } else {
                        int n = board.getAdjacentMines(r, c);
                        b.setText(n == 0 ? "" : String.valueOf(n));
                        b.setForeground(numberColor(n));
                    }
                } else if (board.isLost()) {
                    // 失败后揭示所有雷
                    b.setBackground(CELL_REVEALED);
                    b.setBorder(BORDER_REVEALED);
                    b.setText(board.isMine(r, c) ? "💣" : "");
                    b.setForeground(TEXT);
                } else {
                    b.setText("");
                    b.setForeground(TEXT);
                    b.setBackground(CELL_COVERED);
                    b.setBorder(BORDER_COVERED);
                }
            }
        }
        mineLabel.setText(String.format("%03d", board.getFlagsRemaining()));
        faceButton.setText(board.isLost() ? "😵" : board.isWon() ? "😎" : "🙂");

        if (board.isGameOver()) {
            timer.stop();
        }
    }

    /** 数字 1~8 的高亮配色（深色底上保证对比度）。 */
    private static Color numberColor(int n) {
        switch (n) {
            case 1: return new Color(0x60A5FA); // 蓝
            case 2: return new Color(0x34D399); // 绿
            case 3: return new Color(0xF87171); // 红
            case 4: return new Color(0xA78BFA); // 紫
            case 5: return new Color(0xFBBF24); // 琥珀
            case 6: return new Color(0x2DD4BF); // 青
            case 7: return new Color(0xE2E8F0); // 浅灰
            case 8: return new Color(0x94A3B8); // 灰
            default: return TEXT;
        }
    }

    private boolean inBounds(int r, int c) {
        return r >= 0 && r < rows && c >= 0 && c < cols;
    }
}