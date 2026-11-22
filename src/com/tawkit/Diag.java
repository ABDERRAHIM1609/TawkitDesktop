package com.tawkit;

import com.tawkit.model.ConfigManager;
import com.tawkit.model.CsvScheduleLoader;
import com.tawkit.model.TimeCheckService;
import com.tawkit.view.DashboardPanel;

import javax.swing.*;
import java.awt.*;
import java.io.File;

public class Diag {
    public static void main(String[] args) {
        ConfigManager cm = new ConfigManager(new File("config/tawkit_config.properties"));
        CsvScheduleLoader loader = new CsvScheduleLoader(new File("resources/horaires/horaires_ville.csv"));
        TimeCheckService tcs = new TimeCheckService(cm, loader);

        JFrame frame = new JFrame();
        DashboardPanel panel = new DashboardPanel(cm, loader.getTodaySchedule(), tcs);
        frame.setContentPane(panel);
        frame.setSize(1920, 1080);
        frame.pack();
        frame.setSize(1920, 1080);
        panel.validate();

        System.out.println("Panel bounds: " + panel.getBounds());
        System.out.println("Panel component count: " + panel.getComponentCount());
        for (Component c : panel.getComponents()) {
            System.out.println(" - Child: " + c.getClass().getSimpleName() + " bounds=" + c.getBounds() + " visible=" + c.isVisible());
            if (c instanceof Container) {
                for (Component sub : ((Container) c).getComponents()) {
                    System.out.println("    -- Sub: " + sub.getClass().getSimpleName() + " bounds=" + sub.getBounds() + " visible=" + sub.isVisible());
                }
            }
        }
        frame.dispose();
    }
}
