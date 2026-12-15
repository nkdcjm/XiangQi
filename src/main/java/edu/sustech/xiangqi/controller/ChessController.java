package edu.sustech.xiangqi.controller;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.util.SoundPlayer;
import edu.sustech.xiangqi.model.Piece;
import edu.sustech.xiangqi.view.BoardPanel;
import edu.sustech.xiangqi.view.ChessFrame;
import edu.sustech.xiangqi.controller.ChessAI;

import javax.swing.*;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashSet;
import java.util.Set;

// 处理点击和选中状态
public class ChessController extends MouseAdapter {
    private final Board board;
    private final BoardPanel boardPanel;
    private boolean isAIMode;

    // 默认 -1 没有选中任何棋子
    private int selectedRow = -1;
    private int selectedCol = -1;
    private int lastresettick = 0;

    public ChessController(Board board, BoardPanel boardPanel,boolean isAIMode) {
        this.board = board;
        this.boardPanel = boardPanel;
        this.isAIMode=isAIMode;
    }

    @Override
    public void mouseClicked(MouseEvent event) {
        if (!SwingUtilities.isLeftMouseButton(event)) {
            return;
        }

        // 有人点过重开了：把旧的选中和落点清掉
        if (lastresettick != Board.resettick) {
            lastresettick = Board.resettick;
            clearSelection();
        }

        Point position = boardPanel.getIntersectionAt(event.getX(), event.getY());
        if (position != null) {
            handleClick(position.y, position.x);
        }
    }

    private void handleClick(int row, int col) {
        if (board.gameover) {
            return;
        }
        if (row == selectedRow && col == selectedCol) {
            clearSelection();
            return;
        }

        Piece clickedPiece = board.getPieceAt(row, col);
        if (selectedRow == -1) {
            if (clickedPiece != null && clickedPiece.isRed() == board.isRedToMove()) {
                select(row, col);
            }
            return;
        }

        // 点击另一枚己方棋子时切换选择
        Piece selectedPiece = board.getPieceAt(selectedRow, selectedCol);
        if (clickedPiece != null && selectedPiece != null
                && clickedPiece.isRed() == selectedPiece.isRed()) {
            select(row, col);
            return;
        }

        // 移动失败时保留选择，用户可以继续选择其他落点
        if (board.tryMove(selectedRow, selectedCol, row, col)) {
            clearSelection();

            // 重新算一遍将军标记：tryMove 里试走用的 threat() 会覆盖它
            board.threat();

            if (Board.gameover) {
                // 有人被绝杀（或将被吃）：出胜利界面
                boardPanel.showwin(Board.redwin);
                SoundPlayer.get().stop();   // 游戏结束了，先把背景音乐停掉
                if (Board.redwin) {
                    SoundPlayer.get().playonce("music/sfx_red_win.wav");
                } else {
                    SoundPlayer.get().playonce("music/sfx_black_win.wav");
                }
            } else if (Board.blackthreated && !board.blackkilled) {
                boardPanel.showjiangjun(true);    // 黑方被将 -> 红字
                SoundPlayer.get().playonce("music/sfx_red_check.wav");   // 将你一军
            } else if (Board.redthreated && !board.redkilled) {
                boardPanel.showjiangjun(false);   // 红方被将 -> 黑字
                SoundPlayer.get().playonce("music/sfx_black_check.wav"); // 小心点儿
            }
        }

        //通知界面更新
        ChessFrame frame = (ChessFrame) SwingUtilities.getWindowAncestor(boardPanel);
        if (frame != null) {
            frame.updateGameInfo();
        }

        // 红方走完，触发 AI 走棋
        if (isAIMode && !board.isRedToMove() && !board.gameover) {
            javax.swing.Timer timer = new javax.swing.Timer(600, ev -> makeAIMove());
            timer.setRepeats(false);
            timer.start();
        }
    }

    private void select(int row, int col) {
        selectedRow = row;
        selectedCol = col;
        boardPanel.showSelection(row, col);
        boardPanel.showmoves(board.legalMoves(row, col));
    }

    private void clearSelection() {
        selectedRow = -1;
        selectedCol = -1;
        boardPanel.showSelection(-1, -1);
        boardPanel.showmoves(null);
    }

    // 高级 AI 走棋逻辑 (接入 ChessAI 类)
    private void makeAIMove() {
        if (Board.gameover) {
            return;//超时/绝杀/认输后不再走棋
        }

        ChessAI ai = new ChessAI();
        Set<String> triedMoves = new HashSet<>();//集合，记录AI试过的走法，避免重复选同一个走法
        boolean moved = false;//记录AI是否走出一步棋

        while (!moved) {//没有走出合法的一步棋
            int[] bestMove = ai.findBestMove(board, triedMoves);//寻找走法，调用findBestMove

            // 所有候选都走不了，才判定为红方胜利
            if (bestMove == null) {//没有能走的走法
                board.gameover = true;//游戏结束
                JOptionPane.showMessageDialog(null, "红方绝杀！游戏结束！", "胜利", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            //AI走棋
            int fromRow = bestMove[0], fromCol = bestMove[1];//起点
            int toRow = bestMove[2], toCol = bestMove[3];//终点

            // 依然调用tryMove，绝杀逻辑和阵亡记录全都生效
            if (board.tryMove(fromRow, fromCol, toRow, toCol)) {//AI走棋是否合法
                // AI 走完后：玩家（红方）被将军显示黑字图；被绝杀显示黑方胜利图
                if (Board.gameover) {//游戏结束
                    boardPanel.showwin(Board.redwin);
                    SoundPlayer.get().stop();   // 游戏结束了，先把背景音乐停掉
                    if (Board.redwin) {
                        SoundPlayer.get().playonce("music/sfx_red_win.wav");
                    } else {
                        SoundPlayer.get().playonce("music/sfx_black_win.wav");
                    }
                } else {
                    board.threat();
                    if (Board.redthreated && !board.redkilled) {//红方被将但没被将死
                        boardPanel.showjiangjun(false);//false没有被将死
                        SoundPlayer.get().playonce("music/sfx_black_check.wav"); // 小心点儿
                    }
                }

                boardPanel.repaint();//刷新界面
                ChessFrame frame = (ChessFrame) SwingUtilities.getWindowAncestor(boardPanel);//向上寻找主窗口，boardPanel是窗口的子组件，没有updateGameInfo方法
                //不用在ChessController里面提前保存一份这个frame窗口的引用
                if (frame != null) frame.updateGameInfo();//更新阵亡棋子信息
                moved = true;//走出一步棋
            } else {
                triedMoves.add(fromRow + "," + fromCol + "," + toRow + "," + toCol);//把这步走法加入集合，记录这步无效
            }
        }
    }
}
