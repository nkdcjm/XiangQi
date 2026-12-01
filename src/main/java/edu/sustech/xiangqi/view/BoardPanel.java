package edu.sustech.xiangqi.view;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.Piece;

import javax.swing.*;
import java.awt.*;

// 绘制棋盘、棋子和选中效果
public final class BoardPanel extends JPanel {
    private static final long serialVersionUID = 1L;
//    private static final int CELL_SIZE = 52;
//    private static final int MARGIN = 36;
//    private static final int PIECE_RADIUS = 21;
//    private static final int HIT_RADIUS = 23;
    //成员变量 动态修改
    private int CELL_SIZE = 52;
    private int MARGIN = 36;
    private int PIECE_RADIUS = 21;
    private int HIT_RADIUS = 23;

    private final Board board;
    private int highlightedRow = -1;
    private int highlightedCol = -1;

    // 哪些格子能走（true = 能走）
    private int[][] canmovelist = new int[Board.ROWS][Board.COLS];   // 0=不画 1=白点 2=红点

    // ---- 将军 / 甘拜下风 动画 ----
    private final Image jiangjunred;      // 黑方被将时用（红字）
    private final Image jiangjunblack;    // 红方被将时用（黑字）
    private final Image ganbaired;        // 红方认输用
    private final Image ganbaiblack;      // 黑方认输用
    private final Image heqipeace;        // 同意和棋：世界和平
    private final Image heqicruel;        // 拒绝和棋：赶尽杀绝
    private final Image winred;           // 红方胜利：谈笑破敌
    private final Image winblack;         // 黑方胜利：落子封侯

    // 棋子贴图：键是 "red_shuai" 这种，值是对应的图
    private final java.util.Map<String, Image> pieceimgs = new java.util.HashMap<>();
    private Image jiangjunimg;
    private boolean ispersist = false;    // true = 常驻型（甘拜下风 / 世界和平）
    private long jiangjunstart;
    private boolean jiangjunon = false;
    private final javax.swing.Timer jiangjuntimer = new javax.swing.Timer(16, e -> repaint());
    private int jiangjunw = 460;
    private int jiangjunh = 460;

    public JLabel label;//点中棋子的面板展现
    public BoardPanel(Board board) {
        this.board = board;
        jiangjunred = new ImageIcon("jiangjun_red_kai.png").getImage();
        jiangjunblack = new ImageIcon("jiangjun_black_kai.png").getImage();
        ganbaired = new ImageIcon("ganbai_red.png").getImage();
        ganbaiblack = new ImageIcon("ganbai_black.png").getImage();
        heqipeace = new ImageIcon("heqi_peace.png").getImage();
        heqicruel = new ImageIcon("heqi_cruel.png").getImage();
        winred = new ImageIcon("win_red.png").getImage();
        winblack = new ImageIcon("win_black.png").getImage();

        // 14 张棋子贴图，一次加载好
        String[] knames = {
                "red_shuai", "red_ju", "red_ma", "red_pao", "red_xiang", "red_shi", "red_bing",
                "black_jiang", "black_ju", "black_ma", "black_pao", "black_xiang", "black_shi", "black_zu"
        };
        for (String n : knames) {
            pieceimgs.put(n, new ImageIcon("pieces/" + n + ".png").getImage());
        }
        setBackground(new Color(239, 218, 179));
//        setPreferredSize(new Dimension(   //固定面板大小
//                MARGIN * 2 + CELL_SIZE * (Board.COLS - 1),
//                MARGIN * 2 + CELL_SIZE * (Board.ROWS - 1)));
    }

    // 返回交叉点坐标
    public Point getIntersectionAt(int x, int y) {
        //判断行列，进行点击
        int col = (int) Math.round((x - screenX(0)) / (double) CELL_SIZE);
        int row = (int) Math.round((y - screenY(0)) / (double) CELL_SIZE);
        if (!board.isInside(row, col)) {
            return null;
        }

        int dx = x - screenX(col);
        int dy = y - screenY(row);
        if (dx * dx + dy * dy > HIT_RADIUS * HIT_RADIUS) {
            return null;
        }
        return new Point(col, row);
    }

    public void showSelection(int row, int col) {
        highlightedRow = row;
        highlightedCol = col;

        repaint();
    }

    // 控制器调这个：把能走的格子传进来
    public void showmoves(int[][] canmove) {
        if (canmove == null) {
            canmovelist = new int[Board.ROWS][Board.COLS];
        } else {
            canmovelist = canmove;
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 1. 加载并绘制木纹背景图
        Image bg = new ImageIcon("board_bg.jpg").getImage();
        if (bg != null && bg.getWidth(null) > 0) {
            g.drawImage(bg, 0, 0, getWidth(), getHeight(), this);
            // 加入半透明黑色遮罩
            // 把整体亮度压暗，凸显棋盘线
            g.setColor(new Color(0, 0, 0, 100)); // 100是透明度，觉得暗可以改小
            g.fillRect(0, 0, getWidth(), getHeight());
        }

        // 2. 画棋盘线（你原本的代码）
        drawBoard(g);

        // 3. 画棋子（你原本的代码）
        drawPieces(g);

        // 落点提示：白点=能走，红点=形状能走但过不了
        for (int r = 0; r < Board.ROWS; r++) {
            for (int c = 0; c < Board.COLS; c++) {
                int mark = canmovelist[r][c];
                if (mark == 0) {
                    continue;
                }
                if (mark == 1) {
                    g.setColor(Color.WHITE);
                } else {
                    g.setColor(Color.RED);
                }
                int px = screenX(c);
                int py = screenY(r);
                g.fillOval(px - 6, py - 6, 12, 12);
            }
        }


        // 计算棋盘边界位置
        int startX = (getWidth() - (Board.COLS - 1) * CELL_SIZE) / 2;
        int startY = (getHeight() - (Board.ROWS - 1) * CELL_SIZE) / 2;
        int boardWidth = (Board.COLS - 1) * CELL_SIZE;
        int boardHeight = (Board.ROWS - 1) * CELL_SIZE;
        int avatarSize = 70; // 头像的大小

        // 1. 画回合文字 (棋盘正上方居中)
        g.setFont(new Font("楷体", Font.BOLD, 28));
        String turnText = board.isRedToMove() ? "红方走棋" : "黑方走棋";
        String roundText = "第 " + board.roundCount + " 回合";

        // 计算居中的 X 坐标
        FontMetrics fm = g.getFontMetrics();
        int turnX = (getWidth() - fm.stringWidth(turnText)) / 2;

        if (board.isRedToMove()) {
            g.setColor(new Color(255, 215, 0)); // 金色
        } else {
            g.setColor(Color.WHITE); // 白色
        }
        g.drawString(turnText, turnX, startY - 65); // 画在棋盘上方

        // 画回合数
        g.setFont(new Font("微软雅黑", Font.BOLD, 18));
        g.setColor(Color.LIGHT_GRAY);
        int roundX = (getWidth() - g.getFontMetrics().stringWidth(roundText)) / 2;
        g.drawString(roundText, roundX, startY - 35);

        // 2. 画黑方头像 (左上方，棋盘外侧)
        try {
            Image blackImg = new ImageIcon("avatar_black.png").getImage();
            if (blackImg != null && blackImg.getWidth(null) > 0) {
                int bx = startX - avatarSize - 20;
                int by = startY-avatarSize-15;
                g.drawImage(blackImg, bx, by, avatarSize, avatarSize, this);

                // 画银色圆框
                g.setColor(new Color(200, 200, 200));
                g.setStroke(new BasicStroke(3));
                g.drawOval(bx, by, avatarSize, avatarSize);

                // 加个“黑”字
                g.setFont(new Font("楷体", Font.BOLD, 16));
                g.drawString("黑方", bx + 15, by + avatarSize + 20);
            }
        } catch (Exception e) {}

        // 3. 画红方头像 (左下方，棋盘外侧)
        try {
            Image redImg = new ImageIcon("avatar_red.png").getImage();
            if (redImg != null && redImg.getWidth(null) > 0) {
                int rx = startX - avatarSize - 20;
                int ry = startY + boardHeight +15;
                g.drawImage(redImg, rx, ry, avatarSize, avatarSize, this);

                // 画金色圆框
                g.setColor(new Color(255, 215, 0));
                g.setStroke(new BasicStroke(3));
                g.drawOval(rx, ry, avatarSize, avatarSize);

                // 加个“红”字
                g.setFont(new Font("楷体", Font.BOLD, 16));
                g.setColor(new Color(220, 50, 50));
                g.drawString("红方", rx + 15, ry - 10);
            }
        } catch (Exception e) {}

        // 4. 将军（弹一下就走） / 甘拜下风（一直挂着）
        if (jiangjunon) {
            if (ispersist) {
                // 认输之后常驻：入场缩一下，之后静止，只有 gameover 重置才收
                if (!Board.gameover) {
                    jiangjunon = false;
                    jiangjuntimer.stop();
                } else {
                    long t = System.currentTimeMillis() - jiangjunstart;
                    float scale = 1f;
                    if (t < 150) {
                        float k = t / 150f;
                        scale = 1.6f - 0.6f * k;
                    } else {
                        jiangjuntimer.stop();     // 入场结束，停下挂着
                    }
                    int w = (int) (jiangjunw * scale);
                    int h = (int) (jiangjunh * scale);
                    int jx = (getWidth() - w) / 2;
                    int jy = (getHeight() - h) / 2;
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.drawImage(jiangjunimg, jx, jy, w, h, this);
                    g2.dispose();
                }
            } else {
                long t = System.currentTimeMillis() - jiangjunstart;

                if (t >= 650) {
                    jiangjunon = false;
                    jiangjuntimer.stop();
                } else {
                    float scale;
                    float alpha;

                    if (t < 150) {
                        float k = t / 150f;
                        scale = 1.6f - 0.6f * k;
                        alpha = 1f;
                    } else if (t < 550) {
                        scale = 1.0f;
                        alpha = 1f;
                    } else {
                        scale = 1.0f;
                        alpha = 1f - (t - 550) / 100f;
                    }

                    int w = (int) (jiangjunw * scale);
                    int h = (int) (jiangjunh * scale);
                    int jx = (getWidth() - w) / 2;
                    int jy = (getHeight() - h) / 2;

                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
                    g2.drawImage(jiangjunimg, jx, jy, w, h, this);
                    g2.dispose();
                }
            }
        }

        g.dispose();
    }

    // 弹「将军」：red 为 true 用红字（黑方被将），false 用黑字（红方被将）
    public void showjiangjun(boolean red) {
        jiangjunimg = red ? jiangjunred : jiangjunblack;
        ispersist = false;
        jiangjunw = 520;
        // 两张图比例不同：红 700x435，黑 700x467
        jiangjunh = red ? 323 : 347;
        jiangjunstart = System.currentTimeMillis();
        jiangjunon = true;
        jiangjuntimer.start();
    }

    // 弹「甘拜下风」：认输的是该走的那一方，用他自己那方的颜色
    // 只在游戏结束时才会显示
    public void showganbai() {
        if (!Board.gameover) {
            return;
        }
        boolean red = board.isRedToMove();          // 认输方 = 该走方
        jiangjunimg = red ? ganbaired : ganbaiblack;
        ispersist = true;
        jiangjunw = 520;
        jiangjunh = (int) (520 * 467.0 / 700.0);     // 按原图 700x467 的比例
        jiangjunstart = System.currentTimeMillis();
        jiangjunon = true;
        jiangjuntimer.start();                       // 入场动画需要刷新
    }

    // 和棋：agreed=true 显示「世界和平」并常驻；false 显示「赶尽杀绝」弹一下就收
    public void showpeace(boolean agreed) {
        if (agreed) {
            jiangjunimg = heqipeace;
            ispersist = true;
        } else {
            jiangjunimg = heqicruel;
            ispersist = false;
        }
        jiangjunw = 520;
        jiangjunh = 323;                             // 两张图都是 700x433
        jiangjunstart = System.currentTimeMillis();
        jiangjunon = true;
        jiangjuntimer.start();
    }

    // 胜利界面：redwin=true 用「谈笑破敌」，false 用「落子封侯」
    // 常驻显示，直到 gameover 被重置（点重开）
    public void showwin(boolean redwin) {
        jiangjunimg = redwin ? winred : winblack;
        ispersist = true;
        jiangjunw = 520;
        jiangjunh = 347;                             // 两张图都是 700x467
        jiangjunstart = System.currentTimeMillis();
        jiangjunon = true;
        jiangjuntimer.start();
    }

    private void drawBoard(Graphics2D g) {
        // 1. 把线改成亮金色（RGB: 255, 215, 0），带一点点透明度让它融入背景
        g.setColor(new Color(255, 215, 0, 220));

        // 2. 把线条加粗到 2.0f（原本是 1.5f），这样在复杂的背景上更显眼
        g.setStroke(new BasicStroke(2.0f));

        for (int row = 0; row < Board.ROWS; row++) {
            drawGridLine(g, row, 0, row, Board.COLS - 1);
        }
        for (int col = 0; col < Board.COLS; col++) {
            if (col == 0 || col == Board.COLS - 1) {
                drawGridLine(g, 0, col, Board.ROWS - 1, col);
            } else {
                drawGridLine(g, 0, col, 4, col);
                drawGridLine(g, 5, col, Board.ROWS - 1, col);
            }
        }

        // 上下九宫各有两条对角线。
        drawGridLine(g, 0, 3, 2, 5);
        drawGridLine(g, 0, 5, 2, 3);
        drawGridLine(g, 7, 3, 9, 5);
        drawGridLine(g, 7, 5, 9, 3);

        g.setFont(new Font(Font.SERIF, Font.BOLD, 23));
        int riverY = (screenY(4) + screenY(5)) / 2;
        drawCenteredText(g, "楚 河", screenX(2), riverY);
        drawCenteredText(g, "汉 界", screenX(6), riverY);
    }

    private void drawPieces(Graphics2D g) {
        for (int row = 0; row < Board.ROWS; row++) {
            for (int col = 0; col < Board.COLS; col++) {
                Piece piece = board.getPieceAt(row, col);
                if (piece == null) {
                    continue;
                }

                int x = screenX(col);
                int y = screenY(row);

                // 你原本的高亮选中代码
                if (row == highlightedRow && col == highlightedCol) {
                    g.setColor(new Color(31, 120, 119));
                    g.setStroke(new BasicStroke(3));
                    int radius = PIECE_RADIUS + 5;
                    g.drawOval(x - radius, y - radius, radius * 2, radius * 2);
                }

                // 棋子贴图（加载失败就退回老画法）
                Image pimg = pieceimgs.get(pieceKey(piece));
                if (pimg != null && pimg.getWidth(null) > 0) {
                    int d = PIECE_RADIUS * 2 + 8;
                    g.drawImage(pimg, x - d / 2, y - d / 2, d, d, this);
                } else {
                    g.setColor(new Color(0, 0, 0, 100));
                    g.fillOval(x - PIECE_RADIUS + 3, y - PIECE_RADIUS + 3, PIECE_RADIUS * 2, PIECE_RADIUS * 2);
                    g.setColor(new Color(250, 240, 220));
                    g.fillOval(x - PIECE_RADIUS, y - PIECE_RADIUS, PIECE_RADIUS * 2, PIECE_RADIUS * 2);
                    g.setColor(new Color(120, 79, 45));
                    g.setStroke(new BasicStroke(2));
                    g.drawOval(x - PIECE_RADIUS, y - PIECE_RADIUS, PIECE_RADIUS * 2, PIECE_RADIUS * 2);
                    g.setColor(piece.isRed() ? new Color(180, 30, 30) : new Color(30, 30, 30));
                    g.setFont(new Font("楷体", Font.BOLD, 28));
                    drawCenteredText(g, piece.getName(), x, y);
                }
            }
        }
    }

    // 棋子类型 -> 贴图键
    private String pieceKey(Piece p) {
        String name = p.getName();
        if (p.isRed()) {
            if (name.equals("帥") || name.equals("帅")) return "red_shuai";
            if (name.equals("车") || name.equals("俥")) return "red_ju";
            if (name.equals("马") || name.equals("馬")) return "red_ma";
            if (name.equals("炮") || name.equals("砲")) return "red_pao";
            if (name.equals("相")) return "red_xiang";
            if (name.equals("仕")) return "red_shi";
            return "red_bing";
        } else {
            if (name.equals("將") || name.equals("将")) return "black_jiang";
            if (name.equals("车") || name.equals("車")) return "black_ju";
            if (name.equals("马") || name.equals("馬")) return "black_ma";
            if (name.equals("炮") || name.equals("砲")) return "black_pao";
            if (name.equals("象")) return "black_xiang";
            if (name.equals("士")) return "black_shi";
            return "black_zu";
        }
    }

    private void drawGridLine(Graphics2D g, int fromRow, int fromCol, int toRow, int toCol) {
        g.drawLine(screenX(fromCol), screenY(fromRow), screenX(toCol), screenY(toRow));
    }

    private void drawCenteredText(Graphics2D g, String text, int x, int y) {
        FontMetrics metrics = g.getFontMetrics();
        int baseline = y + (metrics.getAscent() - metrics.getDescent()) / 2;
        g.drawString(text, x - metrics.stringWidth(text) / 2, baseline);
    }

//    private int screenX(int col) {
//        return MARGIN + col * CELL_SIZE;
//    }
//
//    private int screenY(int row) {
//        return MARGIN + row * CELL_SIZE;
//    }
    // 新增这个方法，用来实时计算当前的缩放比例和居中位置
    private void updateLayout() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        // 棋盘实际跨度：8个格子宽，9个格子高
        int cols = Board.COLS - 1;
        int rows = Board.ROWS - 1;

        // 计算格子大小：留出相当于2个格子的总边距（保证四周有留白）
        // Math.min 保证取宽和高里较小的比例，这样格子永远是正方形（长宽比不变）
        CELL_SIZE = Math.min(w / (cols + 4), h / (rows + 4));

        if (CELL_SIZE <= 0) CELL_SIZE = 1;

        // 让棋子的半径也跟着动态缩放（原来21大概是52的0.4倍）
        PIECE_RADIUS = (int)(CELL_SIZE * 0.4);
        HIT_RADIUS = (int)(CELL_SIZE * 0.45);
    }

        private int screenX(int col) {
            updateLayout(); // 每次获取 X 坐标前，先更新尺寸
            // 计算 X 方向的居中起始位置
            int startX = (getWidth() - (Board.COLS - 1) * CELL_SIZE) / 2;
            return startX + col * CELL_SIZE;
        }

        private int screenY(int row) {
            // 计算 Y 方向的居中起始位置
            int startY = (getHeight() - (Board.ROWS - 1) * CELL_SIZE) / 2;
            return startY + row * CELL_SIZE;
        }
}
