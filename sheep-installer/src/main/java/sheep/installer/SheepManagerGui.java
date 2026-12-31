package sheep.installer;

import com.formdev.flatlaf.FlatClientProperties;
import sheep.loader.adapter.Adapter;
import sheep.loader.adapter.AdapterGenerator;
import sheep.loader.json.Json;
import sheep.loader.log.SheepLog;
import sheep.loader.mod.ModConfig;
import sheep.loader.mod.ModManifest;
import sheep.loader.mod.ModResolution;
import sheep.loader.mod.ModResolver;
import sheep.loader.util.GameTarget;
import sheep.loader.util.Hashes;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;

/** Swing installer/manager GUI. Launched by double-clicking the installer jar or with the {@code gui} command. */
final class SheepManagerGui extends JFrame {
    private static final Object CAPTURE_LOCK = new Object();

    private final String payloadArg;
    private Path gameDir;
    private final List<ModRow> rows = new ArrayList<ModRow>();

    private JTextField dirField;
    private JLabel statusLabel;
    private DefaultTableModel modModel;
    private JTable modTable;
    private JTextArea logArea;
    private JTextArea diagArea;
    private JTabbedPane tabs;
    private JComboBox<String> langBox;
    private Timer logTimer;
    private long lastLogSize = -1L;

    private static final class ModRow {
        String id;
        String version;
        String name;
        String source;
        boolean enabled;
        String status;
        String error;
    }

    private SheepManagerGui(String initialDir, String payloadArg, String lang) {
        this.payloadArg = payloadArg;
        Messages.setLocale(lang);
        this.gameDir = detectGameDir(initialDir);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(940, 640));
        setSize(new Dimension(1080, 720));
        setLocationRelativeTo(null);
        buildUi();
        refreshAll();
        logTimer = new Timer(2000, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                refreshLog(false);
            }
        });
        logTimer.start();
    }

    static int launch(String initialDir, String payloadArg, String lang) {
        GtkTheme.installInitial();
        final java.util.concurrent.CountDownLatch closed = new java.util.concurrent.CountDownLatch(1);
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                try {
                    SheepManagerGui gui = new SheepManagerGui(initialDir, payloadArg, lang);
                    gui.addWindowListener(new WindowAdapter() {
                        @Override
                        public void windowClosed(WindowEvent e) {
                            closed.countDown();
                        }
                    });
                    gui.setVisible(true);
                } catch (Throwable t) {
                    t.printStackTrace();
                    closed.countDown();
                }
            }
        });
        try {
            closed.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return 0;
    }

    private static Path detectGameDir(String initialDir) {
        if (initialDir != null && !initialDir.trim().isEmpty()) {
            Path p = Paths.get(initialDir).toAbsolutePath().normalize();
            if (Files.isDirectory(p)) {
                return p;
            }
        }
        Path cwd = Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath().normalize();
        if (GameTarget.resolve(cwd) != null) {
            return cwd;
        }
        return cwd;
    }

    private void buildUi() {
        setTitle(Messages.get("app.title"));
        setJMenuBar(buildMenu());

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(GtkTheme.bg());
        root.setBorder(new EmptyBorder(14, 14, 12, 14));

        JPanel north = new JPanel(new BorderLayout(0, 10));
        north.setOpaque(false);
        north.add(buildHeader(), BorderLayout.NORTH);
        north.add(buildDirectoryCard(), BorderLayout.CENTER);
        root.add(north, BorderLayout.NORTH);

        tabs = new JTabbedPane();
        tabs.setOpaque(false);
        tabs.putClientProperty(FlatClientProperties.TABBED_PANE_TAB_TYPE, FlatClientProperties.TABBED_PANE_TAB_TYPE_UNDERLINED);
        tabs.putClientProperty(FlatClientProperties.TABBED_PANE_SHOW_CONTENT_SEPARATOR, Boolean.TRUE);
        tabs.addTab(Messages.get("tab.mods"), buildModsPanel());
        tabs.addTab(Messages.get("tab.logs"), buildLogsPanel());
        tabs.addTab(Messages.get("tab.diagnostics"), buildDiagnosticsPanel());
        RoundedPanel tabsCard = new RoundedPanel(new BorderLayout());
        tabsCard.setBorder(new EmptyBorder(8, 10, 10, 10));
        tabsCard.add(tabs, BorderLayout.CENTER);
        root.add(tabsCard, BorderLayout.CENTER);

        root.add(buildActionBar(), BorderLayout.SOUTH);

        setContentPane(root);
        revalidate();
        repaint();
    }

    private JPanel buildHeader() {
        RoundedPanel header = new RoundedPanel(new BorderLayout(12, 0));
        header.setBorder(new EmptyBorder(15, 18, 15, 18));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(Messages.get("app.title"));
        title.setForeground(GtkTheme.text());
        title.setFont(title.getFont().deriveFont(Font.BOLD, 21f));
        JLabel subtitle = new JLabel(Messages.get("app.subtitle"));
        subtitle.setForeground(GtkTheme.muted());
        subtitle.setFont(subtitle.getFont().deriveFont(Font.PLAIN, 12f));
        titles.add(title);
        titles.add(Box.createVerticalStrut(4));
        titles.add(subtitle);
        header.add(titles, BorderLayout.WEST);

        JLabel version = new JLabel(Messages.get("app.version", Adapter.LOADER_VERSION, Adapter.API_VERSION));
        version.setForeground(GtkTheme.accent());
        version.setFont(version.getFont().deriveFont(Font.BOLD, 12f));
        JPanel versionWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        versionWrap.setOpaque(false);
        versionWrap.add(version);
        header.add(versionWrap, BorderLayout.EAST);
        return header;
    }

    private JPanel buildDirectoryCard() {
        RoundedPanel card = new RoundedPanel(new GridBagLayout());
        card.setBorder(new EmptyBorder(14, 16, 14, 16));
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridy = 0;
        gc.insets = new Insets(0, 0, 0, 10);
        gc.anchor = GridBagConstraints.WEST;

        JLabel label = new JLabel(Messages.get("label.gameDir"));
        label.setForeground(GtkTheme.text());
        label.setFont(label.getFont().deriveFont(Font.BOLD, 13f));
        gc.gridx = 0;
        card.add(label, gc);

        gc.gridx = 1;
        gc.weightx = 1;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.insets = new Insets(0, 0, 0, 8);
        dirField = new JTextField(gameDir == null ? "" : gameDir.toString());
        dirField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, Messages.get("placeholder.gameDir"));
        dirField.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, Boolean.TRUE);
        dirField.putClientProperty(FlatClientProperties.SELECT_ALL_ON_FOCUS_POLICY, FlatClientProperties.SELECT_ALL_ON_FOCUS_POLICY_NEVER);
        card.add(dirField, gc);

        gc.gridx = 2;
        gc.weightx = 0;
        gc.fill = GridBagConstraints.NONE;
        JButton browse = new JButton(Messages.get("button.browse"));
        browse.addActionListener(e -> browseGameDir());
        card.add(browse, gc);

        gc.gridx = 3;
        gc.insets = new Insets(0, 0, 0, 0);
        JButton refresh = new JButton(Messages.get("button.refresh"));
        refresh.addActionListener(e -> {
            applyDirField();
            refreshAll();
        });
        card.add(refresh, gc);
        return card;
    }

    private JPanel buildActionBar() {
        RoundedPanel bottom = new RoundedPanel(new BorderLayout(0, 6), 14);
        bottom.setBorder(new EmptyBorder(10, 16, 8, 16));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        JButton install = new JButton(Messages.get("button.install"));
        install.addActionListener(e -> doInstall());
        JButton launch = new JButton(Messages.get("button.launch"));
        launch.addActionListener(e -> launchGame(false, false));
        JButton debug = new JButton(Messages.get("button.launchDebug"));
        debug.addActionListener(e -> launchGame(true, false));
        JButton safe = new JButton(Messages.get("button.safeMode"));
        safe.addActionListener(e -> launchGame(true, true));
        JButton doctor = new JButton(Messages.get("button.doctor"));
        doctor.addActionListener(e -> doDoctor());
        JButton update = new JButton(Messages.get("button.checkUpdate"));
        update.addActionListener(e -> doCheckUpdate());
        JButton uninstall = new JButton(Messages.get("button.uninstall"));
        uninstall.addActionListener(e -> doUninstall());
        uninstall.putClientProperty(FlatClientProperties.STYLE,
                "foreground: " + GtkTheme.hex(GtkTheme.danger()));
        actions.add(install);
        actions.add(launch);
        actions.add(debug);
        actions.add(safe);
        actions.add(doctor);
        actions.add(update);
        actions.add(uninstall);
        bottom.add(actions, BorderLayout.CENTER);

        statusLabel = new JLabel(Messages.get("status.ready"));
        statusLabel.setForeground(GtkTheme.muted());
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.PLAIN, 12f));
        statusLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, GtkTheme.border()),
                new EmptyBorder(7, 2, 0, 2)));
        bottom.add(statusLabel, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(install);
        return bottom;
    }

    private JMenuBar buildMenu() {
        JMenuBar bar = new JMenuBar();
        JMenu themeMenu = new JMenu(Messages.get("menu.theme"));
        JCheckBoxMenuItem light = new JCheckBoxMenuItem(Messages.get("theme.light"), !GtkTheme.isDark());
        light.addActionListener(e -> switchTheme(false));
        JCheckBoxMenuItem darkItem = new JCheckBoxMenuItem(Messages.get("theme.dark"), GtkTheme.isDark());
        darkItem.addActionListener(e -> switchTheme(true));
        themeMenu.add(light);
        themeMenu.add(darkItem);
        bar.add(themeMenu);

        JMenu lang = new JMenu(Messages.get("menu.language"));
        JMenuItem en = new JMenuItem("English");
        en.addActionListener(e -> switchLanguage("en"));
        JMenuItem cn = new JMenuItem("简体中文");
        cn.addActionListener(e -> switchLanguage("zh_CN"));
        JMenuItem tw = new JMenuItem("繁體中文");
        tw.addActionListener(e -> switchLanguage("zh_TW"));
        lang.add(en);
        lang.add(cn);
        lang.add(tw);
        bar.add(lang);
        return bar;
    }

    private void switchLanguage(String tag) {
        Messages.setLocale(tag);
        rebuildUi();
    }

    private void switchTheme(boolean useDark) {
        GtkTheme.apply(useDark);
        rebuildUi();
    }

    private void rebuildUi() {
        String dirText = dirField == null ? null : dirField.getText();
        int selectedTab = tabs == null ? 0 : tabs.getSelectedIndex();
        buildUi();
        if (dirText != null) {
            dirField.setText(dirText);
        }
        if (tabs != null && selectedTab >= 0 && selectedTab < tabs.getTabCount()) {
            tabs.setSelectedIndex(selectedTab);
        }
        refreshAll();
    }

    private JPanel buildModsPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setOpaque(false);
        modModel = new DefaultTableModel(new Object[]{
                Messages.get("col.enabled"), Messages.get("col.id"), Messages.get("col.version"),
                Messages.get("col.name"), Messages.get("col.source"), Messages.get("col.status")}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        modTable = new JTable(modModel);
        modTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        modTable.setRowHeight(30);
        modTable.setShowVerticalLines(false);
        modTable.setShowHorizontalLines(true);
        modTable.setIntercellSpacing(new Dimension(0, 1));
        modTable.setFillsViewportHeight(true);
        modTable.getTableHeader().setReorderingAllowed(false);
        modTable.getTableHeader().setFont(modTable.getTableHeader().getFont().deriveFont(Font.BOLD, 12f));
        modTable.getTableHeader().setPreferredSize(new Dimension(0, 32));
        modTable.getColumnModel().getColumn(0).setMaxWidth(70);
        modTable.getColumnModel().getColumn(1).setPreferredWidth(160);
        modTable.getColumnModel().getColumn(2).setPreferredWidth(80);
        modTable.getColumnModel().getColumn(3).setPreferredWidth(170);
        modTable.getColumnModel().getColumn(4).setPreferredWidth(150);
        modTable.getColumnModel().getColumn(5).setPreferredWidth(260);
        JScrollPane scroll = new JScrollPane(modTable);
        scroll.getViewport().setBackground(GtkTheme.card());
        scroll.setBorder(BorderFactory.createLineBorder(GtkTheme.border()));
        panel.add(scroll, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        JButton enable = new JButton(Messages.get("button.enable"));
        enable.addActionListener(e -> setSelectedModEnabled(true));
        JButton disable = new JButton(Messages.get("button.disable"));
        disable.addActionListener(e -> setSelectedModEnabled(false));
        JButton up = new JButton(Messages.get("button.up"));
        up.addActionListener(e -> moveSelectedMod(-1));
        JButton down = new JButton(Messages.get("button.down"));
        down.addActionListener(e -> moveSelectedMod(1));
        JButton open = new JButton(Messages.get("button.openMods"));
        open.addActionListener(e -> openModsDir());
        buttons.add(enable);
        buttons.add(disable);
        buttons.add(up);
        buttons.add(down);
        buttons.add(open);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildLogsPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setOpaque(false);
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        logArea.setBackground(GtkTheme.card());
        logArea.setForeground(GtkTheme.text());
        logArea.setCaretColor(GtkTheme.text());
        logArea.setBorder(new EmptyBorder(10, 12, 10, 12));
        JScrollPane scroll = new JScrollPane(logArea);
        scroll.getViewport().setBackground(GtkTheme.card());
        scroll.setBorder(BorderFactory.createLineBorder(GtkTheme.border()));
        panel.add(scroll, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        JButton refresh = new JButton(Messages.get("button.refresh"));
        refresh.addActionListener(e -> refreshLog(true));
        buttons.add(refresh);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildDiagnosticsPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setOpaque(false);
        diagArea = new JTextArea();
        diagArea.setEditable(false);
        diagArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        diagArea.setBackground(GtkTheme.card());
        diagArea.setForeground(GtkTheme.text());
        diagArea.setCaretColor(GtkTheme.text());
        diagArea.setBorder(new EmptyBorder(10, 12, 10, 12));
        diagArea.setText(Messages.get("status.ready") + "\n");
        JScrollPane scroll = new JScrollPane(diagArea);
        scroll.getViewport().setBackground(GtkTheme.card());
        scroll.setBorder(BorderFactory.createLineBorder(GtkTheme.border()));
        panel.add(scroll, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        JButton report = new JButton(Messages.get("button.exportReport"));
        report.addActionListener(e -> doReport());
        buttons.add(report);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private void applyDirField() {
        String text = dirField.getText() == null ? "" : dirField.getText().trim();
        if (!text.isEmpty()) {
            gameDir = Paths.get(text).toAbsolutePath().normalize();
        }
    }

    private void browseGameDir() {
        JFileChooser chooser = new JFileChooser(gameDir == null ? new File(".") : gameDir.toFile());
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setDialogTitle(Messages.get("label.gameDir"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File selected = chooser.getSelectedFile();
            if (selected != null) {
                gameDir = selected.toPath().toAbsolutePath().normalize();
                dirField.setText(gameDir.toString());
                refreshAll();
            }
        }
    }

    private void setStatus(String text) {
        if (statusLabel != null) {
            statusLabel.setText(text);
        }
    }

    private void updateStatusFromState() {
        if (gameDir == null || GameTarget.resolve(gameDir) == null) {
            setStatus(Messages.get("status.noGame"));
            return;
        }
        Path state = gameDir.resolve("sheep-mod").resolve(".sheep").resolve("state.json");
        if (!Files.isRegularFile(state)) {
            setStatus(Messages.get("status.notInstalled"));
            return;
        }
        try {
            Map<String, Object> obj = Json.parseObject(new String(Files.readAllBytes(state), StandardCharsets.UTF_8));
            String ver = Json.asString(obj.get("loaderVersion"), "?");
            setStatus(Messages.get("status.installed", ver, countEnabledMods()));
        } catch (Exception e) {
            setStatus(Messages.get("status.installed", "?", countEnabledMods()));
        }
    }

    private int countEnabledMods() {
        int n = 0;
        for (ModRow r : rows) {
            if (r.enabled) n++;
        }
        return n;
    }

    private void refreshAll() {
        refreshMods();
        refreshLog(true);
        updateStatusFromState();
    }

    private void refreshMods() {
        rows.clear();
        if (modModel != null) {
            modModel.setRowCount(0);
        }
        Path target = gameDir == null ? null : GameTarget.resolve(gameDir);
        if (target == null) {
            return;
        }
        try {
            Path sheepHome = gameDir.resolve("sheep-mod");
            if (!Files.isDirectory(sheepHome)) {
                return;
            }
            String sha = Hashes.sha256Hex(target);
            Adapter adapter = AdapterGenerator.resolveAdapter(gameDir, target, SheepManagerGui.class.getClassLoader());
            if (adapter == null) {
                ModRow row = new ModRow();
                row.id = "(game)";
                row.version = "";
                row.name = GameTarget.name(target);
                row.source = "";
                row.status = Messages.get("status.error", "unsupported " + GameTarget.name(target) + " sha256 " + sha);
                row.error = row.status;
                rows.add(row);
            } else {
                SheepLog log = SheepLog.silent();
                ModConfig config = ModConfig.load(sheepHome, log);
                ModResolution res = ModResolver.resolve(sheepHome, adapter, config, log);
                Set<String> seen = new LinkedHashSet<String>();
                for (ModManifest m : res.ordered) {
                    ModRow row = new ModRow();
                    row.id = m.id;
                    row.version = m.version;
                    row.name = m.name;
                    row.source = m.source.getFileName().toString();
                    row.enabled = true;
                    row.status = Messages.get("status.enabled");
                    rows.add(row);
                    seen.add(m.id);
                }
                for (Map.Entry<String, String> e : res.errors.entrySet()) {
                    if (seen.contains(e.getKey())) {
                        continue;
                    }
                    ModRow row = new ModRow();
                    row.id = e.getKey();
                    row.version = "";
                    row.name = "";
                    row.source = "";
                    row.enabled = false;
                    row.error = e.getValue();
                    row.status = Messages.get("status.error", e.getValue());
                    rows.add(row);
                    seen.add(e.getKey());
                }
                for (String disabledId : res.disabledByConfig) {
                    if (seen.contains(disabledId)) {
                        continue;
                    }
                    ModRow row = new ModRow();
                    row.id = disabledId;
                    row.enabled = false;
                    row.status = Messages.get("status.disabled");
                    ModManifest manifest = findManifest(sheepHome, disabledId);
                    if (manifest != null) {
                        row.version = manifest.version;
                        row.name = manifest.name;
                        row.source = manifest.source.getFileName().toString();
                    }
                    rows.add(row);
                    seen.add(disabledId);
                }
            }
            if (rows.isEmpty()) {
                ModRow row = new ModRow();
                row.id = "";
                row.name = Messages.get("status.noMods");
                rows.add(row);
            }
            if (modModel != null) {
                for (ModRow r : rows) {
                    modModel.addRow(new Object[]{
                            r.enabled ? "✓" : "✗", r.id, r.version, r.name, r.source, r.status});
                }
            }
        } catch (Throwable t) {
            ModRow row = new ModRow();
            row.id = "!";
            row.name = "Error";
            row.status = Messages.get("status.failed", t.getMessage());
            row.error = row.status;
            rows.add(row);
            if (modModel != null) {
                modModel.addRow(new Object[]{"✗", row.id, "", row.name, "", row.status});
            }
        }
    }

    private static ModManifest findManifest(Path sheepHome, String id) {
        try (java.nio.file.DirectoryStream<Path> stream = Files.newDirectoryStream(sheepHome)) {
            for (Path child : stream) {
                String name = child.getFileName().toString();
                if (name.startsWith(".")) continue;
                try {
                    if (Files.isDirectory(child) && Files.isRegularFile(child.resolve("mod.json"))) {
                        String text = new String(Files.readAllBytes(child.resolve("mod.json")), StandardCharsets.UTF_8);
                        ModManifest m = ModManifest.parse(child, false, text);
                        if (m.id.equals(id)) return m;
                    } else if (Files.isRegularFile(child) && ModResolver.isJarModFileName(name)) {
                        String text = ModManifest.readModJsonFromJar(child);
                        if (text != null) {
                            ModManifest m = ModManifest.parse(child, true, text);
                            if (m.id.equals(id)) return m;
                        }
                    }
                } catch (Exception ignored) {
                }
            }
        } catch (IOException ignored) {
        }
        return null;
    }

    private ModRow selectedRow() {
        if (modTable == null) return null;
        int i = modTable.getSelectedRow();
        if (i < 0 || i >= rows.size()) return null;
        ModRow r = rows.get(i);
        return (r.id == null || r.id.isEmpty() || "(game)".equals(r.id) || "!".equals(r.id)) ? null : r;
    }

    private Map<String, Object> loadConfigMap() {
        Path cfg = gameDir.resolve("sheep-mod").resolve("config.json");
        if (Files.isRegularFile(cfg)) {
            try {
                Map<String, Object> parsed = Json.parseObject(new String(Files.readAllBytes(cfg), StandardCharsets.UTF_8));
                if (parsed != null) return parsed;
            } catch (Exception ignored) {
            }
        }
        return new LinkedHashMap<String, Object>();
    }

    private void saveConfigMap(Map<String, Object> config) {
        Path cfg = gameDir.resolve("sheep-mod").resolve("config.json");
        try {
            Files.createDirectories(cfg.getParent());
            Files.write(cfg, Json.stringify(config, true).getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            showError(Messages.get("status.failed", e.getMessage()));
        }
    }

    @SuppressWarnings("unchecked")
    private List<String> stringList(Map<String, Object> root, String key) {
        Object raw = root.get(key);
        List<String> out = new ArrayList<String>();
        List<Object> arr = Json.asArray(raw);
        if (arr != null) {
            for (Object item : arr) {
                if (item instanceof String) out.add((String) item);
            }
        }
        return out;
    }

    private void setSelectedModEnabled(boolean enabled) {
        ModRow r = selectedRow();
        if (r == null) return;
        Map<String, Object> cfg = loadConfigMap();
        List<String> disabled = stringList(cfg, "disabled");
        List<String> order = stringList(cfg, "order");
        if (enabled) {
            disabled.remove(r.id);
        } else {
            if (!disabled.contains(r.id)) disabled.add(r.id);
            order.remove(r.id);
        }
        cfg.put("disabled", disabled);
        cfg.put("order", order);
        saveConfigMap(cfg);
        refreshAll();
    }

    private void moveSelectedMod(int delta) {
        ModRow r = selectedRow();
        if (r == null || !r.enabled) return;
        List<String> enabledIds = new ArrayList<String>();
        for (ModRow row : rows) {
            if (row.enabled && row.id != null && !row.id.isEmpty()) {
                enabledIds.add(row.id);
            }
        }
        int idx = enabledIds.indexOf(r.id);
        int target = idx + delta;
        if (idx < 0 || target < 0 || target >= enabledIds.size()) return;
        Collections.swap(enabledIds, idx, target);
        Map<String, Object> cfg = loadConfigMap();
        cfg.put("order", enabledIds);
        saveConfigMap(cfg);
        refreshAll();
        if (modTable != null) {
            for (int i = 0; i < rows.size(); i++) {
                if (r.id.equals(rows.get(i).id)) {
                    modTable.setRowSelectionInterval(i, i);
                    break;
                }
            }
        }
    }

    private void refreshLog(boolean force) {
        if (logArea == null || gameDir == null) return;
        Path log = gameDir.resolve("sheep-mod").resolve(".sheep").resolve("logs").resolve("latest.log");
        if (!Files.isRegularFile(log)) {
            if (force) {
                logArea.setText("latest.log not found: " + log);
                lastLogSize = -1L;
            }
            return;
        }
        try {
            long size = Files.size(log);
            if (!force && size == lastLogSize) {
                return;
            }
            lastLogSize = size;
            byte[] data = Files.readAllBytes(log);
            int max = 256 * 1024;
            int offset = Math.max(0, data.length - max);
            String text = new String(data, offset, data.length - offset, StandardCharsets.UTF_8);
            int caret = logArea.getCaretPosition();
            logArea.setText(text);
            logArea.setCaretPosition(Math.min(logArea.getDocument().getLength(), data.length > max ? caret : logArea.getDocument().getLength()));
        } catch (IOException ignored) {
        }
    }

    private void appendDiagnostics(String text) {
        if (diagArea == null) return;
        diagArea.append(text);
        if (!text.endsWith("\n")) diagArea.append("\n");
        diagArea.setCaretPosition(diagArea.getDocument().getLength());
    }

    private void showDiagnosticsAndSwitch(String text) {
        appendDiagnostics(text);
        if (tabs != null) tabs.setSelectedIndex(2);
    }

    private static String capture(Callable<Integer> action) {
        synchronized (CAPTURE_LOCK) {
            PrintStream oldOut = System.out;
            PrintStream oldErr = System.err;
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            PrintStream ps;
            try {
                ps = new PrintStream(buf, true, "UTF-8");
            } catch (Exception e) {
                ps = new PrintStream(buf, true);
            }
            System.setOut(ps);
            System.setErr(ps);
            try {
                int code = action.call();
                ps.flush();
                String out = new String(buf.toByteArray(), StandardCharsets.UTF_8);
                return out + "\n[exit " + code + "]\n";
            } catch (Throwable t) {
                ps.flush();
                String out = new String(buf.toByteArray(), StandardCharsets.UTF_8);
                return out + "\n[error] " + t + "\n";
            } finally {
                System.setOut(oldOut);
                System.setErr(oldErr);
            }
        }
    }

    private void runBackground(final String busyText, final Callable<String> task) {
        setStatus(busyText);
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                final String result = captureTask(task);
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        showDiagnosticsAndSwitch(result);
                        refreshAll();
                        setStatus(Messages.get("status.done"));
                    }
                });
            }
        }, "sheep-gui-worker");
        t.setDaemon(true);
        t.start();
    }

    private static String captureTask(Callable<String> task) {
        try {
            return task.call();
        } catch (Throwable t) {
            return "[error] " + t + "\n";
        }
    }

    private void doInstall() {
        applyDirField();
        if (!checkGameDir()) return;
        final Path dir = gameDir;
        runBackground(Messages.get("status.busy"), new Callable<String>() {
            @Override
            public String call() throws Exception {
                final Path payload;
                try {
                    payload = payloadArg != null && !payloadArg.trim().isEmpty()
                            ? Paths.get(payloadArg).toAbsolutePath().normalize()
                            : InstallerMain.resolvePayload(null);
                } catch (Exception e) {
                    return Messages.get("status.noPayload") + "\n" + e.getMessage() + "\n";
                }
                return capture(new Callable<Integer>() {
                    @Override
                    public Integer call() throws Exception {
                        return InstallerMain.install(dir, payload);
                    }
                });
            }
        });
    }

    private void doDoctor() {
        applyDirField();
        if (!checkGameDir()) return;
        final Path dir = gameDir;
        runBackground(Messages.get("status.busy"), new Callable<String>() {
            @Override
            public String call() throws Exception {
                return capture(new Callable<Integer>() {
                    @Override
                    public Integer call() throws Exception {
                        return InstallerMain.doctor(dir);
                    }
                });
            }
        });
    }

    private void doReport() {
        applyDirField();
        if (!checkGameDir()) return;
        final Path dir = gameDir;
        runBackground(Messages.get("status.busy"), new Callable<String>() {
            @Override
            public String call() throws Exception {
                Path out = DiagnosticReport.write(dir, null);
                return Messages.get("status.reportSaved", out.toString());
            }
        });
    }

    private void doUninstall() {
        applyDirField();
        if (!checkGameDir()) return;
        int answer = JOptionPane.showConfirmDialog(this, Messages.get("dialog.uninstall.msg"),
                Messages.get("dialog.uninstall.title"), JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) return;
        final Path dir = gameDir;
        runBackground(Messages.get("status.busy"), new Callable<String>() {
            @Override
            public String call() throws Exception {
                return capture(new Callable<Integer>() {
                    @Override
                    public Integer call() throws Exception {
                        return InstallerMain.uninstall(dir, false);
                    }
                });
            }
        });
    }

    private void doCheckUpdate() {
        applyDirField();
        if (!checkGameDir()) return;
        final Path dir = gameDir;
        setStatus(Messages.get("status.busy"));
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                final UpdateChecker.Result r = UpdateChecker.check(dir, true);
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        String msg;
                        if (!r.configured) {
                            msg = Messages.get("status.noUpdateSource");
                        } else if (r.message != null && r.message.startsWith("update check failed")) {
                            msg = Messages.get("status.updateError", r.message);
                        } else if (r.available) {
                            msg = Messages.get("status.updateAvailable", r.latest, r.current);
                            if (!r.url.isEmpty()) msg += "\n" + r.url;
                            if (!r.notes.isEmpty()) msg += "\n" + r.notes;
                        } else if (r.message != null && r.message.startsWith("invalid version")) {
                            msg = Messages.get("status.updateError", r.message);
                        } else {
                            msg = Messages.get("status.upToDate", r.current);
                        }
                        appendDiagnostics(msg);
                        tabs.setSelectedIndex(2);
                        JOptionPane.showMessageDialog(SheepManagerGui.this, msg, Messages.get("button.checkUpdate"), JOptionPane.INFORMATION_MESSAGE);
                        setStatus(Messages.get("status.done"));
                    }
                });
            }
        }, "sheep-update-worker");
        t.setDaemon(true);
        t.start();
    }

    private void launchGame(boolean debug, boolean safe) {
        applyDirField();
        if (!checkGameDir()) return;
        boolean windows = System.getProperty("os.name", "").toLowerCase().contains("win");
        String scriptName;
        if (safe) {
            scriptName = windows ? "sheep-safe-mode.bat" : "sheep-safe-mode.sh";
        } else if (debug) {
            scriptName = windows ? "sheep-play-debug.bat" : "sheep-play-debug.sh";
        } else {
            scriptName = windows ? "sheep-play.bat" : "sheep-play.sh";
        }
        Path script = gameDir.resolve("sheep-mod").resolve(".sheep").resolve("bin").resolve(scriptName);
        if (!Files.isRegularFile(script)) {
            showError("Launch script not found: " + script + "\n" + Messages.get("status.notInstalled"));
            return;
        }
        try {
            ProcessBuilder pb;
            if (windows) {
                pb = new ProcessBuilder("cmd.exe", "/c", "start", "", script.toString());
            } else {
                pb = new ProcessBuilder("bash", script.toString());
            }
            pb.directory(gameDir.toFile());
            pb.inheritIO();
            pb.start();
            setStatus(Messages.get("status.done"));
        } catch (IOException e) {
            showError(Messages.get("status.failed", e.getMessage()));
        }
    }

    private void openModsDir() {
        applyDirField();
        if (!checkGameDir()) return;
        Path mods = gameDir.resolve("sheep-mod");
        try {
            Files.createDirectories(mods);
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(mods.toFile());
            } else {
                appendDiagnostics("Mods directory: " + mods);
                tabs.setSelectedIndex(2);
            }
        } catch (Exception e) {
            showError(Messages.get("status.failed", e.getMessage()));
        }
    }

    private boolean checkGameDir() {
        if (gameDir == null || GameTarget.resolve(gameDir) == null) {
            showError(Messages.get("status.noGame"));
            return false;
        }
        return true;
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, Messages.get("app.title"), JOptionPane.ERROR_MESSAGE);
    }
}
