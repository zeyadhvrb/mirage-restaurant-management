package com.restaurant;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Touch-style point-of-sale screen: category tabs, dish grid, live ticket, tables, payment, receipt. */
final class PosPage extends JPanel {
    private static final Color INK = UiKit.INK;
    private static final Color MUTED = UiKit.MUTED;
    private static final Color FAINT = UiKit.FAINT;
    private static final Color RED = UiKit.MAROON;
    private static final Color BUSY = UiKit.MAROON_DEEP;
    private static final Color YELLOW = UiKit.MAROON_SOFT;
    private static final Color BORDER = UiKit.HAIR;
    private static final Color FREE = UiKit.INK;
    private static final Font BOLD = UiKit.font(11, Font.BOLD);

    private final RestaurantRepository repository;
    private final RestaurantRepository.Employee employee;
    private final BigDecimal taxRate;
    private final Runnable onChange;

    private List<RestaurantRepository.MenuItem> menu = List.of();
    private final Map<Long, Integer> cart = new LinkedHashMap<>();
    private String group = RestaurantRepository.GROUP_FOOD; // Food or Drinks
    private String sectionFilter = null; // null = all drinks (HOT_DRINK / COLD_DRINK)
    private String category = null; // null = all
    private String orderType = "DINE_IN";
    private Integer tableNo = null;

    private final JPanel groupTabs = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final JPanel tabs = new UiKit.WrapPanel(8, 6);
    private final JPanel grid = new JPanel(new GridLayout(0, 2, 10, 10));
    private final JPanel ticketLines = new JPanel();
    private final JPanel typeChips = new JPanel(new GridLayout(1, 3, 6, 0));
    private final JButton tableButton = UiKit.secondary("Choose table");
    private final JLabel subtotalLabel = new JLabel("0.00");
    private final JLabel taxLabel = new JLabel("0.00");
    private final JLabel totalLabel = new JLabel("0.00");

    PosPage(RestaurantRepository repository, RestaurantRepository.Employee employee,
            BigDecimal taxRate, Runnable onChange) {
        this.repository = repository;
        this.employee = employee;
        this.taxRate = taxRate;
        this.onChange = onChange;
        setOpaque(false);
        setLayout(new BorderLayout(16, 0));

        JPanel left = new JPanel(new BorderLayout(0, 12));
        left.setOpaque(false);
        tabs.setOpaque(false);
        groupTabs.setOpaque(false);
        JPanel nav = new JPanel(new BorderLayout(0, 8));
        nav.setOpaque(false);
        nav.add(groupTabs, BorderLayout.NORTH);
        nav.add(tabs, BorderLayout.CENTER);
        grid.setOpaque(false);
        // The grid takes whatever width the card has; it never forces a sideways overflow.
        JPanel gridWrap = new JPanel(new BorderLayout()) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(0, super.getPreferredSize().height);
            }

            @Override
            public Dimension getMinimumSize() {
                return new Dimension(0, super.getMinimumSize().height);
            }
        };
        gridWrap.setOpaque(false);
        gridWrap.add(grid, BorderLayout.NORTH);
        JScrollPane gridScroll = UiKit.scroll(gridWrap);
        gridScroll.setBorder(null);
        gridScroll.getVerticalScrollBar().setUnitIncrement(24);
        gridScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        gridScroll.getViewport().setBackground(UiKit.PAPER_CARD);

        JPanel browser = new UiKit.Card(new BorderLayout(0, 10));
        browser.setBorder(UiKit.pad(14, 14, 14, 14));
        JLabel browserTitle = new JLabel("Menu");
        browserTitle.setFont(UiKit.heading(18));
browserTitle.setBorder(UiKit.pad(3, 0, 2, 0));
        browserTitle.setForeground(INK);
        JPanel browserHead = new JPanel(new BorderLayout(0, 8));
        browserHead.setOpaque(false);
        browserHead.add(browserTitle, BorderLayout.NORTH);
        browserHead.add(nav, BorderLayout.CENTER);
        browser.add(browserHead, BorderLayout.NORTH);
        browser.add(gridScroll, BorderLayout.CENTER);
        left.add(browser, BorderLayout.CENTER);
        add(left, BorderLayout.CENTER);
        add(buildTicket(), BorderLayout.EAST);
        refreshTicket();
    }

    void setMenu(List<RestaurantRepository.MenuItem> items) {
        this.menu = items.stream().filter(RestaurantRepository.MenuItem::available).toList();
        cart.keySet().removeIf(id -> menu.stream().noneMatch(m -> m.id() == id));
        if (category != null && menu.stream().noneMatch(m -> m.category().equals(category))) {
            category = null;
        }
        if (sectionFilter != null
                && menu.stream().noneMatch(m -> m.section().equals(sectionFilter))) {
            sectionFilter = null;
        }
        boolean hasFood = menu.stream().anyMatch(m -> !m.isDrink());
        boolean hasDrinks = menu.stream().anyMatch(RestaurantRepository.MenuItem::isDrink);
        if (RestaurantRepository.GROUP_FOOD.equals(group) && !hasFood && hasDrinks) {
            group = RestaurantRepository.GROUP_DRINKS;
        }
        if (RestaurantRepository.GROUP_DRINKS.equals(group) && !hasDrinks && hasFood) {
            group = RestaurantRepository.GROUP_FOOD;
        }
        rebuildTabs();
        rebuildGrid();
        refreshTicket();
    }

    void refreshTables() {
        updateTableButton();
    }

    // ---------- left side ----------

    private void rebuildTabs() {
        boolean hasFood = menu.stream().anyMatch(m -> !m.isDrink());
        boolean hasDrinks = menu.stream().anyMatch(RestaurantRepository.MenuItem::isDrink);

        groupTabs.removeAll();
        if (hasFood) {
            groupTabs.add(groupChip("Food", RestaurantRepository.GROUP_FOOD.equals(group),
                    () -> selectGroup(RestaurantRepository.GROUP_FOOD)));
        }
        if (hasDrinks) {
            groupTabs.add(groupChip("Drinks", RestaurantRepository.GROUP_DRINKS.equals(group),
                    () -> selectGroup(RestaurantRepository.GROUP_DRINKS)));
        }
        groupTabs.revalidate();
        groupTabs.repaint();

        tabs.removeAll();
        if (RestaurantRepository.GROUP_DRINKS.equals(group)) {
            // Drinks are split into hot and cold.
            tabs.add(chip("All drinks", sectionFilter == null, () -> {
                sectionFilter = null;
                rebuildTabs();
                rebuildGrid();
            }));
            if (menu.stream().anyMatch(m -> RestaurantRepository.SECTION_HOT.equals(m.section()))) {
                tabs.add(chip("Hot drinks", RestaurantRepository.SECTION_HOT.equals(sectionFilter),
                        () -> selectSection(RestaurantRepository.SECTION_HOT)));
            }
            if (menu.stream().anyMatch(m -> RestaurantRepository.SECTION_COLD.equals(m.section()))) {
                tabs.add(chip("Cold drinks", RestaurantRepository.SECTION_COLD.equals(sectionFilter),
                        () -> selectSection(RestaurantRepository.SECTION_COLD)));
            }
        } else {
            Set<String> cats = new LinkedHashSet<>();
            menu.stream().filter(m -> !m.isDrink()).forEach(m -> cats.add(m.category()));
            tabs.add(chip("All food", category == null, () -> {
                category = null;
                rebuildTabs();
                rebuildGrid();
            }));
            for (String c : cats) {
                tabs.add(chip(c, c.equals(category), () -> {
                    category = c;
                    rebuildTabs();
                    rebuildGrid();
                }));
            }
        }
        tabs.revalidate();
        tabs.repaint();
    }

    private void selectGroup(String value) {
        group = value;
        category = null;
        sectionFilter = null;
        rebuildTabs();
        rebuildGrid();
    }

    private void selectSection(String value) {
        sectionFilter = value;
        rebuildTabs();
        rebuildGrid();
    }

    private JButton groupChip(String text, boolean active, Runnable action) {
        UiKit.Chip b = UiKit.chip(text, active);
        b.setFont(UiKit.tracked(11, Font.BOLD, 0.08f));
        b.setBorder(UiKit.pad(0, 24, 0, 24));
        b.setPreferredSize(new Dimension(b.getPreferredSize().width, 32));
        b.addActionListener(e -> action.run());
        return b;
    }

    private JButton chip(String text, boolean active, Runnable action) {
        UiKit.Chip b = UiKit.chip(text, active);
        b.addActionListener(e -> action.run());
        return b;
    }

    private void rebuildGrid() {
        grid.removeAll();
        List<String> cats = new ArrayList<>(new LinkedHashSet<>(menu.stream().map(RestaurantRepository.MenuItem::category).toList()));
        boolean drinks = RestaurantRepository.GROUP_DRINKS.equals(group);
        for (RestaurantRepository.MenuItem item : menu) {
            if (item.isDrink() != drinks) {
                continue;
            }
            if (drinks && sectionFilter != null && !item.section().equals(sectionFilter)) {
                continue;
            }
            if (!drinks && category != null && !item.category().equals(category)) {
                continue;
            }
            JButton tile = new UiKit.Tile(item.name(),
                    RestaurantRepository.sectionLabel(item.section()) + " \u00B7 " + item.category(),
                    money(item.price()));
            tile.addActionListener(e -> { cart.merge(item.id(), 1, Integer::sum); refreshTicket(); });
            grid.add(tile);
        }
        int shown = grid.getComponentCount();
        for (int i = shown; i < 2; i++) {
            JPanel filler = new JPanel();
            filler.setOpaque(false);
            grid.add(filler);
        }
        grid.revalidate();
        grid.repaint();
    }

    // ---------- ticket ----------

    private JPanel buildTicket() {
        JPanel ticket = new UiKit.Card(new BorderLayout(0, 12));
        ticket.setBorder(UiKit.pad(16, 18, 16, 18));
        ticket.setPreferredSize(new Dimension(384, 0));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Current order");
        title.setFont(UiKit.heading(18));
title.setBorder(UiKit.pad(3, 0, 2, 0));
        title.setForeground(INK);
        title.setAlignmentX(LEFT_ALIGNMENT);
        top.add(title);
        top.add(Box.createVerticalStrut(12));
        typeChips.setOpaque(false);
        typeChips.setAlignmentX(LEFT_ALIGNMENT);
        typeChips.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        rebuildTypeChips();
        top.add(typeChips);
        top.add(Box.createVerticalStrut(8));
        tableButton.setAlignmentX(LEFT_ALIGNMENT);
        tableButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        tableButton.addActionListener(e -> showTables());
        top.add(tableButton);
        ticket.add(top, BorderLayout.NORTH);

        ticketLines.setLayout(new BoxLayout(ticketLines, BoxLayout.Y_AXIS));
        ticketLines.setOpaque(false);
        JPanel linesWrap = new JPanel(new BorderLayout());
        linesWrap.setOpaque(false);
        linesWrap.add(ticketLines, BorderLayout.NORTH);
        JScrollPane scroll = UiKit.scroll(linesWrap);
        scroll.getViewport().setBackground(UiKit.PAPER_CARD);
        scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, UiKit.HAIR));
        ticket.add(scroll, BorderLayout.CENTER);

        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        bottom.add(totalRow("Subtotal", subtotalLabel, false));
        bottom.add(totalRow("Tax " + taxRate.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString() + "%", taxLabel, false));
        bottom.add(Box.createVerticalStrut(6));
        bottom.add(totalRow("Total", totalLabel, true));
        bottom.add(Box.createVerticalStrut(12));
        JPanel actions = new JPanel(new GridLayout(1, 3, 8, 0));
        actions.setOpaque(false);
        JButton clear = UiKit.quiet("Clear");
        clear.addActionListener(e -> { cart.clear(); refreshTicket(); });
        JButton save = UiKit.secondary("Send");
        save.addActionListener(e -> placeOrder(false));
        JButton pay = UiKit.primary("Pay");
        pay.addActionListener(e -> placeOrder(true));
        actions.add(clear);
        actions.add(save);
        actions.add(pay);
        actions.setAlignmentX(LEFT_ALIGNMENT);
        actions.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        bottom.add(actions);
        ticket.add(bottom, BorderLayout.SOUTH);
        return ticket;
    }

    private JPanel totalRow(String label, JLabel value, boolean big) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        JLabel l = new JLabel(label);
        l.setForeground(big ? INK : MUTED);
        l.setFont(big ? UiKit.semi(12) : UiKit.font(11, Font.PLAIN));
        value.setForeground(INK);
        value.setFont(big ? UiKit.displaySerif(28, Font.PLAIN) : UiKit.mono(12, Font.PLAIN));
        row.add(l, BorderLayout.WEST);
        row.add(value, BorderLayout.EAST);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, big ? 38 : 26));
        if (big) {
            row.setBorder(UiKit.pad(6, 0, 0, 0));
        }
        return row;
    }

    private void rebuildTypeChips() {
        typeChips.removeAll();
        String[][] types = {{"DINE_IN", "Dine-in"}, {"TAKEAWAY", "Takeaway"}, {"DELIVERY", "Delivery"}};
        for (String[] t : types) {
            boolean active = t[0].equals(orderType);
            JButton b = chip(t[1], active, () -> {
                orderType = t[0];
                if (!"DINE_IN".equals(orderType)) {
                    tableNo = null;
                }
                rebuildTypeChips();
                updateTableButton();
            });
            typeChips.add(b);
        }
        typeChips.revalidate();
        typeChips.repaint();
        updateTableButton();
    }

    private void updateTableButton() {
        boolean dine = "DINE_IN".equals(orderType);
        tableButton.setVisible(dine);
        tableButton.setText(tableNo == null ? "Choose table" : "Table " + tableNo + "  \u00B7  change");
    }

    private void refreshTicket() {
        ticketLines.removeAll();
        BigDecimal subtotal = BigDecimal.ZERO;
        if (cart.isEmpty()) {
            JPanel empty = new JPanel();
            empty.setOpaque(false);
            empty.setLayout(new BoxLayout(empty, BoxLayout.Y_AXIS));
            empty.setBorder(UiKit.pad(28, 4, 28, 4));
            JLabel line = new JLabel("No items in this order");
            line.setFont(UiKit.semi(12));
            line.setForeground(MUTED);
            line.setAlignmentX(LEFT_ALIGNMENT);
            JLabel hint = new JLabel("Choose a dish to begin.");
            hint.setFont(UiKit.displaySerif(19, Font.ITALIC));
            hint.setForeground(UiKit.ACCENT);
            hint.setAlignmentX(LEFT_ALIGNMENT);
            empty.add(line);
            empty.add(Box.createVerticalStrut(4));
            empty.add(hint);
            ticketLines.add(empty);
        }
        for (Map.Entry<Long, Integer> e : new ArrayList<>(cart.entrySet())) {
            RestaurantRepository.MenuItem item = menu.stream().filter(m -> m.id() == e.getKey()).findFirst().orElse(null);
            if (item == null) {
                continue;
            }
            BigDecimal line = item.price().multiply(BigDecimal.valueOf(e.getValue()));
            subtotal = subtotal.add(line);

            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setOpaque(false);
            row.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, UiKit.HAIR_SOFT),
                    UiKit.pad(9, 0, 9, 0)));
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));

            JPanel copy = new JPanel();
            copy.setOpaque(false);
            copy.setLayout(new BoxLayout(copy, BoxLayout.Y_AXIS));
            JLabel name = UiKit.ellipsisLabel(item.name(), UiKit.semi(12));
            name.setForeground(INK);
            name.setAlignmentX(LEFT_ALIGNMENT);
            name.setMaximumSize(new Dimension(Integer.MAX_VALUE, name.getPreferredSize().height));
            copy.add(name);
            copy.add(Box.createVerticalStrut(6));

            JPanel qty = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
            qty.setOpaque(false);
            qty.setAlignmentX(LEFT_ALIGNMENT);
            JButton minus = UiKit.step("-");
            minus.addActionListener(ev -> {
                int q = cart.get(item.id()) - 1;
                if (q <= 0) { cart.remove(item.id()); } else { cart.put(item.id(), q); }
                refreshTicket();
            });
            JLabel q = new JLabel(String.valueOf(e.getValue()), SwingConstants.CENTER);
            q.setFont(UiKit.mono(11, Font.BOLD));
            q.setForeground(INK);
            q.setPreferredSize(new Dimension(22, 24));
            JButton plus = UiKit.step("+");
            plus.addActionListener(ev -> { cart.merge(item.id(), 1, Integer::sum); refreshTicket(); });
            qty.add(minus);
            qty.add(q);
            qty.add(plus);
            copy.add(qty);
            row.add(copy, BorderLayout.CENTER);

            JLabel price = new JLabel(money(line), SwingConstants.RIGHT);
            price.setFont(UiKit.mono(12, Font.BOLD));
            price.setForeground(INK);
            price.setVerticalAlignment(SwingConstants.TOP);
            row.add(price, BorderLayout.EAST);
            ticketLines.add(row);
        }
        BigDecimal tax = subtotal.multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
        glide(subtotalLabel, subtotal);
        glide(taxLabel, tax);
        glide(totalLabel, subtotal.add(tax));
        ticketLines.revalidate();
        ticketLines.repaint();
    }

    /** Totals glide to their new value instead of snapping. */
    private void glide(JLabel label, BigDecimal target) {
        double to = target.setScale(2, RoundingMode.HALF_UP).doubleValue();
        double from;
        try {
            from = Double.parseDouble(label.getText().trim());
        } catch (NumberFormatException e) {
            from = to;
        }
        if (Math.abs(from - to) < 0.005) {
            label.setText(money(target));
            return;
        }
        UiKit.tick();
        UiKit.animate(from, to, 260, value -> label.setText(String.format("%.2f", value)));
    }

    private BigDecimal ticketTotal() {
        BigDecimal subtotal = BigDecimal.ZERO;
        for (Map.Entry<Long, Integer> e : cart.entrySet()) {
            for (RestaurantRepository.MenuItem m : menu) {
                if (m.id() == e.getKey()) {
                    subtotal = subtotal.add(m.price().multiply(BigDecimal.valueOf(e.getValue())));
                }
            }
        }
        return subtotal.add(subtotal.multiply(taxRate)).setScale(2, RoundingMode.HALF_UP);
    }

    // ---------- actions ----------

    private void placeOrder(boolean payNow) {
        if (cart.isEmpty()) {
            warn("The ticket is empty. Tap a dish first.");
            return;
        }
        if ("DINE_IN".equals(orderType) && tableNo == null) {
            warn("Choose a table for a dine-in order.");
            showTables();
            if (tableNo == null) {
                return;
            }
        }
        try {
            RestaurantRepository.SavedOrder saved =
                    repository.createOrder(employee, Map.copyOf(cart), taxRate, orderType, tableNo);
            cart.clear();
            Integer usedTable = tableNo;
            tableNo = null;
            refreshTicket();
            updateTableButton();
            onChange.run();
            if (payNow) {
                if (!showPayment(saved.id(), saved.total())) {
                    info("Order #" + saved.id() + " is saved and still open"
                            + (usedTable == null ? "." : " on table " + usedTable + "."));
                }
            } else {
                info("Order #" + saved.id() + " sent"
                        + (usedTable == null ? "." : " to table " + usedTable + ". Pay it later from Tables."));
            }
        } catch (SQLException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Cannot save order", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showTables() {
        List<RestaurantRepository.OccupiedTable> occupied;
        try {
            occupied = repository.occupiedTables();
        } catch (SQLException ex) {
            warn(ex.getMessage());
            return;
        }
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Tables", JDialog.ModalityType.APPLICATION_MODAL);
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(UiKit.PAPER_CARD);
        root.setBorder(UiKit.pad(24, 24, 20, 24));
        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new javax.swing.BoxLayout(head, javax.swing.BoxLayout.Y_AXIS));
        JLabel headTitle = new JLabel("Select a table");
        headTitle.setFont(UiKit.heading(20));
headTitle.setBorder(UiKit.pad(3, 0, 2, 0));
        headTitle.setForeground(INK);
        headTitle.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        JLabel headHint = new JLabel("Hairline tiles are free. Maroon tables hold an open order: tap to pay.");
        headHint.setFont(UiKit.regular(11));
        headHint.setForeground(UiKit.MUTED);
        headHint.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        head.add(headTitle);
        head.add(javax.swing.Box.createVerticalStrut(5));
        head.add(headHint);
        root.add(head, BorderLayout.NORTH);
        JPanel tg = new JPanel(new GridLayout(0, 4, 10, 10));
        tg.setOpaque(false);
        for (int n = 1; n <= RestaurantRepository.TABLE_COUNT; n++) {
            final int number = n;
            RestaurantRepository.OccupiedTable occ = occupied.stream().filter(o -> o.tableNo() == number).findFirst().orElse(null);
            JButton b = occ == null
                    ? UiKit.secondary("T" + n + "  \u00B7  free")
                    : UiKit.primary("T" + n + "  \u00B7  #" + occ.orderId());
            b.setPreferredSize(new Dimension(112, 52));
            b.addActionListener(e -> {
                dialog.dispose();
                if (occ == null) {
                    orderType = "DINE_IN";
                    tableNo = number;
                    rebuildTypeChips();
                } else {
                    occupiedTableDialog(occ);
                }
            });
            tg.add(b);
        }
        root.add(tg, BorderLayout.CENTER);
        dialog.setContentPane(UiKit.fadeIn(UiKit.framed(root)));
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void occupiedTableDialog(RestaurantRepository.OccupiedTable occ) {
        Object[] options = {"Pay", "Receipt", "Close"};
        int choice = JOptionPane.showOptionDialog(this,
                "Table " + occ.tableNo() + " has open order #" + occ.orderId() + "\nTotal: " + money(occ.total()),
                "Table " + occ.tableNo(), JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE,
                null, options, options[0]);
        if (choice == 0) {
            showPayment(occ.orderId(), occ.total());
        } else if (choice == 1) {
            showReceipt(this, repository, occ.orderId());
        }
    }

    /** Cash keypad / card payment. Returns true when the payment was recorded. */
    boolean showPayment(long orderId, BigDecimal total) {
        final boolean[] paid = {false};
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Payment  \u00B7  Order #" + orderId,
                JDialog.ModalityType.APPLICATION_MODAL);
        JPanel root = new JPanel(new BorderLayout(0, 18));
        root.setBackground(UiKit.PAPER_CARD);
        root.setBorder(UiKit.pad(24, 26, 22, 26));

        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new javax.swing.BoxLayout(head, javax.swing.BoxLayout.Y_AXIS));
        JLabel eyebrow = new JLabel("AMOUNT DUE");
        eyebrow.setFont(UiKit.EYEBROW);
        eyebrow.setForeground(UiKit.MUTED);
        eyebrow.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        JLabel amount = new JLabel(money(total));
        amount.setFont(UiKit.displaySerif(40, Font.PLAIN));
        amount.setForeground(INK);
        amount.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        head.add(eyebrow);
        head.add(javax.swing.Box.createVerticalStrut(5));
        head.add(amount);
        root.add(head, BorderLayout.NORTH);

        final String[] method = {"CASH"};
        JTextField tendered = new JTextField("0.00");
        UiKit.field(tendered);
        tendered.setFont(UiKit.mono(22, Font.BOLD));
        tendered.setHorizontalAlignment(SwingConstants.RIGHT);
        tendered.setEditable(false);
        JLabel change = new JLabel(" ");
        change.setFont(UiKit.semi(11));
        change.setPreferredSize(new Dimension(1, 20));
        change.setBorder(UiKit.pad(6, 0, 0, 0));
        JButton confirm = UiKit.primary("Confirm payment");
        confirm.setEnabled(false);

        JPanel cashPanel = new JPanel(new BorderLayout(0, 14));
        cashPanel.setOpaque(false);
        JPanel entry = new JPanel(new BorderLayout(0, 4));
        entry.setOpaque(false);
        JLabel cashLabel = new JLabel("CASH RECEIVED");
        cashLabel.setFont(UiKit.EYEBROW);
        cashLabel.setForeground(UiKit.MUTED);
        entry.add(cashLabel, BorderLayout.NORTH);
        entry.add(tendered, BorderLayout.CENTER);
        entry.add(change, BorderLayout.SOUTH);
        cashPanel.add(entry, BorderLayout.NORTH);
        JPanel keys = new JPanel(new GridLayout(4, 4, 7, 7));
        keys.setOpaque(false);
        Runnable recalc = () -> {
            BigDecimal t = parse(tendered.getText());
            boolean ok = t != null && t.compareTo(total) >= 0;
            confirm.setEnabled(ok);
            change.setText(t == null ? " " : ok ? "Change due: " + money(t.subtract(total)) : "Short by " + money(total.subtract(t)));
            change.setForeground(ok ? FREE : BUSY);
        };
        String[] labels = {"7", "8", "9", "50", "4", "5", "6", "100", "1", "2", "3", "200", "C", "0", ".", "Exact"};
        for (String k : labels) {
            JButton kb = UiKit.secondary(k);
            kb.setFont(UiKit.font(13, Font.BOLD));
            kb.setPreferredSize(new Dimension(88, 46));
            kb.addActionListener(e -> {
                String cur = tendered.getText();
                switch (k) {
                    case "C" -> tendered.setText("");
                    case "Exact" -> tendered.setText(total.setScale(2, RoundingMode.HALF_UP).toPlainString());
                    case "50", "100", "200" -> tendered.setText(k);
                    case "." -> { if (!cur.contains(".")) { tendered.setText(cur.isEmpty() ? "0." : cur + "."); } }
                    default -> { if (cur.length() < 9) { tendered.setText(cur + k); } }
                }
                recalc.run();
            });
            keys.add(kb);
        }
        cashPanel.add(keys, BorderLayout.CENTER);

        JLabel cardInfo = new JLabel("<html><div style='width:240px;text-align:center;color:#625547'>"
                + "Take the card payment on the card terminal, then confirm.</div></html>", SwingConstants.CENTER);
        JPanel cardPanel = new JPanel(new BorderLayout());
        cardPanel.setOpaque(false);
        cardPanel.add(cardInfo, BorderLayout.CENTER);

        JPanel methodRow = new JPanel(new GridLayout(1, 2, 8, 0));
        methodRow.setOpaque(false);
        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.add(cashPanel, BorderLayout.CENTER);
        UiKit.Chip cashB = UiKit.chip("Cash", true);
        UiKit.Chip cardB = UiKit.chip("Card", false);
        cashB.setPreferredSize(new Dimension(0, 30));
        cardB.setPreferredSize(new Dimension(0, 30));
        cashB.addActionListener(e -> {
            method[0] = "CASH";
            style(cashB, true);
            style(cardB, false);
            body.removeAll();
            body.add(cashPanel, BorderLayout.CENTER);
            recalc.run();
            body.revalidate();
            body.repaint();
        });
        cardB.addActionListener(e -> {
            method[0] = "CARD";
            style(cashB, false);
            style(cardB, true);
            body.removeAll();
            body.add(cardPanel, BorderLayout.CENTER);
            confirm.setEnabled(true);
            body.revalidate();
            body.repaint();
        });
        methodRow.add(cashB);
        methodRow.add(cardB);
        JPanel middle = new JPanel(new BorderLayout(0, 10));
        middle.setOpaque(false);
        middle.add(methodRow, BorderLayout.NORTH);
        middle.add(body, BorderLayout.CENTER);
        root.add(middle, BorderLayout.CENTER);

        JPanel foot = new JPanel(new GridLayout(1, 2, 8, 0));
        foot.setOpaque(false);
        JButton cancel = UiKit.secondary("Cancel");
        cancel.addActionListener(e -> dialog.dispose());
        confirm.addActionListener(e -> {
            try {
                repository.recordPayment(orderId, RestaurantRepository.PaymentMethod.valueOf(method[0]));
                paid[0] = true;
                dialog.dispose();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(), "Payment failed", JOptionPane.ERROR_MESSAGE);
            }
        });
        foot.add(cancel);
        foot.add(confirm);
        root.add(foot, BorderLayout.SOUTH);

        dialog.setContentPane(UiKit.fadeIn(UiKit.framed(root)));
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
        onChange.run();
        refreshTables();
        if (paid[0]) {
            showReceipt(this, repository, orderId);
        }
        return paid[0];
    }

    private void style(JButton b, boolean active) {
        if (b instanceof UiKit.Chip chip) {
            chip.setActive(active);
        }
    }

    // ---------- receipt ----------

    /** The receipt is a fixed-width layout, so it always gets a monospace face. */
    private static Font receiptFont() {
        java.util.List<String> families = java.util.Arrays.asList(
                java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String name : new String[]{"Consolas", "Courier New", "DejaVu Sans Mono", "Liberation Mono", "Courier"}) {
            if (families.contains(name)) {
                return new Font(name, Font.BOLD, 13);
            }
        }
        return new Font(Font.MONOSPACED, Font.BOLD, 13);
    }

    static void showReceipt(Component parent, RestaurantRepository repository, long orderId) {
        RestaurantRepository.Receipt receipt;
        try {
            receipt = repository.getReceipt(orderId);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(parent, ex.getMessage(), "Receipt", JOptionPane.ERROR_MESSAGE);
            return;
        }
        String text = receiptText(receipt);
        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        area.setFont(receiptFont());
        area.setBackground(UiKit.PAPER_LIFT);
        area.setForeground(INK);
        area.setBorder(UiKit.pad(18, 20, 18, 20));
        area.setCaretColor(UiKit.PAPER_LIFT);
        area.setFocusable(false);
        JScrollPane scroll = UiKit.scroll(area);
        scroll.getViewport().setBackground(UiKit.PAPER_LIFT);
        int sheetHeight = Math.min(470, Math.max(260, area.getPreferredSize().height + 4));
        scroll.setPreferredSize(new Dimension(392, sheetHeight));
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(parent), "Receipt #" + orderId, JDialog.ModalityType.APPLICATION_MODAL);
        JPanel root = new UiKit.Card(new BorderLayout(0, 12));
        root.setBorder(UiKit.pad(16, 16, 14, 16));

        JPanel head = new JPanel(new BorderLayout(0, 2));
        head.setOpaque(false);
        JLabel headTitle = new JLabel("Receipt");
        headTitle.setFont(UiKit.heading(18));
headTitle.setBorder(UiKit.pad(3, 0, 2, 0));
        headTitle.setForeground(INK);
        JLabel headSub = new JLabel("Order #" + orderId + "  \u00B7  saved copy for the customer");
        headSub.setFont(UiKit.font(11, Font.PLAIN));
        headSub.setForeground(FAINT);
        head.add(headTitle, BorderLayout.NORTH);
        head.add(headSub, BorderLayout.SOUTH);
        head.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiKit.HAIR), UiKit.pad(0, 0, 10, 0)));
        root.add(head, BorderLayout.NORTH);

        scroll.setBorder(BorderFactory.createLineBorder(UiKit.HAIR));
        root.add(scroll, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new GridLayout(1, 3, 8, 0));
        buttons.setOpaque(false);
        JButton print = UiKit.primary("Print");
        print.addActionListener(e -> {
            try {
                area.print();
            } catch (java.awt.print.PrinterException ex) {
                JOptionPane.showMessageDialog(dialog, "Could not print: " + ex.getMessage());
            }
        });
        JButton save = UiKit.secondary("Save .txt");
        save.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setSelectedFile(new java.io.File("receipt-" + orderId + ".txt"));
            if (chooser.showSaveDialog(dialog) == JFileChooser.APPROVE_OPTION) {
                try {
                    java.nio.file.Files.writeString(chooser.getSelectedFile().toPath(), text);
                } catch (java.io.IOException ex) {
                    JOptionPane.showMessageDialog(dialog, "Could not save: " + ex.getMessage());
                }
            }
        });
        JButton close = UiKit.quiet("Close");
        close.addActionListener(e -> dialog.dispose());
        buttons.add(print);
        buttons.add(save);
        buttons.add(close);
        root.add(buttons, BorderLayout.SOUTH);
        dialog.setContentPane(UiKit.fadeIn(root));
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }

    static String receiptText(RestaurantRepository.Receipt r) {
        int w = 38;
        StringBuilder sb = new StringBuilder();
        sb.append(center("MIRAGE", w)).append('\n');
        sb.append(center("Restaurant POS", w)).append('\n');
        sb.append("=".repeat(w)).append('\n');
        sb.append(String.format("Order #%d%n", r.id()));
        sb.append(String.format("Date:    %s%n", r.date().length() > 16 ? r.date().substring(0, 16) : r.date()));
        sb.append(String.format("Cashier: %s%n", r.cashier()));
        String type = "DINE_IN".equals(r.orderType()) ? "Dine-in" + (r.tableNo() == null ? "" : " (table " + r.tableNo() + ")")
                : "DELIVERY".equals(r.orderType()) ? "Delivery" : "Takeaway";
        sb.append(String.format("Type:    %s%n", type));
        sb.append("-".repeat(w)).append('\n');
        for (RestaurantRepository.ReceiptLine l : r.lines()) {
            String left = l.quantity() + " x " + l.name();
            String right = money(l.total());
            if (left.length() > w - right.length() - 1) {
                left = left.substring(0, w - right.length() - 2) + ".";
            }
            sb.append(left).append(" ".repeat(Math.max(1, w - left.length() - right.length()))).append(right).append('\n');
        }
        sb.append("-".repeat(w)).append('\n');
        sb.append(pair("Subtotal", money(r.subtotal()), w)).append('\n');
        sb.append(pair("Tax", money(r.tax()), w)).append('\n');
        sb.append(pair("TOTAL", money(r.total()), w)).append('\n');
        sb.append("=".repeat(w)).append('\n');
        String status = "PAID".equals(r.status()) ? "PAID (" + (r.paymentMethod() == null ? "-" : r.paymentMethod()) + ")" : r.status();
        sb.append(pair("Status", status, w)).append('\n');
        sb.append('\n').append(center("Thank you for dining with us!", w)).append('\n');
        return sb.toString();
    }

    private static String pair(String a, String b, int w) {
        return a + " ".repeat(Math.max(1, w - a.length() - b.length())) + b;
    }

    private static String center(String s, int w) {
        return " ".repeat(Math.max(0, (w - s.length()) / 2)) + s;
    }

    // ---------- helpers ----------

    private static BigDecimal parse(String text) {
        try {
            return text.isBlank() ? null : new BigDecimal(text.endsWith(".") ? text + "0" : text);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private void warn(String message) {
        JOptionPane.showMessageDialog(this, message, "MIRAGE", JOptionPane.WARNING_MESSAGE);
    }

    private void info(String message) {
        JOptionPane.showMessageDialog(this, message, "MIRAGE", JOptionPane.INFORMATION_MESSAGE);
    }

    private static String money(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
