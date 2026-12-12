package edu.sustech.xiangqi;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        // 调用登录窗口
        SwingUtilities.invokeLater(() -> {//界面的改动在EDT上
            LoginFrame loginFrame = new LoginFrame();//创建一个登录窗口
            loginFrame.setVisible(true);//显示登录窗口
        });
    }

}