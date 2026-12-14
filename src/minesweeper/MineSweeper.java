package minesweeper;

import java.awt.GridLayout;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/**
 * 扫雷程序入口。
 *
 * 提供三档难度菜单 + 自定义难度，切换时重建棋盘并自适应窗口大小。
 */
public class MineSweeper {

    private static JFrame frame;
    private static BoardPanel boardPanel;

    public static void main(String[] args) {
        // Swing 界面必须在事件调度线程 (EDT) 上创建，避免线程安全问题
        SwingUtilities.invokeLater(MineSweeper::createAndShow);
    }

    private static void createAndShow() {
        frame = new JFrame("扫雷");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setJMenuBar(buildMenuBar());
        startGame(9, 9, 10); // 默认初级
        frame.setLocationRelativeTo(null); // 窗口居中显示
        frame.setResizable(false);
        frame.setVisible(true);
    }

    private static JMenuBar buildMenuBar() {
        JMenuBar bar = new JMenuBar();
        JMenu menu = new JMenu("难度");
        menu.add(createItem("初级 9×9", () -> startGame(9, 9, 10)));
        menu.add(createItem("中级 16×16", () -> startGame(16, 16, 40)));
        menu.add(createItem("高级 16×30", () -> startGame(16, 30, 99)));
        menu.addSeparator();
        menu.add(createItem("自定义…", MineSweeper::startCustomGame));
        bar.add(menu);
        return bar;
    }

    private static JMenuItem createItem(String text, Runnable action) {
        JMenuItem item = new JMenuItem(text);
        item.addActionListener(e -> action.run());
        return item;
    }

    /** 弹窗让用户输入行数、列数、雷数，校验通过后开新局。 */
    private static void startCustomGame() {
        JTextField rowField = new JTextField("20");
        JTextField colField = new JTextField("30");
        JTextField mineField = new JTextField("120");

        JPanel panel = new JPanel(new GridLayout(3, 2, 6, 6));
        panel.add(new JLabel("行数："));
        panel.add(rowField);
        panel.add(new JLabel("列数："));
        panel.add(colField);
        panel.add(new JLabel("雷数："));
        panel.add(mineField);

        int result = JOptionPane.showConfirmDialog(
                frame, panel, "自定义难度", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        int rows;
        int cols;
        int mines;
        try {
            rows = Integer.parseInt(rowField.getText().trim());
            cols = Integer.parseInt(colField.getText().trim());
            mines = Integer.parseInt(mineField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(frame, "请输入整数。", "输入错误", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (rows < 1 || cols < 1 || rows > 40 || cols > 40) {
            JOptionPane.showMessageDialog(frame, "行数和列数需在 1~40 之间。", "输入错误", JOptionPane.ERROR_MESSAGE);
            return;
        }
        int total = rows * cols;
        if (total - 9 < 1) {
            JOptionPane.showMessageDialog(frame, "棋盘太小，至少需要 10 个格子。", "输入错误", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (mines < 1 || mines > total - 9) {
            JOptionPane.showMessageDialog(
                    frame,
                    "雷数需在 1 ~ " + (total - 9) + " 之间（留出首击 3×3 安全区）。",
                    "输入错误",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        startGame(rows, cols, mines);
    }

    /** 按指定难度（行 × 列 × 雷数）重建棋盘。 */
    private static void startGame(int rows, int cols, int mines) {
        if (boardPanel != null) {
            boardPanel.dispose();       // 先停掉旧棋盘计时器，避免资源泄漏
            frame.remove(boardPanel);   // 移除旧棋盘
        }
        boardPanel = new BoardPanel(rows, cols, mines);
        frame.add(boardPanel);
        frame.pack();                   // 按新棋盘大小自适应窗口
        frame.setLocationRelativeTo(null);
    }
}