package com.tawkit;

import com.tawkit.controller.AdminDialog;
import com.tawkit.model.ConfigManager;
import com.tawkit.model.CsvScheduleLoader;
import com.tawkit.model.I18n;
import com.tawkit.model.TimeCheckService;

import javax.imageio.ImageIO;
import javax.swing.JTabbedPane;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;

public class RenderAdminPreview {
    public static void main(String[] args) throws Exception {
        ConfigManager cm = new ConfigManager(new File("config/tawkit_config.properties"));
        cm.setAppLanguage(I18n.LANG_AR);
        I18n.setLanguage(I18n.LANG_AR);

        File csvFile = new File("resources/horaires", cm.getCityCsv());
        CsvScheduleLoader loader = new CsvScheduleLoader(csvFile);
        TimeCheckService tcs = new TimeCheckService(cm, loader);

        int w = 880;
        int h = 720;

        // 1. Rendu Tab 1 (Mosquée & Annonces au Maroc)
        AdminDialog dialog1 = new AdminDialog(null, cm, loader, tcs, null);
        dialog1.setSize(w, h);
        dialog1.setLocationRelativeTo(null);
        dialog1.doLayout();
        dialog1.validate();

        BufferedImage img1 = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g1 = img1.createGraphics();
        dialog1.paintAll(g1);
        g1.dispose();

        File out1 = new File("preview_admin_improved.png");
        ImageIO.write(img1, "png", out1);
        System.out.println("Tab 1 saved to " + out1.getAbsolutePath());
        dialog1.dispose();

        // 2. Rendu Tab 2 (Villes du Maroc & Horaires)
        AdminDialog dialog2 = new AdminDialog(null, cm, loader, tcs, null);
        dialog2.setSize(w, h);
        dialog2.setLocationRelativeTo(null);

        for (Component comp : dialog2.getContentPane().getComponents()) {
            if (comp instanceof JTabbedPane) {
                ((JTabbedPane) comp).setSelectedIndex(1);
                break;
            }
        }
        dialog2.doLayout();
        dialog2.validate();

        BufferedImage img2 = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img2.createGraphics();
        dialog2.paintAll(g2);
        g2.dispose();

        File out2 = new File("preview_admin_schedule_morocco.png");
        ImageIO.write(img2, "png", out2);
        System.out.println("Tab 2 saved to " + out2.getAbsolutePath());
        dialog2.dispose();

        System.exit(0);
    }
}
