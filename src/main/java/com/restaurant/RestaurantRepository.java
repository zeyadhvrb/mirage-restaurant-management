package com.restaurant;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class RestaurantRepository {
    public record Employee(long id, String fullName, String username, String role) {
        public boolean isAdmin() {
            return "ADMIN".equals(role);
        }
    }

    public static final String SECTION_FOOD = "FOOD";
    public static final String SECTION_HOT = "HOT_DRINK";
    public static final String SECTION_COLD = "COLD_DRINK";
    public static final String GROUP_FOOD = "FOOD";
    public static final String GROUP_DRINKS = "DRINKS";

    public record MenuItem(long id, String name, String category, String section,
                           String description, BigDecimal price, boolean available) {
        public boolean isDrink() {
            return !SECTION_FOOD.equals(section);
        }

        public String group() {
            return isDrink() ? GROUP_DRINKS : GROUP_FOOD;
        }
    }

    /** Human label for a menu group: Food, Hot drinks or Cold drinks. */
    public static String sectionLabel(String section) {
        return switch (section == null ? SECTION_FOOD : section) {
            case SECTION_HOT -> "Hot drinks";
            case SECTION_COLD -> "Cold drinks";
            default -> "Food";
        };
    }

    /** Maps any incoming value ("Food", "Hot drinks", "HOT_DRINK", ...) to a stored section. */
    static String normalizeSection(String section) {
        if (section == null || section.isBlank()) {
            return SECTION_FOOD;
        }
        return switch (section.trim().toUpperCase(java.util.Locale.ROOT)) {
            case "HOT", "HOT_DRINK", "HOT_DRINKS", "HOT DRINKS" -> SECTION_HOT;
            case "COLD", "COLD_DRINK", "COLD_DRINKS", "COLD DRINKS" -> SECTION_COLD;
            default -> SECTION_FOOD;
        };
    }

    public record SavedOrder(long id, BigDecimal subtotal, BigDecimal tax, BigDecimal total) {
    }

    public record OrderSummary(long id, String employee, String date, String status,
                               BigDecimal total, String type) {
    }

    public static final int TABLE_COUNT = 12;

    public record OccupiedTable(int tableNo, long orderId, BigDecimal total) {
    }

    public record ReceiptLine(String name, int quantity, BigDecimal unitPrice, BigDecimal total) {
    }

    public record Receipt(long id, String date, String cashier, String orderType, Integer tableNo,
                          String status, String paymentMethod, List<ReceiptLine> lines,
                          BigDecimal subtotal, BigDecimal tax, BigDecimal total) {
    }

    public record DashboardStats(long totalOrders, long openOrders, long availableItems,
                                 BigDecimal paidRevenue) {
    }

    public record DayRevenue(String label, BigDecimal revenue) {
    }

    public record TopDish(String name, long quantity) {
    }

    public enum PaymentMethod {
        CASH, CARD
    }

    public boolean hasEmployees() throws SQLException {
        String sql = "SELECT EXISTS(SELECT 1 FROM employee)";
        try (Connection connection = Database.open();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            result.next();
            return result.getBoolean(1);
        }
    }

    public void createInitialAdministrator(String fullName, String username, char[] password)
            throws SQLException {
        if (hasEmployees()) {
            throw new SecurityException("The initial administrator has already been created.");
        }
        insertEmployee(fullName, username, password, "ADMIN");
    }

    public void createCashier(Employee actor, String fullName, String username, char[] password)
            throws SQLException {
        requireAdmin(actor);
        insertEmployee(fullName, username, password, "CASHIER");
    }

    private void insertEmployee(String fullName, String username, char[] password, String role)
            throws SQLException {
        if (fullName.isBlank() || username.isBlank() || password.length < 10) {
            throw new IllegalArgumentException(
                    "Name and username are required; password must be at least 10 characters.");
        }
        String sql = """
                INSERT INTO employee (full_name, username, password_hash, role)
                VALUES (?, ?, ?, ?)
                """;
        try (Connection connection = Database.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, fullName.trim());
            statement.setString(2, username.trim());
            statement.setString(3, PasswordHasher.hash(password));
            statement.setString(4, role);
            statement.executeUpdate();
        }
    }

    public Optional<Employee> authenticate(String username, char[] password) throws SQLException {
        String sql = """
                SELECT employee_id, full_name, username, role, password_hash
                FROM employee
                WHERE username = ? AND active = TRUE
                """;
        try (Connection connection = Database.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || !PasswordHasher.verify(password, result.getString("password_hash"))) {
                    return Optional.empty();
                }
                return Optional.of(new Employee(
                        result.getLong("employee_id"),
                        result.getString("full_name"),
                        result.getString("username"),
                        result.getString("role")));
            }
        }
    }

    public List<MenuItem> listMenuItems(boolean includeUnavailable) throws SQLException {
        String sql = """
                SELECT m.item_id, m.name, c.name AS category, m.section, m.description, m.price, m.available
                FROM menu_item m
                JOIN category c ON c.category_id = m.category_id
                """ + (includeUnavailable ? "" : " WHERE m.available = TRUE")
                + " ORDER BY CASE m.section WHEN 'FOOD' THEN 0 WHEN 'HOT_DRINK' THEN 1 ELSE 2 END,"
                + " c.name, m.name";
        List<MenuItem> items = new ArrayList<>();
        try (Connection connection = Database.open();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                items.add(new MenuItem(
                        result.getLong("item_id"),
                        result.getString("name"),
                        result.getString("category"),
                        result.getString("section"),
                        result.getString("description"),
                        result.getBigDecimal("price"),
                        result.getBoolean("available")));
            }
        }
        return items;
    }

    public void addMenuItem(Employee actor, String name, String category,
                            String description, BigDecimal price) throws SQLException {
        addMenuItem(actor, name, category, SECTION_FOOD, description, price);
    }

    public void addMenuItem(Employee actor, String name, String category, String section,
                            String description, BigDecimal price) throws SQLException {
        requireAdmin(actor);
        String normalizedSection = normalizeSection(section);
        if (price.signum() < 0) {
            throw new IllegalArgumentException("Price cannot be negative.");
        }
        BigDecimal normalizedPrice = price.setScale(2, RoundingMode.HALF_UP);
        if (normalizedPrice.precision() > 10) {
            throw new IllegalArgumentException("Price must be less than 100,000,000.");
        }

        try (Connection connection = Database.open()) {
            connection.setAutoCommit(false);
            try {
                long categoryId;
                String categorySql = """
                        INSERT INTO category (name) VALUES (?)
                        ON CONFLICT(name) DO NOTHING
                        """;
                try (PreparedStatement statement = connection.prepareStatement(categorySql)) {
                    statement.setString(1, category.trim());
                    statement.executeUpdate();
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT category_id FROM category WHERE name = ?")) {
                    statement.setString(1, category.trim());
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) {
                            throw new SQLException("Could not resolve the menu category.");
                        }
                        categoryId = result.getLong("category_id");
                    }
                }

                String itemSql = """
                        INSERT INTO menu_item (category_id, name, description, price, section)
                        VALUES (?, ?, ?, ?, ?)
                        """;
                try (PreparedStatement statement = connection.prepareStatement(itemSql)) {
                    statement.setLong(1, categoryId);
                    statement.setString(2, name.trim());
                    statement.setString(3, description.trim());
                    statement.setBigDecimal(4, normalizedPrice);
                    statement.setString(5, normalizedSection);
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            }
        }
    }

    public void setMenuItemAvailability(Employee actor, long itemId, boolean available)
            throws SQLException {
        requireAdmin(actor);
        String sql = "UPDATE menu_item SET available = ? WHERE item_id = ?";
        try (Connection connection = Database.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBoolean(1, available);
            statement.setLong(2, itemId);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("The menu item no longer exists.");
            }
        }
    }

    public SavedOrder createOrder(Employee actor, Map<Long, Integer> quantities,
                                  BigDecimal taxRate) throws SQLException {
        return createOrder(actor, quantities, taxRate, "TAKEAWAY", null);
    }

    public SavedOrder createOrder(Employee actor, Map<Long, Integer> quantities,
                                  BigDecimal taxRate, String orderType, Integer tableNo)
            throws SQLException {
        if (!List.of("DINE_IN", "TAKEAWAY", "DELIVERY").contains(orderType)) {
            throw new IllegalArgumentException("Unknown order type.");
        }
        if ("DINE_IN".equals(orderType)) {
            if (tableNo == null || tableNo < 1 || tableNo > TABLE_COUNT) {
                throw new IllegalArgumentException("Choose a table for a dine-in order.");
            }
        } else {
            tableNo = null;
        }
        if (quantities.isEmpty()) {
            throw new IllegalArgumentException("Add at least one menu item to the order.");
        }
        if (taxRate.signum() < 0 || taxRate.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("Tax rate must be between 0 and 1.");
        }

        try (Connection connection = Database.open()) {
            connection.setAutoCommit(false);
            try {
                BigDecimal subtotal = BigDecimal.ZERO.setScale(2);
                List<OrderLine> lines = new ArrayList<>();
                String menuSql = "SELECT name, price FROM menu_item WHERE item_id = ? AND available = TRUE";
                try (PreparedStatement menuStatement = connection.prepareStatement(menuSql)) {
                    for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
                        int quantity = entry.getValue();
                        if (quantity < 1) {
                            throw new IllegalArgumentException("Item quantities must be positive.");
                        }
                        menuStatement.setLong(1, entry.getKey());
                        try (ResultSet result = menuStatement.executeQuery()) {
                            if (!result.next()) {
                                throw new SQLException("A selected menu item is unavailable. Refresh the menu.");
                            }
                            BigDecimal unitPrice = result.getBigDecimal("price");
                            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(quantity))
                                    .setScale(2, RoundingMode.HALF_UP);
                            subtotal = subtotal.add(lineTotal);
                            lines.add(new OrderLine(entry.getKey(), quantity, unitPrice, lineTotal));
                        }
                    }
                }

                if (tableNo != null) {
                    try (PreparedStatement check = connection.prepareStatement(
                            "SELECT 1 FROM restaurant_order WHERE status = 'OPEN' AND table_no = ?")) {
                        check.setInt(1, tableNo);
                        try (ResultSet taken = check.executeQuery()) {
                            if (taken.next()) {
                                throw new SQLException("Table " + tableNo + " already has an open order.");
                            }
                        }
                    }
                }
                BigDecimal tax = subtotal.multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
                BigDecimal total = subtotal.add(tax).setScale(2, RoundingMode.HALF_UP);
                long orderId;
                String orderSql = """
                        INSERT INTO restaurant_order (employee_id, subtotal, tax_amount, total_amount,
                                                      order_type, table_no)
                        VALUES (?, ?, ?, ?, ?, ?)
                        """;
                try (PreparedStatement statement =
                             connection.prepareStatement(orderSql, Statement.RETURN_GENERATED_KEYS)) {
                    statement.setLong(1, actor.id());
                    statement.setBigDecimal(2, subtotal);
                    statement.setBigDecimal(3, tax);
                    statement.setBigDecimal(4, total);
                    statement.setString(5, orderType);
                    if (tableNo == null) {
                        statement.setNull(6, java.sql.Types.INTEGER);
                    } else {
                        statement.setInt(6, tableNo);
                    }
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Could not retrieve the new order number.");
                        }
                        orderId = keys.getLong(1);
                    }
                }

                String lineSql = """
                        INSERT INTO order_item (order_id, item_id, quantity, unit_price, line_total)
                        VALUES (?, ?, ?, ?, ?)
                        """;
                try (PreparedStatement statement = connection.prepareStatement(lineSql)) {
                    for (OrderLine line : lines) {
                        statement.setLong(1, orderId);
                        statement.setLong(2, line.itemId());
                        statement.setInt(3, line.quantity());
                        statement.setBigDecimal(4, line.unitPrice());
                        statement.setBigDecimal(5, line.lineTotal());
                        statement.addBatch();
                    }
                    statement.executeBatch();
                }
                connection.commit();
                return new SavedOrder(orderId, subtotal, tax, total);
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            }
        }
    }

    public void recordPayment(long orderId, PaymentMethod method) throws SQLException {
        try (Connection connection = Database.open()) {
            connection.setAutoCommit(false);
            try {
                BigDecimal total;
                String orderSql = """
                        SELECT total_amount, status FROM restaurant_order
                        WHERE order_id = ?
                        """;
                try (PreparedStatement statement = connection.prepareStatement(orderSql)) {
                    statement.setLong(1, orderId);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) {
                            throw new SQLException("The order was not found.");
                        }
                        if (!"OPEN".equals(result.getString("status"))) {
                            throw new SQLException("Only open orders can be paid.");
                        }
                        total = result.getBigDecimal("total_amount");
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE restaurant_order SET status = 'PAID' WHERE order_id = ? AND status = 'OPEN'")) {
                    statement.setLong(1, orderId);
                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("The order is no longer open for payment.");
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO payment (order_id, amount, method) VALUES (?, ?, ?)")) {
                    statement.setLong(1, orderId);
                    statement.setBigDecimal(2, total);
                    statement.setString(3, method.name());
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            }
        }
    }

    public List<OrderSummary> listOrders(String search) throws SQLException {
        String sql = """
                SELECT o.order_id, e.full_name, o.order_date, o.status, o.total_amount,
                       o.order_type, o.table_no
                FROM restaurant_order o
                JOIN employee e ON e.employee_id = o.employee_id
                WHERE CAST(o.order_id AS CHAR) LIKE ? OR e.full_name LIKE ?
                ORDER BY o.order_date DESC
                LIMIT 250
                """;
        String value = "%" + search.trim() + "%";
        List<OrderSummary> orders = new ArrayList<>();
        try (Connection connection = Database.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, value);
            statement.setString(2, value);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    orders.add(new OrderSummary(
                            result.getLong("order_id"),
                            result.getString("full_name"),
                            result.getTimestamp("order_date").toLocalDateTime().toString().replace('T', ' '),
                            result.getString("status"),
                            result.getBigDecimal("total_amount"),
                            typeLabel(result.getString("order_type"), (Integer) result.getObject("table_no"))));
                }
            }
        }
        return orders;
    }

    public DashboardStats getDashboardStats() throws SQLException {
        String sql = """
                SELECT
                    (SELECT COUNT(*) FROM restaurant_order) AS total_orders,
                    (SELECT COUNT(*) FROM restaurant_order WHERE status = 'OPEN') AS open_orders,
                    (SELECT COUNT(*) FROM menu_item WHERE available = TRUE) AS available_items,
                    (SELECT COALESCE(SUM(amount), 0) FROM payment WHERE payment_status = 'PAID')
                        AS paid_revenue
                """;
        try (Connection connection = Database.open();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            if (!result.next()) {
                throw new SQLException("Could not load dashboard statistics.");
            }
            return new DashboardStats(
                    result.getLong("total_orders"),
                    result.getLong("open_orders"),
                    result.getLong("available_items"),
                    result.getBigDecimal("paid_revenue"));
        }
    }

    public List<DayRevenue> revenueLastDays(int days) throws SQLException {
        String sql = """
                SELECT date(payment_date, 'localtime') AS d, SUM(amount) AS total
                FROM payment
                WHERE payment_status = 'PAID'
                  AND date(payment_date, 'localtime') >= date('now', 'localtime', ?)
                GROUP BY d
                """;
        java.util.Map<String, BigDecimal> byDay = new java.util.HashMap<>();
        try (Connection connection = Database.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, "-" + (days - 1) + " days");
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    byDay.put(result.getString("d"), result.getBigDecimal("total"));
                }
            }
        }
        List<DayRevenue> list = new ArrayList<>();
        java.time.LocalDate today = java.time.LocalDate.now();
        for (int i = days - 1; i >= 0; i--) {
            java.time.LocalDate day = today.minusDays(i);
            String label = day.getDayOfWeek().getDisplayName(
                    java.time.format.TextStyle.SHORT, java.util.Locale.ENGLISH);
            list.add(new DayRevenue(label, byDay.getOrDefault(day.toString(), BigDecimal.ZERO)));
        }
        return list;
    }

    public List<TopDish> topDishes(int limit) throws SQLException {
        String sql = """
                SELECT m.name AS name, SUM(oi.quantity) AS qty
                FROM order_item oi
                JOIN menu_item m ON m.item_id = oi.item_id
                JOIN restaurant_order o ON o.order_id = oi.order_id
                WHERE o.status <> 'CANCELLED'
                GROUP BY m.item_id, m.name
                ORDER BY qty DESC, m.name
                LIMIT ?
                """;
        List<TopDish> list = new ArrayList<>();
        try (Connection connection = Database.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, limit);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    list.add(new TopDish(result.getString("name"), result.getLong("qty")));
                }
            }
        }
        return list;
    }

    private static String typeLabel(String type, Integer tableNo) {
        if ("DINE_IN".equals(type)) {
            return "Dine-in" + (tableNo == null ? "" : " T" + tableNo);
        }
        return "DELIVERY".equals(type) ? "Delivery" : "Takeaway";
    }

    public List<OccupiedTable> occupiedTables() throws SQLException {
        String sql = """
                SELECT table_no, order_id, total_amount FROM restaurant_order
                WHERE status = 'OPEN' AND table_no IS NOT NULL
                ORDER BY table_no
                """;
        List<OccupiedTable> list = new ArrayList<>();
        try (Connection connection = Database.open();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                list.add(new OccupiedTable(result.getInt("table_no"), result.getLong("order_id"),
                        result.getBigDecimal("total_amount")));
            }
        }
        return list;
    }

    public Receipt getReceipt(long orderId) throws SQLException {
        String head = """
                SELECT o.order_id, o.order_date, e.full_name, o.status, o.subtotal, o.tax_amount,
                       o.total_amount, o.order_type, o.table_no,
                       (SELECT p.method FROM payment p WHERE p.order_id = o.order_id
                        AND p.payment_status = 'PAID') AS method
                FROM restaurant_order o
                JOIN employee e ON e.employee_id = o.employee_id
                WHERE o.order_id = ?
                """;
        String linesSql = """
                SELECT m.name, oi.quantity, oi.unit_price, oi.line_total
                FROM order_item oi JOIN menu_item m ON m.item_id = oi.item_id
                WHERE oi.order_id = ? ORDER BY oi.order_item_id
                """;
        try (Connection connection = Database.open();
             PreparedStatement statement = connection.prepareStatement(head)) {
            statement.setLong(1, orderId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("The order was not found.");
                }
                List<ReceiptLine> lines = new ArrayList<>();
                try (PreparedStatement ls = connection.prepareStatement(linesSql)) {
                    ls.setLong(1, orderId);
                    try (ResultSet lr = ls.executeQuery()) {
                        while (lr.next()) {
                            lines.add(new ReceiptLine(lr.getString("name"), lr.getInt("quantity"),
                                    lr.getBigDecimal("unit_price"), lr.getBigDecimal("line_total")));
                        }
                    }
                }
                return new Receipt(orderId,
                        result.getTimestamp("order_date").toLocalDateTime().toString().replace('T', ' '),
                        result.getString("full_name"), result.getString("order_type"),
                        (Integer) result.getObject("table_no"), result.getString("status"),
                        result.getString("method"), lines, result.getBigDecimal("subtotal"),
                        result.getBigDecimal("tax_amount"), result.getBigDecimal("total_amount"));
            }
        }
    }

    public void setMenuItemSection(Employee actor, long itemId, String section) throws SQLException {
        requireAdmin(actor);
        String normalized = normalizeSection(section);
        try (Connection connection = Database.open();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE menu_item SET section = ? WHERE item_id = ?")) {
            statement.setString(1, normalized);
            statement.setLong(2, itemId);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("The menu item no longer exists.");
            }
        }
    }

    // ---------- starter menu ----------

    public record SampleItem(String section, String category, String name, String description,
                             String price) {
    }

    public static final List<SampleItem> STARTER_MENU = List.of(
            new SampleItem(SECTION_FOOD, "Main Dishes", "Grilled Chicken Plate", "Half chicken, rice and salad", "180.00"),
            new SampleItem(SECTION_FOOD, "Main Dishes", "Beef Steak", "Grilled steak with mushroom sauce", "260.00"),
            new SampleItem(SECTION_FOOD, "Main Dishes", "Mixed Grill", "Kofta, shish tawook and lamb chops", "320.00"),
            new SampleItem(SECTION_FOOD, "Main Dishes", "Chicken Biryani", "Spiced rice with chicken", "150.00"),
            new SampleItem(SECTION_FOOD, "Main Dishes", "Grilled Salmon", "Salmon fillet with lemon butter", "240.00"),
            new SampleItem(SECTION_FOOD, "Soups", "Chicken Soup", "Creamy chicken soup", "70.00"),
            new SampleItem(SECTION_FOOD, "Soups", "Lentil Soup", "Traditional lentil soup", "55.00"),
            new SampleItem(SECTION_FOOD, "Soups", "Cream of Mushroom", "Mushroom cream soup", "65.00"),
            new SampleItem(SECTION_FOOD, "Soups", "Seafood Soup", "Shrimp and fish soup", "95.00"),
            new SampleItem(SECTION_FOOD, "Pizza", "Margherita Pizza", "Tomato, mozzarella and basil", "130.00"),
            new SampleItem(SECTION_FOOD, "Pizza", "Pepperoni Pizza", "Beef pepperoni and cheese", "160.00"),
            new SampleItem(SECTION_FOOD, "Pizza", "Chicken BBQ Pizza", "BBQ chicken and onions", "175.00"),
            new SampleItem(SECTION_FOOD, "Pizza", "Four Cheese Pizza", "Mozzarella, cheddar, gouda, parmesan", "165.00"),
            new SampleItem(SECTION_FOOD, "Burgers", "Classic Beef Burger", "Beef patty, cheese and pickles", "120.00"),
            new SampleItem(SECTION_FOOD, "Burgers", "Chicken Burger", "Crispy chicken fillet", "110.00"),
            new SampleItem(SECTION_FOOD, "Burgers", "Double Cheese Burger", "Two patties and double cheese", "165.00"),
            new SampleItem(SECTION_FOOD, "Chicken", "Fried Chicken (4 pcs)", "Crispy fried chicken", "140.00"),
            new SampleItem(SECTION_FOOD, "Chicken", "Chicken Strips", "Breaded chicken strips", "120.00"),
            new SampleItem(SECTION_FOOD, "Chicken", "Chicken Wings", "Spicy grilled wings", "95.00"),
            new SampleItem(SECTION_FOOD, "Salads", "Caesar Salad", "Romaine, parmesan and croutons", "90.00"),
            new SampleItem(SECTION_FOOD, "Salads", "Greek Salad", "Feta, olives and cucumber", "85.00"),
            new SampleItem(SECTION_FOOD, "Salads", "Green Salad", "Fresh seasonal greens", "60.00"),
            new SampleItem(SECTION_FOOD, "Sides", "French Fries", "Golden fries", "45.00"),
            new SampleItem(SECTION_FOOD, "Sides", "Onion Rings", "Crispy onion rings", "55.00"),
            new SampleItem(SECTION_FOOD, "Sides", "Garlic Bread", "Toasted garlic bread", "50.00"),
            new SampleItem(SECTION_FOOD, "Sides", "Steamed Rice", "Plain steamed rice", "35.00"),
            new SampleItem(SECTION_FOOD, "Desserts", "Chocolate Cake", "Molten chocolate slice", "75.00"),
            new SampleItem(SECTION_FOOD, "Desserts", "Cheesecake", "New York style cheesecake", "80.00"),
            new SampleItem(SECTION_FOOD, "Desserts", "Ice Cream", "Three scoops", "55.00"),
            new SampleItem(SECTION_FOOD, "Desserts", "Baklava", "Pistachio baklava", "70.00"),
            new SampleItem(SECTION_HOT, "Hot Drinks", "Espresso", "Single shot", "40.00"),
            new SampleItem(SECTION_HOT, "Hot Drinks", "Cappuccino", "Espresso with milk foam", "55.00"),
            new SampleItem(SECTION_HOT, "Hot Drinks", "Latte", "Espresso with steamed milk", "60.00"),
            new SampleItem(SECTION_HOT, "Hot Drinks", "Turkish Coffee", "Traditional Turkish coffee", "45.00"),
            new SampleItem(SECTION_HOT, "Hot Drinks", "Tea", "Black tea", "30.00"),
            new SampleItem(SECTION_HOT, "Hot Drinks", "Mint Tea", "Fresh mint infusion", "35.00"),
            new SampleItem(SECTION_HOT, "Hot Drinks", "Hot Chocolate", "Milk and dark chocolate", "65.00"),
            new SampleItem(SECTION_COLD, "Cold Drinks", "Iced Coffee", "Cold brewed coffee over ice", "60.00"),
            new SampleItem(SECTION_COLD, "Cold Drinks", "Iced Latte", "Espresso, milk and ice", "65.00"),
            new SampleItem(SECTION_COLD, "Cold Drinks", "Iced Mocha", "Coffee, chocolate and ice", "70.00"),
            new SampleItem(SECTION_COLD, "Cold Drinks", "Fresh Orange Juice", "Freshly squeezed", "55.00"),
            new SampleItem(SECTION_COLD, "Cold Drinks", "Lemon Mint", "Lemon and mint cooler", "45.00"),
            new SampleItem(SECTION_COLD, "Cold Drinks", "Soft Drink", "Chilled can", "30.00"),
            new SampleItem(SECTION_COLD, "Cold Drinks", "Milkshake", "Vanilla or chocolate", "75.00"),
            new SampleItem(SECTION_COLD, "Cold Drinks", "Mineral Water", "600 ml bottle", "15.00"));

    /** Fills an empty database with the starter menu. An existing menu is never touched. */
    public static int seedStarterMenuIfEmpty() throws SQLException {
        try (Connection connection = Database.open()) {
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM menu_item")) {
                if (result.next() && result.getLong(1) > 0) {
                    return 0;
                }
            }
            return insertStarterItems(connection, false);
        }
    }

    /** Administrator action: adds every starter item that is not on the menu yet. */
    public int loadStarterMenu(Employee actor) throws SQLException {
        requireAdmin(actor);
        try (Connection connection = Database.open()) {
            return insertStarterItems(connection, true);
        }
    }

    private static int insertStarterItems(Connection connection, boolean skipExisting)
            throws SQLException {
        int added = 0;
        boolean autoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            for (SampleItem item : STARTER_MENU) {
                if (skipExisting && itemExists(connection, item)) {
                    continue;
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO category (name) VALUES (?) ON CONFLICT(name) DO NOTHING")) {
                    statement.setString(1, item.category());
                    statement.executeUpdate();
                }
                long categoryId;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT category_id FROM category WHERE name = ?")) {
                    statement.setString(1, item.category());
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) {
                            throw new SQLException("Could not resolve the category " + item.category());
                        }
                        categoryId = result.getLong("category_id");
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO menu_item (category_id, name, description, price, section) VALUES (?, ?, ?, ?, ?)")) {
                    statement.setLong(1, categoryId);
                    statement.setString(2, item.name());
                    statement.setString(3, item.description());
                    statement.setBigDecimal(4, new BigDecimal(item.price()));
                    statement.setString(5, item.section());
                    statement.executeUpdate();
                }
                added++;
            }
            connection.commit();
        } catch (SQLException | RuntimeException ex) {
            connection.rollback();
            throw ex;
        } finally {
            connection.setAutoCommit(autoCommit);
        }
        return added;
    }

    private static boolean itemExists(Connection connection, SampleItem item) throws SQLException {
        String sql = """
                SELECT COUNT(*) FROM menu_item m
                JOIN category c ON c.category_id = m.category_id
                WHERE m.name = ? AND c.name = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, item.name());
            statement.setString(2, item.category());
            try (ResultSet result = statement.executeQuery()) {
                return result.next() && result.getLong(1) > 0;
            }
        }
    }

    private static void requireAdmin(Employee actor) {
        if (!actor.isAdmin()) {
            throw new SecurityException("Administrator access is required for this action.");
        }
    }

    private record OrderLine(long itemId, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {
    }
}
