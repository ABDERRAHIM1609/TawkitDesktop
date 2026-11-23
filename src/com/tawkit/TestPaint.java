package com.tawkit;

import com.tawkit.model.ConfigManager;
import com.tawkit.model.CsvScheduleLoader;
import com.tawkit.model.TimeCheckService;
import com.tawkit.view.DashboardPanel;

import javax.imageio.ImageIO;
import javax.swing.JFrame;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;

public class TestPaint {
    public static void main(String[] args) throws Exception {
        ConfigManager cm = new ConfigManager(new File("config/tawkit_config.properties"));
        File csvFile = new File("resources/horaires", cm.getCityCsv());
        CsvScheduleLoader loader = new CsvScheduleLoader(csvFile);
        TimeCheckService tcs = new TimeCheckService(cm, loader);

        int w = 1920;
        int h = 1080;

        JFrame frame = new JFrame();
        frame.setUndecorated(true);
        DashboardPanel panel = new DashboardPanel(cm, loader.getTodaySchedule(), tcs);
        panel.highlightNextPrayer("dohr");
        frame.setContentPane(panel);
        frame.setSize(w, h);
        frame.setLocation(0, 0);
        frame.setVisible(true);

        Thread.sleep(600);

        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        panel.paint(g2);
        g2.dispose();

        frame.dispose();

        File out = new File("preview_paint.png");
        ImageIO.write(img, "png", out);
        System.out.println("Written preview_paint.png with Moroccan configuration!");
        System.exit(0);
    }
}
