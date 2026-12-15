package edu.sustech.xiangqi.model;

// 保存棋盘数据，并统一检查和执行移动

public class Board {
    // 记录当前是第几回合
    public int roundCount = 1;//回合
    // 记录阵亡的棋子
    public java.util.List<Piece> redCaptured = new java.util.ArrayList<>();
    public java.util.List<Piece> blackCaptured = new java.util.ArrayList<>();

    // 上一步的记录（只够悔一步）
    private boolean haslast = false;//是否有上一步
    private int lastfromrow, lastfromcol;//上一步的起始位置
    private int lasttorow, lasttocol;//上一步的终止位置
    private Piece lasteaten;//上一步吃掉的棋子，如果没有吃子，则为null
    private boolean lastred;//上一步是否为红方

    // 再往前一步（人机对战悔棋要退两步，所以要记两格）
    private boolean hasprev = false;//是否存在更早一步记录
    private int prevfromrow, prevfromcol;//更早一步的起始位置
    private int prevtorow, prevtocol;//更早一步的终止位置
    private Piece preveaten;
    private boolean prevred;
    // 定义棋盘大小
    public static final int ROWS = 10;
    public static final int COLS = 9;
    //判断是否游戏结束
    // 每次重开 +1，界面靠它知道要清掉旧的选中状态
    public static int resettick = 0;

    public static boolean gameover = false;
    //判断哪一方胜利
    public static boolean redwin = false;
    //双方被将军
    public static boolean redthreated = false;
    public static boolean blackthreated = false;
    // 存储棋子位置
    private final Piece[][] pieces = new Piece[ROWS][COLS];
    //红方先行
    private boolean redToMove = true;

    //判断是否是红方的回合
    public boolean isRedToMove() {
        return redToMove;
    }

    //判断哪一方被绝杀
    public boolean redkilled;
    public boolean blackkilled;

    //初始化，防止第二局延续上一局的结果直接结束游戏
    public Board() {
        gameover = false;
        redwin = false;
        redthreated = false;
        blackthreated = false;
        redToMove = true;
        initializePieces();
    }

    private void initializePieces() {
        // ===== 黑方（上方，row 0~2）=====
        pieces[0][0] = new JuPiece(false);         // 車
        pieces[0][1] = new MaPiece(false);         // 马
        pieces[0][2] = new XiangPiece(false);      // 象
        pieces[0][3] = new AdvisorPiece(false);    // 士
        pieces[0][4] = new GeneralPiece(false);    // 将
        pieces[0][5] = new AdvisorPiece(false);    // 士
        pieces[0][6] = new XiangPiece(false);      // 象
        pieces[0][7] = new MaPiece(false);         // 马
        pieces[0][8] = new JuPiece(false);         // 車
        pieces[2][1] = new PaoPiece(false);        // 砲
        pieces[2][7] = new PaoPiece(false);        // 砲
        pieces[3][0] = new BingPiece(false);       // 卒
        pieces[3][2] = new BingPiece(false);
        pieces[3][4] = new BingPiece(false);
        pieces[3][6] = new BingPiece(false);
        pieces[3][8] = new BingPiece(false);

        // ===== 红方（下方，row 9~6）=====
        pieces[9][0] = new JuPiece(true);          // 俥
        pieces[9][1] = new MaPiece(true);          // 马
        pieces[9][2] = new XiangPiece(true);       // 相
        pieces[9][3] = new AdvisorPiece(true);     // 仕
        pieces[9][4] = new GeneralPiece(true);     // 帅
        pieces[9][5] = new AdvisorPiece(true);     // 仕
        pieces[9][6] = new XiangPiece(true);       // 相
        pieces[9][7] = new MaPiece(true);          // 马
        pieces[9][8] = new JuPiece(true);          // 俥
        pieces[7][1] = new PaoPiece(true);         // 炮
        pieces[7][7] = new PaoPiece(true);         // 炮
        pieces[6][0] = new BingPiece(true);        // 兵
        pieces[6][2] = new BingPiece(true);
        pieces[6][4] = new BingPiece(true);
        pieces[6][6] = new BingPiece(true);
        pieces[6][8] = new BingPiece(true);
    }

    public boolean threat() {
        if (gameover) {
            return false;      // 这局已经结束了，没有将军这回事
        }

        redthreated = false;          // 每次重新算，先清零
        blackthreated = false;

        int[][] general = findGenerals();
        if (general[0][1] == 0 || general[1][1] == 0) {
            return false;             // 有一方的将不在棋盘上
        }

        for (int i = 0; i < ROWS; i++) {
            for (int i1 = 0; i1 < COLS; i1++) {
                Piece p = pieces[i][i1];
                if (p == null) {
                    continue;
                }

                if (p.isRed()) {
                    // 红子能踩到黑将 -> 黑方被将
                    if (p.canMove(this, i, i1, general[0][0], general[0][1])) {
                        blackthreated = true;
                    }
                } else {
                    // 黑子能踩到红帅 -> 红方被将
                    if (p.canMove(this, i, i1, general[1][0], general[1][1])) {
                        redthreated = true;
                    }
                }
            }
        }
        return redthreated || blackthreated;
    }


    //数一数从这个棋子到目标格子之间有几个棋子
    public int waycount(int fromRow, int toRow, int fromCol, int toCol) {
        int count = 0;
        int n = 0;
        if (fromRow == toRow) {
            n = Math.abs(fromCol - toCol);
            for (int i = 0; i < n - 1; i++) {
                if (toCol > fromCol) {
                    if (getPieceAt(fromRow, fromCol + i + 1) != null) {
                        count++;
                    }
                }
                if (toCol < fromCol) {
                    if (getPieceAt(fromRow, fromCol - i - 1) != null) {
                        count++;
                    }
                }

            }
        }
        if (fromCol == toCol) {
            n = Math.abs(fromRow - toRow);
            for (int i = 0; i < n - 1; i++) {
                if (toRow > fromRow) {
                    if (getPieceAt(fromRow + i + 1, fromCol) != null) {
                        count++;
                    }
                }
                if (toRow < fromRow) {
                    if (getPieceAt(fromRow - i - 1, fromCol) != null) {
                        count++;
                    }
                }
            }
        }
        return count;

    }


    //判断棋子是否在棋盘里
    public boolean isInside(int row, int col) {
        return row >= 0 && row < ROWS && col >= 0 && col < COLS;
    }

    public Piece getPieceAt(int row, int col) {
        if (!isInside(row, col)) {
            return null;
        }
        return pieces[row][col];
    }

    //找到将和帅的位置，第一项是黑方，第二项是红方
    public int[][] findGenerals() {
        int[][] findgeneral = new int[2][2];
        int row = 0;
        for (int i = 0; i < ROWS; i++) {
            for (int i1 = 0; i1 < COLS; i1++) {
                Piece find = pieces[i][i1];

                int col = 0;
                if (find instanceof GeneralPiece) {
                    findgeneral[row][col] = i;
                    findgeneral[row][col + 1] = i1;
                    row++;
                }

            }
        }
        return findgeneral;
    }

    //检查红方有没有可以走动的棋子（完整规则，包含将帅照面和解将）
    public boolean redcanmove() {
        for (int i = 0; i < ROWS; i++) {
            for (int i1 = 0; i1 < COLS; i1++) {
                if (pieces[i][i1] == null || !pieces[i][i1].isRed()) {
                    continue;
                }
                for (int tr = 0; tr < ROWS; tr++) {
                    for (int tc = 0; tc < COLS; tc++) {
                        if (isMoveLegalForColor(i, i1, tr, tc, true)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    //检查黑方有没有能动的棋子（完整规则，包含将帅照面和解将）
    public boolean blackcanmove() {
        for (int i = 0; i < ROWS; i++) {
            for (int i1 = 0; i1 < COLS; i1++) {
                if (pieces[i][i1] == null || pieces[i][i1].isRed()) {
                    continue;
                }
                for (int tr = 0; tr < ROWS; tr++) {
                    for (int tc = 0; tc < COLS; tc++) {
                        if (isMoveLegalForColor(i, i1, tr, tc, false)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    //红方被绝杀
    public boolean redkilled() {
        if (redthreated && !redcanmove()) {
            return this.redkilled = true;
        }
        return this.redkilled = false;
    }

    //黑方被绝杀
    public boolean blackkilled() {
        if (blackthreated && !blackcanmove()) {
            return this.blackkilled = true;
        }
        return this.blackkilled = false;
    }

    // 这颗子能走到的所有点：
    //   0 = 不画（形状就不对）
    //   1 = 白点（真能走）
    //   2 = 红点（形状能走，但实际过不了，比如吃自己人、送将）
    public int[][] legalMoves(int fromRow, int fromCol) {
        int[][] can = new int[ROWS][COLS];
        Piece piece = getPieceAt(fromRow, fromCol);

        if (piece == null) {
            return can;
        }

        // 试走会动到悔棋记录，先全部存下来，算完再放回去
        boolean savehaslast = haslast, savehasprev = hasprev;
        int savelastfromrow = lastfromrow, savelastfromcol = lastfromcol, savelasttorow = lasttorow, savelasttocol = lasttocol;
        Piece savelasteaten = lasteaten;
        boolean savelastred = lastred;
        int saveprevfromrow = prevfromrow, saveprevfromcol = prevfromcol, saveprevtorow = prevtorow, saveprevtocol = prevtocol;
        Piece savepreveaten = preveaten;
        boolean saveprevred = prevred;

        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                // 自己站的地方不画
                if (r == fromRow && c == fromCol) {
                    continue;
                }

                // 第一关：走法形状对不对，不对就完全不画
                if (!piece.canMove(this, fromRow, fromCol, r, c)) {
                    continue;
                }

                // 第二关：试走。能走白点，不能走红点
                if (tryMove(fromRow, fromCol, r, c)) {
                    undo();
                    can[r][c] = 1;
                } else {
                    can[r][c] = 2;
                }
            }
        }

        // 历史还原，就当没试走过
        haslast = savehaslast;
        hasprev = savehasprev;
        lastfromrow = savelastfromrow;
        lastfromcol = savelastfromcol;
        lasttorow = savelasttorow;
        lasttocol = savelasttocol;
        lasteaten = savelasteaten;
        lastred = savelastred;
        prevfromrow = saveprevfromrow;
        prevfromcol = saveprevfromcol;
        prevtorow = saveprevtorow;
        prevtocol = saveprevtocol;
        preveaten = savepreveaten;
        prevred = saveprevred;

        return can;
    }

    // AI 搜索专用：完整校验走法，但不改回合、悔棋记录、胜负和阵亡名单
    public boolean isMoveLegalForColor(int fromRow, int fromCol, int toRow, int toCol, boolean isRedMover) {
        if (!isInside(fromRow, fromCol) || !isInside(toRow, toCol)) {//判断是否不在棋盘内
            return false;
        }
        if (fromRow == toRow && fromCol == toCol) {//判断是否是同一个位置
            return false;
        }

        Piece piece = getPieceAt(fromRow, fromCol);//获取起点棋子
        if (piece == null || piece.isRed() != isRedMover) {//判断是否不存在棋子，是否不是同一颜色
            return false;
        }

        Piece target = getPieceAt(toRow, toCol);//获取目标位置
        if (target != null && target.isRed() == piece.isRed()) {//判断目标位置是否有棋子，且是同一颜色
            return false;
        }

        if (!piece.canMove(this, fromRow, fromCol, toRow, toCol)) {//判断是否符合该棋子基础走法
            return false;
        }
        //保存旧的威胁标记
        boolean oldRedThreated = redthreated;
        boolean oldBlackThreated = blackthreated;
        //模拟落子
        pieces[fromRow][fromCol] = null;
        pieces[toRow][toCol] = piece;

        boolean legal = true;

        int[][] generals = findGenerals();//找到所有将帅的位置
        if (generals[0][1] == generals[1][1]
                && generals[0][1] != 0 && generals[1][1] != 0
                && waycount(generals[0][0], generals[1][0], generals[0][1], generals[1][1]) == 0) {//判断是否有将帅照面
            legal = false;
        }

        if (legal && threat()) {//判断是否有将军和解将
            if (isRedMover && redthreated) {
                legal = false;
            }
            if (!isRedMover && blackthreated) {
                legal = false;
            }
        }
        //还原棋盘
        pieces[fromRow][fromCol] = piece;
        pieces[toRow][toCol] = target;
        //还原将军和解将状态，恢复威胁标记
        redthreated = oldRedThreated;
        blackthreated = oldBlackThreated;

        return legal;
    }

    public boolean tryMove(int fromRow, int fromCol, int toRow, int toCol) {
        redthreated = false;
        blackthreated = false;

        if (gameover) {

            return false;
        }

        if (!isInside(fromRow, fromCol) || !isInside(toRow, toCol)) {
            return false;
        }
        if (fromRow == toRow && fromCol == toCol) {
            return false;
        }

        Piece piece = getPieceAt(fromRow, fromCol);
        if (piece == null) {
            return false;
        }
        if (piece.isRed() != redToMove) {
            return false;
        }

        // TODO: 区分己方占用与敌方棋子，并实现吃子
        //只拦截吃自己的棋子，敌方棋子允许通过
        Piece targetPiece = getPieceAt(toRow, toCol);
        if (targetPiece != null && targetPiece.isRed() == piece.isRed()) {
            return false; // 目标是自己人，拦截
        }

        if (!piece.canMove(this, fromRow, fromCol, toRow, toCol)) {
            return false;
        }

        // TODO: 检查走完后己方将帅是否安全
        pieces[fromRow][fromCol] = null;
        pieces[toRow][toCol] = piece;


        //走完这一步，两个将帅照面了吗
        int[][] findgeneral = findGenerals();
        boolean generalface = false;
        if (findgeneral[0][1] == findgeneral[1][1] && findgeneral[0][1] != 0 && findgeneral[1][1] != 0
                && waycount(findgeneral[0][0], findgeneral[1][0], findgeneral[0][1], findgeneral[1][1]) == 0) {
            generalface = true;
        }
        //如果是空的就就把走了的还回去
        if (generalface) {
            pieces[fromRow][fromCol] = piece;      // 撤回起点
            pieces[toRow][toCol] = targetPiece;    // 撤回终点，被吃的子要还回去
            return false;
        }
        //如果出现将军，判断谁被将了，如果是送将就不让走
        if (threat()) {
            if (redToMove && redthreated) {
                pieces[fromRow][fromCol] = piece;      // 撤回起点
                pieces[toRow][toCol] = targetPiece;    // 撤回终点，被吃的子要还回去
                return false;
            }
            if (!redToMove && blackthreated) {
                pieces[fromRow][fromCol] = piece;      // 撤回起点
                pieces[toRow][toCol] = targetPiece;    // 撤回终点，被吃的子要还回去
                return false;
            }
        }
        // 先把上一步挪到「上上一步」，这样能连续悔两次
        prevfromrow = lastfromrow;
        prevfromcol = lastfromcol;
        prevtorow = lasttorow;
        prevtocol = lasttocol;
        preveaten = lasteaten;
        prevred = lastred;
        hasprev = haslast;

        // 再记下这一步，供悔棋用
        haslast = true;
        lastfromrow = fromRow;
        lastfromcol = fromCol;
        lasttorow = toRow;
        lasttocol = toCol;
        lasteaten = targetPiece;
        lastred = piece.isRed();

        redToMove = !redToMove;
        //插入开始：记录阵亡和回合数
        if (targetPiece != null) {
            if (targetPiece.isRed()) {
                redCaptured.add(targetPiece);
            } else {
                blackCaptured.add(targetPiece);
            }
        }
        if (redToMove) {
            roundCount++;
        }
        //如果目标是某一个将或者帅，那么游戏会结束，并打印结果
        //这一步理论上走不到，但我不清楚删掉他会不会有什么奇妙的后果，留着吧
        if (targetPiece instanceof GeneralPiece) {
            pieces[fromRow][fromCol] = null;
            pieces[toRow][toCol] = piece;
            if (!redToMove) {
                redwin = true;
                gameover = true;
                return true;
            } else {
                redwin = false;

                gameover = true;
                return true;
            }

        }
        //红方胜利结局
        if (blackkilled()) {
            pieces[fromRow][fromCol] = null;
            pieces[toRow][toCol] = piece;
            gameover = true;
            redwin = true;
        }
        //黑方胜利结局
        if (redkilled()) {
            pieces[fromRow][fromCol] = null;
            pieces[toRow][toCol] = piece;
            redwin = false;
            gameover = true;

        }
        if (threat()) {
            if (redthreated) {
            }
            if (blackthreated) {
            }

        }
        // TODO: 仅在成功移动后切换回合，并判断将军、胜负等状态
        return true;
    }

    // 悔棋：把最后一步退回去（只够悔一步）
    public boolean undo() {
        if (!haslast) {
            return false;
        }

        pieces[lastfromrow][lastfromcol] = pieces[lasttorow][lasttocol];
        pieces[lasttorow][lasttocol] = lasteaten;

        if (lasteaten != null) {
            if (lasteaten.isRed()) {
                redCaptured.remove(lasteaten);
            } else {
                blackCaptured.remove(lasteaten);
            }
        }

        redToMove = lastred;
        if (!lastred) {
            roundCount--;
        }
        gameover = false;
        redwin = false;
        redkilled = false;
        blackkilled = false;

        // 把「上上一步」提上来，这样还能再悔一次
        lastfromrow = prevfromrow;
        lastfromcol = prevfromcol;
        lasttorow = prevtorow;
        lasttocol = prevtocol;
        lasteaten = preveaten;
        lastred = prevred;
        haslast = hasprev;
        hasprev = false;

        return true;
    }

    // 重新开始
    public void peace() {
        resettick++;
        // 1. 清空棋盘
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                pieces[row][col] = null;
            }
        }

        // 2. 把初始棋子摆回去
        initializePieces();

        // 3. 回合数归 1
        roundCount = 1;

        // 4. 吃子名单清空
        redCaptured.clear();
        blackCaptured.clear();

        // 5. 其他状态归零
        gameover = false;
        redwin = false;
        redToMove = true;
        redthreated = false;
        blackthreated = false;
        haslast = false;
        hasprev = false;
    }

    // 1. 存档方法
    public void saveGame(String filename) {
        // 1. 用一个 StringBuilder 把所有数据拼成一大段长文字
        StringBuilder sb = new StringBuilder();//
        // 先把当前该谁走拼进去
        sb.append("TURN,").append(redToMove).append("\n");
        sb.append("ROUND,").append(roundCount).append("\n");

        // 遍历整个棋盘，把每一个棋子的位置、颜色、名字拼进去
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                Piece p = pieces[row][col];//获得位置
                if (p != null) {//只保存有棋子的格子
                    sb.append(row).append(",").append(col).append(",").append(p.isRed()).append(",").append(p.getName()).append("\n");
                }
            }
        }

        // 2. 调用刚才写的工具方法，给这一大段文字算一个指纹
        String hash = calculateHash(sb.toString());//传给calculateHash,算出哈希摘要，并保存到hash中，检测存档文件是否被修改

        // 3. 开始写入文件
        try (java.io.PrintWriter writer = new java.io.PrintWriter(filename)) {//创建PrintWriter对象，并传入文件名
            //try-with-resources语句，自动关闭流，不用手动close()
            // 第一行：写上 HASH, 加上算出来的指纹（这是防盗门）
            writer.println("HASH," + hash);
            // 第二行及以后：写入原本的棋局数据
            writer.print(sb.toString());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // 2. 读档方法
    public void loadGame(String filename) {
        java.io.File file = new java.io.File(filename);
        if (!file.exists()) return; // 文件不存在直接退出

        try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(file))) {//创建BufferedReader对象，并传入文件名
            // 第一步：校验防盗门（读取第一行的指纹）
            String firstLine = reader.readLine();//读取第一行
            // 如果第一行是空的，或者不是以 HASH, 开头，说明存档被改了
            if (firstLine == null || !firstLine.startsWith("HASH,")) {
                javax.swing.JOptionPane.showMessageDialog(null, "存档格式错误或已损坏！", "非法存档", javax.swing.JOptionPane.ERROR_MESSAGE);
                return;
            }
            // 把保存的指纹提取出来
            String savedHash = firstLine.substring(5);//从第五个字符开始截取到末尾

            // 第二步：读取剩下的棋局数据，并重新拼起来
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {//读取一行，如果不为空，就拼一行
                sb.append(line).append("\n");//把读取的行拼到sb中，并换行
            }

            // 第三步：重新算指纹，并比对
            // 用刚刚读出来的数据，再算一次指纹
            String currentHash = calculateHash(sb.toString());//重新计算指纹
            // 如果算出来的和文件里存的不一样，说明存档被改
            if (!savedHash.equals(currentHash)) {
                javax.swing.JOptionPane.showMessageDialog(null, "警告：该存档已被恶意修改，无法读取！", "非法存档", javax.swing.JOptionPane.ERROR_MESSAGE);//null指居中
                return; // 直接强制中断，不加载后面的内容
            }

            // 第四步：指纹验证通过，正式恢复棋盘
            // 1. 先清空当前棋盘和阵亡名单
            for (int r = 0; r < ROWS; r++) {
                for (int c = 0; c < COLS; c++) {
                    pieces[r][c] = null;
                }
            }

            if (redCaptured != null) redCaptured.clear();//清空红方
            if (blackCaptured != null) blackCaptured.clear();//清空黑方
            // 2. 把拼好的长文字，按行（\n）切分开
            String[] lines = sb.toString().split("\n");//按换行符切分，把棋盘信息保存到lines数组中
            // 遍历每一行，解析数据
            for (String l : lines) {
                if (l.startsWith("TURN,")) {//判断这行是否有回合标记
                    // 如果是回合信息，就恢复该谁走
                    redToMove = Boolean.parseBoolean(l.split(",")[1]);//把回合信息转换成布尔值
                } else if (l.startsWith("ROUND,")) {//判断这行是否有回合数标记
                    roundCount = Integer.parseInt(l.split(",")[1]);//把回合数信息转换成整数
                } else {
                    // 如果是棋子信息，就按逗号切开
                    String[] parts = l.split(",");
                    if (parts.length == 4) {
                        int r = Integer.parseInt(parts[0]);//把行信息转换成整数
                        int c = Integer.parseInt(parts[1]);//把列信息转换成整数
                        boolean isRed = Boolean.parseBoolean(parts[2]);//把颜色信息转换成布尔值
                        String name = parts[3];//棋子名称

                        // 根据名字生成新的棋子对象，放回棋盘
                        Piece newPiece = createPieceByName(name, isRed);//生成新的棋子对象
                        if (newPiece != null) {
                            pieces[r][c] = newPiece;
                        }
                    }
                }
            }

            // 存档文件不单独保存阵亡名单，按读档后的棋盘重新推导
            rebuildCapturedLists();//调用方法重新计算阵亡棋子

            // 清理上一局残留状态，避免读档后还停留在将军/结束界面
            gameover = false;//结束
            redwin = false;//红方胜利
            redkilled = false;//将军
            blackkilled = false;//将军
            threat();//重新计算将军
            haslast = false;//悔棋
            hasprev = false;//悔棋
            resettick++;//重置计时器，避免读档后仍停留在计时界面
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // 根据当前棋盘，重新计算双方阵亡棋子
    private void rebuildCapturedLists() {
        String[] redInitial = {"帥", "俥", "馬", "炮", "相", "仕", "兵"};//红方开局棋子
        int[] redCount = {1, 2, 2, 2, 2, 2, 5};//红方开局棋子数量
        String[] blackInitial = {"將", "車", "馬", "砲", "象", "士", "卒"};
        int[] blackCount = {1, 2, 2, 2, 2, 2, 5};

        String[] redKey = new String[redInitial.length];//红方开局棋子内部标准标识名
        String[] blackKey = new String[blackInitial.length];//黑方开局棋子内部标准标识名
        for (int i = 0; i < redInitial.length; i++) {//遍历红方阵亡棋子
            redKey[i] = createPieceByName(redInitial[i], true).getName();//根据名字颜色生成新的棋子对象
        }
        for (int i = 0; i < blackInitial.length; i++) {//遍历黑方阵亡棋子
            blackKey[i] = createPieceByName(blackInitial[i], false).getName();//根据名字颜色生成新的棋子对象
        }

        for (int r = 0; r < ROWS; r++) {//遍历棋盘
            for (int c = 0; c < COLS; c++) {
                Piece p = pieces[r][c];
                if (p == null) {//如果棋子为空，跳过
                    continue;
                }

                Piece canonical = createPieceByName(p.getName(), p.isRed());//根据名字颜色生成新的棋子对象
                if (canonical == null) {//如果生成新的棋子对象为空，说明是无效的棋子，跳过
                    continue;
                }
                String key = canonical.getName();//拿到新的棋子对象的名字

                String[] keys = p.isRed() ? redKey : blackKey;//取红黑key
                int[] counts = p.isRed() ? redCount : blackCount;//取红黑count
                for (int i = 0; i < keys.length; i++) {
                    if (keys[i].equals(key)) {//如果key相同，说明是同一种棋子
                        if (counts[i] > 0) counts[i]--;//如果count大于0，就减1
                        break;
                    }
                }
            }
        }
        //清空旧的阵亡棋子
        redCaptured.clear();
        blackCaptured.clear();
        //加入新的阵亡棋子，根据key和count生成新的棋子对象
        for (int i = 0; i < redKey.length; i++) {
            for (int k = 0; k < redCount[i]; k++) {
                redCaptured.add(createPieceByName(redKey[i], true));
            }
        }
        for (int i = 0; i < blackKey.length; i++) {
            for (int k = 0; k < blackCount[i]; k++) {
                blackCaptured.add(createPieceByName(blackKey[i], false));
            }
        }
    }

    // 3. 辅助方法：根据名字翻译成棋子对象
    private Piece createPieceByName(String name, boolean isRed) {
        if (name.equals("俥") || name.equals("車")) return new JuPiece(isRed);
        if (name.equals("馬") || name.equals("傌")) return new MaPiece(isRed);
        if (name.equals("相") || name.equals("象")) return new XiangPiece(isRed);
        if (name.equals("仕") || name.equals("士")) return new AdvisorPiece(isRed);
        if (name.equals("帅") || name.equals("将") || name.equals("帥") || name.equals("將")) return new GeneralPiece(isRed);
        if (name.equals("炮") || name.equals("砲")) return new PaoPiece(isRed);
        if (name.equals("兵") || name.equals("卒")) return new BingPiece(isRed);
        return null;//如果不是合法的棋子名称，返回null
    }

    // 辅助方法：计算字符串的 MD5 指纹（用于防篡改）
    private String calculateHash(String data) {
        try {
            // 1. 获取 MD5 算法实例（一种将任意文字变成固定长度乱码的算法）
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("MD5");//MessageDigest是java.security包中的类，用于生成消息摘要，这里使用MD5算法，单向的
            // 2. 把文字转换成字节数组并计算指纹
            byte[] array = md.digest(data.getBytes());//data.getBytes()是把存档字符转换成字节数组，.digest()是执行MD5运算，返回长度固定为16个字节的字节数组，二进制
            // 3. 把字节数组转换成人类能看懂的 16 进制字符串（比如 "a1b2c3d4..."）
            StringBuilder sb = new StringBuilder();
            for (byte item : array) {
                // & 0xFF 是为了防止负数补码问题，确保转出来的是标准的16进制，|0x100是为了确保至少3位十六进制，不会变成1位
                sb.append(Integer.toHexString((item & 0xFF) | 0x100).substring(1, 3));//toHexString是把整数转换成16进制字符串，substring是截取字符串，这里截取第2位和第3位，因为前面可能有0，所以要去掉
            }
            return sb.toString(); // 返回算出来的指纹
        } catch (Exception e) {
            return ""; // 如果发生异常，返回空
        }
    }

    // 供 AI 模拟试走使用的接口
    public Piece[][] getPiecesForAI() {
        return pieces;
    }//遍历棋子

    public boolean isGameOverForAI() {
        return gameover;
    }//游戏结束
}
