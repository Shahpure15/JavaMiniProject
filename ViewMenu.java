package RestaurantSystem;

import javax.swing.*;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class ViewMenu extends JFrame {
    private JTable table;
    private DefaultTableModel model;

    public ViewMenu() {
        setTitle("Menu Card");
        setSize(500, 400);
        setLayout(new BorderLayout());
        setLocationRelativeTo(null);

        String[] columns = {"ID", "Item Name", "Price (Rs.)"};
        model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return column == 2; } // Only Price is editable
        };
        table = new JTable(model);
        
        JPanel topPanel = new JPanel(new BorderLayout());
        JButton refreshBtn = new JButton("Refresh Menu");
        JButton updateBtn = new JButton("Save Updates");
        updateBtn.setBackground(new Color(150, 150, 255));
        
        JPanel btnRightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnRightPanel.add(refreshBtn);
        btnRightPanel.add(updateBtn);
        
        JLabel hintLabel = new JLabel(" (Double-click price to edit)");
        hintLabel.setFont(new Font("Arial", Font.ITALIC, 10));
        topPanel.add(hintLabel, BorderLayout.WEST);
        topPanel.add(btnRightPanel, BorderLayout.EAST);
        
        add(topPanel, BorderLayout.NORTH);

        loadData(model);

        refreshBtn.addActionListener(e -> loadData(model));
        updateBtn.addActionListener(e -> savePriceUpdate());

        add(new JScrollPane(table), BorderLayout.CENTER);
        setVisible(true);
    }

    private void savePriceUpdate() {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Select a row and edit the price first!");
            return;
        }
        
        int id = (int) model.getValueAt(row, 0);
        double newPrice;
        try {
            newPrice = Double.parseDouble(model.getValueAt(row, 2).toString());
            if (newPrice < 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Invalid price entered!");
            return;
        }

        try (Connection con = DBConnection.getConnection()) {
            if (con == null) return;
            String sql = "UPDATE menu SET price = ? WHERE id = ?";
            try (PreparedStatement pst = con.prepareStatement(sql)) {
                pst.setDouble(1, newPrice);
                pst.setInt(2, id);
                pst.executeUpdate();
                JOptionPane.showMessageDialog(this, "Price updated successfully for Item ID: " + id);
                loadData(model);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadData(DefaultTableModel model) {
        model.setRowCount(0);
        try (Connection con = DBConnection.getConnection()) {
            if (con == null) return;
            try (Statement st = con.createStatement();
                 ResultSet rs = st.executeQuery("SELECT * FROM menu")) {

                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getInt("id"),
                        rs.getString("item_name"),
                        rs.getDouble("price")
                    });
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading menu data.");
        }
    }
}
