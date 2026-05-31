package hrms.ui;

import hrms.dao.DepartmentDAO;
import hrms.dao.RoleDAO;
import hrms.domain.*;
import hrms.service.EmployeeService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;


public class EmployeePanel extends JPanel {

    private final EmployeeService empService  = new EmployeeService();
    private final DepartmentDAO   deptDAO     = new DepartmentDAO();
    private final RoleDAO         roleDAO     = new RoleDAO();
    private final Employee        loggedInUser;

    private JTable            table;
    private DefaultTableModel model;
    private JButton           btnAdd, btnRefresh, btnDelete, btnActivate, btnEdit, btnExport;
    private static final String[] STATIC_ROLE_TITLES = {
            "Intern", "Junior", "Senior", "Expert", "Team Lead", "Manager"
    };


    public EmployeePanel(Employee loggedInUser) {
        this.loggedInUser = loggedInUser;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        buildTable();
        buildToolbar();
        loadData();
    }

    // ── Tablo ─────────────────────────────────────────────
    private void buildTable() {
        String[] cols = {"ID", "Full Name", "Email", "Department",
                         "Role", "Status", "System Role", "Active"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model) {
            @Override
            public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
                Component c = super.prepareRenderer(renderer, row, column);
                if (isRowSelected(row)) {
                    return c;
                }
                Object activeValue = getModel().getValueAt(row, 7);
                boolean inactive = activeValue != null && "No".equalsIgnoreCase(activeValue.toString());
                if (inactive) {
                    c.setBackground(new Color(245, 245, 245));
                    c.setForeground(new Color(120, 120, 120));
                } else {
                    c.setBackground(Color.WHITE);
                    c.setForeground(Color.BLACK);
                }
                return c;
            }
        };
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));

        // Sutun genislikleri
        int[] widths = {50, 160, 200, 140, 140, 90, 90, 60};
        for (int i = 0; i < widths.length; i++)
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);

        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    // ── Arac Cubugu ───────────────────────────────────────
    private void buildToolbar() {
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));

        btnAdd     = new JButton("➕  Add Employee");
        btnRefresh = new JButton("🔄  Refresh");
        btnDelete  = new JButton("🗑  Deactivate");
        btnActivate = new JButton("✔️  Activate");
        btnEdit    = new JButton("✏️  Edit Employee");
        btnExport  = new JButton("📥 Export Employees");

        btnAdd.addActionListener(e -> showAddDialog());
        btnRefresh.addActionListener(e -> loadData());
        btnDelete.addActionListener(e -> deactivateSelected());
        btnActivate.addActionListener(e -> activateSelected());
        btnEdit.addActionListener(e -> showEditDialog());
        btnExport.addActionListener(e -> exportEmployeesReport());

        toolbar.add(btnAdd);
        toolbar.add(btnRefresh);
        toolbar.add(btnDelete);
        toolbar.add(btnActivate);
        toolbar.add(btnEdit);
        toolbar.add(btnExport);

        if (!hasAdminOrHRPermission()) {
            btnAdd.setEnabled(false);
            btnDelete.setEnabled(false);
            btnActivate.setEnabled(false);
            btnEdit.setEnabled(false);
        }

        JLabel count = new JLabel();
        count.setForeground(Color.GRAY);
        toolbar.add(Box.createHorizontalStrut(20));
        toolbar.add(count);

        add(toolbar, BorderLayout.NORTH);
    }

    // ── Veri Yukle ────────────────────────────────────────
    private void loadData() {
        model.setRowCount(0);
        try {
            List<Employee> employees;
            String sysRole = loggedInUser.getSystemRole().toUpperCase();
            String roleTitle = loggedInUser.getRole() != null ? loggedInUser.getRole().getTitle() : "";

            // ADMIN ve HR kullanıcıları tüm çalışanları görebilir
            if ("ADMIN".equals(sysRole) || "HR".equals(sysRole)) {
                List<Employee> active = empService.getAllActive();
                List<Employee> inactive = empService.getAllInactive();
                employees = new java.util.ArrayList<>(active.size() + inactive.size());
                employees.addAll(active);
                employees.addAll(inactive);
            } else if ("MANAGER".equals(sysRole) || "Manager".equalsIgnoreCase(roleTitle)) {
                // Manager kullanıcılar sadece kendi departmanındaki tüm çalışanları görebilir
                Long deptId = loggedInUser.getDepartment() != null ? loggedInUser.getDepartment().getId() : null;
                if (deptId == null) {
                    employees = List.of(loggedInUser);
                } else {
                    employees = empService.getByDepartmentForReporting(deptId);
                }
            } else {
                // Diğer kullanıcılar sadece kendilerini görebilir
                employees = List.of(loggedInUser);
            }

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
            ex.printStackTrace();
            showError("Error loading employees: " + ex.getMessage());
        }
    }

    // ── Ekleme Penceresi ──────────────────────────────────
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

            JComboBox<String> cbRole = new JComboBox<>(STATIC_ROLE_TITLES);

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

            int result = Dialogs.confirmOkCancel(this, form, "Add New Employee");

            if (result != JOptionPane.OK_OPTION) return;

            // Dogrulama
            if (fName.getText().isBlank() || lName.getText().isBlank()
                    || nationalId.getText().isBlank() || email.getText().isBlank()
                    || username.getText().isBlank()) {
                showError("Please fill in all required fields.");
                return;
            }

            Department dept = (Department) cbDept.getSelectedItem();
            if (dept == null) {
                showError("Please select a department.");
                return;
            }
            String roleTitle = (String) cbRole.getSelectedItem();
            if (roleTitle == null || roleTitle.isBlank()) {
                showError("Please select a role.");
                return;
            }
            Role role = findOrCreateStaticRole(roleTitle, dept);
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
                .passwordHash(password.getText().trim()) // Production ortaminda BCrypt kullan
                .systemRole(cbSysRole.getSelectedItem().toString())
                .build();

            empService.addEmployee(emp);
            Dialogs.success(this,
                "Employee added successfully!\nID: " + emp.getId()
                + "\nLeave balances created automatically (trigger).");
            loadData();

        } catch (Exception ex) {
            showError("Error: " + ex.getMessage());
        }
    }

    // ── Pasife Alma ───────────────────────────────────────
    private void deactivateSelected() {
        int row = table.getSelectedRow();
        if (row < 0) { showError("Please select an employee."); return; }

        String activeText = String.valueOf(model.getValueAt(row, 7));
        if ("No".equalsIgnoreCase(activeText)) {
            showError("Selected employee is already inactive.");
            return;
        }

        Long id = (Long) model.getValueAt(row, 0);
        String name = (String) model.getValueAt(row, 1);

        int confirm = Dialogs.confirmYesNo(this,
            "Deactivate employee: " + name + "?",
            "Confirm");
        if (confirm != JOptionPane.YES_OPTION) return;

        try {
            empService.deactivate(id, 1L); // Demo icin actorId=1 (admin)
            loadData();
            Dialogs.info(this, name + " deactivated.");
        } catch (Exception ex) {
            showError("Error: " + ex.getMessage());
        }
    }

    // ── Aktif Etme ────────────────────────────────────────
    private void activateSelected() {
        try {
            int selectedRow = table.getSelectedRow();
            if (selectedRow >= 0) {
                String activeText = String.valueOf(model.getValueAt(selectedRow, 7));
                if ("No".equalsIgnoreCase(activeText)) {
                    Long id = (Long) model.getValueAt(selectedRow, 0);
                    String name = (String) model.getValueAt(selectedRow, 1);
                    int confirm = Dialogs.confirmYesNo(this,
                            "Activate employee: " + name + "?",
                            "Confirm Activation");
                    if (confirm != JOptionPane.YES_OPTION) return;
                    empService.activate(id);
                    Dialogs.info(this, name + " activated.");
                    loadData();
                    return;
                }
            }

            List<Employee> inactive = empService.getAllInactive();
            if (inactive.isEmpty()) {
                showError("No deactivated employees found.");
                return;
            }

            JComboBox<Employee> cbEmp = new JComboBox<>(inactive.toArray(new Employee[0]));
            cbEmp.setRenderer((list, value, idx, sel, focus) ->
                new JLabel(value == null ? "" : value.getFullName()));

            int res = Dialogs.confirmOkCancel(this, cbEmp,
                "Select Employee to Activate");
            if (res != JOptionPane.OK_OPTION) return;

            Employee emp = (Employee) cbEmp.getSelectedItem();
            empService.activate(emp.getId());
            Dialogs.info(this, emp.getFullName() + " activated.");
            loadData();
        } catch (Exception ex) {
            showError("Error: " + ex.getMessage());
        }
    }

    // ── Duzenleme Penceresi ───────────────────────────────
    private void showEditDialog() {
        int row = table.getSelectedRow();
        if (row < 0) { showError("Please select an employee to edit."); return; }

        Long id = (Long) model.getValueAt(row, 0);
        try {
            Employee emp = empService.findById(id);
            if (emp == null) { showError("Employee not found."); return; }

            List<Department> depts = deptDAO.findAllActive();
            if (depts.isEmpty()) {
                showError("No departments found.");
                return;
            }

            JTextField fName    = new JTextField(emp.getFirstName(), 15);
            JTextField lName    = new JTextField(emp.getLastName(), 15);
            JTextField nationalId = new JTextField(emp.getNationalId(), 11);
            nationalId.setEditable(false); // Benzersiz anahtar degistirilemez
            JTextField email    = new JTextField(emp.getEmail(), 20);
            email.setEditable(false); // Benzersiz anahtar degistirilemez
            JTextField phone    = new JTextField(emp.getPhone(), 15);
            JTextField username = new JTextField(emp.getUsername(), 15);
            JTextField password = new JTextField(emp.getPasswordHash(), 15);

            String[] genders = {"MALE", "FEMALE", "OTHER", "PREFER_NOT_TO_SAY"};
            JComboBox<String> cbGender = new JComboBox<>(genders);
            cbGender.setSelectedItem(emp.getGender());

            String[] statuses = {"FULL_TIME", "PART_TIME", "INTERN", "CONTRACTOR"};
            JComboBox<String> cbStatus = new JComboBox<>(statuses);
            cbStatus.setSelectedItem(emp.getEmploymentStatus());

            String[] sysRoles = {"EMPLOYEE", "HR", "MANAGER", "ADMIN"};
            JComboBox<String> cbSysRole = new JComboBox<>(sysRoles);
            cbSysRole.setSelectedItem(emp.getSystemRole());

            JComboBox<Department> cbDept = new JComboBox<>(depts.toArray(new Department[0]));
            cbDept.setRenderer((list, value, idx, sel, focus) -> {
                JLabel lbl = new JLabel(value == null ? "" : value.getName());
                return lbl;
            });
            // ID ile sec (Department equals/hashCode ezmiyor)
            for (int i = 0; i < cbDept.getItemCount(); i++) {
                Department d = cbDept.getItemAt(i);
                if (d != null && emp.getDepartment() != null
                        && d.getId() != null && emp.getDepartment().getId() != null
                        && d.getId().equals(emp.getDepartment().getId())) {
                    cbDept.setSelectedIndex(i);
                    break;
                }
            }

            JComboBox<String> cbRole = new JComboBox<>(STATIC_ROLE_TITLES);
            cbRole.setSelectedItem(emp.getRole().getTitle());

            JTextField birthDate = new JTextField(emp.getBirthDate().toString(), 12);
            JTextField hireDate  = new JTextField(emp.getHireDate().toString(), 12);
            JTextField salary    = new JTextField(emp.getBaseSalary().toString(), 10);

            JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
            form.add(new JLabel("First Name:")); form.add(fName);
            form.add(new JLabel("Last Name:")); form.add(lName);
            form.add(new JLabel("National ID (read-only):")); form.add(nationalId);
            form.add(new JLabel("Email (read-only):")); form.add(email);
            form.add(new JLabel("Phone:")); form.add(phone);
            form.add(new JLabel("Username:")); form.add(username);
            form.add(new JLabel("Password:")); form.add(password);
            form.add(new JLabel("Gender:")); form.add(cbGender);
            form.add(new JLabel("Birth Date (yyyy-mm-dd):")); form.add(birthDate);
            form.add(new JLabel("Hire Date (yyyy-mm-dd):")); form.add(hireDate);
            form.add(new JLabel("Employment Status:")); form.add(cbStatus);
            form.add(new JLabel("System Role:")); form.add(cbSysRole);
            form.add(new JLabel("Department:")); form.add(cbDept);
            form.add(new JLabel("Role:")); form.add(cbRole);
            form.add(new JLabel("Base Salary:")); form.add(salary);

            int result = Dialogs.confirmOkCancel(this, form, "Edit Employee");

            if (result != JOptionPane.OK_OPTION) return;

            // Dogrulama
            if (fName.getText().isBlank() || lName.getText().isBlank()) {
                showError("Please fill in first and last name.");
                return;
            }

            Department dept = (Department) cbDept.getSelectedItem();
            if (dept == null) {
                showError("Please select a department.");
                return;
            }
            String roleTitle = (String) cbRole.getSelectedItem();
            if (roleTitle == null || roleTitle.isBlank()) {
                showError("Please select a role.");
                return;
            }
            Role role = findOrCreateStaticRole(roleTitle, dept);
            if (dept == null || role == null) {
                showError("Please select a department and role.");
                return;
            }

            emp.setFirstName(fName.getText().trim());
            emp.setLastName(lName.getText().trim());
            emp.setPhone(phone.getText().trim());
            emp.setGender(cbGender.getSelectedItem().toString());
            emp.setBirthDate(LocalDate.parse(birthDate.getText().trim()));
            emp.setHireDate(LocalDate.parse(hireDate.getText().trim()));
            emp.setBaseSalary(new BigDecimal(salary.getText().trim()));
            emp.setEmploymentStatus(cbStatus.getSelectedItem().toString());
            emp.setDepartment(dept);
            emp.setRole(role);
            emp.setUsername(username.getText().trim());
            emp.setPasswordHash(password.getText().trim());
            emp.setSystemRole(cbSysRole.getSelectedItem().toString());

            empService.updateEmployee(emp);

            // Kaliciligi dogrulamak ve guvenilir geri bildirim vermek icin DB'den tekrar oku
            Employee persisted = empService.findById(emp.getId());
            boolean verified = UpdateVerify.verifyEmployee(persisted, emp);

            loadData();
            if (verified) {
                Dialogs.success(this, "Employee updated and verified from database!");
            } else {
                Dialogs.warn(this,
                    "Employee update sent, but verification mismatch detected. Please refresh and check again.");
            }

        } catch (Exception ex) {
            showError("Error: " + ex.getMessage());
        }
    }

    private Role findOrCreateStaticRole(String roleTitle, Department dept) throws Exception {
        if (!isAllowedRoleTitle(roleTitle)) {
            throw new IllegalArgumentException("Invalid role selected: " + roleTitle);
        }
        Role role = roleDAO.findByTitleAndDepartment(roleTitle, dept.getId());
        if (role != null) return role;

        BigDecimal min;
        BigDecimal max;
        String desc;
        switch (roleTitle) {
            case "Intern":
                min = new BigDecimal(5000);
                max = new BigDecimal(7000);
                desc = "Intern position";
                break;
            case "Junior":
                min = new BigDecimal(8000);
                max = new BigDecimal(12000);
                desc = "Junior level position";
                break;
            case "Senior":
                min = new BigDecimal(15000);
                max = new BigDecimal(25000);
                desc = "Senior level position";
                break;
            case "Expert":
                min = new BigDecimal(25000);
                max = new BigDecimal(40000);
                desc = "Expert level position";
                break;
            case "Team Lead":
                min = new BigDecimal(30000);
                max = new BigDecimal(50000);
                desc = "Team Lead position";
                break;
            case "Manager":
                min = new BigDecimal(35000);
                max = new BigDecimal(60000);
                desc = "Manager position";
                break;
            default:
                throw new IllegalArgumentException("Unsupported role: " + roleTitle);
        }

        role = new Role(roleTitle, dept, min, max, desc);
        roleDAO.save(role);
        return role;
    }

    private boolean isAllowedRoleTitle(String roleTitle) {
        for (String allowed : STATIC_ROLE_TITLES) {
            if (allowed.equals(roleTitle)) return true;
        }
        return false;
    }

    private void exportEmployeesReport() {
        try {
            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
            fileChooser.setSelectedFile(new File("employees_report.csv"));
            fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("CSV Files (*.csv)", "csv"));

            int result = fileChooser.showSaveDialog(this);
            if (result != JFileChooser.APPROVE_OPTION) return;

            File file = fileChooser.getSelectedFile();
            if (!file.getName().toLowerCase().endsWith(".csv")) {
                file = new File(file.getAbsolutePath() + ".csv");
            }

            exportEmployeesToCsv(file);
            Dialogs.success(this, "Employee export completed successfully:\n" + file.getAbsolutePath());
        } catch (Exception ex) {
            showError("Export failed: " + ex.getMessage());
        }
    }

    private void exportEmployeesToCsv(File file) throws Exception {
        StringBuilder csv = new StringBuilder();
        csv.append("ID,Full Name,Email,Department,Role,Status,System Role,Active\n");

        for (int i = 0; i < model.getRowCount(); i++) {
            for (int j = 0; j < model.getColumnCount(); j++) {
                Object value = model.getValueAt(i, j);
                csv.append(escapeCsv(value));
                if (j < model.getColumnCount() - 1) csv.append(",");
            }
            csv.append("\n");
        }

        Files.write(file.toPath(), csv.toString().getBytes());
    }

    private String escapeCsv(Object value) {
        if (value == null) return "";
        String text = String.valueOf(value);
        boolean needsQuotes = text.contains(",") || text.contains("\"") || text.contains("\n") || text.contains("\r");
        if (text.contains("\"")) {
            text = text.replace("\"", "\"\"");
        }
        return needsQuotes ? "\"" + text + "\"" : text;
    }

    private boolean hasAdminOrHRPermission() {
        String sysRole = loggedInUser.getSystemRole();
        String roleTitle = loggedInUser.getRole().getTitle();

        // Sistem rolu HR olsa bile rol unvani Intern ise izin verme
        if ("Intern".equalsIgnoreCase(roleTitle)) {
            return false;
        }

        // Sistem rolu ADMIN veya HR ise izin ver
        return "ADMIN".equalsIgnoreCase(sysRole) || "HR".equalsIgnoreCase(sysRole);
    }

    private void showError(String msg) {
        Dialogs.error(this, msg);
    }
}
