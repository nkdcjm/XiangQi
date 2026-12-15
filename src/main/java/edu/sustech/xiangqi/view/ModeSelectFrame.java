package edu.sustech.xiangqi.view;

import edu.sustech.xiangqi.LoginFrame;
import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.controller.ChessController;
import javax.swing.*;
import java.awt.*;

public class ModeSelectFrame extends JFrame {
    public ModeSelectFrame(Board board, String username) {
        setUndecorated(true);
        setSize(400, 300);
        setLocationRelativeTo(null);
        setLayout(null);
        getContentPane().setBackground(new Color(30, 30, 30));

        // 左上角返回按钮
        JButton backBtn = new JButton("← 返回");
        backBtn.setBounds(10, 5, 80, 25);
        backBtn.setContentAreaFilled(false);
        backBtn.setBorderPainted(false);
        backBtn.setForeground(new Color(200, 180, 120));
        backBtn.setFont(new Font("微软雅黑", Font.BOLD, 14));
        backBtn.setFocusPainted(false);
        backBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        backBtn.addActionListener(e -> {
            this.dispose();
            LoginFrame loginFrame = new LoginFrame();
            loginFrame.setVisible(true);
        });
        add(backBtn);

        JLabel title = new JLabel("选择对战模式", SwingConstants.CENTER);
        title.setForeground(new Color(255, 215, 0));
        title.setFont(new Font("楷体", Font.BOLD, 24));
        title.setBounds(0, 30, 400, 40);
        add(title);

        JButton aiBtn = new JButton("人机对战 (AI)");
        aiBtn.setBounds(100, 100, 200, 50);
        aiBtn.setBackground(new Color(40, 40, 40));
        aiBtn.setForeground(Color.WHITE);
        aiBtn.setFont(new Font("微软雅黑", Font.BOLD, 16));
        aiBtn.setFocusPainted(false);
        aiBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));//鼠标悬停变成小手
        aiBtn.addActionListener(e -> startGame(board, username, true));
        add(aiBtn);

        JButton pvpBtn = new JButton("双人对战 (本机)");
        pvpBtn.setBounds(100, 180, 200, 50);
        pvpBtn.setBackground(new Color(40, 40, 40));
        pvpBtn.setForeground(Color.WHITE);
        pvpBtn.setFont(new Font("微软雅黑", Font.BOLD, 16));
        pvpBtn.setFocusPainted(false);
        pvpBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));//鼠标悬停变成小手
        pvpBtn.addActionListener(e -> startGame(board, username, false));
        add(pvpBtn);
    }

    private void startGame(Board board, String username, boolean isAIMode) {
        this.dispose();//关闭当前窗口
        ChessFrame frame = new ChessFrame(board, false, username, isAIMode);//创建新窗口
        ChessController controller = new ChessController(board, frame.getBoardPanel(), isAIMode);//创建控制器
        frame.getBoardPanel().addMouseListener(controller);//添加鼠标监听器
        frame.setVisible(true);
    }
}