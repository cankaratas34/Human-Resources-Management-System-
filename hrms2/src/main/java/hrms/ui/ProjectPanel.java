package hrms.ui;

import hrms.dao.DepartmentDAO;
import hrms.dao.ProjectDAO;
import hrms.domain.*;
import hrms.service.EmployeeService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;

/**
 * ProjectPanel.java
 * package: hrms.ui
 * Week 5: Swing  |  N:M relationship (employee_projects)
 */
public class ProjectPanel extends JPanel {

    private final ProjectDAO      projDAO    = new ProjectDAO();
    private final DepartmentDAO   deptDAO    = new DepartmentDAO();
    private final EmployeeService empService = new EmployeeService();
    private final Employee        loggedInUser;

    private JTable            table;
    private DefaultTableModel model;

    public ProjectPanel(Employee loggedInUser) {
        this.loggedInUser = loggedInUser;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        buildTable();
        buildToolbar();
        loadData();
    }

    private void buildTable() {
        String[] cols = {"ID", "Title", "Department", "Start", "Deadline", "Budget", "Status"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        table.setRowHeight(24);
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    private void buildToolbar() {
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        JButton btnAdd    = new JButton("➕  Add Project");
        JButton btnAssign = new JButton("👤  Assign Employee");
        JButton btnTeam   = new JButton("👥  View Team");
        JButton btnRefresh = new JButton("🔄  Refresh");

        btnAdd.addActionListener(e -> showAddDialog());
        btnAssign.addActionListener(e -> showAssignDialog());
        btnTeam.addActionListener(e -> showTeamDialog());
        btnRefresh.addActionListener(e -> loadData());

        toolbar.add(btnAdd);
        toolbar.add(btnAssign);
        toolbar.add(btnTeam);
        toolbar.add(btnRefresh);

        if (!loggedInUser.getSystemRole().equals("ADMIN")) {
            btnAdd.setEnabled(false);
            btnAssign.setEnabled(false);
        }

        add(toolbar, BorderLayout.NORTH);
    }

    private void loadData() {
        model.setRowCount(0);
        try {
            for (Project p : projDAO.findAllActive()) {
                model.addRow(new Object[]{
                    p.getId(), p.getTitle(),
                    p.getDepartment().getName(),
                    p.getStartDate(), p.getDeadline(),
                    p.getBudget(), p.getStatus()
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showAddDialog() {
        try {
            List<Department> depts = deptDAO.findAllActive();
            JTextField title       = new JTextField(20);
            JTextField desc        = new JTextField(25);
            JTextField startField  = new JTextField(LocalDate.now().toString(), 12);
            JTextField deadField   = new JTextField(LocalDate.now().plusMonths(3).toString(), 12);
            JTextField budget      = new JTextField("50000", 10);
            JComboBox<Department> cbDept = new JComboBox<>(depts.toArray(new Department[0]));
            cbDept.setRenderer((list, value, idx, sel, focus) ->
                new JLabel(value == null ? "" : value.getName()));

            JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
            form.add(new JLabel("Title:"));           form.add(title);
            form.add(new JLabel("Description:"));     form.add(desc);
            form.add(new JLabel("Department:"));      form.add(cbDept);
            form.add(new JLabel("Start (yyyy-mm-dd):")); form.add(startField);
            form.add(new JLabel("Deadline (yyyy-mm-dd):")); form.add(deadField);
            form.add(new JLabel("Budget:"));          form.add(budget);

            int res = JOptionPane.showConfirmDialog(this, form,
                "Add Project", JOptionPane.OK_CANCEL_OPTION);
            if (res != JOptionPane.OK_OPTION) return;

            Department dept = (Department) cbDept.getSelectedItem();
            Project p = new Project(title.getText().trim(), dept,
                LocalDate.parse(startField.getText().trim()),
                LocalDate.parse(deadField.getText().trim()));
            p.setDescription(desc.getText().trim());
            p.setBudget(Double.parseDouble(budget.getText().trim()));
            p.setStatus("IN_PROGRESS");

            projDAO.save(p);
            JOptionPane.showMessageDialog(this, "Project saved! ID: " + p.getId());
            loadData();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showAssignDialog() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a project first.");
            return;
        }
        Long projId = (Long) model.getValueAt(row, 0);
        try {
            List<Employee> employees = empService.getAllActive();
            JComboBox<Employee> cbEmp = new JComboBox<>(employees.toArray(new Employee[0]));
            cbEmp.setRenderer((list, value, idx, sel, focus) ->
                new JLabel(value == null ? "" : value.getFullName()));
            JTextField roleField = new JTextField("Developer", 15);

            JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
            form.add(new JLabel("Employee:"));      form.add(cbEmp);
            form.add(new JLabel("Assigned Role:")); form.add(roleField);

            int res = JOptionPane.showConfirmDialog(this, form,
                "Assign Employee to Project (N:M)", JOptionPane.OK_CANCEL_OPTION);
            if (res != JOptionPane.OK_OPTION) return;

            Employee emp = (Employee) cbEmp.getSelectedItem();
            projDAO.assignEmployee(projId, emp.getId(), roleField.getText().trim());
            JOptionPane.showMessageDialog(this,
                emp.getFullName() + " assigned to project!\n(N:M via employee_projects table)");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showTeamDialog() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a project first.");
            return;
        }
        Long projId   = (Long) model.getValueAt(row, 0);
        String title  = (String) model.getValueAt(row, 1);
        try {
            List<Employee> team = projDAO.getTeamByProject(projId);
            StringBuilder sb = new StringBuilder("Team for: " + title + "\n\n");
            for (Employee e : team)
                sb.append("  • ").append(e.getFullName())
                  .append(" | ").append(e.getRole().getTitle()).append("\n");
            if (team.isEmpty()) sb.append("  (No team members assigned yet)");
            JOptionPane.showMessageDialog(this, sb.toString(),
                "Project Team", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
