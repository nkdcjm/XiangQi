package edu.sustech.xiangqi.view;

import edu.sustech.xiangqi.model.Board;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;

public class LoadGameDialog extends JDialog {//加载游戏对话框
    private Board board;//棋盘
    private BoardPanel boardPanel;//棋盘面板
    private String username;//用户名

    public LoadGameDialog(JFrame parent, Board board, BoardPanel boardPanel, String username) {
        super(parent, "选择存档", true);//parent父窗口，true表示模态对话框，即点击确定后才能继续操作
        this.board = board;
        this.boardPanel = boardPanel;
        this.username = username;

        setUndecorated(true);//去掉边框
        setSize(900, 800);
        setLocationRelativeTo(parent);//相对于父窗口居中

        // 给整个弹窗的根面板画上纯黑底色
        JPanel rootPanel = new JPanel(new BorderLayout()) {//根面板，BorderLayout布局管理器
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);//调用父类的方法，画上父类的背景色，避免部分组件渲染异常
                // 强制画一个绝对纯黑的矩形，封死底层
                g.setColor(new Color(20, 20, 20));
                g.fillRect(0, 0, getWidth(), getHeight());//实心矩形
            }
        };
        setContentPane(rootPanel);//设置内容面板为根面板，即整个弹窗的背景色为纯黑，不用contentPane,即浅色，少一层嵌套

        // 顶部导航栏
        JPanel topPanel = new JPanel(null);//null布局管理器，必须setBounds，否则组件看不见。不设置布局管理器，则默认流式布局管理器，即组件会自动换行
        topPanel.setPreferredSize(new Dimension(900, 50));//设置偏好大小
        topPanel.setBackground(new Color(15, 15, 15));//设置背景颜色

        JButton backBtn = new JButton("← 返回");//返回按钮
        backBtn.setBounds(15, 10, 80, 30);
        backBtn.setContentAreaFilled(false);//不填充内容区域，即白色
        backBtn.setBorderPainted(false);//不画按钮默认边框
        backBtn.setForeground(new Color(200, 180, 120));//设置文字为金色
        backBtn.setFont(new Font("微软雅黑", Font.BOLD, 14));//粗体14
        backBtn.setFocusPainted(false);//不画焦点，即点击时不显示虚线框
        backBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));//设置鼠标为小手
        backBtn.addActionListener(e -> dispose());//绑定点击事件，点击后关闭对话框，这里的dispose()方法是JDialog的，而不是JFrame的
        topPanel.add(backBtn);//添加到顶部导航栏面板
        rootPanel.add(topPanel, BorderLayout.NORTH);//添加到根面板，北边

        // 存档槽位，2行3列，25像素间隔，20像素间隔
        JPanel slotsPanel = new JPanel(new GridLayout(2, 3, 25, 20));
        slotsPanel.setOpaque(false); // 让槽位面板透明，露出底下的纯黑底板
        slotsPanel.setBorder(BorderFactory.createEmptyBorder(10, 25, 25, 25));//设置边框为空，即不显示边框

        for (int i = 1; i <= 6; i++) {
            slotsPanel.add(createSaveSlot(i));//调用createSaveSlot方法创建存档槽位
        }
        rootPanel.add(slotsPanel, BorderLayout.CENTER);//添加到根面板，中心
    }

    private JPanel createSaveSlot(int slotIndex) {//slotIndex存档位
        String filename = username + "_save" + slotIndex + ".txt";//存档文件名
        File file = new File(filename);//存档文件

        // 外层槽位框
        JPanel slotPanel = new JPanel(null) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);//抗锯齿

                // 每个槽位也必须画上实心底板
                g2d.setColor(new Color(40, 40, 40));
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);

                // 画金色边框
                g2d.setColor(new Color(200, 180, 120));
                g2d.setStroke(new BasicStroke(2));
                g2d.drawRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 15, 15);//画一圈金色的圆角边

                // 画槽位文字
                g2d.setColor(Color.WHITE);
                g2d.setFont(new Font("微软雅黑", Font.BOLD, 16));
                g2d.drawString("存档位 " + slotIndex, 15, 30);
                g2d.dispose();
            }
        };

        slotPanel.setCursor(new Cursor(Cursor.HAND_CURSOR));//小手
        slotPanel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {//鼠标点击事件
                if (file.exists()) {
                    board.loadGame(filename);//调用棋盘的loadGame方法加载存档文件
                    boardPanel.showSelection(-1, -1);//清掉旧的棋子选中高亮
                    boardPanel.showmoves(null);//清掉旧的棋子落点提示
                    boardPanel.repaint();//重绘棋子面板，刷新棋盘面板
                    ChessFrame frame = (ChessFrame) SwingUtilities.getWindowAncestor(boardPanel);//拿到boardPanel所在顶层窗口
                    if (frame != null) {
                        frame.resetClock();//读档后双方计时重新从5:00开始
                        frame.updateGameInfo();//刷新右侧阵亡区
                    }
                    dispose();
                } else {
                    JOptionPane.showMessageDialog(null, "这个存档位是空的！");
                }
            }
        });

        if (file.exists()) {
            // 如果有存档，从存档文件中创建一个专门的【迷你棋盘面板】放进去
            MiniBoardPanel miniBoard = new MiniBoardPanel(file);//调用迷你棋盘的类
            // 放在槽位下半部分，居中
            miniBoard.setBounds(10, 40, 280, 360);
            slotPanel.add(miniBoard);//添加迷你棋盘到槽位面板
        } else {
            JLabel emptyLabel = new JLabel("空存档位", SwingConstants.CENTER);
            emptyLabel.setForeground(Color.GRAY);
            emptyLabel.setFont(new Font("微软雅黑", Font.PLAIN, 16));//设置字体为微软雅黑，不加粗，16号字体
            emptyLabel.setBounds(0, 0, 250, 340);//设置边界
            slotPanel.add(emptyLabel);//添加空存档标签到槽位面板
        }

        return slotPanel;//返回槽位面板
    }

    // 独立出来的迷你棋盘面板类
    class MiniBoardPanel extends JPanel {
        private File file;

        public MiniBoardPanel(File file) {
            this.file = file;
            setOpaque(false); // 背景透明，露出外层的深灰色
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // 宽高固定在 230x300 左右
            int cellSize = 24;//格子边长
            int boardW = cellSize * 8;//棋盘宽度
            int boardH = cellSize * 9;//棋盘高度

            // 在这个面板内居中计算
            int startX = (getWidth() - boardW) / 2 - 15;//
            int startY = (getHeight() - boardH) / 2 - 15;

            // 1. 画棋盘底板
            g2d.setColor(new Color(20, 20, 20));
            g2d.fillRect(startX - 5, startY - 5, boardW + 10, boardH + 10);//实心矩形

            // 2. 画网格线
            g2d.setColor(new Color(200, 180, 100));
            g2d.setStroke(new BasicStroke(1));
            //棋盘横竖线
            for (int i = 0; i <= 9; i++) {
                g2d.drawLine(startX, startY + i * cellSize, startX + boardW, startY + i * cellSize);//横线
            }
            for (int i = 0; i <= 8; i++) {
                if (i == 0 || i == 8) {//最左，最右竖线：从头到尾完整一条
                    g2d.drawLine(startX + i * cellSize, startY, startX + i * cellSize, startY + boardH);
                } else {//中间竖线：分两段
                    g2d.drawLine(startX + i * cellSize, startY, startX + i * cellSize, startY + 4 * cellSize);
                    g2d.drawLine(startX + i * cellSize, startY + 5 * cellSize, startX + i * cellSize, startY + boardH);
                }
            }
            // 九宫格
            g2d.drawLine(startX + 3 * cellSize, startY, startX + 5 * cellSize, startY + 2 * cellSize);
            g2d.drawLine(startX + 5 * cellSize, startY, startX + 3 * cellSize, startY + 2 * cellSize);
            g2d.drawLine(startX + 3 * cellSize, startY + 7 * cellSize, startX + 5 * cellSize, startY + 9 * cellSize);
            g2d.drawLine(startX + 5 * cellSize, startY + 7 * cellSize, startX + 3 * cellSize, startY + 9 * cellSize);

            // 楚河汉界
            g2d.setFont(new Font("楷体", Font.BOLD, 14));
            g2d.drawString("楚河", startX + 2 * cellSize - 5, startY + 4 * cellSize + 14);
            g2d.drawString("汉界", startX + 6 * cellSize - 5, startY + 4 * cellSize + 14);

            // 3. 读取文件画棋子
            try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("TURN,")) continue;//跳过TURN行,即不再画棋子
                    String[] parts = line.split(",");
                    if (parts.length == 4) {
                        int row = Integer.parseInt(parts[0].trim());//行
                        int col = Integer.parseInt(parts[1].trim());//列
                        boolean isRed = Boolean.parseBoolean(parts[2].trim());//是否为红方
                        String name = parts[3].trim();//棋子名称

                        int pieceX = startX + col * cellSize;
                        int pieceY = startY + row * cellSize;
                        int radius = 12;
                        //棋子底色
                        g2d.setColor(new Color(250, 240, 220));
                        g2d.fillOval(pieceX - radius, pieceY - radius, radius * 2, radius * 2);//实心圆
                        //棋子圆圈颜色
                        g2d.setColor(isRed ? new Color(180, 30, 30) : new Color(30, 30, 30));
                        g2d.setStroke(new BasicStroke(1));
                        g2d.drawOval(pieceX - radius, pieceY - radius, radius * 2, radius * 2);
                        //棋子坐标
                        g2d.setFont(new Font("楷体", Font.BOLD, 16));
                        FontMetrics fm = g2d.getFontMetrics();
                        int textX = pieceX - fm.stringWidth(name) / 2;
                        int textY = pieceY + fm.getAscent() / 2 - 1;
                        // 如果是红方，则文字为红色，否则为黑色
                        g2d.setColor(isRed ? new Color(180, 30, 30) : Color.BLACK);
                        g2d.drawString(name, textX, textY);
                    }
                }
            } catch (Exception ex) {
                // 读取文件失败，不处理
                ex.printStackTrace();
            }
            g2d.dispose();
        }
    }
}