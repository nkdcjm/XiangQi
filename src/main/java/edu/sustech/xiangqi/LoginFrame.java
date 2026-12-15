package edu.sustech.xiangqi;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.view.ChessFrame;
import edu.sustech.xiangqi.controller.ChessController;
import edu.sustech.xiangqi.view.ModeSelectFrame;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import edu.sustech.xiangqi.util.SoundPlayer;

// 所有的界面逻辑都在这里，继承了 JFrame
public class LoginFrame extends JFrame {

    private JTextField userField;//用户名输入框
    private JPasswordField passField;//密码输入框，密码输入框不显示明文
    private JButton loginBtn;
    private JButton regBtn;
    private Point origin;//记录鼠标按下的初始坐标

    public LoginFrame() {
        // 登录界面背景音乐
        SoundPlayer.get().playloop("music/login.wav");
        // 1. 窗口基础设置
        setUndecorated(true); // 去掉 Windows 默认的白色标题栏
        setSize(800, 600);    // 窗口大小
        setLocationRelativeTo(null); // 居中显示
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);//关闭窗口时退出程序

        // 2. 优化后的背景面板（解决闪烁问题）
        // 提前把图片加载进内存，只加载一次
        Image bgImage = new ImageIcon("bg.jpg").getImage();
        JPanel bgPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                // 开启双缓冲（防闪烁）
                setDoubleBuffered(true);

                if (bgImage != null) {
                    // 直接从内存画图，速度极快，不会闪烁
                    g.drawImage(bgImage, 0, 0, getWidth(), getHeight(), this);
                }
            }
        };
        bgPanel.setLayout(null); // 使用绝对定位
        setContentPane(bgPanel);

        // --- 实现窗口拖拽 ---
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                // 鼠标按下时，记录当前鼠标在窗口里的坐标
                origin = e.getPoint();
            }
        });
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (origin != null) {//如果鼠标按下时，记录的坐标不为空
                    // 获取当前鼠标在屏幕上的绝对坐标
                    Point current = e.getLocationOnScreen();
                    // 计算窗口应该移动到的新位置
                    setLocation(current.x - origin.x, current.y - origin.y);
                }
            }
        });

        // 3. 初始化所有的按钮和输入框
        initUI(bgPanel);
    }

    private void initUI(JPanel bgPanel) {
        int centerX = getWidth() / 2; // 屏幕中心 X 坐标
        int startY = 150;             // 起始 Y 坐标

        //用户名输入框 (纯手绘提示词 & 半透明圆角)
        userField = new JTextField() {
            @Override
            protected void paintComponent(Graphics g) {//绘制组件
                Graphics2D g2 = (Graphics2D) g.create();//创建一个新的 Graphics2D 对象,申请一套独立的绘图工具
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);//开启抗锯齿，让边缘和文字绝对平滑
                // 1. 画半透明圆角背景
                g2.setColor(new Color(0, 0, 0, 120));//设置颜色为半透明黑色
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);//画圆角矩形
                // 2. 画提示词
                if (getText().isEmpty() && !hasFocus()) {//如果内容为空且没有焦点
                    g2.setColor(Color.GRAY);//设置颜色为灰色
                    g2.setFont(new Font("微软雅黑", Font.PLAIN, 16));//设置字体为微软雅黑，不加粗，字号为16
                    FontMetrics fm = g2.getFontMetrics();//获取字体信息，字体度量器
                    int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();//计算提示词的Y坐标
                    g2.drawString("请输入用户名", 16, y);//绘制提示词
                }
                g2.dispose();//释放资源
                super.paintComponent(g);//调用父类的方法
            }
        };
        userField.setOpaque(false);//关闭组件原生白底
        userField.setForeground(Color.WHITE); // 输入的字变白，文字颜色
        userField.setCaretColor(Color.WHITE); // 光标变白，光标颜色
        userField.setFont(new Font("微软雅黑", Font.PLAIN, 16));//设置字体为微软雅黑，不加粗，字号为16
        userField.setBounds(centerX - 125, startY, 250, 40);//绝对定位：左上角坐标，宽高
        userField.setBorder(BorderFactory.createEmptyBorder(5, 16, 5, 16));//设置空白内边框，防止文字紧贴圆角边缘，左边距 16 完全一致
        // 增加监听，用来在输入或失去焦点时刷新界面
        userField.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent e) {
                repaint();
            }
        });//监听键盘事件
        userField.addFocusListener(new FocusAdapter() {//监听焦点事件
            public void focusGained(FocusEvent e) {
                repaint();//刷新界面
            }//获得焦点

            public void focusLost(FocusEvent e) {
                repaint();
            }//失去焦点
        });
        bgPanel.add(userField);//将用户名输入框添加到背景面板上

        //密码输入框 (纯手绘提示词 & 半透明圆角)
        passField = new JPasswordField() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // 1. 画半透明圆角背景
                g2.setColor(new Color(0, 0, 0, 120));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                // 2. 画提示词
                if (getPassword().length == 0 && !hasFocus()) {//当密码为空且没有焦点时
                    g2.setColor(Color.GRAY);
                    g2.setFont(new Font("微软雅黑", Font.PLAIN, 16));
                    FontMetrics fm = g2.getFontMetrics();
                    int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                    g2.drawString("请输入密码", 16, y);
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        passField.setOpaque(false);
        passField.setForeground(Color.WHITE);
        passField.setCaretColor(Color.WHITE);
        passField.setFont(new Font("微软雅黑", Font.PLAIN, 16));
        passField.setBounds(centerX - 125, startY + 60, 250, 40);
        passField.setBorder(BorderFactory.createEmptyBorder(5, 16, 5, 16));
        // 增加监听
        passField.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent e) {//
                repaint();
            }
        });
        passField.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) {
                repaint();
            }

            public void focusLost(FocusEvent e) {
                repaint();
            }
        });
        bgPanel.add(passField);

        // --- 登录按钮 ---
        loginBtn = createGameButton("步入江湖");//创建一个游戏按钮
        loginBtn.setBounds(centerX - 125, startY + 130, 250, 45);//设置按钮位置和大小
        bgPanel.add(loginBtn);//将按钮添加到背景面板上

        // --- 注册按钮 ---
        regBtn = createGameButton("榜上有名");
        regBtn.setBounds(centerX - 125, startY + 190, 250, 45);
        bgPanel.add(regBtn);

        // --- 游客试玩 (半透明磨砂框 + 鼠标小手) ---
        JButton guestBtn = new JButton("初出茅庐 →") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                // 开启抗锯齿，让边缘和文字绝对平滑
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);//图形
                g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);//文字

                // 1. 画半透明磨砂底色
                if (getModel().isRollover()) {//鼠标悬停时，底色稍微变亮（深灰），增加质感
                    g2d.setColor(new Color(50, 50, 50, 150));
                } else {
                    // 平时是纯粹的半透明黑底
                    g2d.setColor(new Color(0, 0, 0, 120));
                }
                // 画圆角矩形
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);//20是圆角直径

                // 2. 画极细的暗金色边框，增加高级感
                g2d.setColor(new Color(150, 120, 60, 200));
                g2d.setStroke(new BasicStroke(1));//1是线宽
                g2d.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);

                // 3. 画文字
                g2d.setFont(new Font("微软雅黑", Font.PLAIN, 15));
                FontMetrics fm = g2d.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();

                // 鼠标悬停文字亮金色，平时是金色
                if (getModel().isRollover()) {
                    g2d.setColor(new Color(255, 215, 0));
                } else {
                    g2d.setColor(new Color(200, 180, 120));
                }
                g2d.drawString(getText(), x, y);//绘制文字

                g2d.dispose();
            }
        };

        // 设置位置和大小（宽150，高35）
        guestBtn.setBounds(centerX - 75, startY + 250, 150, 35);//

        // 彻底清空系统默认样式
        guestBtn.setOpaque(false);//关闭不透明底色
        guestBtn.setContentAreaFilled(false);//关闭按钮自带底色填充
        guestBtn.setBorderPainted(false);//关闭原生边框
        guestBtn.setFocusPainted(false);//关闭获取焦点时的虚线框

        guestBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));//鼠标悬浮变成小手

        // 点击逻辑：直接进入游戏
        guestBtn.addActionListener(e -> {//添加点击事件监听器
            this.dispose();//销毁登录窗口，释放资源
            Board board = new Board();//
            ChessFrame frame = new ChessFrame(board, true, "游客",true);//验证是否为游客
            ChessController controller = new ChessController(board, frame.getBoardPanel(),true);
            frame.getBoardPanel().addMouseListener(controller);//添加鼠标监听器
            frame.setVisible(true);//显示窗口
        });

        // 添加到背景面板
        bgPanel.add(guestBtn);

        // --- 右上角关闭按钮 (两张刀剑图特效版) ---
        // 1. 加载两张刀剑图片
        Image closeNormal = new ImageIcon("close_normal.png").getImage();
        Image closeHover = new ImageIcon("close_hover.png").getImage();
        // 2. 创建自定义按钮
        JButton closeBtn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                // 开启抗锯齿，让图标边缘平滑
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // 3. 判断鼠标是否悬停，画不同的图
                if (getModel().isRollover()) {
                    // 鼠标移上去：显示发光/红色的图
                    g2d.drawImage(closeHover, 0, 0, getWidth(), getHeight(), this);//
                } else {
                    // 平时：显示暗色的图
                    g2d.drawImage(closeNormal, 0, 0, getWidth(), getHeight(), this);
                }
                g2d.dispose();
            }
        };
        // 4. 清除默认的按钮样式（去边框、去背景）
        closeBtn.setContentAreaFilled(false);//去背景
        closeBtn.setBorderPainted(false);//去边框
        closeBtn.setFocusPainted(false);

        closeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));//鼠标悬浮变成小手
        // 5. 设置位置和大小 (x=750, y=10, 宽=30, 高=30)
        closeBtn.setBounds(750, 10, 30, 30);
        // 6. 点击事件：直接退出程序
        closeBtn.addActionListener(e -> System.exit(0));
        // 7. 添加到背景面板
        bgPanel.add(closeBtn);

        // --- 核心逻辑：点击【步入江湖】登录 ---
        loginBtn.addActionListener(e -> {
            String username = userField.getText().trim();//去除前后空格
            String password = new String(passField.getPassword()).trim();//去除前后空格
            // 1. 判断空值
            if (username.isEmpty() || password.isEmpty()) {//用户名或密码为空
                JOptionPane.showMessageDialog(this, "用户名或密码不能为空！", "提示", JOptionPane.WARNING_MESSAGE);//提示用户名或密码不能为空
                return;
            }
            // 2. 去 user.txt 里面核对账号和密码
            boolean loginSuccess = false;//登录成功标记
            java.io.File file = new java.io.File("user.txt");//user.txt 文件
            if (file.exists()) {
                try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(file))) {
                    String line;
                    while ((line = reader.readLine()) != null) {//读取一行，如果不为空，则继续读取
                        // 按逗号分割，parts[0]是名字，parts[1]是密码
                        String[] parts = line.split(",");
                        if (parts.length == 2 && parts[0].equals(username) && parts[1].equals(password)) {//
                            loginSuccess = true; // 找到了，验证通过
                            break;
                        }
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();//打印异常信息
                }
            }
            // 3. 如果验证通过，进入游戏
            if (loginSuccess) {
                System.out.println("登录成功，准备进入游戏...");
                this.dispose();//关闭登录窗口
                // 启动象棋界面
                Board board = new Board();//创建一个棋盘对象
                ModeSelectFrame selectFrame = new ModeSelectFrame(board, username); // 打开选择窗口
                selectFrame.setVisible(true);//显示选择窗口
            } else {
                // 验证失败，弹窗报错
                JOptionPane.showMessageDialog(this, "用户名或密码错误！\n如果没有账号请先注册。", "登录失败", JOptionPane.ERROR_MESSAGE);
                passField.setText("");//清空密码框
            }
        });

        // --- 核心逻辑：点击【榜上有名】注册 ---
        regBtn.addActionListener(e -> {
            String username = userField.getText().trim();
            String password = new String(passField.getPassword()).trim();
            // 1. 判断空值
            if (username.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(this, "用户名和密码都不能为空！", "提示", JOptionPane.WARNING_MESSAGE);
                return;
            }
            // 1. 检查这个用户名是不是已经被别人注册了
            java.io.File file = new java.io.File("user.txt");
            if (file.exists()) {
                try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(file))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        String[] parts = line.split(",");
                        if (parts.length > 0 && parts[0].equals(username)) {
                            JOptionPane.showMessageDialog(this, "该用户名已被注册，请换一个！", "提示", JOptionPane.WARNING_MESSAGE);
                            return;
                        }
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
            // 2. 把新账号密码存进文件，中间用逗号隔开
            try (java.io.BufferedWriter writer = new java.io.BufferedWriter(new java.io.FileWriter(file, true))) {//BufferedReader带缓冲区的字符读取器，比FileReader快。true表示追加，而不是覆盖
                writer.write(username + "," + password + "\n"); // 格式：名字,密码
                JOptionPane.showMessageDialog(this, "注册成功！请点击登录。", "成功", JOptionPane.INFORMATION_MESSAGE);
                passField.setText("");
            } catch (Exception ex) {//异常捕获
                JOptionPane.showMessageDialog(this, "注册失败：" + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);//显示错误信息
            }
        });
    }

    // 自定义方法：画一个好看的圆角变色按钮
    private JButton createGameButton(String text) {//text是按钮的文字
        JButton btn = new JButton(text) {//继承JButton，重写paintComponent方法
            // 1. 加载你做好的两张透明图
            Image imgNormal = new ImageIcon("btn_normal.png").getImage();
            Image imgHover = new ImageIcon("btn_hover.png").getImage();

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                // 开启抗锯齿，让图片边缘和文字极度平滑
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                // 2. 圆角裁剪
                java.awt.geom.RoundRectangle2D roundedRect = new java.awt.geom.RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 20, 20);//geom几何，2D矩形
                g2d.setClip(roundedRect);//设置裁剪区域
                // 3. 根据鼠标状态切换图片
                if (getModel().isRollover()) {
                    g2d.drawImage(imgHover, 0, 0, getWidth(), getHeight(), this);//this把当前按钮当成这个监听对象，自动重绘
                } else {
                    g2d.drawImage(imgNormal, 0, 0, getWidth(), getHeight(), this);
                }
                // 4. 绘制文字（居中 + 阴影防看不清）
                g2d.setFont(new Font("楷体", Font.BOLD, 22));//楷体加粗22号
                FontMetrics fm = g2d.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                // 文字黑阴影
                g2d.setColor(new Color(0, 0, 0, 200));
                g2d.drawString(getText(), x + 1, y + 1);
                // 文字本体（白色）
                g2d.setColor(Color.WHITE);
                g2d.drawString(getText(), x, y);
                g2d.dispose();
            }
        };
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));//鼠标悬停变成小手
        return btn;
    }
}