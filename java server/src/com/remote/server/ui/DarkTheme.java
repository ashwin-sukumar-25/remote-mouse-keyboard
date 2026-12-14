package com.remote.server.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class DarkTheme {
    public static final Color BG_DARK = new Color(0x0E, 0x0F, 0x17);
    public static final Color BG_PANEL = new Color(0x16, 0x18, 0x24);
    public static final Color BG_CARD = new Color(0x1C, 0x1F, 0x2E);
    public static final Color BG_INPUT = new Color(0x23, 0x27, 0x3A);
    public static final Color BORDER = new Color(0x2C, 0x31, 0x48);

    public static final Color ACCENT_PRIMARY = new Color(0x6C, 0x63, 0xFF);
    public static final Color ACCENT_HOVER = new Color(0x83, 0x7B, 0xFF);
    public static final Color ACCENT_CYAN = new Color(0x7D, 0xCF, 0xFF);

    public static final Color STATUS_GREEN = new Color(0x73, 0xDA, 0xCA);
    public static final Color STATUS_RED = new Color(0xF7, 0x76, 0x8E);
    public static final Color STATUS_AMBER = new Color(0xE0, 0xAF, 0x68);

    public static final Color TEXT_WHITE = new Color(0xEE, 0xF1, 0xF8);
    public static final Color TEXT_MUTED = new Color(0x8A, 0x90, 0xA5);

    public static final Font FONT_TITLE = new Font("SansSerif", Font.BOLD, 18);
    public static final Font FONT_SUBTITLE = new Font("SansSerif", Font.BOLD, 14);
    public static final Font FONT_BODY = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font FONT_BOLD = new Font("SansSerif", Font.BOLD, 13);
    public static final Font FONT_CODE = new Font("Monospaced", Font.PLAIN, 12);
    public static final Font FONT_SMALL = new Font("SansSerif", Font.PLAIN, 11);

    public static JPanel createCard(String title) {
        JPanel card = new JPanel(new BorderLayout(0, 10)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(BG_CARD);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2.setColor(BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(16, 16, 16, 16));

        if (title != null && !title.isEmpty()) {
            JLabel lbl = new JLabel(title);
            lbl.setFont(FONT_SUBTITLE);
            lbl.setForeground(TEXT_WHITE);
            card.add(lbl, BorderLayout.NORTH);
        }

        return card;
    }

    public static JButton createButton(String text, Color bg, Color fg) {
        JButton btn = new JButton(text) {
            private boolean hover = false;

            {
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        hover = true;
                        repaint();
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        hover = false;
                        repaint();
                    }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (!isEnabled()) {
                    g2.setColor(BG_INPUT);
                } else if (hover) {
                    g2.setColor(bg.brighter());
                } else {
                    g2.setColor(bg);
                }
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);

                g2.setColor(isEnabled() ? fg : TEXT_MUTED);
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(getText(), x, y);

                g2.dispose();
            }
        };

        btn.setFont(FONT_BOLD);
        btn.setForeground(fg);
        btn.setOpaque(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(btn.getPreferredSize().width + 24, 36));
        return btn;
    }

    public static JLabel createStatusBadge(boolean online) {
        JLabel badge = new JLabel(online ? "● ONLINE" : "○ STOPPED") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color color = online ? STATUS_GREEN : STATUS_RED;
                g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 35));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.setColor(color);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                super.paintComponent(g2);
                g2.dispose();
            }
        };
        badge.setFont(new Font("SansSerif", Font.BOLD, 11));
        badge.setForeground(online ? STATUS_GREEN : STATUS_RED);
        badge.setHorizontalAlignment(SwingConstants.CENTER);
        badge.setBorder(new EmptyBorder(4, 10, 4, 10));
        badge.setOpaque(false);
        return badge;
    }
}
