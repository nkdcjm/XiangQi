package edu.sustech.xiangqi.controller;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.Piece;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class ChessAI {

    //评估每个棋子的基础价值（分数越高，越重要）
    //使用 contains 是为了兼容你的繁体字和简体字，比equals限制更宽泛
    private int getPieceValue(String name) {
        if (name.contains("俥") || name.contains("車")) return 500;
        if (name.contains("傌") || name.contains("馬")) return 300;
        if (name.contains("炮") || name.contains("砲")) return 300;
        if (name.contains("相") || name.contains("象") || name.contains("士") || name.contains("仕")) return 100;
        if (name.contains("兵") || name.contains("卒")) return 50;
        if (name.contains("帅") || name.contains("将")) return 10000; //价值极大
        return 0;//匹配不到棋子名称，价值为0
    }

    //计算出当前局面下，黑方（AI）应该走哪一步
    public int[] findBestMove(Board board) {
        return findBestMove(board, null);//正常对局，不需要排除走法
    }

    // 重载：可以排除已经试过但被规则拒绝的走法，特殊情况下使用
    public int[] findBestMove(Board board, Set<String> excludedMoves) {
        int[] bestMove = null;//保存目前找到最好的那一步走法，初始为空
        int bestValue = Integer.MAX_VALUE; // 核心：黑方追求的是分数“越小越好”（因为红方分高，红方分低说明黑方优势大）
        //记录当前最优评估分，Integer.MAX_VALUE:int能存的最大整数，初始为最大值
        //总分=红棋价值和-黑棋价值和

        // 第一步：扫描整个棋盘，把所有的黑棋坐标收集起来
        List<Point> blackPieces = new ArrayList<>();//存放所有黑棋的坐标点
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 9; c++) {
                Piece p = board.getPieceAt(r, c);
                // 如果是黑棋，就加入列表（Point 的 x 是列 col，y 是行 row）
                if (p != null && !p.isRed()) blackPieces.add(new Point(c, r));
            }
        }

        // 第二步：遍历每一枚黑棋，尝试所有可能的走法
        for (Point from : blackPieces) {//依次取出黑棋的坐标from
            int fromRow = from.y, fromCol = from.x;//还原起点行
            Piece p = board.getPieceAt(fromRow, fromCol);

            //可尝试移动的目标位置
            for (int toRow = 0; toRow < 10; toRow++) {
                for (int toCol = 0; toCol < 9; toCol++) {
                    // 完整规则校验：包括解将、将帅照面，不只是棋子形状
                    if (isValidMove(board, p, fromRow, fromCol, toRow, toCol)) {
                        String moveKey = fromRow + "," + fromCol + "," + toRow + "," + toCol;
                        //放入excludedMoves里跳过
                        if (excludedMoves != null && excludedMoves.contains(moveKey)) {
                            continue;
                        }

                        Piece target = board.getPieceAt(toRow, toCol); // 记录被吃的子（如果有）

                        // 模拟试走：在代码里把棋子挪过去
                        //getPiecesForAI():可改动真实棋盘每个坐标上存的棋子或者null。不拷贝棋盘，省内存，速度快
                        board.getPiecesForAI()[fromRow][fromCol] = null;
                        board.getPiecesForAI()[toRow][toCol] = p;

                        // 推演 2 层：AI走一步，红方走一步，评估最终的分数
                        int value = evaluateBoard(board, 2, Integer.MIN_VALUE, Integer.MAX_VALUE, true);

                        // 撤销试走：推演完把棋盘恢复原样
                        board.getPiecesForAI()[fromRow][fromCol] = p;
                        board.getPiecesForAI()[toRow][toCol] = target;

                        // 增加 0-5 的微小随机性，防止 AI 在几个一样好的走法里反复横跳（死循环）
                        value += (int)(Math.random() * 5);//Math.random()返回double，0到1。int向下去掉小数部分

                        // 如果这个走法推演出的分数，比之前找的都要“小”（对黑方越有利）
                        if (value < bestValue) {
                            bestValue = value;
                            bestMove = new int[]{fromRow, fromCol, toRow, toCol}; // 记下这个最佳走法
                        }
                    }
                }
            }
        }
        return bestMove; // 返回最终选出的最佳走法
    }

    //Minimax 算法核心（带 Alpha-Beta 剪枝）：提前砍掉不会被选的分支，减少AI需要计算的走法数量
    //depth 是剩余推演层数，alpha 是红方已知的最差结果，beta 是黑方已知的最差结果，alpha初始负无穷，beta初始正无穷
    private int evaluateBoard(Board board, int depth, int alpha, int beta, boolean isRedTurn) {
        // 如果推到最底层了，或者游戏已经结束了，就返回当前棋盘的物质分数
        if (depth == 0 || board.isGameOverForAI()) return calculateMaterialValue(board);//推到设定层数，或者游戏结束，返回当前棋盘的物质分数

        if (isRedTurn) {//红方回合
            // 轮红方走，红方肯定选能让自己分数最高的走法
            int maxEval = Integer.MIN_VALUE;//红方初始值取最小整数
            for (int[] move : getAllValidMoves(board, true)) {//获取红方所有合法的走法
                Piece p = board.getPieceAt(move[0], move[1]);//起点
                Piece target = board.getPieceAt(move[2], move[3]);//目标位置
                // 模拟红方走棋
                board.getPiecesForAI()[move[0]][move[1]] = null;//起点置空
                board.getPiecesForAI()[move[2]][move[3]] = p;

                // 继续往下推演（轮到黑方）
                int eval = evaluateBoard(board, depth - 1, alpha, beta, false);//递归调用，depth-1，alpha，beta不变，isRedTurn改为false，即轮到黑方走

                // 撤销红方走棋
                board.getPiecesForAI()[move[0]][move[1]] = p;
                board.getPiecesForAI()[move[2]][move[3]] = target;

                maxEval = Math.max(maxEval, eval); // 红方取最大值
                alpha = Math.max(alpha, eval);     // 更新 Alpha
                if (beta <= alpha) break;          // 剪枝：如果黑方已经不可能选这条路了，就没必要接着算了，省时间
            }
            return maxEval;//返回红方最大值
        } else {//黑方回合
            // 轮黑方（AI自己）走，AI肯定选能让分数最低的走法
            int minEval = Integer.MAX_VALUE;
            for (int[] move : getAllValidMoves(board, false)) {
                Piece p = board.getPieceAt(move[0], move[1]);
                Piece target = board.getPieceAt(move[2], move[3]);
                // 模拟黑方走棋
                board.getPiecesForAI()[move[0]][move[1]] = null;
                board.getPiecesForAI()[move[2]][move[3]] = p;

                // 继续往下推演（轮到红方）
                int eval = evaluateBoard(board, depth - 1, alpha, beta, true);

                // 撤销黑方走棋
                board.getPiecesForAI()[move[0]][move[1]] = p;
                board.getPiecesForAI()[move[2]][move[3]] = target;

                minEval = Math.min(minEval, eval); // 黑方取最小值
                beta = Math.min(beta, eval);       // 更新 Beta
                if (beta <= alpha) break;          // 剪枝：同理，省时间
            }
            return minEval;//返回黑方最小值
        }
    }

    //计算当前棋盘所有棋子的价值总和。
    //总分越小（越负），说明黑方吃的红子越多，黑方优势越大。
    private int calculateMaterialValue(Board board) {
        int value = 0;
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 9; c++) {
                Piece p = board.getPieceAt(r, c);
                if (p != null) value += p.isRed() ? getPieceValue(p.getName()) : -getPieceValue(p.getName());//红方棋子加起来算正分，黑方棋子加起来算负分
            }
        }
        return value;
    }

    //获取某一方所有合法的走法（用于上面的推演）
    private List<int[]> getAllValidMoves(Board board, boolean isRed) {
        List<int[]> moves = new ArrayList<>();
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 9; c++) {
                Piece p = board.getPieceAt(r, c);
                if (p != null && p.isRed() == isRed) {//有棋子
                    for (int tr = 0; tr < 10; tr++) {
                        for (int tc = 0; tc < 9; tc++) {
                            if (isValidMove(board, p, r, c, tr, tc)) moves.add(new int[]{r, c, tr, tc});//合规
                        }
                    }
                }
            }
        }
        return moves;//返回全部合法走法，去Minimax循环试走
    }

    //AI 专用走法校验：复用 Board 的完整规则，但不留下任何试走痕迹
    private boolean isValidMove(Board board, Piece p, int fr, int fc, int tr, int tc) {
        return board.isMoveLegalForColor(fr, fc, tr, tc, p.isRed());//p.isRed()是true，则红方走，false则黑方走
    }
}