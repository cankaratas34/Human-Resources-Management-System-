package hrms.ui;

import hrms.dao.DepartmentDAO;
import hrms.dao.RoleDAO;
import hrms.domain.*;
import hrms.service.EmployeeService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * EmployeePanel.java
 * package: hrms.ui
 * Week 5: Swing MVC
 * Shows employee list in JTable, add / delete buttons.
 */
public class EmployeePanel extends JPanel {

    private final EmployeeService empService  = new EmployeeService();
    private final DepartmentDAO   deptDAO     = new DepartmentDAO();
    private final RoleDAO         roleDAO     = new RoleDAO();

    private JTable            table;
    private DefaultTableModel model;
    private JButton           btnAdd, btnRefresh, btnDelete;

    public EmployeePanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        buildTable();
        buildToolbar();
        loadData();
    }

    // ── Table ─────────────────────────────────────────────
    private void buildTable() {
        String[] cols = {"ID", "Full Name", "Email", "Department",
                         "Role", "Status", "System Role", "Active"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));

        // Column widths
        int[] widths = {50, 160, 200, 140, 140, 90, 90, 60};
        for (int i = 0; i < widths.length; i++)
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);

        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    // ── Toolbar ───────────────────────────────────────────
    private void buildToolbar() {
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));

        btnAdd     = new JButton("➕  Add Employee");
        btnRefresh = new JButton("🔄  Refresh");
        btnDelete  = new JButton("🗑  Deactivate");

        btnAdd.addActionListener(e -> showAddDialog());
        btnRefresh.addActionListener(e -> loadData());
        btnDelete.addActionListener(e -> deactivateSelected());

        toolbar.add(btnAdd);
        toolbar.add(btnRefresh);
        toolbar.add(btnDelete);

        JLabel count = new JLabel();
        count.setForeground(Color.GRAY);
        toolbar.add(Box.createHorizontalStrut(20));
        toolbar.add(count);

        add(toolbar, BorderLayout.NORTH);
    }

    // ── Load data ─────────────────────────────────────────
    private void loadData() {
        model.setRowCount(0);
        try {
            List<Employee> employees = empService.getAllActive();
            for (Employee e : employees) {
                model.addRow(new Object[]{
                    e.getId(),
                    e.getFullName(),
                    e.getEmail(),
                    e.getDepartment().getName(),
                    e.getRole().getTitle(),
                    e.getEmploymentStatus(),
                    e.getSystemRole(),
                    e.isActive() ? "Yes" : "No"
                });
            }
        } catch (Exception ex) {
            showError("Error loading employees: " + ex.getMessage());
        }
    }

    // ── Add Dialog ────────────────────────────────────────
    private void showAddDialog() {
        try {
            List<Department> depts = deptDAO.findAllActive();
            if (depts.isEmpty()) {
                showError("No departments found. Please add departments first.");
                return;
            }

            JTextField fName    = new JTextField(15);
            JTextField lName    = new JTextField(15);
            JTextField nationalId = new JTextField(11);
            JTextField email    = new JTextField(20);
            JTextField phone    = new JTextField(15);
            JTextField username = new JTextField(15);
            JTextField password = new JTextField(15);

            String[] genders = {"MALE", "FEMALE", "OTHER", "PREFER_NOT_TO_SAY"};
            JComboBox<String> cbGender = new JComboBox<>(genders);

            String[] statuses = {"FULL_TIME", "PART_TIME", "INTERN", "CONTRACTOR"};
            JComboBox<String> cbStatus = new JComboBox<>(statuses);

            String[] sysRoles = {"EMPLOYEE", "HR", "MANAGER", "ADMIN"};
            JComboBox<String> cbSysRole = new JComboBox<>(sysRoles);

            JComboBox<Department> cbDept = new JComboBox<>(depts.toArray(new Department[0]));
            cbDept.setRenderer((list, value, idx, sel, focus) -> {
                JLabel lbl = new JLabel(value == null ? "" : value.getName());
                return lbl;
            });

            // Role dropdown updates when department changes
            JComboBox<Role> cbRole = new JComboBox<>();
            cbDept.addActionListener(e -> {
                cbRole.removeAllItems();
                Department selected = (Department) cbDept.getSelectedItem();
                if (selected != null) {
                    try {
                        roleDAO.findByDepartment(selected.getId())
                               .forEach(cbRole::addItem);
                    } catch (Exception ex) { /* ignore */ }
                }
            });
            cbRole.setRenderer((list, value, idx, sel, focus) -> {
                JLabel lbl = new JLabel(value == null ? "" : value.getTitle());
                return lbl;
            });
            cbDept.setSelectedIndex(0); // trigger role load

            JTextField birthDate = new JTextField(LocalDate.now().minusYears(25).toString(), 12);
            JTextField salary    = new JTextField("15000", 10);

            JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
            form.add(new JLabel("First Name:")); form.add(fName);
            form.add(new JLabel("Last Name:")); form.add(lName);
            form.add(new JLabel("National ID (11 digits):")); form.add(nationalId);
            form.add(new JLabel("Email:")); form.add(email);
            form.add(new JLabel("Phone:")); form.add(phone);
            form.add(new JLabel("Username:")); form.add(username);
            form.add(new JLabel("Password:")); form.add(password);
            form.add(new JLabel("Gender:")); form.add(cbGender);
            form.add(new JLabel("Birth Date (yyyy-mm-dd):")); form.add(birthDate);
            form.add(new JLabel("Employment Status:")); form.add(cbStatus);
            form.add(new JLabel("System Role:")); form.add(cbSysRole);
            form.add(new JLabel("Department:")); form.add(cbDept);
            form.add(new JLabel("Role:")); form.add(cbRole);
            form.add(new JLabel("Base Salary:")); form.add(salary);

            int result = JOptionPane.showConfirmDialog(this, form,
                "Add New Employee", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

            if (result != JOptionPane.OK_OPTION) return;

            // Validate
            if (fName.getText().isBlank() || lName.getText().isBlank()
                    || nationalId.getText().isBlank() || email.getText().isBlank()
                    || username.getText().isBlank()) {
                showError("Please fill in all required fields.");
                return;
            }

            Department dept = (Department) cbDept.getSelectedItem();
            Role       role = (Role) cbRole.getSelectedItem();
            if (dept == null || role == null) {
                showError("Please select a department and role.");
                return;
            }

            Employee emp = new Employee.Builder(
                    nationalId.getText().trim(), email.getText().trim())
                .firstName(fName.getText().trim())
                .lastName(lName.getText().trim())
                .phone(phone.getText().trim())
                .gender(cbGender.getSelectedItem().toString())
                .birthDate(LocalDate.parse(birthDate.getText().trim()))
                .hireDate(LocalDate.now())
                .baseSalary(new BigDecimal(salary.getText().trim()))
                .employmentStatus(cbStatus.getSelectedItem().toString())
                .department(dept)
                .role(role)
                .username(username.getText().trim())
                .passwordHash(password.getText().trim()) // BCrypt in production
                .systemRole(cbSysRole.getSelectedItem().toString())
                .build();

            empService.addEmployee(emp);
            JOptionPane.showMessageDialog(this,
                "Employee added successfully!\nID: " + emp.getId()
                + "\nLeave balances created automatically (trigger).",
                "Success", JOptionPane.INFORMATION_MESSAGE);
            loadData();

        } catch (Exception ex) {
            showError("Error: " + ex.getMessage());
        }
    }

    // ── Deactivate ────────────────────────────────────────
    private void deactivateSelected() {
        int row = table.getSelectedRow();
        if (row < 0) { showError("Please select an employee."); return; }

        Long id = (Long) model.getValueAt(row, 0);
        String name = (String) model.getValueAt(row, 1);

        int confirm = JOptionPane.showConfirmDialog(this,
            "Deactivate employee: " + name + "?",
            "Confirm", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        try {
            empService.deactivate(id, 1L); // actorId=1 (admin) in demo
            loadData();
            JOptionPane.showMessageDialog(this, name + " deactivated.");
        } catch (Exception ex) {
            showError("Error: " + ex.getMessage());
        }
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
