package edu.sustech.xiangqi.model;

// 保存棋盘数据，并统一检查和执行移动

public class Board {
    // 记录当前是第几回合
    public int roundCount = 1;
    // 记录阵亡的棋子
    public java.util.List<Piece> redCaptured = new java.util.ArrayList<>();
    public java.util.List<Piece> blackCaptured = new java.util.ArrayList<>();

    // 上一步的记录（只够悔一步）
    private boolean haslast = false;
    private int lastfromrow, lastfromcol;
    private int lasttorow, lasttocol;
    private Piece lasteaten;          // 没吃子就是 null
    private boolean lastred;
    // 定义棋盘大小
    public static final int ROWS = 10;
    public static final int COLS = 9;
    //判断是否游戏结束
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
    public boolean threat(){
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
    public int waycount (int fromRow , int toRow, int fromCol, int toCol){
        int count = 0;
        int n = 0;
        if(fromRow == toRow){
            n = Math.abs(fromCol - toCol);
            for (int i = 0; i < n-1; i++) {
                if(toCol > fromCol) {
                    if (getPieceAt(fromRow, fromCol + i + 1) != null) {
                        count++;
                    }
                }
                if(toCol < fromCol) {
                    if (getPieceAt(fromRow, fromCol - i - 1) != null) {
                        count++;
                    }
                }

            }
        }
        if(fromCol == toCol){
            n = Math.abs(fromRow - toRow);
            for (int i = 0; i < n-1; i++) {
                if(toRow > fromRow) {
                    if (getPieceAt(fromRow + i + 1, fromCol) != null) {
                        count++;
                    }
                }
                if(toRow < fromRow) {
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
                if(find instanceof GeneralPiece){
                    findgeneral[row][col] = i;
                    findgeneral[row][col+1] = i1;
                    row++;
                }

            }
        }
        return findgeneral;
    }
    //检查红方有没有可以走动的棋子
    public boolean redcanmove(){
        for (int i = 0; i < ROWS; i++) {
            for (int i1 = 0; i1 < COLS; i1++) {
                if(pieces[i][i1] == null || !pieces[i][i1].isRed()){
                    continue;
                }
                Piece p = pieces[i][i1];
                for (int tr = 0; tr < ROWS; tr++) {
                    for (int tc = 0; tc < COLS; tc++) {
                        if (tr == i && tc == i1) {
                            continue;                     // 原地不算走
                        }
                        Piece target = pieces[tr][tc];
                        if (target != null && target.isRed()) {
                            continue;                     // 自己人挡着，不能吃
                        }
                        if(p.canMove(this,i,i1,tr,tc)){
                            //试走一步，看看走完自己还被子不被将
                            pieces[i][i1] = null;
                            pieces[tr][tc] = p;
                            threat();
                            boolean stillcheck = redthreated;
                            //撤回
                            pieces[i][i1] = p;
                            pieces[tr][tc] = target;
                            if(!stillcheck){
                                return true;
                            }
                        }
                    }
                }
            }
        }
        return false;
    }
    //检查黑方有没有能动的棋子
    public boolean blackcanmove(){
        for (int i = 0; i < ROWS; i++) {
            for (int i1 = 0; i1 < COLS; i1++) {
                if(pieces[i][i1] == null || pieces[i][i1].isRed()){
                    continue;
                }
                Piece p = pieces[i][i1];
                for (int tr = 0; tr < ROWS; tr++) {
                    for (int tc = 0; tc < COLS; tc++) {
                        if (tr == i && tc == i1) {
                            continue;                     // 原地不算走
                        }
                        Piece target = pieces[tr][tc];
                        if (target != null && !target.isRed()) {
                            continue;                     // 自己人挡着，不能吃
                        }
                        if(p.canMove(this,i,i1,tr,tc)){
                            //试走一步，看看走完自己还被子不被将
                            pieces[i][i1] = null;
                            pieces[tr][tc] = p;
                            threat();
                            boolean stillcheck = blackthreated;
                            //撤回
                            pieces[i][i1] = p;
                            pieces[tr][tc] = target;
                            if(!stillcheck){
                                return true;
                            }
                        }
                    }
                }
            }
        }
        return false;
    }
    //红方被绝杀
    public boolean redkilled(){
        if(redthreated && !redcanmove()){
            return this.redkilled = true;
        }
        return this.redkilled = false;
    }
    //黑方被绝杀
    public boolean blackkilled(){
        if(blackthreated && !blackcanmove()){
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
        return can;
    }

    public boolean tryMove(int fromRow, int fromCol, int toRow, int toCol) {
        redthreated = false;
        blackthreated = false;

        if(gameover){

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
        if(piece.isRed() != redToMove){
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
        if(findgeneral[0][1] == findgeneral[1][1] && findgeneral[0][1] != 0 && findgeneral[1][1] != 0
        && waycount(findgeneral[0][0],findgeneral[1][0],findgeneral[0][1],findgeneral[1][1]) == 0){
            generalface = true;
        }
        //如果是空的就就把走了的还回去
        if (generalface) {
            pieces[fromRow][fromCol] = piece;      // 撤回起点
            pieces[toRow][toCol] = targetPiece;    // 撤回终点，被吃的子要还回去
            return false;
        }
        //如果出现将军，判断谁被将了，如果是送将就不让走
        if(threat()){
        if(redToMove && redthreated){
            pieces[fromRow][fromCol] = piece;      // 撤回起点
            pieces[toRow][toCol] = targetPiece;    // 撤回终点，被吃的子要还回去
            return false;
        }
        if(!redToMove && blackthreated){
            pieces[fromRow][fromCol] = piece;      // 撤回起点
            pieces[toRow][toCol] = targetPiece;    // 撤回终点，被吃的子要还回去
            return false;
        }
        }
        // 记下这一步，供悔棋用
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
        if(redToMove){
            roundCount++;
        }
        //如果目标是某一个将或者帅，那么游戏会结束，并打印结果
        //这一步理论上走不到，但我不清楚删掉他会不会有什么奇妙的后果，留着吧
        if (targetPiece instanceof GeneralPiece){
            pieces[fromRow][fromCol] = null;
            pieces[toRow][toCol] = piece;
            if(!redToMove){
                redwin = true;
                gameover = true;
                return true;
            }
            else {
                redwin = false;

                gameover = true;return true;
            }

        }
        //红方胜利结局
        if(blackkilled()){
            pieces[fromRow][fromCol] = null;
            pieces[toRow][toCol] = piece;
            gameover = true;
            redwin = true;
        }
        //黑方胜利结局
        if(redkilled()){
            pieces[fromRow][fromCol] = null;
            pieces[toRow][toCol] = piece;
            redwin = false;
            gameover = true;

        }
        if(threat()){
            if(redthreated){
            }
            if(blackthreated){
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
        haslast = false;
        return true;
    }
    // 重新开始
    public void peace(){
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

    }

    // 1. 存档方法
    public boolean saveGame(String filename) {
        try (java.io.PrintWriter writer = new java.io.PrintWriter(
                new java.io.OutputStreamWriter(new java.io.FileOutputStream(filename), "UTF-8"))) {
            // 第一行存当前该谁走
            writer.println("TURN," + redToMove);

            // 遍历存所有的棋子
            for (int row = 0; row < ROWS; row++) {
                for (int col = 0; col < COLS; col++) {
                    Piece p = pieces[row][col];
                    if (p != null) {
                        writer.println(row + "," + col + "," + p.isRed() + "," + p.getName());
                    }
                }
            }
            System.out.println("游戏进度已保存！");
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // 2. 读档方法
    public boolean loadGame(String filename) {
        java.io.File file = new java.io.File(filename);
        if (!file.exists()) {
            System.out.println("找不到存档文件！");
            return false;
        }

        // 先把文件整个读进内存，解析成功了再动棋盘
        java.util.List<String> lines = new java.util.ArrayList<>();
        try (java.io.BufferedReader reader = new java.io.BufferedReader(
                new java.io.InputStreamReader(new java.io.FileInputStream(file), "UTF-8"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }

        Piece[][] loaded = new Piece[ROWS][COLS];
        boolean turn = redToMove;

        for (String line : lines) {
            String[] parts = line.split(",");
            if (parts.length == 2 && parts[0].equals("TURN")) {
                turn = Boolean.parseBoolean(parts[1]);
            } else if (parts.length == 4) {
                int row = Integer.parseInt(parts[0]);
                int col = Integer.parseInt(parts[1]);
                boolean isRed = Boolean.parseBoolean(parts[2]);
                if (!isInside(row, col)) {
                    continue;
                }
                loaded[row][col] = createPieceByName(parts[3], isRed);
            }
        }

        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                pieces[row][col] = loaded[row][col];
            }
        }
        redToMove = turn;
        gameover = false;
        redwin = false;
        System.out.println("读档成功！");
        return true;
    }

    // 3. 辅助方法：根据名字翻译成棋子对象（简繁都认）
    private Piece createPieceByName(String name, boolean isRed) {
        if (name.equals("俥") || name.equals("車") || name.equals("车")) return new JuPiece(isRed);
        if (name.equals("马") || name.equals("馬")) return new MaPiece(isRed);
        if (name.equals("相") || name.equals("象")) return new XiangPiece(isRed);
        if (name.equals("仕") || name.equals("士")) return new AdvisorPiece(isRed);
        if (name.equals("帅") || name.equals("将") || name.equals("帥") || name.equals("將")) return new GeneralPiece(isRed);
        if (name.equals("炮") || name.equals("砲")) return new PaoPiece(isRed);
        if (name.equals("兵") || name.equals("卒")) return new BingPiece(isRed);
        return null;
    }
}
