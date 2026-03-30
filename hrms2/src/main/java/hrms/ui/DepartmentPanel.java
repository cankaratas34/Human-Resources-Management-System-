package hrms.ui;

import hrms.dao.DepartmentDAO;
import hrms.domain.Department;
import hrms.domain.Employee;
import hrms.service.EmployeeService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * DepartmentPanel.java
 * package: hrms.ui
 */
public class DepartmentPanel extends JPanel {

    private final DepartmentDAO   deptDAO     = new DepartmentDAO();
    private final EmployeeService empService  = new EmployeeService();
    private final Employee        loggedInUser;
    private JTable              table;
    private DefaultTableModel   model;

    public DepartmentPanel(Employee loggedInUser) {
        this.loggedInUser = loggedInUser;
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
        JButton btnDelete  = new JButton("🗑  Delete");
        JButton btnEdit    = new JButton("✏️  Edit Department");

        btnAdd.addActionListener(e -> showAddDialog());
        btnRefresh.addActionListener(e -> loadData());
        btnDelete.addActionListener(e -> deactivateSelected());
        btnEdit.addActionListener(e -> showEditDialog());

        toolbar.add(btnAdd);
        toolbar.add(btnRefresh);
        toolbar.add(btnDelete);
        toolbar.add(btnEdit);

        if (!loggedInUser.getSystemRole().equals("ADMIN")) {
            btnAdd.setEnabled(false);
            btnDelete.setEnabled(false);
            btnEdit.setEnabled(false);
        }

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
        try {
            List<Employee> employees = empService.getAllActive();
            JTextField name       = new JTextField(20);
            JTextField location   = new JTextField(20);
            JTextField budgetCode = new JTextField(15);
            String[] types        = {"OFFICE", "REMOTE", "HYBRID"};
            JComboBox<String> cbType = new JComboBox<>(types);

            JComboBox<Employee> cbManager = new JComboBox<>();
            cbManager.addItem(null); // No manager option
            for (Employee e : employees) {
                cbManager.addItem(e);
            }
            cbManager.setRenderer((list, value, idx, sel, focus) -> {
                if (value == null) return new JLabel("No Manager");
                return new JLabel(value.getFullName());
            });

            JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
            form.add(new JLabel("Department Name:")); form.add(name);
            form.add(new JLabel("Location:"));        form.add(location);
            form.add(new JLabel("Budget Code:"));     form.add(budgetCode);
            form.add(new JLabel("Work Type:"));       form.add(cbType);
            form.add(new JLabel("Manager:"));         form.add(cbManager);

            int res = JOptionPane.showConfirmDialog(this, form,
                "Add Department", JOptionPane.OK_CANCEL_OPTION);
            if (res != JOptionPane.OK_OPTION) return;

            if (name.getText().isBlank()) {
                JOptionPane.showMessageDialog(this, "Name is required.", "Error",
                    JOptionPane.ERROR_MESSAGE);
                return;
            }

            Department d = new Department(name.getText().trim(),
                location.getText().trim(), budgetCode.getText().trim(),
                Department.WorkType.valueOf(cbType.getSelectedItem().toString()));
            deptDAO.save(d);

            // Set manager if selected
            Employee manager = (Employee) cbManager.getSelectedItem();
            if (manager != null) {
                d.setManager(manager);
                deptDAO.updateManager(d);
            }

            loadData();
            JOptionPane.showMessageDialog(this, "Department added! ID: " + d.getId());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showEditDialog() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a department to edit.",
                "No selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            Long id = (Long) model.getValueAt(row, 0);
            Department department = deptDAO.findById(id);

            List<Employee> employees = empService.getAllActive();
            JTextField name       = new JTextField(department.getName(), 20);
            JTextField location   = new JTextField(department.getLocation(), 20);
            JTextField budgetCode = new JTextField(department.getBudgetCode(), 15);
            String[] types        = {"OFFICE", "REMOTE", "HYBRID"};
            JComboBox<String> cbType = new JComboBox<>(types);
            cbType.setSelectedItem(department.getWorkType().toString());

            JComboBox<Employee> cbManager = new JComboBox<>();
            cbManager.addItem(null); // No manager option
            for (Employee e : employees) {
                cbManager.addItem(e);
            }
            cbManager.setSelectedItem(department.getManager());
            cbManager.setRenderer((list, value, idx, sel, focus) -> {
                if (value == null) return new JLabel("No Manager");
                return new JLabel(value.getFullName());
            });

            JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
            form.add(new JLabel("Department Name:")); form.add(name);
            form.add(new JLabel("Location:"));        form.add(location);
            form.add(new JLabel("Budget Code:"));     form.add(budgetCode);
            form.add(new JLabel("Work Type:"));       form.add(cbType);
            form.add(new JLabel("Manager:"));         form.add(cbManager);

            int res = JOptionPane.showConfirmDialog(this, form,
                "Edit Department", JOptionPane.OK_CANCEL_OPTION);
            if (res != JOptionPane.OK_OPTION) return;

            if (name.getText().isBlank()) {
                JOptionPane.showMessageDialog(this, "Name is required.", "Error",
                    JOptionPane.ERROR_MESSAGE);
                return;
            }

            department.setName(name.getText().trim());
            department.setLocation(location.getText().trim());
            department.setBudgetCode(budgetCode.getText().trim());
            department.setWorkType(Department.WorkType.valueOf(cbType.getSelectedItem().toString()));

            // Set manager if selected
            Employee manager = (Employee) cbManager.getSelectedItem();
            if (manager != null) {
                department.setManager(manager);
            } else {
                department.setManager(null);
            }

            deptDAO.updateDepartment(department);
            deptDAO.updateManager(department);
            loadData();
            JOptionPane.showMessageDialog(this, "Department updated!");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deactivateSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a department to delete.",
                "No selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Long id = (Long) model.getValueAt(row, 0);
        String name = (String) model.getValueAt(row, 1);

        int confirm = JOptionPane.showConfirmDialog(this,
            "Confirm deletion of department \"" + name + "\"?", "Confirm Delete",
            JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        try {
            deptDAO.softDelete(id, loggedInUser.getId());
            loadData();
            JOptionPane.showMessageDialog(this, "Department deactivated.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
