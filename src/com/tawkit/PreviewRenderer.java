package com.tawkit;

import com.tawkit.model.ConfigManager;
import com.tawkit.model.CsvScheduleLoader;
import com.tawkit.model.DailyPrayerTimes;
import com.tawkit.model.TimeCheckService;
import com.tawkit.view.DashboardPanel;

import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;

public class PreviewRenderer {
    public static void main(String[] args) throws Exception {
        ConfigManager cm = new ConfigManager(new File("config/tawkit_config.properties"));
        CsvScheduleLoader loader = new CsvScheduleLoader(new File("resources/horaires/horaires_ville.csv"));
        TimeCheckService tcs = new TimeCheckService(cm, loader);

        int w = 1920;
        int h = 1080;

        JFrame frame = new JFrame();
        frame.setUndecorated(true);
        DashboardPanel panel = new DashboardPanel(cm, loader.getTodaySchedule(), tcs);
        frame.setContentPane(panel);
        frame.setSize(w, h);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        Thread.sleep(500);

        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        panel.paintAll(g2);
        g2.dispose();

        frame.dispose();

        File out = new File("preview_mosque_screen.png");
        ImageIO.write(img, "png", out);
        System.out.println("Preview saved to " + out.getAbsolutePath());
    }
}
