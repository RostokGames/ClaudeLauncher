/*
 * ATLauncher - https://github.com/ATLauncher/ATLauncher
 * Copyright (C) 2013-2022 ATLauncher
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses/>.
 */
package com.atlauncher.gui.tabs;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.HierarchyEvent;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.LineBorder;

import com.atlauncher.App;
import com.atlauncher.constants.UIConstants;
import com.atlauncher.data.Instance;
import com.atlauncher.data.MicrosoftAccount;
import com.atlauncher.managers.AccountManager;
import com.atlauncher.managers.InstanceManager;

/**
 * The home dashboard: greeting, quick stats, continue playing and shortcuts.
 */
public class HomeTab extends JPanel implements Tab {
    private static final String OWNER_NAME = "Craig";

    private final JPanel content = new JPanel();

    public HomeTab() {
        super(new BorderLayout());

        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);

        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) {
                rebuild();
            }
        });

        rebuild();
    }

    @Override
    public String getTitle() {
        return "Home";
    }

    @Override
    public String getAnalyticsScreenViewName() {
        return "Home";
    }

    private static String greeting() {
        int hour = LocalTime.now().getHour();
        if (hour < 5) {
            return "Up late";
        } else if (hour < 12) {
            return "Good morning";
        } else if (hour < 18) {
            return "Good afternoon";
        }
        return "Good evening";
    }

    private static String ago(Instant when) {
        Duration d = Duration.between(when, Instant.now());
        long minutes = Math.max(0, d.toMinutes());
        if (minutes < 1) {
            return "just now";
        } else if (minutes < 60) {
            return minutes + " min ago";
        } else if (minutes < 60 * 24) {
            return (minutes / 60) + " h ago";
        } else if (minutes < 60 * 24 * 30) {
            return (minutes / (60 * 24)) + " d ago";
        }
        return (minutes / (60 * 24 * 30)) + " mo ago";
    }

    private static JLabel label(String text, float size, boolean bold) {
        JLabel l = new JLabel(text);
        Font f = l.getFont();
        l.setFont(f.deriveFont(bold ? Font.BOLD : Font.PLAIN, size));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private static JPanel card() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        Color border = UIManager.getColor("Component.borderColor");
        p.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(border != null ? border : Color.GRAY, 1, true),
            BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        return p;
    }

    private static void play(Instance instance) {
        if (!App.launcher.minecraftLaunched) {
            if (instance.launch()) {
                App.launcher.setMinecraftLaunched(true);
            }
        }
    }

    private void goToTab(int index) {
        JTabbedPane pane = (JTabbedPane) SwingUtilities.getAncestorOfClass(JTabbedPane.class, this);
        if (pane != null && index < pane.getTabCount()) {
            pane.setSelectedIndex(index);
        }
    }

    private JButton shortcut(String text, int tabIndex) {
        JButton b = new JButton(text);
        b.addActionListener(e -> goToTab(tabIndex));
        return b;
    }

    private void rebuild() {
        content.removeAll();

        MicrosoftAccount account = AccountManager.getSelectedAccount();
        List<Instance> instances = new ArrayList<>(InstanceManager.getInstances());
        List<Instance> played = instances.stream()
            .filter(i -> i.launcher != null && i.launcher.lastPlayed != null && i.launcher.lastPlayed.isAfter(Instant.EPOCH))
            .sorted(Comparator.comparing((Instance i) -> i.launcher.lastPlayed).reversed())
            .collect(Collectors.toList());
        long totalLaunches = instances.stream()
            .mapToLong(i -> i.launcher != null && i.launcher.numPlays != null ? i.launcher.numPlays : 0).sum();

        content.add(label(greeting() + ", " + OWNER_NAME, 30f, true));
        content.add(Box.createVerticalStrut(4));
        content.add(label(account != null ? "Signed in as " + account.minecraftUsername : "No account signed in yet", 14f, false));
        content.add(Box.createVerticalStrut(20));

        // stats row
        JPanel stats = new JPanel(new GridLayout(1, 3, 14, 0));
        stats.setAlignmentX(Component.LEFT_ALIGNMENT);
        stats.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
        stats.add(statCard(String.valueOf(instances.size()), "Instances"));
        stats.add(statCard(String.valueOf(totalLaunches), "Total launches"));
        stats.add(statCard(played.isEmpty() ? "-" : ago(played.get(0).launcher.lastPlayed), "Last played"));
        content.add(stats);
        content.add(Box.createVerticalStrut(22));

        // continue playing
        content.add(label("Continue playing", 18f, true));
        content.add(Box.createVerticalStrut(8));
        if (played.isEmpty()) {
            JPanel empty = card();
            empty.add(label(instances.isEmpty() ? "No instances yet. Browse packs to install your first one."
                : "Play an instance and it will show up here.", 14f, false));
            empty.setMaximumSize(new Dimension(Integer.MAX_VALUE, empty.getPreferredSize().height));
            content.add(empty);
        } else {
            for (Instance instance : played.stream().limit(5).collect(Collectors.toList())) {
                content.add(instanceRow(instance));
                content.add(Box.createVerticalStrut(8));
            }
        }
        content.add(Box.createVerticalStrut(16));

        // shortcuts
        content.add(label("Shortcuts", 18f, true));
        content.add(Box.createVerticalStrut(8));
        JPanel shortcuts = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        shortcuts.setAlignmentX(Component.LEFT_ALIGNMENT);
        shortcuts.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        JButton browse = shortcut("Browse packs", UIConstants.LAUNCHER_PACKS_TAB);
        JButton inst = shortcut("My instances", UIConstants.LAUNCHER_INSTANCES_TAB);
        JButton accounts = shortcut("Accounts", UIConstants.LAUNCHER_ACCOUNTS_TAB);
        JButton settings = shortcut("Settings", UIConstants.LAUNCHER_SETTINGS_TAB);
        for (JButton b : new JButton[] { browse, inst, accounts, settings }) {
            shortcuts.add(b);
            shortcuts.add(Box.createHorizontalStrut(10));
        }
        content.add(shortcuts);
        content.add(Box.createVerticalGlue());

        content.revalidate();
        content.repaint();
    }

    private JPanel statCard(String value, String caption) {
        JPanel p = card();
        p.add(label(value, 26f, true));
        p.add(Box.createVerticalStrut(2));
        p.add(label(caption, 13f, false));
        return p;
    }

    private JPanel instanceRow(Instance instance) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        Color border = UIManager.getColor("Component.borderColor");
        row.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(border != null ? border : Color.GRAY, 1, true),
            BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel text = new JPanel();
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.setOpaque(false);
        text.add(label(instance.launcher.name, 16f, true));
        long plays = instance.launcher.numPlays != null ? instance.launcher.numPlays : 0;
        text.add(label("Minecraft " + instance.id + "  |  played " + ago(instance.launcher.lastPlayed) + "  |  " + plays
            + (plays == 1 ? " launch" : " launches"), 12f, false));
        row.add(text, BorderLayout.CENTER);

        JButton playButton = new JButton("Play");
        playButton.addActionListener(e -> play(instance));
        row.add(playButton, BorderLayout.EAST);

        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }
}
