package edu.sustech.xiangqi.view;

import edu.sustech.xiangqi.LoginFrame;
import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.Piece;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import edu.sustech.xiangqi.util.SoundPlayer;

public class ChessFrame extends JFrame {
    // 核心组件：棋盘面板
    private final Board board;//棋盘
    private final BoardPanel boardPanel;//自定义面板，用于棋盘的绘制
    private final String username;//用户名
    private final boolean isGuest;//是否为游客
    private boolean isAIMode;//是否为AI模式

    // 全局对局计时器：双方各 5 分钟，轮到谁就扣谁的时间
    private static final int SIDE_TIME_SECONDS = 5 * 60;
    private int redRemaining = SIDE_TIME_SECONDS;//SIDE_TIME_SECONDS为5分钟，单位为秒
    private int blackRemaining = SIDE_TIME_SECONDS;
    private Timer gameClock;
    private JLabel redClockLabel;
    private JLabel blackClockLabel;
    //用来在后面更新界面
    private JLabel turnLabel;       // 回合文字
    private JLabel roundLabel;      // 第几回合
    private JTextArea redLostArea;  // 红方阵亡区
    private JTextArea blackLostArea;// 黑方阵亡区

    // 拖拽用的起点
    private Point origin;//保存鼠标按下时的坐标，用来实现窗口拖拽

    // 全屏状态记录
    private Rectangle normalBounds = null;//记录窗口非全屏位置和大小，退出全屏时恢复
    private boolean isFullScreen = false;//是否为全屏状态

    public ChessFrame(Board board) {
        this(board, false, "DefaultUser",false);//isGuest默认为false，isAIMode默认为false
    }

    public ChessFrame(Board board, boolean isGuest, String username,boolean isAIMode) {
        this.board = board;
        // 游戏界面背景音乐（会把登录那首停掉）
        SoundPlayer.get().playloop("music/game.wav");
        this.username = username;
        this.isGuest = isGuest;
        this.isAIMode=isAIMode;
        super("中国象棋");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // 1. 窗口基础设置：无边框、大小、居中
        setUndecorated(true);
        setSize(1000, 1000);
        setLocationRelativeTo(null);

        // 2. 初始化主面板和棋盘 (提前初始化，防止报错)
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(new Color(30, 30, 30));
        setContentPane(mainPanel);//将主面板设置为内容面板

        // 把棋盘面板提前创建出来，后面的按钮就能直接引用它
        boardPanel = new BoardPanel(board);

        // 返回按钮：放在标题栏下面、主面板左上角，参考读档面板的返回按钮写法
        boardPanel.setLayout(null);
        JButton backBtn = new JButton("← 返回");
        backBtn.setBounds(15, 10, 80, 30);
        backBtn.setContentAreaFilled(false);
        backBtn.setBorderPainted(false);
        backBtn.setForeground(new Color(200, 180, 120));
        backBtn.setFont(new Font("微软雅黑", Font.BOLD, 14));
        backBtn.setFocusPainted(false);
        backBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        backBtn.addActionListener(e -> {
            stopGameClock();
            board.peace();
            this.dispose();
            if (isGuest) {
                LoginFrame loginFrame = new LoginFrame();
                loginFrame.setVisible(true);
            } else {
                ModeSelectFrame selectFrame = new ModeSelectFrame(board, username);
                selectFrame.setVisible(true);
            }
        });
        boardPanel.add(backBtn);

        // 3. 顶部自定义“标题栏”
        // 提前加载标题栏背景图
        Image titleBgImage = new ImageIcon("title_bg.png").getImage();

        JPanel titleBar = new JPanel(null) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (titleBgImage != null && titleBgImage.getWidth(null) > 0) {//背景图不为空，并且背景图加载成功即有宽度值
                    // 将龙纹图拉伸铺满整个标题栏
                    g.drawImage(titleBgImage, 0, 0, getWidth(), getHeight(), this);
                }
            }
        };
        titleBar.setPreferredSize(new Dimension(1000, 40));
        // 有图片，不用 setBackground()

        // 创建标签，并设置为居中对齐 (SwingConstants.CENTER)
        JLabel titleLabel = new JLabel("中国象棋 - 楚河汉界", SwingConstants.CENTER);
        // 换一个帅气的颜色：亮金色 (RGB: 255, 215, 0)
        titleLabel.setForeground(new Color(255, 215, 0));
        //设置字体样式
        titleLabel.setFont(new Font("楷体", Font.BOLD, 20));
        // 初始大小先随便给，重点是宽度必须铺满（比如 1000），X 坐标设为 0
        titleLabel.setBounds(0, 0, 1000, 40);
        //添加标签到标题栏
        titleBar.add(titleLabel);

        // 4. 全屏按钮
        JButton fullScreenBtn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // 鼠标悬停变红
                if (getModel().isRollover()) {
                    g2d.setColor(Color.RED);
                } else {
                    g2d.setColor(Color.LIGHT_GRAY);
                }

                g2d.setStroke(new BasicStroke(2));

                if (isFullScreen) {
                    // 全屏状态下，画两个重叠的方框（还原图标）
                    g2d.drawRect(9, 9, 12, 12);
                    g2d.drawRect(5, 5, 12, 12);
                } else {
                    // 窗口状态下，画单个方框（最大化图标）
                    g2d.drawRect(7, 7, 14, 14);
                }
                g2d.dispose();
            }
        };
        fullScreenBtn.setContentAreaFilled(false);
        fullScreenBtn.setBorderPainted(false);
        fullScreenBtn.setFocusPainted(false);
        fullScreenBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        fullScreenBtn.setBounds(910, 5, 30, 30);//定位到标题栏右侧

        // 全屏切换逻辑（保留任务栏版）
        fullScreenBtn.addActionListener(e -> {
            if (!isFullScreen) {
                normalBounds = getBounds();//保存窗口非全屏位置和大小

                // 获取屏幕可用区域（自动避开任务栏）
                Rectangle usableBounds = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();//获取本机屏幕环境，获取最大可用窗口区域
                setBounds(usableBounds); // 将窗口设置到可用区域

                isFullScreen = true;
            } else {
                // 退出全屏，恢复原大小
                setBounds(normalBounds);
                isFullScreen = false;
            }

            // 强制重绘，防止黑边
            SwingUtilities.invokeLater(() -> {//把界面更新任务投递到Swing事件队列EDT中
                revalidate();//重新验证布局，重新计算组件位置和大小
                repaint();
                boardPanel.revalidate();
                boardPanel.repaint();
            });
            fullScreenBtn.repaint();//重绘全屏按钮，防止黑边
        });
        titleBar.add(fullScreenBtn);

        // 5. 刀剑关闭按钮
        Image closeNormal = new ImageIcon("close_normal.png").getImage();
        Image closeHover = new ImageIcon("close_hover.png").getImage();
        JButton closeBtn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (getModel().isRollover()) {//鼠标悬停变红
                    g2d.drawImage(closeHover, 0, 0, getWidth(), getHeight(), this);
                } else {
                    g2d.drawImage(closeNormal, 0, 0, getWidth(), getHeight(), this);
                }
                g2d.dispose();
            }
        };
        closeBtn.setContentAreaFilled(false);
        closeBtn.setBorderPainted(false);
        closeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        closeBtn.setBounds(950, 5, 30, 30);
        closeBtn.addActionListener(e -> System.exit(0));
        titleBar.add(closeBtn);

        // 动态调整按钮位置（始终靠右）
        titleBar.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                closeBtn.setLocation(titleBar.getWidth() - 40, 5);
                fullScreenBtn.setLocation(titleBar.getWidth() - 80, 5);
                //使标题栏文字框的宽度随窗口变化，居中
                titleLabel.setBounds(0, 0, titleBar.getWidth(), titleBar.getHeight());
            }
        });

        //6.右侧专属控制面板
        JPanel rightPanel = new JPanel(null);//
        rightPanel.setPreferredSize(new Dimension(100, 0)); // 宽度 100 像素
        rightPanel.setBackground(new Color(25, 25, 25)); // 侧边栏颜色

        // 字体样式，用于右侧按钮
        Font sideBtnFont = new Font("楷体", Font.BOLD, 18);
        if (!isGuest) {//非游客模式
            //存档
            JButton saveBtn = new JButton("存档");//按钮
            saveBtn.setBounds(10, 50, 80, 45);
            saveBtn.setBackground(new Color(40, 40, 40));
            saveBtn.setForeground(new Color(255, 215, 0));
            saveBtn.setFont(sideBtnFont);
            saveBtn.setFocusPainted(false);
            saveBtn.setBorderPainted(false);
            saveBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            saveBtn.addActionListener(e -> {
                // 弹出一个输入框，让玩家选择存在哪个位置
                String input = JOptionPane.showInputDialog(this, "请输入存档位 (1到6):", "选择存档位", JOptionPane.QUESTION_MESSAGE);
                if (input != null && (input.matches("[1-6]"))) {//输入合法且不为空
                    board.saveGame(username + "_save" + input + ".txt"); // 存为 save1.txt 或 save2.txt
                    JOptionPane.showMessageDialog(this, "成功存入存档位 " + input + "！", "提示", JOptionPane.INFORMATION_MESSAGE);
                }
            });
            rightPanel.add(saveBtn);
            //读档
            JButton loadBtn = new JButton("读档");//按钮
            loadBtn.setBounds(10, 110, 80, 45);
            loadBtn.setBackground(new Color(40, 40, 40));
            loadBtn.setForeground(new Color(255, 215, 0));
            loadBtn.setFont(sideBtnFont);
            loadBtn.setFocusPainted(false);
            loadBtn.setBorderPainted(false);
            loadBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            loadBtn.addActionListener(e -> {
                //打开带缩略图的弹窗
                LoadGameDialog dialog = new LoadGameDialog(this, board, boardPanel, username);//创建一个新的对话框
                dialog.setVisible(true); // 显示弹窗
            });
            rightPanel.add(loadBtn);
        }

        // 悔棋按钮
        JButton newBtn = new JButton("悔棋");//按钮
        newBtn.setBounds(10, 170, 80, 45);
        newBtn.setBackground(new Color(40, 40, 40));
        newBtn.setForeground(new Color(255, 215, 0));
        newBtn.setFont(sideBtnFont);
        newBtn.setFocusPainted(false);
        newBtn.setBorderPainted(false);
        newBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        newBtn.addActionListener(e -> {
            if (Board.gameover) {//对局结束
                return;
            }

            // 先撤一步
            boolean ok = board.undo();//判断是否撤一步

            // 人机对战：这一步通常是 AI 走的，再把玩家自己那步也撤掉
            if (isAIMode && ok) {//人机对战，且悔棋成功
                board.undo();
            }

            if (ok) {//悔棋成功
                Board.resettick++;   // 告诉 controller：局面变了，清掉旧的选中
                boardPanel.showSelection(-1, -1);
                boardPanel.showmoves(null);
                boardPanel.repaint();
                updateGameInfo();
            }
        });
        rightPanel.add(newBtn);

        // 重开按钮（所有模式都可见）
        JButton restartbtn = new JButton("重开");
        restartbtn.setBounds(10, 230, 80, 45);
        restartbtn.setBackground(new Color(40, 40, 40));
        restartbtn.setForeground(new Color(255, 215, 0));
        restartbtn.setFont(sideBtnFont);
        restartbtn.setFocusPainted(false);
        restartbtn.setBorderPainted(false);
        restartbtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        restartbtn.addActionListener(e -> {
            board.peace();
            resetClock();
            SoundPlayer.get().playloop("music/game.wav");   // 重开了，背景音乐重新放
            // 重开后把选中高亮和落点提示清掉，否则会留在屏幕上
            boardPanel.showSelection(-1, -1);
            boardPanel.showmoves(null);
            boardPanel.repaint();
            updateGameInfo();
        });
        rightPanel.add(restartbtn);

        // 认输按钮（所有模式都可见）
        JButton giveupbtn = new JButton("认输");
        giveupbtn.setBounds(10, 290, 80, 45);
        giveupbtn.setBackground(new Color(40, 40, 40));
        giveupbtn.setForeground(new Color(255, 215, 0));
        giveupbtn.setFont(sideBtnFont);
        giveupbtn.setFocusPainted(false);
        giveupbtn.setBorderPainted(false);
        giveupbtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        giveupbtn.addActionListener(e -> {
            if (Board.gameover) {
                return;
            }
            if (board.isRedToMove()) {
                System.out.println("红方认输，比赛结束");
            } else System.out.println("黑方认输，比赛结束");

            Board.redwin = !board.isRedToMove();
            Board.gameover = true;

            // 认输的一方「甘拜下风」：用他自己那方的颜色
            boardPanel.showganbai();
            SoundPlayer.get().stop();   // 游戏结束了，停背景音乐
            SoundPlayer.get().playonce("music/sfx_ganbai.wav");   // 认输：甘拜下风
            boardPanel.repaint();
            updateGameInfo();
        });
        rightPanel.add(giveupbtn);

        // 和棋按钮（所有模式都可见）
        JButton peacebtn = new JButton("和棋");
        peacebtn.setBounds(10, 350, 80, 45);
        peacebtn.setBackground(new Color(40, 40, 40));
        peacebtn.setForeground(new Color(255, 215, 0));
        peacebtn.setFont(sideBtnFont);
        peacebtn.setFocusPainted(false);
        peacebtn.setBorderPainted(false);
        peacebtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        peacebtn.addActionListener(e -> {
            if (Board.gameover) {
                return;
            }

            // 该走的一方是请求方，另一方来决定
            String asker = board.isRedToMove() ? "红方" : "黑方";
            String answer = board.isRedToMove() ? "黑方" : "红方";

            int choice = JOptionPane.showConfirmDialog(
                    this,
                    asker + "请求和棋，" + answer + "是否同意？",
                    "和棋请求",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE);

            if (choice == JOptionPane.YES_OPTION) {
                Board.gameover = true;
                SoundPlayer.get().stop();   // 和棋成立，停背景音乐
                System.out.println("双方同意和棋，比赛结束");
                boardPanel.showpeace(true);      // 世界和平，常驻
                SoundPlayer.get().playonce("music/sfx_peace.wav");   // 和棋：棋逢对手
                boardPanel.repaint();
                updateGameInfo();
            } else {
                boardPanel.showpeace(false);     // 赶尽杀绝，弹一下就收
                SoundPlayer.get().playonce("music/sfx_refuse.wav");  // 拒绝和棋：老弟的撕咬
            }
        });
        rightPanel.add(peacebtn);

        // 对局计时显示：放在按钮下方，不挡棋盘
        redClockLabel = new JLabel("红方 5:00", SwingConstants.CENTER);
        redClockLabel.setBounds(0, 400, 100, 22);
        redClockLabel.setForeground(new Color(255, 215, 0));
        redClockLabel.setFont(new Font("微软雅黑", Font.BOLD, 12));
        rightPanel.add(redClockLabel);

        blackClockLabel = new JLabel("黑方 5:00", SwingConstants.CENTER);
        blackClockLabel.setBounds(0, 425, 100, 22);
        blackClockLabel.setForeground(new Color(180, 180, 180));
        blackClockLabel.setFont(new Font("微软雅黑", Font.BOLD, 12));
        rightPanel.add(blackClockLabel);

        // 每秒滴答一次，扣当前走棋方的时间
        gameClock = new Timer(1000, e -> onClockTick());
        gameClock.start();

        // 阵亡区（放在右侧下方，中间留空）
        //红方阵亡区域
        JLabel redLostTitle = new JLabel("红方阵亡:");//标签
        redLostTitle.setBounds(20, 450, 80, 20);
        redLostTitle.setForeground(new Color(200, 200, 200));//设置字体颜色
        redLostTitle.setFont(new Font("微软雅黑", Font.BOLD, 12));
        rightPanel.add(redLostTitle);//添加文字标签

        redLostArea = new JTextArea();//多行文本框，放棋子名称
        redLostArea.setBounds(10, 475, 100, 180);
        redLostArea.setBackground(new Color(35, 35, 35));//深灰
        redLostArea.setForeground(new Color(220, 50, 50));//设置棋子名称的颜色
        redLostArea.setEditable(false);//用户不能手动修改文字
        redLostArea.setLineWrap(true);//自动换行
        redLostArea.setFont(new Font("楷体", Font.BOLD, 14));
        rightPanel.add(redLostArea);//添加文本框
        //黑方阵亡区域
        JLabel blackLostTitle = new JLabel("黑方阵亡:");
        blackLostTitle.setBounds(20, 680, 80, 20);
        blackLostTitle.setForeground(new Color(200, 200, 200));
        blackLostTitle.setFont(new Font("微软雅黑", Font.BOLD, 12));
        rightPanel.add(blackLostTitle);

        blackLostArea = new JTextArea();
        blackLostArea.setBounds(10, 705, 100, 180);
        blackLostArea.setBackground(new Color(35, 35, 35));
        blackLostArea.setForeground(Color.WHITE);
        blackLostArea.setEditable(false);
        blackLostArea.setLineWrap(true);
        blackLostArea.setFont(new Font("楷体", Font.BOLD, 14));
        rightPanel.add(blackLostArea);

        //拼装
        mainPanel.add(titleBar, BorderLayout.NORTH);//标题栏
        mainPanel.add(boardPanel, BorderLayout.CENTER);//棋盘
        mainPanel.add(rightPanel, BorderLayout.EAST);//右侧面板

        // 7. 交互逻辑：拖拽与拉伸
        // 7.1 顶部标题栏拖拽 (支持全屏状态下拖拽退出全屏)
        titleBar.addMouseListener(new MouseAdapter() {//鼠标监听器
            @Override
            public void mousePressed(MouseEvent e) {//鼠标按下事件
                origin = e.getPoint();//获取鼠标位置
            }
        });
        titleBar.addMouseMotionListener(new MouseMotionAdapter() {//鼠标移动监听器
            @Override
            public void mouseDragged(MouseEvent e) {//鼠标拖拽事件
                if (origin != null) {//如果鼠标位置不为空
                    // 如果当前是全屏状态
                    if (isFullScreen) {//全屏
                        // 1. 获取鼠标在屏幕上的绝对位置
                        Point mouseOnScreen = e.getLocationOnScreen();

                        // 2. 退出全屏，恢复原来的窗口大小
                        setExtendedState(JFrame.NORMAL);//改成普通窗口
                        setBounds(normalBounds);//恢复成开始的窗口大小
                        isFullScreen = false;

                        // 3. 重绘防止黑边
                        SwingUtilities.invokeLater(() -> {
                            revalidate();
                            repaint();
                            boardPanel.revalidate();
                            boardPanel.repaint();
                        });
                        fullScreenBtn.repaint();

                        // 4. 让恢复后的窗口瞬间吸附到鼠标位置
                        // 把鼠标放在新窗口标题栏的中间偏下一点的位置
                        int newX = mouseOnScreen.x - titleBar.getWidth() / 2;
                        int newY = mouseOnScreen.y - 20;
                        setLocation(newX, newY);//改变鼠标位置

                        // 5. 更新拖拽起点，防止鼠标一直吸附
                        origin = new Point(titleBar.getWidth() / 2, 20);//更新origin
                        return;
                    }

                    // 如果是普通窗口状态，直接执行拖拽
                    Point p = getLocation();//窗口左上角的位置
                    setLocation(p.x + e.getX() - origin.x, p.y + e.getY() - origin.y);//p是窗口原来位置，e.getX()和e.getY()是鼠标相对于titleBar的位置，origin.x和origin.y是按下时鼠标相对于窗口左上角的位置
                }
            }
        });

        // 7.2 右下角等比例拉伸
        Point start = new Point();
        boardPanel.addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) {
                start.setLocation(e.getX(), e.getY());//初始位置
            }
        });
        boardPanel.addMouseMotionListener(new MouseMotionAdapter() {
            public void mouseMoved(MouseEvent e) {//鼠标移动事件
                if (e.getX() > boardPanel.getWidth() - 15 && e.getY() > boardPanel.getHeight() - 15) {//在右下角最后15像素的区域中变成右下拉伸箭头
                    boardPanel.setCursor(Cursor.getPredefinedCursor(Cursor.SE_RESIZE_CURSOR));//右下双向斜箭头
                } else {
                    boardPanel.setCursor(Cursor.getDefaultCursor());//系统默认箭头光标
                }
            }

            public void mouseDragged(MouseEvent e) {
                if (boardPanel.getCursor().getType() == Cursor.SE_RESIZE_CURSOR && !isFullScreen) {
                    int newWidth = getWidth() + e.getX() - start.x;
                    int newHeight = getHeight() + e.getY() - start.y;
                    if (newWidth > 600 && newHeight > 600) {
                        setSize(newWidth, newHeight);
                    }
                }
                start.setLocation(e.getX(), e.getY());//更新起点
            }
        });

        // 8. 强制重绘面板，防止黑边
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                if (boardPanel != null) {
                    boardPanel.revalidate();
                    boardPanel.repaint();
                }
            }
        });
    }

    public BoardPanel getBoardPanel() {
        return boardPanel;
    }

    // 把秒数变成 "分:秒" 的显示格式
    private String formatClock(int seconds) {
        return (seconds / 60) + ":" + String.format("%02d", seconds % 60);
    }

    // 刷新两个计时标签（轮到谁，谁的数字是金色）
    private void updateClockLabels() {
        boolean redTurn = board.isRedToMove();
        if (redClockLabel != null) {
            redClockLabel.setText("红方 " + formatClock(redRemaining));
            redClockLabel.setForeground(redTurn && !Board.gameover
                    ? new Color(255, 215, 0) : new Color(180, 180, 180));
        }
        if (blackClockLabel != null) {
            blackClockLabel.setText("黑方 " + formatClock(blackRemaining));
            blackClockLabel.setForeground(!redTurn && !Board.gameover
                    ? new Color(255, 215, 0) : new Color(180, 180, 180));
        }
    }

    // 停表（游戏结束、返回主界面时调）
    private void stopGameClock() {
        if (gameClock != null && gameClock.isRunning()) {
            gameClock.stop();
        }
    }

    // 重置成双方各 5 分钟，并重新开始计时
    public void resetClock() {
        redRemaining = SIDE_TIME_SECONDS;
        blackRemaining = SIDE_TIME_SECONDS;
        updateClockLabels();
        stopGameClock();
        if (gameClock != null) {
            gameClock.start();
        }
    }

    // 每秒调一次：扣当前走棋方 1 秒
    private void onClockTick() {
        if (Board.gameover) {
            stopGameClock();
            updateClockLabels();
            return;
        }

        if (board.isRedToMove()) {
            redRemaining--;
            if (redRemaining <= 0) {
                redRemaining = 0;
                Board.gameover = true;
                Board.redwin = false;
                boardPanel.showwin(false);
                SoundPlayer.get().stop();
                SoundPlayer.get().playonce("music/sfx_black_win.wav");
                JOptionPane.showMessageDialog(this, "红方超时，黑方获胜", "时间到", JOptionPane.INFORMATION_MESSAGE);
            }
        } else {
            blackRemaining--;
            if (blackRemaining <= 0) {
                blackRemaining = 0;
                Board.gameover = true;
                Board.redwin = true;
                boardPanel.showwin(true);
                SoundPlayer.get().stop();
                SoundPlayer.get().playonce("music/sfx_red_win.wav");
                JOptionPane.showMessageDialog(this, "黑方超时，红方获胜", "时间到", JOptionPane.INFORMATION_MESSAGE);
            }
        }

        updateClockLabels();
        if (Board.gameover) {
            stopGameClock();
        }
    }

    public void updateGameInfo() {//更新阵亡棋子界面信息
        updateClockLabels();
        if (Board.gameover) {
            stopGameClock();
        }
        //红方
        if (redLostArea != null && board.redCaptured != null) {//如果棋盘上有红方阵亡的棋子
            StringBuilder redText = new StringBuilder();//拼接字符串
            for (Piece p : board.redCaptured) redText.append(p.getName()).append(" ");
            redLostArea.setText(redText.toString());
        }
        //黑方
        if (blackLostArea != null && board.blackCaptured != null) {
            StringBuilder blackText = new StringBuilder();
            for (Piece p : board.blackCaptured) blackText.append(p.getName()).append(" ");
            blackLostArea.setText(blackText.toString());
        }
    }
}