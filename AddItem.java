package RestaurantSystem;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
public class AddItem extends JFrame {

    JTextField nameField, priceField;
    JTextArea suggestions;
    private Timer debounceTimer;

    public AddItem() {
        setTitle("Smart Add Menu Item");
        setSize(400, 300);
        setLayout(new BorderLayout());

        JPanel inputPanel = new JPanel(new GridLayout(3, 2, 10, 10));

        nameField = new JTextField();
        priceField = new JTextField();
        JButton addBtn = new JButton("Add / Update");
        JButton deleteBtn = new JButton("Delete Item");
        deleteBtn.setBackground(new Color(255, 200, 200));

        inputPanel.add(new JLabel("Item Name:"));
        inputPanel.add(nameField);
        inputPanel.add(new JLabel("Price:"));
        inputPanel.add(priceField);
        inputPanel.add(deleteBtn);
        inputPanel.add(addBtn);

        suggestions = new JTextArea();
        suggestions.setEditable(false);
        suggestions.setBorder(BorderFactory.createTitledBorder("Suggestions"));

        add(inputPanel, BorderLayout.NORTH);
        add(new JScrollPane(suggestions), BorderLayout.CENTER);

        // 🔥 REAL-TIME SUGGESTIONS WITH DEBOUNCER
        debounceTimer = new Timer(300, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                showSuggestions(nameField.getText());
            }
        });
        debounceTimer.setRepeats(false);

        nameField.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent e) {
                if (debounceTimer.isRunning()) {
                    debounceTimer.restart();
                } else {
                    debounceTimer.start();
                }
            }
        });

        // 🔥 ADD / UPDATE LOGIC
        addBtn.addActionListener(e -> handleAdd());

        deleteBtn.addActionListener(e -> handleDelete());

        setVisible(true);
    }

    private void handleDelete() {
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Enter item name to delete");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this, "Are you sure you want to delete '" + name + "'?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        try (Connection con = DBConnection.getConnection()) {
            if (con == null) return;
            String sql = "DELETE FROM menu WHERE LOWER(item_name) = LOWER(?)";
            try (PreparedStatement pst = con.prepareStatement(sql)) {
                pst.setString(1, name);
                int rows = pst.executeUpdate();
                if (rows > 0) {
                    JOptionPane.showMessageDialog(this, "Item Deleted!");
                    nameField.setText("");
                    priceField.setText("");
                    suggestions.setText("");
                } else {
                    JOptionPane.showMessageDialog(this, "Item not found");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void showSuggestions(String text) {
        if (text == null || text.trim().isEmpty()) {
            suggestions.setText("");
            return;
        }
        try (Connection con = DBConnection.getConnection()) {
            if (con == null) return;

            String query = "SELECT item_name, price FROM menu WHERE item_name LIKE ? LIMIT 5";
            try (PreparedStatement pst = con.prepareStatement(query)) {
                pst.setString(1, "%" + text + "%");

                try (ResultSet rs = pst.executeQuery()) {
                    suggestions.setText("Possible matches:\n");
                    boolean found = false;
                    while (rs.next()) {
                        suggestions.append("- " + rs.getString("item_name") + " (₹" + rs.getDouble("price") + ")\n");
                        found = true;
                    }
                    if (!found) {
                        suggestions.setText("No similar items found.");
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void handleAdd() {
        String name = nameField.getText().trim();
        String priceText = priceField.getText().trim();

        if (name.isEmpty() || priceText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill all fields");
            return;
        }

        double price;
        try {
            price = Double.parseDouble(priceText);
            if (price < 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Invalid Price");
            return;
        }

        try (Connection con = DBConnection.getConnection()) {
            if (con == null) {
                JOptionPane.showMessageDialog(this, "DB Connection Failed");
                return;
            }

            // 🔍 CHECK EXACT OR SIMILAR MATCH
            // Use soundex or simpler distance if possible, but for a college project, 
            // a combination of LOWER exact match and LIKE is good.
            String checkQuery = "SELECT item_name, price FROM menu WHERE LOWER(item_name) = LOWER(?)";
            try (PreparedStatement pst1 = con.prepareStatement(checkQuery)) {
                pst1.setString(1, name);
                try (ResultSet rs = pst1.executeQuery()) {
                    if (rs.next()) {
                        String existingName = rs.getString("item_name");
                        double existingPrice = rs.getDouble("price");

                        String message = String.format("Item '%s' already exists (₹%.2f).\nUpdate its price to ₹%.2f?", existingName, existingPrice, price);
                        Object[] options = {"Update Price", "Cancel"};
                        int choice = JOptionPane.showOptionDialog(this, message, "Item Exists",
                                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, options[0]);

                        if (choice == 0) { // Update Price
                            String update = "UPDATE menu SET price=? WHERE item_name=?";
                            try (PreparedStatement pst2 = con.prepareStatement(update)) {
                                pst2.setDouble(1, price);
                                pst2.setString(2, existingName);
                                pst2.executeUpdate();
                                JOptionPane.showMessageDialog(this, "Price Updated!");
                                nameField.setText("");
                                priceField.setText("");
                                suggestions.setText("");
                            }
                        }
                        return;
                    }
                }
            }

            // If not an exact match, check for very similar names (optional refinement)
            String fuzzyQuery = "SELECT item_name FROM menu WHERE item_name LIKE ? OR ? LIKE CONCAT('%', item_name, '%')";
            try (PreparedStatement pstFuzzy = con.prepareStatement(fuzzyQuery)) {
                String partial = name.length() > 3 ? name.substring(0, 3) : name;
                pstFuzzy.setString(1, "%" + partial + "%");
                pstFuzzy.setString(2, name);
                try (ResultSet rsFuzzy = pstFuzzy.executeQuery()) {
                    if (rsFuzzy.next()) {
                        String match = rsFuzzy.getString("item_name");
                        int confirm = JOptionPane.showConfirmDialog(this, 
                            "Similar item '" + match + "' found. Add '" + name + "' as a NEW item anyway?", 
                            "Similar Item Hint", JOptionPane.YES_NO_OPTION);
                        if (confirm != JOptionPane.YES_OPTION) return;
                    }
                }
            }

            // INSERT NEW (if no exact match OR user chose to add new anyway)
            String insert = "INSERT INTO menu(item_name, price) VALUES(?,?)";
            try (PreparedStatement pst3 = con.prepareStatement(insert)) {
                pst3.setString(1, name);
                pst3.setDouble(2, price);
                pst3.executeUpdate();
                JOptionPane.showMessageDialog(this, "Item added successfully!");
                nameField.setText("");
                priceField.setText("");
                suggestions.setText("");
            }
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage());
        }
    }
}