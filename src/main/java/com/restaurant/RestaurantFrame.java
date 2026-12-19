package com.restaurant;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class RestaurantFrame extends JFrame {
    // Theme: warm paper, one deep maroon accent, hairline rules, small type with air.
    // (The older colour names are kept so the rest of the screen code reads the same.)
    private static final Color INK = UiKit.INK;
    private static final Color MUTED = UiKit.MUTED;
    private static final Color FAINT = UiKit.FAINT;
    private static final Color CANVAS = UiKit.PAPER;
    private static final Color SURFACE = UiKit.PAPER;
    private static final Color RED = UiKit.MAROON;
    private static final Color RED_DARK = UiKit.MAROON_DEEP;
    private static final Color GREEN = UiKit.MAROON;
    private static final Color GREEN_LIGHT = UiKit.SELECT;
    private static final Color ORANGE = UiKit.MUTED;
    private static final Color BORDER = UiKit.HAIR;
    private static final Color KEY_BG = UiKit.PAPER;

    /** The MIRAGE logo, read from the jar's resources once. */
    private static java.awt.Image brandImage() {
        java.net.URL url = RestaurantFrame.class.getResource("/mirage-logo.png");
        return url == null ? null : new javax.swing.ImageIcon(url).getImage();
    }

    private static javax.swing.ImageIcon brandIcon(int size) {
        java.awt.Image image = brandImage();
        if (image == null) {
            return null;
        }
        return new javax.swing.ImageIcon(
                image.getScaledInstance(size, size, java.awt.Image.SCALE_SMOOTH));
    }
    private static final String DASHBOARD = "dashboard";
    private static final String MENU = "menu";
    private static final String ORDER = "order";
    private static final String HISTORY = "history";

    static {
        UiKit.install();
    }

    private final RestaurantRepository repository;
    private final RestaurantRepository.Employee employee;
    private final BigDecimal taxRate;
    private final Map<Long, Integer> cart = new LinkedHashMap<>();
    private final Map<String, JButton> navigationButtons = new LinkedHashMap<>();
    private final CardLayout pageLayout = new CardLayout();
    private final JPanel pageContainer = new JPanel(pageLayout);
    private final JLabel pageTitle = new JLabel();
    private final JLabel pageSubtitle = new JLabel();
    private final JLabel cartSubtotal = new JLabel("0.00");
    private List<RestaurantRepository.MenuItem> menuItems = List.of();
    private List<RestaurantRepository.OrderSummary> orders = List.of();

    private final DefaultTableModel menuModel =
            model("ITEM", "GROUP", "CATEGORY", "DESCRIPTION", "PRICE", "STATUS");
    private final DefaultTableModel orderMenuModel =
            model("ITEM", "GROUP", "CATEGORY", "DESCRIPTION", "PRICE", "STATUS");
    private final DefaultTableModel cartModel =
            model("ITEM", "QUANTITY", "UNIT PRICE", "TOTAL");
    private final DefaultTableModel historyModel =
            model("ORDER", "TYPE", "CASHIER", "DATE", "STATUS", "TOTAL");
    private final DefaultTableModel recentModel =
            model("ORDER", "STATUS", "TOTAL");
    private final JTable menuTable = sizeMenuTable(createTable(menuModel));
    private final JTable orderMenuTable = createTable(orderMenuModel);
    private final JTable cartTable = createTable(cartModel);
    private final JTable historyTable = createTable(historyModel);
    private final JTable recentTable = createTable(recentModel);
    private final JSpinner quantity = new JSpinner(new SpinnerNumberModel(1, 1, 999, 1));
    private final JTextField historySearch = new JTextField(20);
    private PosPage posPage;
    private final JLabel clockLabel = new JLabel();
    private final JLabel dateLabel = new JLabel();
    private final JLabel statusRight = new JLabel(" ");
    private final BarChart barChart = new BarChart();
    private final TopDishesPanel topDishes = new TopDishesPanel();
    private final JLabel totalOrdersValue = new JLabel("—");
    private final JLabel openOrdersValue = new JLabel("—");
    private final JLabel menuItemsValue = new JLabel("—");
    private final JLabel revenueValue = new JLabel("—");

    RestaurantFrame(RestaurantRepository repository, RestaurantRepository.Employee employee,
                    BigDecimal taxRate) throws SQLException {
        this.repository = repository;
        this.employee = employee;
        this.taxRate = taxRate;

        setTitle("MIRAGE | Restaurant Management");
        java.awt.Image brand = brandImage();
        if (brand != null) {
            setIconImage(brand);
        }
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 700));
        setSize(1280, 820);
        setLocationRelativeTo(null);
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(CANVAS);
        root.add(createSidebar(), BorderLayout.WEST);
        root.add(createMainArea(), BorderLayout.CENTER);
        setContentPane(root);

        refreshMenu();
        refreshHistory();
        refreshDashboard();
        // v6: the app opens straight on the point-of-sale screen for every role.
        navigateTo(ORDER);
    }

    private JPanel createSidebar() {
        JPanel side = new JPanel();
        side.setLayout(new javax.swing.BoxLayout(side, javax.swing.BoxLayout.Y_AXIS));
        side.setBackground(RED_DARK);
        side.setPreferredSize(new Dimension(244, 0));
        side.setBorder(UiKit.pad(18, 12, 12, 12));

        JPanel brand = new JPanel();
        brand.setOpaque(false);
        brand.setLayout(new javax.swing.BoxLayout(brand, javax.swing.BoxLayout.Y_AXIS));
        brand.setAlignmentX(LEFT_ALIGNMENT);
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        brand.setBorder(UiKit.pad(4, 10, 18, 10));
        JLabel mark = new JLabel("MIRAGE");
        mark.setFont(UiKit.displaySerif(24, Font.PLAIN));
        mark.setForeground(UiKit.DARK_TEXT);
        mark.setAlignmentX(LEFT_ALIGNMENT);
        JLabel sub = new JLabel("RESTAURANT POS");
        sub.setFont(UiKit.tracked(9, Font.BOLD, 0.18f));
        sub.setForeground(UiKit.DARK_MUTED);
        sub.setAlignmentX(LEFT_ALIGNMENT);
        brand.add(mark);
        brand.add(javax.swing.Box.createVerticalStrut(5));
        brand.add(sub);
        side.add(brand);

        if (employee.isAdmin()) {
            side.add(sidebarSection("OVERVIEW"));
            side.add(navItem("overview", "Dashboard", DASHBOARD));
            side.add(javax.swing.Box.createVerticalStrut(10));
        }
        side.add(sidebarSection("OPERATIONS"));
        side.add(navItem("cart", "New order", ORDER));
        side.add(navItem("orders", "Orders", HISTORY));
        side.add(javax.swing.Box.createVerticalStrut(10));
        side.add(sidebarSection("CATALOG"));
        side.add(navItem("menu", "Menu", MENU));

        side.add(javax.swing.Box.createVerticalGlue());
        side.add(sidebarFooter());
        return side;
    }

    private JPanel sidebarSection(String text) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.setAlignmentX(LEFT_ALIGNMENT);
        panel.setBorder(UiKit.pad(6, 12, 4, 12));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        JLabel label = new JLabel(text);
        label.setFont(UiKit.tracked(9, Font.BOLD, 0.14f));
        label.setForeground(new Color(0x8A6252));
        panel.add(label, BorderLayout.WEST);
        return panel;
    }

    private JButton navItem(String glyph, String label, String key) {
        UiKit.Nav button = new UiKit.Nav(glyph, label);
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.addActionListener(event -> navigateTo(key));
        styleKey(button, false);
        navigationButtons.put(key, button);
        return button;
    }

    private JPanel sidebarFooter() {
        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new javax.swing.BoxLayout(footer, javax.swing.BoxLayout.Y_AXIS));
        footer.setAlignmentX(LEFT_ALIGNMENT);
        footer.setBorder(UiKit.pad(10, 0, 0, 0));

        JPanel who = new JPanel(new BorderLayout(10, 0));
        who.setOpaque(false);
        who.setAlignmentX(LEFT_ALIGNMENT);
        who.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        who.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiKit.DARK_HAIR),
                UiKit.pad(12, 10, 10, 10)));
        who.add(avatar(30), BorderLayout.WEST);
        JPanel names = new JPanel(new GridLayout(0, 1, 0, 2));
        names.setOpaque(false);
        JLabel name = new JLabel(employee.fullName());
        name.setFont(UiKit.semi(12));
        name.setForeground(UiKit.DARK_TEXT);
        JLabel role = new JLabel(employee.role().toUpperCase());
        role.setFont(UiKit.tracked(9, Font.BOLD, 0.14f));
        role.setForeground(UiKit.DARK_MUTED);
        names.add(name);
        names.add(role);
        who.add(names, BorderLayout.CENTER);
        footer.add(who);

        UiKit.Nav exit = new UiKit.Nav("exit", "Sign out");
        exit.setAlignmentX(LEFT_ALIGNMENT);
        exit.addActionListener(event -> {
            if (JOptionPane.showConfirmDialog(this, "Sign out of MIRAGE?", "Sign out",
                    JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                System.exit(0);
            }
        });
        footer.add(exit);
        return footer;
    }

    /** The mute switch lives in the top bar, on by default, and remembers its state. */
    private JComponent soundToggle() {
        JButton toggle = new JButton() {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(128, 36);
            }

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                float hover = UiKit.hoverOf(this);
                boolean on = UiKit.soundEnabled();
                java.awt.geom.RoundRectangle2D shape =
                        new java.awt.geom.RoundRectangle2D.Float(1f, 1f, w - 2f, h - 2f, 16f, 16f);
                g.setColor(UiKit.mix(UiKit.PAPER_CARD, java.awt.Color.WHITE, hover * 0.8f));
                g.fill(shape);
                g.setColor(UiKit.mix(UiKit.FRAME, UiKit.FRAME_HOVER, hover));
                g.setStroke(new java.awt.BasicStroke(2f));
                g.draw(new java.awt.geom.RoundRectangle2D.Float(2f, 2f, w - 4f, h - 4f, 16f, 16f));
                UiKit.icon(g, on ? "sound" : "mute", 13, h / 2 - 8, 16, on ? UiKit.MAROON : UiKit.MUTED);
                g.setFont(UiKit.tracked(10, Font.BOLD, 0.03f));
                g.setColor(on ? UiKit.INK : UiKit.MUTED);
                java.awt.FontMetrics metrics = g.getFontMetrics();
                String label = on ? "Sound on" : "Muted";
                g.drawString(label, 38, (h + metrics.getAscent() - metrics.getDescent()) / 2f);
                g.dispose();
            }
        };
        toggle.setOpaque(false);
        toggle.setContentAreaFilled(false);
        toggle.setBorderPainted(false);
        toggle.setFocusPainted(false);
        toggle.setBorder(UiKit.pad(0, 0, 0, 0));
        toggle.setToolTipText("Interface sounds");
        toggle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        toggle.addActionListener(event -> {
            UiKit.setSoundEnabled(!UiKit.soundEnabled());
            UiKit.tick();
            toggle.repaint();
        });
        UiKit.hoverable(toggle);
        return toggle;
    }

    private JComponent avatar(int size) {
        JComponent avatar = new JComponent() {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(UiKit.CREAM);
                g.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                UiKit.paintCentred(g, initials(employee.fullName()), getWidth() / 2,
                        getHeight() / 2, UiKit.tracked(11, Font.BOLD, 0.04f), UiKit.INK);
                g.dispose();
            }
        };
        avatar.setPreferredSize(new Dimension(size, size));
        avatar.setMinimumSize(new Dimension(size, size));
        avatar.setMaximumSize(new Dimension(size, size));
        return avatar;
    }

    private JComponent verticalRule(int height) {
        JPanel rule = new JPanel();
        rule.setOpaque(false);
        rule.setPreferredSize(new Dimension(1, height));
        rule.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, UiKit.HAIR));
        return rule;
    }

    private static String soundLabel() {
        return UiKit.soundEnabled() ? "Sound on" : "Sound off";
    }

    private void updateClock() {
        clockLabel.setText(java.time.LocalTime.now().withSecond(0).withNano(0).toString());
        dateLabel.setText(java.time.format.DateTimeFormatter
                .ofPattern("EEE d MMM yyyy", java.util.Locale.ENGLISH)
                .format(java.time.LocalDate.now()));
    }

    private JPanel createStatusBar() {
        JPanel status = new JPanel(new BorderLayout());
        status.setBackground(UiKit.PAPER_CARD);
        status.setBorder(BorderFactory.createCompoundBorder(
                UiKit.hairTop(), UiKit.pad(5, 24, 5, 24)));
        JLabel left = new JLabel("Signed in as " + employee.fullName() + "  \u00B7  " + employee.role());
        left.setForeground(UiKit.FAINT);
        left.setFont(UiKit.font(10, Font.PLAIN));
        statusRight.setForeground(UiKit.FAINT);
        statusRight.setFont(UiKit.mono(10, Font.PLAIN));
        status.add(left, BorderLayout.WEST);
        status.add(statusRight, BorderLayout.EAST);
        return status;
    }

    private void addFunctionKey(JPanel bar, String label, String key) {
        UiKit.Nav button = new UiKit.Nav(null, label);
        button.addActionListener(event -> navigateTo(key));
        styleKey(button, false);
        navigationButtons.put(key, button);
        bar.add(button);
    }

    private static void styleKey(JButton button, boolean active) {
        if (button instanceof UiKit.Nav nav) {
            nav.setActive(active);
        }
    }

    private JPanel createMainArea() {
        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(CANVAS);
        main.add(createTopBar(), BorderLayout.NORTH);

        pageContainer.setBackground(CANVAS);
        pageContainer.setBorder(UiKit.pad(20, 24, 16, 24));
        pageContainer.add(UiKit.wrap(createDashboardPage()), DASHBOARD);
        pageContainer.add(UiKit.wrap(createMenuPage()), MENU);
        posPage = new PosPage(repository, employee, taxRate, () -> runAction(() -> {
            refreshHistory();
            refreshDashboard();
        }));
        pageContainer.add(UiKit.wrap(posPage), ORDER);
        pageContainer.add(UiKit.wrap(createHistoryPage()), HISTORY);
        main.add(pageContainer, BorderLayout.CENTER);
        main.add(createStatusBar(), BorderLayout.SOUTH);
        return main;
    }

    private JPanel createTopBar() {
        JPanel top = new JPanel(new BorderLayout(20, 0));
        top.setBackground(UiKit.PAPER_CARD);
        top.setBorder(BorderFactory.createCompoundBorder(
                UiKit.hairBottom(), UiKit.pad(12, 24, 12, 24)));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new javax.swing.BoxLayout(titles, javax.swing.BoxLayout.Y_AXIS));
        pageTitle.setFont(UiKit.heading(30));
pageTitle.setBorder(UiKit.pad(3, 0, 2, 0));
        pageTitle.setForeground(INK);
        pageTitle.setAlignmentX(LEFT_ALIGNMENT);
        pageSubtitle.setFont(UiKit.regular(12));
        pageSubtitle.setForeground(MUTED);
        pageSubtitle.setAlignmentX(LEFT_ALIGNMENT);
        titles.add(pageTitle);
        titles.add(javax.swing.Box.createVerticalStrut(3));
        titles.add(pageSubtitle);
        top.add(titles, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        right.setOpaque(false);

        JPanel clock = new JPanel(new GridLayout(0, 1, 0, 1));
        clock.setOpaque(false);
        clockLabel.setFont(UiKit.mono(12, Font.BOLD));
        clockLabel.setForeground(INK);
        clockLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        dateLabel.setFont(UiKit.font(10, Font.PLAIN));
        dateLabel.setForeground(MUTED);
        dateLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        clock.add(clockLabel);
        clock.add(dateLabel);
        right.add(soundToggle());
        right.add(clock);
        right.add(verticalRule(24));
        right.add(avatar(28));

        JPanel names = new JPanel(new GridLayout(0, 1, 0, 1));
        names.setOpaque(false);
        JLabel name = new JLabel(employee.fullName());
        name.setFont(UiKit.semi(11));
        name.setForeground(INK);
        JLabel role = new JLabel(employee.role());
        role.setFont(UiKit.font(10, Font.PLAIN));
        role.setForeground(MUTED);
        names.add(name);
        names.add(role);
        right.add(names);

        top.add(right, BorderLayout.EAST);
        updateClock();
        new javax.swing.Timer(15_000, event -> updateClock()).start();
        return top;
    }

    private JPanel createDashboardPage() {
        JPanel page = new JPanel(new BorderLayout(0, 16));
        page.setOpaque(false);
        page.add(createStatisticsRow(), BorderLayout.NORTH);
        page.add(createDashboardBottom(), BorderLayout.CENTER);
        return page;
    }

    private JPanel createStatisticsRow() {
        JPanel cards = new JPanel(new GridLayout(1, 4, 16, 0));
        cards.setOpaque(false);
        cards.add(statCard("Total orders", totalOrdersValue, "All recorded orders"));
        cards.add(statCard("Open orders", openOrdersValue, "Awaiting payment"));
        cards.add(statCard("Available items", menuItemsValue, "On the menu today"));
        cards.add(statCard("Paid revenue", revenueValue, "Collected to date"));
        return cards;
    }

    private JPanel statCard(String title, JLabel value, String hint) {
        JPanel card = new UiKit.Card(new BorderLayout(0, 6), 18, true);
        card.setBorder(UiKit.pad(16, 20, 16, 20));
        card.setPreferredSize(new Dimension(0, 104));

        JLabel heading = new JLabel(title.toUpperCase());
        heading.setFont(UiKit.tracked(9, Font.BOLD, 0.12f));
        heading.setForeground(UiKit.DARK_MUTED);
        value.setFont(UiKit.displaySerif(34, Font.PLAIN));
        value.setForeground(UiKit.DARK_TEXT);
        JLabel note = new JLabel(hint);
        note.setFont(UiKit.font(11, Font.PLAIN));
        note.setForeground(UiKit.mix(UiKit.DARK_MUTED, UiKit.DARK_TEXT, 0.55f));

        JPanel body = new JPanel(new BorderLayout(0, 1));
        body.setOpaque(false);
        body.add(value, BorderLayout.NORTH);
        body.add(note, BorderLayout.SOUTH);

        card.add(heading, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JPanel createDashboardBottom() {
        JPanel bottom = new JPanel(new java.awt.GridBagLayout());
        bottom.setOpaque(false);

        java.awt.GridBagConstraints chartSlot = new java.awt.GridBagConstraints();
        chartSlot.gridx = 0;
        chartSlot.weightx = 1.55;
        chartSlot.weighty = 1;
        chartSlot.fill = java.awt.GridBagConstraints.BOTH;
        chartSlot.insets = new java.awt.Insets(0, 0, 0, 16);
        JPanel chart = sectionCard("Revenue, last 7 days", "Paid per day");
        chart.add(barChart, BorderLayout.CENTER);
        bottom.add(chart, chartSlot);

        java.awt.GridBagConstraints dishesSlot = new java.awt.GridBagConstraints();
        dishesSlot.gridx = 1;
        dishesSlot.weightx = 1;
        dishesSlot.weighty = 1;
        dishesSlot.fill = java.awt.GridBagConstraints.BOTH;
        dishesSlot.insets = new java.awt.Insets(0, 0, 0, 16);
        JPanel top = sectionCard("Top sellers", "By quantity sold");
        top.add(topDishes, BorderLayout.CENTER);
        bottom.add(top, dishesSlot);

        java.awt.GridBagConstraints recentSlot = new java.awt.GridBagConstraints();
        recentSlot.gridx = 2;
        recentSlot.weightx = 1.25;
        recentSlot.weighty = 1;
        recentSlot.fill = java.awt.GridBagConstraints.BOTH;
        JPanel recent = sectionCard("Recent orders", "Latest activity");
        UiKit.compactTable(recentTable);
        recentTable.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        recentTable.getColumnModel().getColumn(0).setPreferredWidth(66);
        recentTable.getColumnModel().getColumn(0).setMinWidth(58);
        recentTable.getColumnModel().getColumn(1).setPreferredWidth(74);
        recentTable.getColumnModel().getColumn(1).setMinWidth(64);
        recentTable.getColumnModel().getColumn(2).setPreferredWidth(65);
        recentTable.getColumnModel().getColumn(2).setMinWidth(56);
        JPanel recentTableWrap = snapTableScroll(recentTable);
        recentTableWrap.setPreferredSize(new Dimension(220, 190));
        recent.add(recentTableWrap, BorderLayout.CENTER);
        JButton seeAll = UiKit.ghostMaroon("View all orders");
        seeAll.addActionListener(event -> navigateTo(HISTORY));
        JPanel link = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        link.setOpaque(false);
        link.setBorder(UiKit.pad(6, 0, 0, 0));
        link.add(seeAll);
        recent.add(link, BorderLayout.SOUTH);
        bottom.add(recent, recentSlot);
        return bottom;
    }

    private JPanel createMenuPage() {
        JPanel page = new JPanel(new BorderLayout());
        page.setOpaque(false);

        JPanel card = new UiKit.Card(new BorderLayout(0, 0));
        JPanel bar = new JPanel(new BorderLayout(16, 0));
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiKit.HAIR),
                UiKit.pad(10, 14, 10, 14)));

        JLabel count = new JLabel("Menu items and availability");
        count.setFont(UiKit.font(11, Font.PLAIN));
        count.setForeground(FAINT);
        bar.add(count, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton refresh = UiKit.secondary("Refresh");
        refresh.addActionListener(event -> runAction(this::refreshMenu));
        actions.add(refresh);
        if (employee.isAdmin()) {
            JButton add = UiKit.primary("Add item");
            add.addActionListener(event -> addMenuItem());
            JButton toggle = UiKit.secondary("Availability");
            toggle.addActionListener(event -> toggleAvailability());
            JButton group = UiKit.secondary("Change group");
            group.addActionListener(event -> changeMenuItemGroup());
            JButton starter = UiKit.secondary("Starter menu");
            starter.addActionListener(event -> loadStarterMenu());
            JButton cashier = UiKit.secondary("Add cashier");
            cashier.addActionListener(event -> addCashier());
            actions.add(add);
            actions.add(toggle);
            actions.add(group);
            actions.add(starter);
            actions.add(cashier);
        }
        bar.add(actions, BorderLayout.CENTER);
        card.add(bar, BorderLayout.NORTH);
        card.add(snapTableScroll(menuTable), BorderLayout.CENTER);
        page.add(card, BorderLayout.CENTER);
        return page;
    }

    private JPanel createOrderPage() {
        JPanel page = new JPanel(new BorderLayout(0, 18));
        page.setOpaque(false);
        JPanel heading = pageHeading("Create an order", "Select dishes, set quantities, and save the order.");

        JPanel columns = new JPanel(new GridLayout(1, 2, 16, 0));
        columns.setOpaque(false);
        JPanel menuCard = sectionCard("Available dishes", "Choose an item and add it to the order.");
        menuCard.add(tableScroll(orderMenuTable), BorderLayout.CENTER);
        JPanel selection = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 0));
        selection.setOpaque(false);
        JLabel quantityLabel = new JLabel("Quantity");
        quantityLabel.setForeground(MUTED);
        selection.add(quantityLabel);
        quantity.setPreferredSize(new Dimension(76, 36));
        selection.add(quantity);
        JButton addToOrder = primaryButton("+  Add item");
        addToOrder.addActionListener(event -> addSelectedItem());
        selection.add(addToOrder);
        menuCard.add(selection, BorderLayout.SOUTH);
        columns.add(menuCard);

        JPanel orderCard = sectionCard("Your order", "Review the items before saving.");
        orderCard.add(tableScroll(cartTable), BorderLayout.CENTER);
        JPanel orderFooter = new JPanel(new BorderLayout(0, 10));
        orderFooter.setOpaque(false);
        JPanel totals = new JPanel(new BorderLayout());
        totals.setOpaque(false);
        JLabel subtotalLabel = new JLabel("Subtotal  ·  Tax " + taxRate.multiply(BigDecimal.valueOf(100))
                .stripTrailingZeros().toPlainString() + "%");
        subtotalLabel.setForeground(MUTED);
        cartSubtotal.setFont(UiKit.font(18, Font.BOLD));
        cartSubtotal.setForeground(INK);
        totals.add(subtotalLabel, BorderLayout.WEST);
        totals.add(cartSubtotal, BorderLayout.EAST);
        JPanel orderActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        orderActions.setOpaque(false);
        JButton remove = secondaryButton("Remove item");
        remove.addActionListener(event -> removeSelectedCartItem());
        JButton create = primaryButton("Save order");
        create.addActionListener(event -> createOrder());
        orderActions.add(remove);
        orderActions.add(create);
        orderFooter.add(totals, BorderLayout.NORTH);
        orderFooter.add(orderActions, BorderLayout.SOUTH);
        orderCard.add(orderFooter, BorderLayout.SOUTH);
        columns.add(orderCard);

        page.add(heading, BorderLayout.NORTH);
        page.add(columns, BorderLayout.CENTER);
        return page;
    }

    private JPanel createHistoryPage() {
        JPanel page = new JPanel(new BorderLayout());
        page.setOpaque(false);

        JPanel card = new UiKit.Card(new BorderLayout(0, 0));
        JPanel bar = new JPanel(new BorderLayout(16, 0));
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiKit.HAIR),
                UiKit.pad(10, 14, 10, 14)));

        JPanel search = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        search.setOpaque(false);
        UiKit.field(historySearch);
        historySearch.setPreferredSize(new Dimension(260, 34));
        historySearch.setToolTipText("Search by order number or employee name");
        historySearch.addActionListener(event -> runAction(this::refreshHistory));
        JButton find = UiKit.secondary("Search");
        find.addActionListener(event -> runAction(this::refreshHistory));
        JButton clear = UiKit.quiet("Clear");
        clear.addActionListener(event -> {
            historySearch.setText("");
            runAction(this::refreshHistory);
        });
        search.add(historySearch);
        search.add(find);
        search.add(clear);
        bar.add(search, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton receiptButton = UiKit.secondary("Receipt");
        receiptButton.addActionListener(event -> {
            int row = historyTable.getSelectedRow();
            if (row < 0 || row >= orders.size()) {
                showMessage("Select an order first.", JOptionPane.WARNING_MESSAGE);
                return;
            }
            PosPage.showReceipt(this, repository, orders.get(row).id());
        });
        JButton pay = UiKit.primary("Record payment");
        pay.addActionListener(event -> paySelectedOrder());
        actions.add(receiptButton);
        actions.add(pay);
        bar.add(actions, BorderLayout.EAST);

        historyTable.getColumnModel().getColumn(0).setPreferredWidth(80);
        historyTable.getColumnModel().getColumn(1).setPreferredWidth(140);
        historyTable.getColumnModel().getColumn(2).setPreferredWidth(160);
        historyTable.getColumnModel().getColumn(3).setPreferredWidth(200);
        historyTable.getColumnModel().getColumn(4).setPreferredWidth(120);
        historyTable.getColumnModel().getColumn(5).setPreferredWidth(120);
        card.add(bar, BorderLayout.NORTH);
        card.add(snapTableScroll(historyTable), BorderLayout.CENTER);
        page.add(card, BorderLayout.CENTER);
        return page;
    }

    private JPanel pageHeading(String title, String subtitle) {
        JPanel heading = new JPanel(new BorderLayout(0, 0));
        heading.setOpaque(false);
        heading.setPreferredSize(new Dimension(0, 0));
        return heading;
    }

    private JPanel sectionCard(String title, String subtitle) {
        JPanel card = new UiKit.Card(new BorderLayout(0, 10));
        card.setBorder(UiKit.pad(14, 16, 14, 16));
        JPanel heading = new JPanel(new BorderLayout(0, 2));
        heading.setOpaque(false);
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(UiKit.heading(18));
titleLabel.setBorder(UiKit.pad(3, 0, 2, 0));
        titleLabel.setForeground(INK);
        JLabel subtitleLabel = new JLabel(subtitle);
        subtitleLabel.setFont(UiKit.regular(12));
        subtitleLabel.setForeground(FAINT);
        heading.add(titleLabel, BorderLayout.NORTH);
        heading.add(subtitleLabel, BorderLayout.SOUTH);
        card.add(heading, BorderLayout.NORTH);
        return card;
    }

    private void navigateTo(String requested) {
        // Cashiers never see the Overview screen, even if it is requested.
        final String key = (DASHBOARD.equals(requested) && !employee.isAdmin()) ? ORDER : requested;
        pageLayout.show(pageContainer, key);
        String title;
        String subtitle;
        switch (key) {
            case MENU -> {
                title = "Menu";
                subtitle = "Prices, categories and availability";
            }
            case ORDER -> {
                posPage.refreshTables();
                title = "New order";
                subtitle = "Pick items, set quantities, take payment";
            }
            case HISTORY -> {
                title = "Orders";
                subtitle = "Search, review and settle past orders";
            }
            default -> {
                title = "Dashboard";
                subtitle = "Sales, stock and recent activity";
            }
        }
        pageTitle.setText(title);
        pageSubtitle.setText(subtitle);
        navigationButtons.forEach((buttonKey, button) -> styleKey(button, buttonKey.equals(key)));
    }

    private void refreshMenu() throws SQLException {
        menuItems = repository.listMenuItems(employee.isAdmin());
        menuModel.setRowCount(0);
        orderMenuModel.setRowCount(0);
        for (RestaurantRepository.MenuItem item : menuItems) {
            Object[] row = {
                    item.name(), RestaurantRepository.sectionLabel(item.section()),
                    item.category(), item.description(),
                    money(item.price()), item.available() ? "Available" : "Unavailable"
            };
            menuModel.addRow(row);
            if (item.available()) {
                orderMenuModel.addRow(row);
            }
        }
        refreshCart();
        if (posPage != null) {
            posPage.setMenu(menuItems);
        }
        refreshDashboard();
    }

    private void refreshHistory() throws SQLException {
        orders = repository.listOrders(historySearch.getText());
        historyModel.setRowCount(0);
        for (RestaurantRepository.OrderSummary order : orders) {
            historyModel.addRow(new Object[]{
                    "#" + order.id(), order.type(), order.employee(), order.date(),
                    order.status(), money(order.total())
            });
        }
        refreshRecentOrders();
    }

    private void refreshDashboard() throws SQLException {
        RestaurantRepository.DashboardStats stats = repository.getDashboardStats();
        totalOrdersValue.setText(Long.toString(stats.totalOrders()));
        openOrdersValue.setText(Long.toString(stats.openOrders()));
        menuItemsValue.setText(Long.toString(stats.availableItems()));
        revenueValue.setText(money(stats.paidRevenue()));
        statusRight.setText("Open orders: " + stats.openOrders() + "     Tax: "
                + taxRate.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString() + "%");
        barChart.setData(repository.revenueLastDays(7));
        topDishes.setData(repository.topDishes(5));
        refreshRecentOrders();
    }

    private void refreshRecentOrders() throws SQLException {
        List<RestaurantRepository.OrderSummary> latest = repository.listOrders("");
        recentModel.setRowCount(0);
        for (RestaurantRepository.OrderSummary order : latest.stream().limit(9).toList()) {
            recentModel.addRow(new Object[]{
                    "#" + order.id(), order.status(), money(order.total())
            });
        }
    }

    private void addSelectedItem() {
        int row = orderMenuTable.getSelectedRow();
        List<RestaurantRepository.MenuItem> availableItems =
                menuItems.stream().filter(RestaurantRepository.MenuItem::available).toList();
        if (row < 0 || row >= availableItems.size()) {
            showMessage("Select a menu item first.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        RestaurantRepository.MenuItem item = availableItems.get(row);
        cart.merge(item.id(), (Integer) quantity.getValue(), Integer::sum);
        refreshCart();
    }

    private void refreshCart() {
        cartModel.setRowCount(0);
        BigDecimal subtotal = BigDecimal.ZERO;
        for (Map.Entry<Long, Integer> entry : cart.entrySet()) {
            menuItems.stream()
                    .filter(item -> item.id() == entry.getKey())
                    .findFirst()
                    .ifPresent(item -> {
                        BigDecimal lineTotal = item.price().multiply(BigDecimal.valueOf(entry.getValue()));
                        cartModel.addRow(new Object[]{
                                item.name(), entry.getValue(), money(item.price()), money(lineTotal)
                        });
                    });
            RestaurantRepository.MenuItem item = menuItems.stream()
                    .filter(menuItem -> menuItem.id() == entry.getKey())
                    .findFirst().orElse(null);
            if (item != null) {
                subtotal = subtotal.add(item.price().multiply(BigDecimal.valueOf(entry.getValue())));
            }
        }
        BigDecimal tax = subtotal.multiply(taxRate).setScale(2, java.math.RoundingMode.HALF_UP);
        cartSubtotal.setText(money(subtotal.add(tax)));
    }

    private void removeSelectedCartItem() {
        int row = cartTable.getSelectedRow();
        if (row < 0 || row >= cart.size()) {
            showMessage("Select an order line first.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Long itemId = new ArrayList<>(cart.keySet()).get(row);
        cart.remove(itemId);
        refreshCart();
    }

    private void createOrder() {
        try {
            RestaurantRepository.SavedOrder order =
                    repository.createOrder(employee, Map.copyOf(cart), taxRate);
            cart.clear();
            refreshCart();
            showMessage(
                    "Order #" + order.id() + " saved.\nSubtotal: " + money(order.subtotal())
                            + "\nTax: " + money(order.tax()) + "\nTotal: " + money(order.total())
                            + "\nRecord payment from Order History when ready.",
                    JOptionPane.INFORMATION_MESSAGE);
            refreshHistory();
            refreshDashboard();
        } catch (SQLException | IllegalArgumentException ex) {
            showMessage(ex.getMessage(), JOptionPane.ERROR_MESSAGE);
        }
    }

    private void paySelectedOrder() {
        int row = historyTable.getSelectedRow();
        if (row < 0 || row >= orders.size()) {
            showMessage("Select an order first.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        RestaurantRepository.OrderSummary order = orders.get(row);
        if (!"OPEN".equals(order.status())) {
            showMessage("Only open orders can be paid.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        RestaurantRepository.PaymentMethod method = (RestaurantRepository.PaymentMethod)
                JOptionPane.showInputDialog(
                        this, "Select payment method for order #" + order.id() + ":",
                        "Record payment", JOptionPane.QUESTION_MESSAGE, null,
                        RestaurantRepository.PaymentMethod.values(),
                        RestaurantRepository.PaymentMethod.CASH);
        if (method == null) {
            return;
        }
        try {
            repository.recordPayment(order.id(), method);
            refreshHistory();
            refreshDashboard();
            showMessage("Payment recorded successfully.", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            showMessage(ex.getMessage(), JOptionPane.ERROR_MESSAGE);
        }
    }

    private void addMenuItem() {
        JTextField name = new JTextField();
        JTextField category = new JTextField();
        JTextField description = new JTextField();
        JTextField price = new JTextField();
        javax.swing.JComboBox<String> group = new javax.swing.JComboBox<>(
                new String[]{"Food", "Hot drinks", "Cold drinks"});
        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 8));
        fields.add(new JLabel("Item name"));
        fields.add(name);
        fields.add(new JLabel("Group"));
        fields.add(group);
        fields.add(new JLabel("Category (e.g. Pizza, Soups, Desserts)"));
        fields.add(category);
        fields.add(new JLabel("Description"));
        fields.add(description);
        fields.add(new JLabel("Price"));
        fields.add(price);
        int choice = JOptionPane.showConfirmDialog(
                this, fields, "Add menu item", JOptionPane.OK_CANCEL_OPTION);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }
        if (name.getText().isBlank() || category.getText().isBlank()) {
            showMessage("Item name and category are required.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            BigDecimal itemPrice = new BigDecimal(price.getText().trim());
            String section = switch (group.getSelectedIndex()) {
                case 1 -> RestaurantRepository.SECTION_HOT;
                case 2 -> RestaurantRepository.SECTION_COLD;
                default -> RestaurantRepository.SECTION_FOOD;
            };
            repository.addMenuItem(
                    employee, name.getText().trim(), category.getText().trim(), section,
                    description.getText().trim(), itemPrice);
            refreshMenu();
        } catch (NumberFormatException ex) {
            showMessage("Enter a valid decimal price.", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException | IllegalArgumentException | SecurityException ex) {
            showMessage(ex.getMessage(), JOptionPane.ERROR_MESSAGE);
        }
    }

    private void addCashier() {
        JTextField name = new JTextField();
        JTextField username = new JTextField();
        javax.swing.JPasswordField password = new javax.swing.JPasswordField();
        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 8));
        fields.add(new JLabel("Full name"));
        fields.add(name);
        fields.add(new JLabel("Username"));
        fields.add(username);
        fields.add(new JLabel("Password (at least 10 characters)"));
        fields.add(password);
        int choice = JOptionPane.showConfirmDialog(
                this, fields, "Add cashier", JOptionPane.OK_CANCEL_OPTION);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        char[] secret = password.getPassword();
        if (name.getText().isBlank() || username.getText().isBlank() || secret.length < 10) {
            java.util.Arrays.fill(secret, '\0');
            showMessage("Name and username are required; password must be at least 10 characters.",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            repository.createCashier(employee, name.getText().trim(), username.getText().trim(), secret);
            showMessage("Cashier account created.", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException | SecurityException ex) {
            showMessage(ex.getMessage(), JOptionPane.ERROR_MESSAGE);
        } finally {
            java.util.Arrays.fill(secret, '\0');
        }
    }

    private void changeMenuItemGroup() {
        int row = menuTable.getSelectedRow();
        if (row < 0 || row >= menuItems.size()) {
            showMessage("Select a menu item first.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        RestaurantRepository.MenuItem item = menuItems.get(row);
        String[] options = {"Food", "Hot drinks", "Cold drinks"};
        Object choice = JOptionPane.showInputDialog(this,
                "Group for \"" + item.name() + "\":", "Change group",
                JOptionPane.QUESTION_MESSAGE, null, options,
                RestaurantRepository.sectionLabel(item.section()));
        if (choice == null) {
            return;
        }
        String section = switch (choice.toString()) {
            case "Hot drinks" -> RestaurantRepository.SECTION_HOT;
            case "Cold drinks" -> RestaurantRepository.SECTION_COLD;
            default -> RestaurantRepository.SECTION_FOOD;
        };
        try {
            repository.setMenuItemSection(employee, item.id(), section);
            refreshMenu();
        } catch (SQLException | SecurityException ex) {
            showMessage(ex.getMessage(), JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadStarterMenu() {
        try {
            int added = repository.loadStarterMenu(employee);
            refreshMenu();
            showMessage(added == 0
                    ? "Every starter item is already on your menu."
                    : added + " starter items were added to your menu.",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException | SecurityException ex) {
            showMessage(ex.getMessage(), JOptionPane.ERROR_MESSAGE);
        }
    }

    private void toggleAvailability() {
        int row = menuTable.getSelectedRow();
        if (row < 0 || row >= menuItems.size()) {
            showMessage("Select a menu item first.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        RestaurantRepository.MenuItem item = menuItems.get(row);
        try {
            repository.setMenuItemAvailability(employee, item.id(), !item.available());
            refreshMenu();
        } catch (SQLException | SecurityException ex) {
            showMessage(ex.getMessage(), JOptionPane.ERROR_MESSAGE);
        }
    }

    private void runAction(SqlAction action) {
        try {
            action.run();
        } catch (SQLException ex) {
            showMessage(ex.getMessage(), JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showMessage(String message, int type) {
        JOptionPane.showMessageDialog(this, message, "MIRAGE", type);
    }

    private static JPanel tableScroll(JTable table) {
        JScrollPane scroll = UiKit.scroll(table);
        // Every table here fills its panel width, so a horizontal bar would only ever be
        // a leftover: switch it off instead of letting it sit under the rows.
        scroll.setHorizontalScrollBarPolicy(
                javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(scroll, BorderLayout.CENTER);
        return wrapper;
    }

    /** Same as tableScroll, but the viewport ends on a whole row so no half row shows. */
    private static JPanel snapTableScroll(JTable table) {
        JScrollPane scroll = UiKit.scroll(table);
        scroll.setHorizontalScrollBarPolicy(
                javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        JPanel wrapper = new JPanel(null) {
            @Override
            public void doLayout() {
                int head = table.getTableHeader().getPreferredSize().height;
                int rowH = Math.max(1, table.getRowHeight());
                int rows = Math.max(1, (getHeight() - head) / rowH);
                int fit = Math.min(getHeight(), head + rows * rowH);
                scroll.setBounds(0, 0, getWidth(), Math.max(head + rowH, fit));
            }
        };
        wrapper.setOpaque(false);
        wrapper.add(scroll);
        return wrapper;
    }

    /** Gives the menu table readable column widths so long descriptions never touch the price. */
    private static JTable sizeMenuTable(JTable table) {
        int[] widths = {190, 108, 120, 320, 92, 112};
        int[] floors = {150, 104, 100, 200, 72, 104};
        for (int i = 0; i < widths.length && i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            table.getColumnModel().getColumn(i).setMinWidth(floors[i]);
        }
        return table;
    }

    private static JTable createTable(DefaultTableModel model) {
        JTable table = UiKit.table(model);
        for (int i = 0; i < model.getColumnCount(); i++) {
            if ("STATUS".equals(model.getColumnName(i))) {
                table.getColumnModel().getColumn(i).setCellRenderer(new UiKit.Status());
            }
        }
        return table;
    }

    private static JButton primaryButton(String text) {
        return UiKit.primary(text);
    }

    private static JButton secondaryButton(String text) {
        return UiKit.secondary(text);
    }

    private static JButton textButton(String text) {
        return UiKit.ghostMaroon(text);
    }

    private static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private static String money(BigDecimal value) {
        return value == null ? "0.00" : value.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
    }

    private static String firstName(String fullName) {
        String trimmed = fullName.trim();
        int separator = trimmed.indexOf(' ');
        return separator < 0 ? trimmed : trimmed.substring(0, separator);
    }

    private static String initials(String fullName) {
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, 1).toUpperCase();
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }

    private static String escapeHtml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String greeting() {
        int hour = LocalTime.now().getHour();
        if (hour < 12) {
            return "morning";
        }
        return hour < 18 ? "afternoon" : "evening";
    }

    @FunctionalInterface
    private interface SqlAction {
        void run() throws SQLException;
    }

    private static final class DashboardHero extends JPanel {
        private DashboardHero() {
            setOpaque(false);
            setPreferredSize(new Dimension(0, 112));
            setLayout(new BorderLayout());
            JPanel copy = new JPanel(new GridLayout(0, 1, 0, 9));
            copy.setOpaque(false);
            copy.setBorder(UiKit.pad(22, 30, 22, 24));
            JLabel eyebrow = new JLabel("TODAY AT MIRAGE");
            eyebrow.setForeground(new Color(228, 209, 190));
            eyebrow.setFont(UiKit.EYEBROW);
            JLabel title = new JLabel("Service overview");
            title.setForeground(UiKit.CREAM);
            title.setFont(UiKit.display(27));
            JLabel subtitle = new JLabel("Take orders fast, track payments, and keep the kitchen moving.");
            subtitle.setForeground(new Color(226, 209, 191));
            subtitle.setFont(UiKit.font(11, Font.PLAIN));
            copy.add(eyebrow);
            copy.add(title);
            copy.add(subtitle);
            add(copy, BorderLayout.WEST);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g.setColor(new Color(73, 34, 28, 26));
            g.fillRoundRect(3, 5, w - 6, h - 5, 14, 14);
            g.setColor(new Color(73, 34, 28, 18));
            g.fillRoundRect(6, 7, w - 12, h - 7, 12, 12);
            g.setColor(RED);
            g.fillRoundRect(0, 0, w, h - 6, 12, 12);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    /**
     * Painted panels read their size while drawing, so they must redraw whenever the
     * window gives them a new size (for example the first time the dashboard is shown).
     */
    private static void repaintOnResize(JPanel panel) {
        panel.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent event) {
                panel.repaint();
            }

            @Override
            public void componentShown(java.awt.event.ComponentEvent event) {
                panel.repaint();
            }
        });
    }

    /** A panel that fills a scroll pane's width, and its height too when the pane is taller. */
    private static final class ScrollablePanel extends JPanel
            implements javax.swing.Scrollable {
        private ScrollablePanel(java.awt.LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(java.awt.Rectangle visibleRect, int orientation,
                                              int direction) {
            return 24;
        }

        @Override
        public int getScrollableBlockIncrement(java.awt.Rectangle visibleRect, int orientation,
                                               int direction) {
            return 200;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            // Fill the window while there is enough room; scroll only on really short screens.
            return getParent() instanceof javax.swing.JViewport viewport
                    && viewport.getHeight() >= 400;
        }
    }

    private static final class BarChart extends JPanel {
        private List<RestaurantRepository.DayRevenue> data = List.of();

        private BarChart() {
            setOpaque(false);
            setPreferredSize(new Dimension(200, 160));
            setMinimumSize(new Dimension(160, 110));
            repaintOnResize(this);
        }

        void setData(List<RestaurantRepository.DayRevenue> data) {
            this.data = data;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            if (data.isEmpty()) {
                g.dispose();
                return;
            }
            BigDecimal max = BigDecimal.ONE;
            for (RestaurantRepository.DayRevenue d : data) {
                max = max.max(d.revenue());
            }
            int labelH = 24;
            int valueH = 22;
            int plotH = Math.max(30, h - labelH - valueH);
            int baseline = valueH + plotH;
            g.setStroke(new BasicStroke(1f));
            for (int step = 1; step <= 3; step++) {
                int y = valueH + plotH - Math.round(plotH * step / 3f);
                g.setColor(step == 3 ? UiKit.FRAME : UiKit.mix(UiKit.SEP_STRONG, UiKit.PAPER_CARD, 0.45f));
                g.drawLine(0, y, w, y);
            }
            int slot = w / data.size();
            int barW = Math.max(14, Math.min(46, slot - 18));
            Color bar = UiKit.mix(UiKit.MAROON, UiKit.PAPER_CARD, 0.30f);
            for (int i = 0; i < data.size(); i++) {
                RestaurantRepository.DayRevenue d = data.get(i);
                int bh = d.revenue().signum() == 0 ? 3
                        : Math.max(4, d.revenue().multiply(BigDecimal.valueOf(plotH))
                                .divide(max, 0, java.math.RoundingMode.HALF_UP).intValue());
                int x = i * slot + (slot - barW) / 2;
                int y = baseline - bh;
                boolean today = i == data.size() - 1;
                g.setColor(today ? RED : bar);
                g.fill(new java.awt.geom.RoundRectangle2D.Float(x, y, barW, bh, 6f, 6f));
                g.setFont(UiKit.mono(10, Font.BOLD));
                g.setColor(INK);
                String v = d.revenue().signum() == 0 ? ""
                        : d.revenue().setScale(0, java.math.RoundingMode.HALF_UP).toPlainString();
                g.drawString(v, x + (barW - g.getFontMetrics().stringWidth(v)) / 2f, y - 6);
                g.setFont(UiKit.semi(10));
                g.setColor(MUTED);
                g.drawString(d.label(), x + (barW - g.getFontMetrics().stringWidth(d.label())) / 2f,
                        baseline + 17);
            }
            g.setColor(UiKit.SEP_STRONG);
            g.drawLine(0, baseline, w, baseline);
            g.dispose();
        }
    }

    private static final class TopDishesPanel extends JPanel {
        private List<RestaurantRepository.TopDish> data = List.of();

        private TopDishesPanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(200, 160));
            setMinimumSize(new Dimension(160, 110));
            repaintOnResize(this);
        }

        void setData(List<RestaurantRepository.TopDish> data) {
            this.data = data;
            int wanted = Math.min(190, Math.max(110, 10 + data.size() * 34));
            if (getPreferredSize().height != wanted) {
                setPreferredSize(new Dimension(200, wanted));
                revalidate();
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            if (data.isEmpty()) {
                g.setColor(MUTED);
                g.setFont(UiKit.semi(12));
                g.drawString("No sales yet", 2, 26);
                g.dispose();
                return;
            }
            long max = 1;
            for (RestaurantRepository.TopDish d : data) {
                max = Math.max(max, d.quantity());
            }
            // Each row keeps a readable height; rows that do not fit are skipped
            // instead of being drawn on top of each other.
            int rowH = Math.max(22, Math.min(78, getHeight() / Math.max(1, data.size())));
            int rows = Math.min(data.size(), Math.max(1, getHeight() / rowH));
            int barH = Math.max(5, Math.min(10, rowH / 7));
            for (int i = 0; i < rows; i++) {
                RestaurantRepository.TopDish d = data.get(i);
                int y = i * rowH;
                int baseline = y + Math.min(14, rowH - 6);
                g.setColor(INK);
                g.setFont(UiKit.font(11, Font.BOLD));
                String name = d.name();
                java.awt.FontMetrics fm = g.getFontMetrics();
                while (fm.stringWidth(name) > w - 50 && name.length() > 3) {
                    name = name.substring(0, name.length() - 2);
                }
                g.drawString((i + 1) + ".  " + name, 0, baseline);
                String qty = d.quantity() + " sold";
                g.setColor(UiKit.FAINT);
                g.setFont(UiKit.font(9, Font.PLAIN));
                g.drawString(qty, w - g.getFontMetrics().stringWidth(qty), baseline);
                int barY = y + rowH - barH - 2;
                g.setColor(UiKit.mix(UiKit.PAPER_CARD, UiKit.INK, 0.10f));
                g.fillRect(0, barY, w, barH);
                g.setColor(i == 0 ? RED : UiKit.MAROON_SOFT);
                g.fillRect(0, barY, (int) Math.max(8, w * d.quantity() / max), barH);
            }
            g.dispose();
        }
    }
}
