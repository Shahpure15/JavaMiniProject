package RestaurantSystem;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class OrderManagement extends JFrame {
    private JTable table;
    private DefaultTableModel model;

    public OrderManagement() {
        setTitle("Active Order Management");
        setSize(700, 500);
        setLayout(new BorderLayout());
        setLocationRelativeTo(null);

        String[] cols = {"Order ID", "Item Name", "Qty", "Total", "Status"};
        model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(model);
        
        JButton refreshBtn = new JButton("Refresh Orders");
        JButton completeBtn = new JButton("Mark as Completed");
        completeBtn.setBackground(new Color(150, 255, 150));
        
        JPanel btnPanel = new JPanel();
        btnPanel.add(refreshBtn);
        btnPanel.add(completeBtn);
        
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(btnPanel, BorderLayout.SOUTH);

        refreshBtn.addActionListener(e -> loadOrders());
        completeBtn.addActionListener(e -> markCompleted());

        loadOrders();
        setVisible(true);
    }

    private void loadOrders() {
        model.setRowCount(0);
        try (Connection con = DBConnection.getConnection()) {
            if (con == null) return;
            
            // migration for status column
            try (Statement st = con.createStatement()) {
                try {
                    st.executeUpdate("ALTER TABLE orders ADD COLUMN status VARCHAR(20) DEFAULT 'In-Progress'");
                } catch (SQLException ignore) {}
            }

            String query = "SELECT order_id, item_name, quantity, total, status FROM orders WHERE status = 'In-Progress' ORDER BY order_id DESC";
            try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery(query)) {
                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getInt("order_id"),
                        rs.getString("item_name"),
                        rs.getInt("quantity"),
                        rs.getDouble("total"),
                        rs.getString("status")
                    });
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void markCompleted() {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Select an order to complete");
            return;
        }
        int id = (int) model.getValueAt(row, 0);
        try (Connection con = DBConnection.getConnection()) {
            if (con == null) return;
            String sql = "UPDATE orders SET status = 'Completed' WHERE order_id = ?";
            try (PreparedStatement pst = con.prepareStatement(sql)) {
                pst.setInt(1, id);
                pst.executeUpdate();
                JOptionPane.showMessageDialog(this, "Order #"+id+" marked as Completed!");
                loadOrders();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}