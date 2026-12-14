package com.remote.server.ui;

import com.remote.server.core.ClientSession;
import com.remote.server.core.RemoteEngine;
import com.remote.server.core.ServerEventListener;
import com.remote.server.util.NetworkUtils;
import com.remote.server.util.QRCodeGenerator;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class MainFrame extends JFrame implements ServerEventListener {

    private final RemoteEngine engine;
    private final String hostName;
    private String currentIp;

    // Header Components
    private JLabel statusBadge;
    private JButton btnToggleServer;

    // Overview Tab
    private JLabel lblIpAddress;
    private JLabel lblHostName;
    private JLabel lblTcpPort;
    private JLabel lblUdpPort;
    private JLabel lblQrCode;
    private DefaultTableModel clientTableModel;
    private JLabel lblStatCommands;
    private JLabel lblStatMoves;
    private JLabel lblStatKeys;
    private JLabel lblStatUptime;

    // Logs Tab
    private JTextArea logTextArea;
    private JCheckBox chkAutoScroll;
    private String activeLogFilter = "ALL";

    // Diagnostics & Settings
    private JSlider sliderSensitivity;
    private JSlider sliderScroll;
    private JSpinner spinTcpPort;
    private JSpinner spinUdpPort;

    // System Tray
    private TrayIcon trayIcon;

    public MainFrame(RemoteEngine engine) {
        this.engine = engine;
        this.hostName = NetworkUtils.getHostName();
        this.currentIp = NetworkUtils.getPrimaryLocalIp();

        initUI();
        initTray();

        engine.addListener(this);

        // Periodic UI updates timer (every 1 second for uptime & stats)
        Timer timer = new Timer(1000, e -> updateUptimeAndStats());
        timer.start();
    }

    private void initUI() {
        setTitle("Remote Controller Server");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                minimizeToTrayOrExit();
            }
        });

        setSize(940, 660);
        setMinimumSize(new Dimension(800, 560));
        setLocationRelativeTo(null);
        getContentPane().setBackground(DarkTheme.BG_DARK);
        setLayout(new BorderLayout(0, 0));

        // 1. Top Header Bar
        add(createHeaderPanel(), BorderLayout.NORTH);

        // Wayland Warning Banner if running under Linux Wayland
        if (com.remote.server.util.WaylandHelper.isWayland()) {
            add(createWaylandBanner(), BorderLayout.SOUTH);
            SwingUtilities.invokeLater(this::showWaylandDialog);
        }

        // 2. Center Tabs
        JTabbedPane tabbedPane = createCustomTabbedPane();
        tabbedPane.addTab("  Dashboard  ", createOverviewTab());
        tabbedPane.addTab("  Live Logs  ", createLogsTab());
        tabbedPane.addTab("  Diagnostics & Test  ", createDiagnosticsTab());
        tabbedPane.addTab("  Settings  ", createSettingsTab());

        add(tabbedPane, BorderLayout.CENTER);
    }

    private JPanel createWaylandBanner() {
        JPanel banner = new JPanel(new BorderLayout(10, 0));
        banner.setBackground(new Color(0x3B, 0x2D, 0x14));
        banner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, DarkTheme.STATUS_AMBER),
                new EmptyBorder(8, 16, 8, 16)
        ));

        JLabel lblWarning = new JLabel("⚠️ Wayland Detected: Remote mouse/keyboard blocked by Wayland security. Log out and choose 'Ubuntu on Xorg'.");
        lblWarning.setFont(DarkTheme.FONT_SMALL);
        lblWarning.setForeground(DarkTheme.STATUS_AMBER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnPanel.setOpaque(false);

        JButton btnVideo = DarkTheme.createButton("▶ Watch Tutorial", DarkTheme.STATUS_AMBER, Color.BLACK);
        btnVideo.setPreferredSize(new Dimension(130, 26));
        btnVideo.setFont(DarkTheme.FONT_SMALL);
        btnVideo.addActionListener(e -> com.remote.server.util.WaylandHelper.openTutorialVideo());

        btnPanel.add(btnVideo);

        banner.add(lblWarning, BorderLayout.CENTER);
        banner.add(btnPanel, BorderLayout.EAST);
        return banner;
    }

    private void showWaylandDialog() {
        JDialog dialog = new JDialog(this, "Linux Wayland Notice", true);
        dialog.getContentPane().setBackground(DarkTheme.BG_CARD);
        dialog.setLayout(new BorderLayout(0, 16));
        dialog.setSize(480, 320);
        dialog.setLocationRelativeTo(this);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(20, 24, 10, 24));

        JLabel title = new JLabel("⚠️ Wayland Session Detected");
        title.setFont(DarkTheme.FONT_TITLE);
        title.setForeground(DarkTheme.STATUS_AMBER);
        content.add(title);
        content.add(Box.createVerticalStrut(12));

        JLabel msg = new JLabel("<html><body style='color:#eef1f8; font-family:sans-serif; font-size:12px; line-height:1.5;'>"
                + "<b>Why this warning?</b><br>"
                + "Linux Wayland's security architecture restricts applications from injecting synthetic mouse and keyboard input.<br><br>"
                + "<b>How to solve it (in 30 seconds):</b><br>"
                + "1. Log out of Ubuntu / Linux.<br>"
                + "2. Click your user account on the login screen.<br>"
                + "3. Click the <b>gear icon (⚙)</b> at the bottom right.<br>"
                + "4. Select <b>'Ubuntu on Xorg'</b> (or X11) and log in.<br><br>"
                + "Watch the tutorial video below for a visual walkthrough."
                + "</body></html>");
        content.add(msg);

        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 12));
        btnBar.setOpaque(false);

        JButton btnWatch = DarkTheme.createButton("▶ Watch YouTube Tutorial", DarkTheme.STATUS_AMBER, Color.BLACK);
        btnWatch.addActionListener(e -> com.remote.server.util.WaylandHelper.openTutorialVideo());

        JButton btnDismiss = DarkTheme.createButton("Dismiss", DarkTheme.BG_INPUT, DarkTheme.TEXT_WHITE);
        btnDismiss.addActionListener(e -> dialog.dispose());

        btnBar.add(btnWatch);
        btnBar.add(btnDismiss);

        dialog.add(content, BorderLayout.CENTER);
        dialog.add(btnBar, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private JPanel createHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(DarkTheme.BG_PANEL);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, DarkTheme.BORDER),
                new EmptyBorder(12, 20, 12, 20)
        ));

        // Brand & Title
        JPanel brandPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        brandPanel.setOpaque(false);

        JLabel iconLabel = new JLabel("⚡");
        iconLabel.setFont(new Font("SansSerif", Font.BOLD, 22));
        iconLabel.setForeground(DarkTheme.ACCENT_PRIMARY);

        JLabel title = new JLabel("Remote Controller");
        title.setFont(DarkTheme.FONT_TITLE);
        title.setForeground(DarkTheme.TEXT_WHITE);

        JLabel version = new JLabel(" v2.0 ");
        version.setFont(DarkTheme.FONT_SMALL);
        version.setForeground(DarkTheme.ACCENT_CYAN);
        version.setOpaque(true);
        version.setBackground(new Color(DarkTheme.ACCENT_CYAN.getRed(), DarkTheme.ACCENT_CYAN.getGreen(), DarkTheme.ACCENT_CYAN.getBlue(), 30));

        brandPanel.add(iconLabel);
        brandPanel.add(title);
        brandPanel.add(version);

        // Controls (Status, Toggle Server, Tray)
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        controlPanel.setOpaque(false);

        statusBadge = DarkTheme.createStatusBadge(engine.isRunning());
        controlPanel.add(statusBadge);

        btnToggleServer = DarkTheme.createButton(
                engine.isRunning() ? "Stop Server" : "Start Server",
                engine.isRunning() ? DarkTheme.STATUS_RED : DarkTheme.STATUS_GREEN,
                Color.WHITE
        );
        btnToggleServer.addActionListener(e -> toggleServer());
        controlPanel.add(btnToggleServer);

        JButton btnTray = DarkTheme.createButton("Minimize", DarkTheme.BG_INPUT, DarkTheme.TEXT_WHITE);
        btnTray.addActionListener(e -> minimizeToTray());
        controlPanel.add(btnTray);

        header.add(brandPanel, BorderLayout.WEST);
        header.add(controlPanel, BorderLayout.EAST);
        return header;
    }

    private JTabbedPane createCustomTabbedPane() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(DarkTheme.BG_DARK);
        tabs.setForeground(DarkTheme.TEXT_WHITE);
        tabs.setFont(DarkTheme.FONT_BOLD);
        tabs.setBorder(new EmptyBorder(10, 16, 16, 16));
        return tabs;
    }

    // ================= TAB 1: OVERVIEW =================

    private JPanel createOverviewTab() {
        JPanel tab = new JPanel(new GridLayout(1, 2, 16, 0));
        tab.setOpaque(false);
        tab.setBorder(new EmptyBorder(12, 0, 0, 0));

        // LEFT COLUMN: Server Info & Clients
        JPanel leftCol = new JPanel(new BorderLayout(0, 16));
        leftCol.setOpaque(false);

        // Network Card
        JPanel netCard = DarkTheme.createCard("Connection Details");
        JPanel netGrid = new JPanel(new GridLayout(4, 2, 8, 10));
        netGrid.setOpaque(false);

        lblHostName = createInfoValue(hostName);
        lblIpAddress = createInfoValue(currentIp);
        lblTcpPort = createInfoValue(String.valueOf(engine.getTcpPort()));
        lblUdpPort = createInfoValue(String.valueOf(engine.getUdpPort()));

        netGrid.add(createInfoLabel("PC Name:"));
        netGrid.add(lblHostName);

        netGrid.add(createInfoLabel("Local IP:"));
        JPanel ipRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        ipRow.setOpaque(false);
        ipRow.add(lblIpAddress);
        JButton btnCopyIp = DarkTheme.createButton("Copy", DarkTheme.ACCENT_PRIMARY, Color.WHITE);
        btnCopyIp.setPreferredSize(new Dimension(65, 26));
        btnCopyIp.setFont(DarkTheme.FONT_SMALL);
        btnCopyIp.addActionListener(e -> {
            NetworkUtils.copyToClipboard(currentIp);
            btnCopyIp.setText("Copied!");
            Timer t = new Timer(1500, ev -> btnCopyIp.setText("Copy"));
            t.setRepeats(false);
            t.start();
        });
        ipRow.add(btnCopyIp);
        netGrid.add(ipRow);

        netGrid.add(createInfoLabel("Control Port (TCP):"));
        netGrid.add(lblTcpPort);

        netGrid.add(createInfoLabel("Discovery Port (UDP):"));
        netGrid.add(lblUdpPort);

        netCard.add(netGrid, BorderLayout.CENTER);
        leftCol.add(netCard, BorderLayout.NORTH);

        // Connected Clients Card
        JPanel clientsCard = DarkTheme.createCard("Connected Devices");
        clientTableModel = new DefaultTableModel(new String[]{"Device IP", "Connected At", "Commands", "Action"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable clientTable = new JTable(clientTableModel);
        clientTable.setBackground(DarkTheme.BG_INPUT);
        clientTable.setForeground(DarkTheme.TEXT_WHITE);
        clientTable.setRowHeight(28);
        clientTable.getTableHeader().setBackground(DarkTheme.BG_CARD);
        clientTable.getTableHeader().setForeground(DarkTheme.TEXT_MUTED);
        clientTable.getTableHeader().setFont(DarkTheme.FONT_BOLD);
        clientTable.setShowGrid(false);

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        for (int i = 0; i < clientTable.getColumnCount(); i++) {
            clientTable.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        }

        JScrollPane scrollTable = new JScrollPane(clientTable);
        scrollTable.getViewport().setBackground(DarkTheme.BG_INPUT);
        scrollTable.setBorder(BorderFactory.createLineBorder(DarkTheme.BORDER));
        clientsCard.add(scrollTable, BorderLayout.CENTER);

        JPanel clientActions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        clientActions.setOpaque(false);
        JButton btnDisconnectSelected = DarkTheme.createButton("Disconnect Client", DarkTheme.BG_INPUT, DarkTheme.STATUS_RED);
        btnDisconnectSelected.setFont(DarkTheme.FONT_SMALL);
        btnDisconnectSelected.addActionListener(e -> {
            int row = clientTable.getSelectedRow();
            if (row >= 0) {
                String ip = (String) clientTableModel.getValueAt(row, 0);
                for (ClientSession session : engine.getActiveClients().values()) {
                    if (session.getIpAddress().equals(ip)) {
                        engine.disconnectClient(session.getId());
                        break;
                    }
                }
            }
        });
        clientActions.add(btnDisconnectSelected);
        clientsCard.add(clientActions, BorderLayout.SOUTH);

        leftCol.add(clientsCard, BorderLayout.CENTER);

        // RIGHT COLUMN: QR Code & Live Stats
        JPanel rightCol = new JPanel(new BorderLayout(0, 16));
        rightCol.setOpaque(false);

        // QR Code Card
        JPanel qrCard = DarkTheme.createCard("Instant Connect QR Code");
        lblQrCode = new JLabel();
        lblQrCode.setHorizontalAlignment(SwingConstants.CENTER);
        updateQrCode();

        JPanel qrWrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 4));
        qrWrapper.setOpaque(false);
        JPanel whiteBorder = new JPanel(new BorderLayout());
        whiteBorder.setBackground(Color.WHITE);
        whiteBorder.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x6C, 0x63, 0xFF), 2, true),
                new EmptyBorder(6, 6, 6, 6)
        ));
        whiteBorder.add(lblQrCode, BorderLayout.CENTER);
        qrWrapper.add(whiteBorder);

        JLabel qrHint = new JLabel("Scan with Phone Camera, Google Lens, or App", SwingConstants.CENTER);
        qrHint.setFont(DarkTheme.FONT_SMALL);
        qrHint.setForeground(DarkTheme.ACCENT_CYAN);

        qrCard.add(qrWrapper, BorderLayout.CENTER);
        qrCard.add(qrHint, BorderLayout.SOUTH);
        rightCol.add(qrCard, BorderLayout.CENTER);

        // Live Stats Card
        JPanel statsCard = DarkTheme.createCard("Live Session Activity");
        JPanel statsGrid = new JPanel(new GridLayout(2, 2, 10, 10));
        statsGrid.setOpaque(false);

        lblStatCommands = createStatValue("0");
        lblStatMoves = createStatValue("0");
        lblStatKeys = createStatValue("0");
        lblStatUptime = createStatValue("00:00:00");

        statsGrid.add(createStatBox("Total Commands", lblStatCommands));
        statsGrid.add(createStatBox("Mouse Moves", lblStatMoves));
        statsGrid.add(createStatBox("Keystrokes", lblStatKeys));
        statsGrid.add(createStatBox("Server Uptime", lblStatUptime));

        statsCard.add(statsGrid, BorderLayout.CENTER);
        rightCol.add(statsCard, BorderLayout.SOUTH);

        tab.add(leftCol);
        tab.add(rightCol);
        return tab;
    }

    private JPanel createStatBox(String title, JLabel valueLabel) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setBackground(DarkTheme.BG_INPUT);
        p.setBorder(new EmptyBorder(8, 12, 8, 12));

        JLabel t = new JLabel(title);
        t.setFont(DarkTheme.FONT_SMALL);
        t.setForeground(DarkTheme.TEXT_MUTED);

        p.add(t, BorderLayout.NORTH);
        p.add(valueLabel, BorderLayout.CENTER);
        return p;
    }

    private JLabel createStatValue(String initial) {
        JLabel lbl = new JLabel(initial);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 18));
        lbl.setForeground(DarkTheme.ACCENT_CYAN);
        return lbl;
    }

    private void updateQrCode() {
        // Encode clickable HTTP URL for Google Lens, Camera scanners, and in-app connect
        String payload = "http://" + currentIp + ":" + engine.getTcpPort() + "/connect";
        lblQrCode.setText("Generating QR...");
        new Thread(() -> {
            try {
                BufferedImage qr = QRCodeGenerator.generateQrImage(payload, 180);
                SwingUtilities.invokeLater(() -> {
                    if (qr != null) {
                        lblQrCode.setText("");
                        lblQrCode.setIcon(new ImageIcon(qr));
                    } else {
                        lblQrCode.setText("QR Generation Error");
                    }
                });
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> lblQrCode.setText("QR Generation Error"));
            }
        }, "QR-Fetcher-Thread").start();
    }

    // ================= TAB 2: LIVE LOGS =================

    private JPanel createLogsTab() {
        JPanel tab = new JPanel(new BorderLayout(0, 10));
        tab.setOpaque(false);
        tab.setBorder(new EmptyBorder(12, 0, 0, 0));

        // Filter & Controls Bar
        JPanel toolBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolBar.setOpaque(false);

        JLabel filterLbl = new JLabel("Filter:");
        filterLbl.setFont(DarkTheme.FONT_BOLD);
        filterLbl.setForeground(DarkTheme.TEXT_WHITE);
        toolBar.add(filterLbl);

        String[] filters = {"ALL", "MOUSE", "KEY", "CLICK", "CONNECT", "SYSTEM"};
        ButtonGroup filterGroup = new ButtonGroup();
        for (String f : filters) {
            JToggleButton btn = new JToggleButton(f, f.equals("ALL"));
            btn.setFont(DarkTheme.FONT_SMALL);
            btn.addActionListener(e -> activeLogFilter = f);
            filterGroup.add(btn);
            toolBar.add(btn);
        }

        toolBar.add(Box.createHorizontalStrut(20));

        chkAutoScroll = new JCheckBox("Auto-scroll", true);
        chkAutoScroll.setOpaque(false);
        chkAutoScroll.setForeground(DarkTheme.TEXT_MUTED);
        chkAutoScroll.setFont(DarkTheme.FONT_SMALL);
        toolBar.add(chkAutoScroll);

        JButton btnClear = DarkTheme.createButton("Clear Log", DarkTheme.BG_INPUT, DarkTheme.TEXT_WHITE);
        btnClear.setPreferredSize(new Dimension(80, 28));
        btnClear.setFont(DarkTheme.FONT_SMALL);
        btnClear.addActionListener(e -> logTextArea.setText(""));
        toolBar.add(btnClear);

        JButton btnCopyLog = DarkTheme.createButton("Copy Log", DarkTheme.BG_INPUT, DarkTheme.TEXT_WHITE);
        btnCopyLog.setPreferredSize(new Dimension(80, 28));
        btnCopyLog.setFont(DarkTheme.FONT_SMALL);
        btnCopyLog.addActionListener(e -> NetworkUtils.copyToClipboard(logTextArea.getText()));
        toolBar.add(btnCopyLog);

        tab.add(toolBar, BorderLayout.NORTH);

        // Terminal Log Area
        logTextArea = new JTextArea();
        logTextArea.setBackground(new Color(0x10, 0x11, 0x1A));
        logTextArea.setForeground(new Color(0x7A, 0xA2, 0xF7));
        logTextArea.setFont(DarkTheme.FONT_CODE);
        logTextArea.setEditable(false);
        logTextArea.setMargin(new Insets(10, 10, 10, 10));

        JScrollPane scrollLog = new JScrollPane(logTextArea);
        scrollLog.setBorder(BorderFactory.createLineBorder(DarkTheme.BORDER));
        tab.add(scrollLog, BorderLayout.CENTER);

        return tab;
    }

    // ================= TAB 3: DIAGNOSTICS & SIMULATION =================

    private JPanel createDiagnosticsTab() {
        JPanel tab = new JPanel(new GridLayout(1, 2, 16, 0));
        tab.setOpaque(false);
        tab.setBorder(new EmptyBorder(12, 0, 0, 0));

        // Diagnostics Card
        JPanel diagCard = DarkTheme.createCard("System Diagnostics");
        JPanel diagGrid = new JPanel(new GridLayout(6, 2, 8, 12));
        diagGrid.setOpaque(false);

        diagGrid.add(createInfoLabel("Operating System:"));
        diagGrid.add(createInfoValue(System.getProperty("os.name") + " (" + System.getProperty("os.arch") + ")"));

        diagGrid.add(createInfoLabel("Java Version:"));
        diagGrid.add(createInfoValue(System.getProperty("java.version")));

        diagGrid.add(createInfoLabel("Robot Control:"));
        boolean robotOk = engine.getInputController().isAvailable();
        JLabel lblRobot = createInfoValue(robotOk ? "✔ Active (Full Control)" : "✘ Headless / Limited");
        lblRobot.setForeground(robotOk ? DarkTheme.STATUS_GREEN : DarkTheme.STATUS_RED);
        diagGrid.add(lblRobot);

        Rectangle bounds = engine.getInputController().getScreenBounds();
        diagGrid.add(createInfoLabel("Primary Display:"));
        diagGrid.add(createInfoValue(bounds != null ? bounds.width + "x" + bounds.height : "Unknown"));

        diagGrid.add(createInfoLabel("Desktop Environment:"));
        String de = System.getenv("XDG_CURRENT_DESKTOP");
        diagGrid.add(createInfoValue(de != null ? de : "Default"));

        diagGrid.add(createInfoLabel("Session Type:"));
        String sessionType = System.getenv("XDG_SESSION_TYPE");
        diagGrid.add(createInfoValue(sessionType != null ? sessionType : "Native"));

        diagCard.add(diagGrid, BorderLayout.CENTER);

        // Interactive Simulation Test Card
        JPanel simCard = DarkTheme.createCard("Test & Simulation");
        JPanel simContent = new JPanel();
        simContent.setLayout(new BoxLayout(simContent, BoxLayout.Y_AXIS));
        simContent.setOpaque(false);

        JLabel simDesc = new JLabel("<html>Test remote controller input simulations directly on your desktop:</html>");
        simDesc.setFont(DarkTheme.FONT_BODY);
        simDesc.setForeground(DarkTheme.TEXT_MUTED);
        simContent.add(simDesc);
        simContent.add(Box.createVerticalStrut(14));

        JButton btnCenter = DarkTheme.createButton("Center Mouse Cursor", DarkTheme.BG_INPUT, DarkTheme.TEXT_WHITE);
        btnCenter.addActionListener(e -> engine.getInputController().centerMouse());
        simContent.add(btnCenter);
        simContent.add(Box.createVerticalStrut(10));

        JButton btnClick = DarkTheme.createButton("Test Left Click", DarkTheme.BG_INPUT, DarkTheme.TEXT_WHITE);
        btnClick.addActionListener(e -> engine.getInputController().leftClick());
        simContent.add(btnClick);
        simContent.add(Box.createVerticalStrut(10));

        JButton btnRightClick = DarkTheme.createButton("Test Right Click", DarkTheme.BG_INPUT, DarkTheme.TEXT_WHITE);
        btnRightClick.addActionListener(e -> engine.getInputController().rightClick());
        simContent.add(btnRightClick);
        simContent.add(Box.createVerticalStrut(10));

        JButton btnScroll = DarkTheme.createButton("Test Scroll Wheel", DarkTheme.BG_INPUT, DarkTheme.TEXT_WHITE);
        btnScroll.addActionListener(e -> engine.getInputController().scroll(3));
        simContent.add(btnScroll);
        simContent.add(Box.createVerticalStrut(10));

        JButton btnType = DarkTheme.createButton("Test Typing ('Remote')", DarkTheme.BG_INPUT, DarkTheme.TEXT_WHITE);
        btnType.addActionListener(e -> {
            for (char c : "Remote".toCharArray()) engine.getInputController().typeChar(c);
        });
        simContent.add(btnType);

        simCard.add(simContent, BorderLayout.CENTER);

        tab.add(diagCard);
        tab.add(simCard);
        return tab;
    }

    // ================= TAB 4: SETTINGS =================

    private JPanel createSettingsTab() {
        JPanel tab = new JPanel(new BorderLayout());
        tab.setOpaque(false);
        tab.setBorder(new EmptyBorder(12, 0, 0, 0));

        JPanel card = DarkTheme.createCard("Server & Input Configuration");
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        // Ports
        JPanel portsRow = new JPanel(new GridLayout(2, 2, 16, 12));
        portsRow.setOpaque(false);
        portsRow.setMaximumSize(new Dimension(600, 80));

        spinTcpPort = new JSpinner(new SpinnerNumberModel(engine.getTcpPort(), 1024, 65535, 1));
        spinUdpPort = new JSpinner(new SpinnerNumberModel(engine.getUdpPort(), 1024, 65535, 1));

        portsRow.add(createInfoLabel("TCP Control Port:"));
        portsRow.add(spinTcpPort);
        portsRow.add(createInfoLabel("UDP Discovery & Move Port:"));
        portsRow.add(spinUdpPort);
        content.add(portsRow);

        content.add(Box.createVerticalStrut(20));

        // Sensitivity Sliders
        JLabel lblSens = createInfoLabel("Mouse Sensitivity: 1.0x");
        sliderSensitivity = new JSlider(2, 40, (int) (engine.getInputController().getSensitivity() * 10));
        sliderSensitivity.setOpaque(false);
        sliderSensitivity.addChangeListener(e -> {
            double val = sliderSensitivity.getValue() / 10.0;
            lblSens.setText("Mouse Sensitivity: " + val + "x");
            engine.getInputController().setSensitivity(val);
        });
        content.add(lblSens);
        content.add(sliderSensitivity);

        content.add(Box.createVerticalStrut(14));

        JLabel lblScr = createInfoLabel("Scroll Sensitivity: 1.0x");
        sliderScroll = new JSlider(2, 40, (int) (engine.getInputController().getScrollSensitivity() * 10));
        sliderScroll.setOpaque(false);
        sliderScroll.addChangeListener(e -> {
            double val = sliderScroll.getValue() / 10.0;
            lblScr.setText("Scroll Sensitivity: " + val + "x");
            engine.getInputController().setScrollSensitivity(val);
        });
        content.add(lblScr);
        content.add(sliderScroll);

        content.add(Box.createVerticalStrut(24));

        JButton btnApply = DarkTheme.createButton("Apply Port Changes & Restart Server", DarkTheme.ACCENT_PRIMARY, Color.WHITE);
        btnApply.addActionListener(e -> {
            int newTcp = (Integer) spinTcpPort.getValue();
            int newUdp = (Integer) spinUdpPort.getValue();
            engine.setTcpPort(newTcp);
            engine.setUdpPort(newUdp);
            engine.restart();
            lblTcpPort.setText(String.valueOf(newTcp));
            lblUdpPort.setText(String.valueOf(newUdp));
            updateQrCode();
            JOptionPane.showMessageDialog(this, "Server updated and restarted on ports TCP " + newTcp + " / UDP " + newUdp);
        });
        content.add(btnApply);

        card.add(content, BorderLayout.NORTH);
        tab.add(card, BorderLayout.CENTER);
        return tab;
    }

    // ================= HELPERS =================

    private JLabel createInfoLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(DarkTheme.FONT_BODY);
        l.setForeground(DarkTheme.TEXT_MUTED);
        return l;
    }

    private JLabel createInfoValue(String text) {
        JLabel l = new JLabel(text);
        l.setFont(DarkTheme.FONT_BOLD);
        l.setForeground(DarkTheme.TEXT_WHITE);
        return l;
    }

    private void toggleServer() {
        if (engine.isRunning()) {
            engine.stop();
        } else {
            engine.start();
        }
    }

    private void updateUptimeAndStats() {
        if (lblStatCommands != null) lblStatCommands.setText(String.valueOf(engine.getTotalCommands()));
        if (lblStatMoves != null) lblStatMoves.setText(String.valueOf(engine.getMouseMovesCount()));
        if (lblStatKeys != null) lblStatKeys.setText(String.valueOf(engine.getKeystrokesCount()));

        long sec = engine.getUptimeSeconds();
        long h = sec / 3600;
        long m = (sec % 3600) / 60;
        long s = sec % 60;
        if (lblStatUptime != null) {
            lblStatUptime.setText(String.format("%02d:%02d:%02d", h, m, s));
        }

        // Refresh clients table
        if (clientTableModel != null) {
            clientTableModel.setRowCount(0);
            for (ClientSession session : engine.getActiveClients().values()) {
                clientTableModel.addRow(new Object[]{
                        session.getIpAddress(),
                        session.getFormattedConnectedTime(),
                        session.getCommandsCount(),
                        "Connected"
                });
            }
        }
    }

    // ================= SYSTEM TRAY =================

    private void initTray() {
        if (!SystemTray.isSupported()) return;

        try {
            SystemTray tray = SystemTray.getSystemTray();
            BufferedImage trayImg = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = trayImg.createGraphics();
            g.setColor(DarkTheme.ACCENT_PRIMARY);
            g.fillOval(1, 1, 14, 14);
            g.dispose();

            PopupMenu popup = new PopupMenu();
            MenuItem openItem = new MenuItem("Open Window");
            openItem.addActionListener(e -> restoreFromTray());

            MenuItem toggleItem = new MenuItem("Start/Stop Server");
            toggleItem.addActionListener(e -> toggleServer());

            MenuItem exitItem = new MenuItem("Exit");
            exitItem.addActionListener(e -> {
                engine.stop();
                System.exit(0);
            });

            popup.add(openItem);
            popup.add(toggleItem);
            popup.addSeparator();
            popup.add(exitItem);

            trayIcon = new TrayIcon(trayImg, "Remote Controller Server", popup);
            trayIcon.setImageAutoSize(true);
            trayIcon.addActionListener(e -> restoreFromTray());
            tray.add(trayIcon);
        } catch (Exception ignored) {}
    }

    private void minimizeToTray() {
        if (SystemTray.isSupported() && trayIcon != null) {
            setVisible(false);
            trayIcon.displayMessage("Remote Controller Server", "Server is running in the background", TrayIcon.MessageType.INFO);
        } else {
            setState(JFrame.ICONIFIED);
        }
    }

    private void restoreFromTray() {
        setVisible(true);
        setState(JFrame.NORMAL);
        toFront();
    }

    private void minimizeToTrayOrExit() {
        if (SystemTray.isSupported() && trayIcon != null) {
            minimizeToTray();
        } else {
            engine.stop();
            System.exit(0);
        }
    }

    // ================= LISTENER CALLBACKS =================

    @Override
    public void onServerStarted(int tcpPort, int udpPort) {
        SwingUtilities.invokeLater(() -> {
            statusBadge.setText("● ONLINE");
            statusBadge.setForeground(DarkTheme.STATUS_GREEN);
            btnToggleServer.setText("Stop Server");
            btnToggleServer.setBackground(DarkTheme.STATUS_RED);
            statusBadge.repaint();
            btnToggleServer.repaint();
        });
    }

    @Override
    public void onServerStopped() {
        SwingUtilities.invokeLater(() -> {
            statusBadge.setText("○ STOPPED");
            statusBadge.setForeground(DarkTheme.STATUS_RED);
            btnToggleServer.setText("Start Server");
            btnToggleServer.setBackground(DarkTheme.STATUS_GREEN);
            statusBadge.repaint();
            btnToggleServer.repaint();
        });
    }

    @Override
    public void onClientConnected(ClientSession client) {
        SwingUtilities.invokeLater(() -> {
            if (trayIcon != null) {
                trayIcon.displayMessage("Client Connected", "Device connected from " + client.getIpAddress(), TrayIcon.MessageType.INFO);
            }
            updateUptimeAndStats();
        });
    }

    @Override
    public void onClientDisconnected(ClientSession client) {
        SwingUtilities.invokeLater(this::updateUptimeAndStats);
    }

    @Override
    public void onCommandExecuted(String clientIp, String category, String detail) {
        if ("ALL".equals(activeLogFilter) || activeLogFilter.equalsIgnoreCase(category)) {
            appendLog(category, "[" + clientIp + "] " + detail);
        }
    }

    @Override
    public void onLogMessage(String level, String category, String message) {
        if ("ALL".equals(activeLogFilter) || activeLogFilter.equalsIgnoreCase(category)) {
            appendLog(category, message);
        }
    }

    @Override
    public void onError(String message, Throwable t) {
        appendLog("ERROR", message);
    }

    private void appendLog(String tag, String msg) {
        SwingUtilities.invokeLater(() -> {
            String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
            String line = String.format("[%s] [%-7s] %s\n", time, tag, msg);
            if (logTextArea != null) {
                logTextArea.append(line);
                if (chkAutoScroll != null && chkAutoScroll.isSelected()) {
                    logTextArea.setCaretPosition(logTextArea.getDocument().getLength());
                }
            }
        });
    }
}
