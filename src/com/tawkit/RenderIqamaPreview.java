package com.tawkit;

import com.tawkit.view.BlackScreenPanel;

import javax.imageio.ImageIO;
import javax.swing.JFrame;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;

public class RenderIqamaPreview {
    public static void main(String[] args) throws Exception {
        int w = 1920;
        int h = 1080;

        JFrame frame = new JFrame();
        frame.setUndecorated(true);

        BlackScreenPanel panel = new BlackScreenPanel();
        panel.setPrayerName("Dohr");
        panel.setTotalIqamaSeconds(600); // 10 minutes
        panel.updateCountdown(522, true); // 08:42 restant, micro actif

        frame.setContentPane(panel);
        frame.setSize(w, h);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        Thread.sleep(600);

        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        panel.paintAll(g2);
        g2.dispose();

        frame.dispose();

        File out = new File("preview_iqama_countdown.png");
        ImageIO.write(img, "png", out);
        System.out.println("Preview saved to " + out.getAbsolutePath());
        System.exit(0);
    }
}
