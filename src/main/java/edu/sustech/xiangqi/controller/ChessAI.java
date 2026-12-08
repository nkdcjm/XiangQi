package edu.sustech.xiangqi.controller;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.Piece;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class ChessAI {

    //评估每个棋子的基础价值（分数越高，越重要）
    //注意：这里使用 contains 是为了兼容你的繁体字和简体字
    private int getPieceValue(String name) {
        if (name.contains("车") || name.contains("俥") || name.contains("車")) return 500;
        if (name.contains("马") || name.contains("傌") || name.contains("馬")) return 300;
        if (name.contains("炮") || name.contains("砲")) return 300;
        if (name.contains("相") || name.contains("象") || name.contains("士") || name.contains("仕")) return 100;
        if (name.contains("兵") || name.contains("卒")) return 50;
        if (name.contains("帅") || name.contains("将")) return 10000; // 老将无价，一旦被吃直接几万分
        return 0;
    }

    //AI 的核心思考方法：计算出当前局面下，黑方（AI）应该走哪一步
    public int[] findBestMove(Board board) {
        return findBestMove(board, null);
    }

    // 重载：可以排除已经试过但被规则拒绝的走法
    public int[] findBestMove(Board board, Set<String> excludedMoves) {
        int[] bestMove = null;
        int bestValue = Integer.MAX_VALUE; // 核心：黑方追求的是分数“越小越好”（因为红方分高，红方分低说明黑方优势大）

        // 第一步：扫描整个棋盘，把所有的黑棋坐标收集起来
        List<Point> blackPieces = new ArrayList<>();
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 9; c++) {
                Piece p = board.getPieceAt(r, c);
                // 如果是黑棋，就加入列表（注意 Point 的 x 是列 col，y 是行 row）
                if (p != null && !p.isRed()) blackPieces.add(new Point(c, r));
            }
        }

        // 第二步：遍历每一枚黑棋，尝试所有可能的走法
        for (Point from : blackPieces) {
            int fromRow = from.y, fromCol = from.x;
            Piece p = board.getPieceAt(fromRow, fromCol);

            for (int toRow = 0; toRow < 10; toRow++) {
                for (int toCol = 0; toCol < 9; toCol++) {
                    // 完整规则校验：包括解将、将帅照面，不只是棋子形状
                    if (isValidMove(board, p, fromRow, fromCol, toRow, toCol)) {
                        String moveKey = fromRow + "," + fromCol + "," + toRow + "," + toCol;
                        if (excludedMoves != null && excludedMoves.contains(moveKey)) {
                            continue;
                        }

                        Piece target = board.getPieceAt(toRow, toCol); // 记录被吃的子（如果有）

                        // 模拟试走：在代码里偷偷把棋子挪过去，看看会发生什么
                        board.getPiecesForAI()[fromRow][fromCol] = null;
                        board.getPiecesForAI()[toRow][toCol] = p;

                        // 推演 2 层：我走完这步后，假设红方会做出最凶狠的反击，评估最终的分数
                        int value = evaluateBoard(board, 2, Integer.MIN_VALUE, Integer.MAX_VALUE, true);

                        // 撤销试走：推演完了，得赶紧把棋盘恢复原样，不然游戏就乱套了
                        board.getPiecesForAI()[fromRow][fromCol] = p;
                        board.getPiecesForAI()[toRow][toCol] = target;

                        // 增加 0-5 的微小随机性，防止 AI 在几个一样好的走法里反复横跳（死循环）
                        value += (int)(Math.random() * 5);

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

    //Minimax 算法核心（带 Alpha-Beta 剪枝）
    //这是一个“左右互搏”的过程：黑方想让分数变小，红方想让分数变大。
    //depth 是还要往下推演几步，alpha 是红方已知的最差结果，beta 是黑方已知的最差结果。
    private int evaluateBoard(Board board, int depth, int alpha, int beta, boolean isRedTurn) {
        // 如果推到最底层了，或者游戏已经结束了，就返回当前棋盘的物质分数
        if (depth == 0 || board.isGameOverForAI()) return calculateMaterialValue(board);

        if (isRedTurn) {
            // 轮红方走，红方肯定选能让自己分数最高的走法
            int maxEval = Integer.MIN_VALUE;
            for (int[] move : getAllValidMoves(board, true)) {
                Piece p = board.getPieceAt(move[0], move[1]);
                Piece target = board.getPieceAt(move[2], move[3]);
                // 模拟红方走棋
                board.getPiecesForAI()[move[0]][move[1]] = null;
                board.getPiecesForAI()[move[2]][move[3]] = p;

                // 继续往下推演（轮到黑方）
                int eval = evaluateBoard(board, depth - 1, alpha, beta, false);

                // 撤销红方走棋
                board.getPiecesForAI()[move[0]][move[1]] = p;
                board.getPiecesForAI()[move[2]][move[3]] = target;

                maxEval = Math.max(maxEval, eval); // 红方取最大值
                alpha = Math.max(alpha, eval);     // 更新 Alpha
                if (beta <= alpha) break;          // 剪枝：如果黑方已经不可能选这条路了，就没必要接着算了，省时间
            }
            return maxEval;
        } else {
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
            return minEval;
        }
    }

    //计算当前棋盘所有棋子的价值总和。
    //规则：红方棋子加起来算正分，黑方棋子加起来算负分。
    //因此，总分越小（越负），说明黑方吃的红子越多，黑方优势越大。
    private int calculateMaterialValue(Board board) {
        int value = 0;
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 9; c++) {
                Piece p = board.getPieceAt(r, c);
                if (p != null) value += p.isRed() ? getPieceValue(p.getName()) : -getPieceValue(p.getName());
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
                if (p != null && p.isRed() == isRed) {
                    for (int tr = 0; tr < 10; tr++) {
                        for (int tc = 0; tc < 9; tc++) {
                            if (isValidMove(board, p, r, c, tr, tc)) moves.add(new int[]{r, c, tr, tc});
                        }
                    }
                }
            }
        }
        return moves;
    }

    //AI 专用走法校验：复用 Board 的完整规则，但不留下任何试走痕迹
    private boolean isValidMove(Board board, Piece p, int fr, int fc, int tr, int tc) {
        return board.isMoveLegalForColor(fr, fc, tr, tc, p.isRed());
    }
}