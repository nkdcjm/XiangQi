package edu.sustech.xiangqi.controller;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.Piece;
import edu.sustech.xiangqi.view.BoardPanel;
import edu.sustech.xiangqi.view.ChessFrame;

import javax.swing.SwingUtilities;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

// 处理点击和选中状态
public class ChessController extends MouseAdapter {
    private final Board board;
    private final BoardPanel boardPanel;
    private boolean isAIMode;

    // 默认 -1 没有选中任何棋子
    private int selectedRow = -1;
    private int selectedCol = -1;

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
            } else if (Board.blackthreated && !board.blackkilled) {
                boardPanel.showjiangjun(true);    // 黑方被将 -> 红字
            } else if (Board.redthreated && !board.redkilled) {
                boardPanel.showjiangjun(false);   // 红方被将 -> 黑字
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

    // AI 走棋逻辑
    private void makeAIMove() {
        java.util.List<Point> blackPieces = new java.util.ArrayList<>();
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 9; c++) {
                Piece p = board.getPieceAt(r, c);
                if (p != null && !p.isRed()) {
                    blackPieces.add(new Point(c, r)); // 注意这里 Point 是 (x=col, y=row)
                }
            }
        }

        // 1. 优先吃红棋
        for (Point from : blackPieces) {
            for (int toRow = 0; toRow < 10; toRow++) {
                for (int toCol = 0; toCol < 9; toCol++) {
                    Piece target = board.getPieceAt(toRow, toCol);
                    if (target != null && target.isRed()) {
                        if (board.tryMove(from.y, from.x, toRow, toCol)) {
                            finishAIMove();
                            return;
                        }
                    }
                }
            }
        }

        // 2. 如果吃不到子，就随便走一步空位
        for (Point from : blackPieces) {
            for (int toRow = 0; toRow < 10; toRow++) {
                for (int toCol = 0; toCol < 9; toCol++) {
                    if (board.tryMove(from.y, from.x, toRow, toCol)) {
                        finishAIMove();
                        return;
                    }
                }
            }
        }
    }

    private void finishAIMove() {
        boardPanel.repaint();
        ChessFrame frame = (ChessFrame) SwingUtilities.getWindowAncestor(boardPanel);
        if (frame != null) {
            frame.updateGameInfo();
        }
    }
}
