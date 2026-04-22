package RestaurantSystem;

import javax.swing.*;
import java.awt.*;
import java.sql.*;

public class RestaurantUI extends JFrame {

    public RestaurantUI() {
        setTitle("Gourmet Garden - Restaurant Management System");
        setSize(500, 400);
        setLayout(new BorderLayout(10, 10));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null); // Center window

        // Header
        JPanel header = new JPanel();
        header.setBackground(new Color(70, 130, 180));
        JLabel titleLabel = new JLabel("RESTAURANT MANAGEMENT SYSTEM");
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
        header.add(titleLabel);
        add(header, BorderLayout.NORTH);

        // Main Menu Buttons
        JPanel menuPanel = new JPanel(new GridLayout(2, 2, 15, 15));
        menuPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JButton addItemBtn = createStyledButton("Add/Edit Menu", new Color(144, 238, 144));
        JButton viewMenuBtn = createStyledButton("View Menu Card", new Color(173, 216, 230));
        JButton placeOrderBtn = createStyledButton("Place New Order", new Color(255, 182, 193));
        JButton manageOrdersBtn = createStyledButton("Order Management", new Color(255, 100, 100));
        JButton viewSalesBtn = createStyledButton("Order History", new Color(255, 255, 153));

        menuPanel.add(addItemBtn);
        menuPanel.add(viewMenuBtn);
        menuPanel.add(placeOrderBtn);
        menuPanel.add(manageOrdersBtn);
        menuPanel.add(viewSalesBtn);

        add(menuPanel, BorderLayout.CENTER);

        // Footer
        JPanel footer = new JPanel();
        JButton exitBtn = new JButton("Exit System");
        footer.add(exitBtn);
        add(footer, BorderLayout.SOUTH);

        // Action Listeners
        addItemBtn.addActionListener(e -> new AddItem());
        viewMenuBtn.addActionListener(e -> new ViewMenu());
        placeOrderBtn.addActionListener(e -> new PlaceOrder());
        manageOrdersBtn.addActionListener(e -> new OrderManagement());
        viewSalesBtn.addActionListener(e -> showOrderHistory()); // We'll implement this simple helper
        exitBtn.addActionListener(e -> System.exit(0));

        setVisible(true);
    }

    private JButton createStyledButton(String text, Color color) {
        JButton btn = new JButton(text);
        btn.setBackground(color);
        btn.setFont(new Font("Arial", Font.BOLD, 14));
        btn.setFocusPainted(false);
        return btn;
    }

    private void showOrderHistory() {
        JFrame historyFrame = new JFrame("Order History");
        historyFrame.setSize(500, 400);
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setFont(new Font("Monospaced", Font.PLAIN, 12));

        try (Connection con = DBConnection.getConnection()) {
            if (con == null) return;
            try (Statement st = con.createStatement();
                 ResultSet rs = st.executeQuery("SELECT * FROM orders ORDER BY order_id DESC")) {
                area.append(String.format("%-5s | %-20s | %-5s | %-10s\n", "ID", "Item Name", "Qty", "Total"));
                area.append("------------------------------------------------------------\n");
                while (rs.next()) {
                    area.append(String.format("%-5d | %-20s | %-5d | Rs.%.2f\n", 
                        rs.getInt("order_id"), rs.getString("item_name"), 
                        rs.getInt("quantity"), rs.getDouble("total")));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        historyFrame.add(new JScrollPane(area));
        historyFrame.setLocationRelativeTo(this);
        historyFrame.setVisible(true);
    }

    public static void main(String[] args) {
        new RestaurantUI();
    }
}