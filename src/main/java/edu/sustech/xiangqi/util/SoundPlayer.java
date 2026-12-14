package edu.sustech.xiangqi.util;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import java.io.File;

/**
 * 背景音乐播放器。
 * 全局只有一个，切换界面时自动停掉上一首、换成新的。
 */
public class SoundPlayer {

    // 唯一的实例
    private static final SoundPlayer INSTANCE = new SoundPlayer();

    // 当前正在响的那一段音频
    private Clip clip;

    private SoundPlayer() {
    }

    public static SoundPlayer get() {
        return INSTANCE;
    }

    /**
     * 循环播放一个 wav 文件。
     * 会先把上一首停掉，再放这首。
     *
     * @param path 文件路径，比如 "music/login.wav"
     */
    public void playloop(String path) {
        stop();

        try {
            AudioInputStream stream = AudioSystem.getAudioInputStream(new File(path));
            clip = AudioSystem.getClip();
            clip.open(stream);
            // LOOP_CONTINUOUSLY 就是一直循环，直到有人喊停
            clip.loop(Clip.LOOP_CONTINUOUSLY);
        } catch (Exception e) {
            System.out.println("音乐没加载出来：" + path);
        }
    }

    /**
     * 停止当前音乐。
     */

    /**
     * 播一次音效：不循环，也不会把背景音乐停掉。
     * 每次单独开一个 Clip，播完自动关闭释放。
     */
    public void playonce(String path) {
        try {
            AudioInputStream stream = AudioSystem.getAudioInputStream(new File(path));
            final Clip sfx = AudioSystem.getClip();
            sfx.open(stream);
            sfx.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    sfx.close();
                }
            });
            sfx.start();
        } catch (Exception e) {
            System.out.println("音效没播出来：" + path);
        }
    }

    public void stop() {
        if (clip != null) {
            clip.stop();
            clip.close();
            clip = null;
        }
    }
}
