package hrms.ui;

import hrms.dao.DepartmentDAO;
import hrms.domain.Department;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * DepartmentPanel.java
 * package: hrms.ui
 */
public class DepartmentPanel extends JPanel {

    private final DepartmentDAO deptDAO = new DepartmentDAO();
    private JTable              table;
    private DefaultTableModel   model;

    public DepartmentPanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        buildTable();
        buildToolbar();
        loadData();
    }

    private void buildTable() {
        String[] cols = {"ID", "Name", "Location", "Budget Code", "Work Type", "Manager"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        table.setRowHeight(24);
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    private void buildToolbar() {
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        JButton btnAdd     = new JButton("➕  Add Department");
        JButton btnRefresh = new JButton("🔄  Refresh");

        btnAdd.addActionListener(e -> showAddDialog());
        btnRefresh.addActionListener(e -> loadData());

        toolbar.add(btnAdd);
        toolbar.add(btnRefresh);
        add(toolbar, BorderLayout.NORTH);
    }

    private void loadData() {
        model.setRowCount(0);
        try {
            for (Department d : deptDAO.findAllActive()) {
                model.addRow(new Object[]{
                    d.getId(), d.getName(), d.getLocation(),
                    d.getBudgetCode(), d.getWorkType(),
                    d.getManager() != null ? d.getManager().getFullName() : "—"
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showAddDialog() {
        JTextField name       = new JTextField(20);
        JTextField location   = new JTextField(20);
        JTextField budgetCode = new JTextField(15);
        String[] types        = {"OFFICE", "REMOTE", "HYBRID"};
        JComboBox<String> cbType = new JComboBox<>(types);

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Department Name:")); form.add(name);
        form.add(new JLabel("Location:"));        form.add(location);
        form.add(new JLabel("Budget Code:"));     form.add(budgetCode);
        form.add(new JLabel("Work Type:"));       form.add(cbType);

        int res = JOptionPane.showConfirmDialog(this, form,
            "Add Department", JOptionPane.OK_CANCEL_OPTION);
        if (res != JOptionPane.OK_OPTION) return;

        if (name.getText().isBlank()) {
            JOptionPane.showMessageDialog(this, "Name is required.", "Error",
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        try {
            Department d = new Department(name.getText().trim(),
                location.getText().trim(), budgetCode.getText().trim(),
                Department.WorkType.valueOf(cbType.getSelectedItem().toString()));
            deptDAO.save(d);
            loadData();
            JOptionPane.showMessageDialog(this, "Department added! ID: " + d.getId());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
