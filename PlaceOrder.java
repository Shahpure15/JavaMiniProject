package RestaurantSystem;
import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.sql.*;

public class PlaceOrder extends JFrame {

    private JTextArea menuArea;
    private JTextArea suggestions;
    private JTextField item;
    private Timer debounceTimer;

    public PlaceOrder() {
        setTitle("Place Order");
        setSize(600, 400);
        setLayout(new BorderLayout(10, 10));

        // LEFT PANEL: INPUTS
        JPanel leftPanel = new JPanel(new GridLayout(6, 1, 5, 5));
        leftPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        item = new JTextField();
        JTextField qty = new JTextField();
        JButton orderBtn = new JButton("Place Order");

        leftPanel.add(new JLabel("Item Name:"));
        leftPanel.add(item);
        leftPanel.add(new JLabel("Quantity:"));
        leftPanel.add(qty);
        leftPanel.add(new JLabel(""));
        leftPanel.add(orderBtn);

        // RIGHT PANEL: MENU VIEW
        menuArea = new JTextArea();
        menuArea.setEditable(false);
        menuArea.setBorder(BorderFactory.createTitledBorder("Current Menu"));
        
        suggestions = new JTextArea(5, 20);
        suggestions.setEditable(false);
        suggestions.setBorder(BorderFactory.createTitledBorder("Suggestions (Type to search)"));

        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.add(new JScrollPane(menuArea), BorderLayout.CENTER);
        rightPanel.add(new JScrollPane(suggestions), BorderLayout.SOUTH);

        add(leftPanel, BorderLayout.WEST);
        add(rightPanel, BorderLayout.CENTER);

        refreshMenu();

        // SUGGESTIONS LOGIC
        debounceTimer = new Timer(300, e -> showSuggestions(item.getText().trim()));
        debounceTimer.setRepeats(false);

        item.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent e) {
                if (debounceTimer.isRunning()) debounceTimer.restart();
                else debounceTimer.start();
            }
        });

        orderBtn.addActionListener(e -> {
            String itemName = item.getText().trim();
            String qtyStr = qty.getText().trim();

            if (itemName.isEmpty() || qtyStr.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter item name and quantity");
                return;
            }

            try (Connection con = DBConnection.getConnection()) {
                if (con == null) {
                    JOptionPane.showMessageDialog(this, "DB Connection Failed");
                    return;
                }

                // migration for status column
                try (Statement st = con.createStatement()) {
                    try {
                        st.executeUpdate("ALTER TABLE orders ADD COLUMN status VARCHAR(20) DEFAULT 'In-Progress'");
                    } catch (SQLException ignore) {}
                }

                String query = "SELECT price FROM menu WHERE item_name=?";
                try (PreparedStatement pst = con.prepareStatement(query)) {
                    pst.setString(1, itemName);

                    try (ResultSet rs = pst.executeQuery()) {
                        if (rs.next()) {
                            double price = rs.getDouble("price");
                            int quantity = Integer.parseInt(qtyStr);
                            if (quantity <= 0) throw new NumberFormatException();
                            double total = price * quantity;

                            String insert = "INSERT INTO orders(item_name, quantity, total, status) VALUES(?,?,?,'In-Progress')";
                            try (PreparedStatement pst2 = con.prepareStatement(insert)) {
                                pst2.setString(1, itemName);
                                pst2.setInt(2, quantity);
                                pst2.setDouble(3, total);
                                pst2.executeUpdate();

                                // Generate Digital Receipt
                                String receipt = String.format(
                                    "---------- GOURMET GARDEN ----------\n" +
                                    "Date: %s\n" +
                                    "Item: %-15s\n" +
                                    "Qty:  %-15d\n" +
                                    "Rate: Rs.%-12.2f\n" +
                                    "------------------------------------\n" +
                                    "TOTAL: Rs.%.2f\n" +
                                    "------------------------------------\n" +
                                    "THANK YOU! VISIT AGAIN!",
                                    new java.util.Date().toString(), itemName, quantity, price, total
                                );

                                JOptionPane.showMessageDialog(this, new JTextArea(receipt), "Order Receipt", JOptionPane.INFORMATION_MESSAGE);
                                
                                item.setText("");
                                qty.setText("");
                                suggestions.setText("");
                                refreshMenu(); // Update menu view if needed
                            }
                        } else {
                            JOptionPane.showMessageDialog(this, "Item not found!");
                        }
                    }
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Invalid quantity");
            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "Error placing order!");
            }
        });

        setVisible(true);
    }

    private void refreshMenu() {
        menuArea.setText("");
        try (Connection con = DBConnection.getConnection()) {
            if (con == null) return;
            try (Statement st = con.createStatement();
                 ResultSet rs = st.executeQuery("SELECT item_name, price FROM menu")) {
                while (rs.next()) {
                    menuArea.append(rs.getString("item_name") + " - Rs." + rs.getDouble("price") + "\n");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void showSuggestions(String text) {
        if (text.isEmpty()) {
            suggestions.setText("");
            return;
        }
        try (Connection con = DBConnection.getConnection()) {
            if (con == null) return;
            String query = "SELECT item_name, price FROM menu WHERE item_name LIKE ? LIMIT 5";
            try (PreparedStatement pst = con.prepareStatement(query)) {
                pst.setString(1, "%" + text + "%");
                try (ResultSet rs = pst.executeQuery()) {
                    suggestions.setText("");
                    while (rs.next()) {
                        suggestions.append("- " + rs.getString("item_name") + " (Rs." + rs.getDouble("price") + ")\n");
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}