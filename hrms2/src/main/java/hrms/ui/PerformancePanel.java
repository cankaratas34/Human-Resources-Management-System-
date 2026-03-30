package hrms.ui;

import hrms.domain.*;
import hrms.service.EmployeeService;
import hrms.service.PerformanceService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * PerformancePanel.java
 * package: hrms.ui
 * Week 5: Swing  |  Week 4: Builder Pattern (PerformanceReview.Builder)
 */
public class PerformancePanel extends JPanel {

    private final PerformanceService perfService = new PerformanceService();
    private final EmployeeService    empService  = new EmployeeService();
    private final Employee           loggedInUser;

    private JTable            table;
    private DefaultTableModel model;

    public PerformancePanel(Employee loggedInUser) {
        this.loggedInUser = loggedInUser;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        buildTable();
        buildToolbar();
        loadData("2026-Q1");
    }

    private void buildTable() {
        String[] cols = {"ID", "Employee", "Reviewer", "Period",
                         "Technical", "Soft Skills", "Overall Rating", "Date"};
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
        JButton btnAdd      = new JButton("➕  Add Review");
        JButton btnByEmp    = new JButton("👤  By Employee");
        JTextField tfPeriod = new JTextField("2026-Q1", 8);
        JButton btnPeriod   = new JButton("📅  Load Period");

        btnAdd.addActionListener(e -> showAddDialog());
        btnByEmp.addActionListener(e -> showByEmployeeDialog());
        btnPeriod.addActionListener(e -> loadData(tfPeriod.getText().trim()));

        toolbar.add(btnAdd);
        toolbar.add(btnByEmp);
        toolbar.add(new JLabel("  Period:"));
        toolbar.add(tfPeriod);
        toolbar.add(btnPeriod);

        if (!loggedInUser.getSystemRole().equals("ADMIN")) {
            btnAdd.setEnabled(false);
        }

        add(toolbar, BorderLayout.NORTH);
    }

    private void loadData(String period) {
        model.setRowCount(0);
        try {
            List<PerformanceReview> reviews = perfService.getByPeriod(period);
            if (!loggedInUser.getSystemRole().equals("ADMIN")) {
                reviews = reviews.stream()
                    .filter(r -> r.getEmployee().getId().equals(loggedInUser.getId()))
                    .collect(Collectors.toList());
            }
            for (PerformanceReview r : reviews) {
                model.addRow(new Object[]{
                    r.getId(),
                    r.getEmployee().getFullName(),
                    r.getReviewer().getFullName(),
                    r.getReviewPeriod(),
                    r.getTechnicalScore(),
                    r.getSoftSkillsScore(),
                    r.getOverallRating(),   // STORED — DB calculated
                    r.getReviewDate()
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
            if (employees.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No employees found.");
                return;
            }

            JComboBox<Employee> cbEmp = new JComboBox<>(employees.toArray(new Employee[0]));
            JComboBox<Employee> cbRev = new JComboBox<>(employees.toArray(new Employee[0]));
            for (JComboBox<Employee> cb : new JComboBox[]{cbEmp, cbRev}) {
                cb.setRenderer((list, value, idx, sel, focus) ->
                    new JLabel(value == null ? "" : value.getFullName()));
            }

            JTextField tfPeriod   = new JTextField("2026-Q1", 10);
            JSpinner   spTech     = new JSpinner(new SpinnerNumberModel(3, 1, 5, 1));
            JSpinner   spSoft     = new JSpinner(new SpinnerNumberModel(3, 1, 5, 1));
            JTextField tfFeedback = new JTextField(25);

            JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
            form.add(new JLabel("Employee:")); form.add(cbEmp);
            form.add(new JLabel("Reviewer:")); form.add(cbRev);
            form.add(new JLabel("Period:"));   form.add(tfPeriod);
            form.add(new JLabel("Technical Score (1-5):")); form.add(spTech);
            form.add(new JLabel("Soft Skills Score (1-5):")); form.add(spSoft);
            form.add(new JLabel("Feedback:")); form.add(tfFeedback);

            int res = JOptionPane.showConfirmDialog(this, form,
                "Add Performance Review — Builder Pattern",
                JOptionPane.OK_CANCEL_OPTION);
            if (res != JOptionPane.OK_OPTION) return;

            Employee emp = (Employee) cbEmp.getSelectedItem();
            Employee rev = (Employee) cbRev.getSelectedItem();

            // Week 4: Builder Pattern
            PerformanceReview review = new PerformanceReview.Builder(
                    emp, rev, tfPeriod.getText().trim())
                .technicalScore((Integer) spTech.getValue())
                .softSkillsScore((Integer) spSoft.getValue())
                .feedback(tfFeedback.getText().trim())
                .reviewDate(LocalDate.now())
                .build();

            perfService.addReview(review);
            JOptionPane.showMessageDialog(this,
                "Review saved!\nOverall Rating: " + review.getOverallRating()
                + "\n(Calculated by MySQL STORED column — Java did not compute this)",
                "Success", JOptionPane.INFORMATION_MESSAGE);
            loadData(tfPeriod.getText().trim());

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showByEmployeeDialog() {
        try {
            Employee emp;
            if (loggedInUser.getSystemRole().equals("ADMIN")) {
                List<Employee> employees = empService.getAllActive();
                JComboBox<Employee> cbEmp = new JComboBox<>(employees.toArray(new Employee[0]));
                cbEmp.setRenderer((list, value, idx, sel, focus) ->
                    new JLabel(value == null ? "" : value.getFullName()));
                int res = JOptionPane.showConfirmDialog(this, cbEmp,
                    "Select Employee", JOptionPane.OK_CANCEL_OPTION);
                if (res != JOptionPane.OK_OPTION) return;
                emp = (Employee) cbEmp.getSelectedItem();
            } else {
                emp = loggedInUser;
            }
            model.setRowCount(0);
            List<PerformanceReview> reviews = perfService.getByEmployee(emp.getId());
            if (!loggedInUser.getSystemRole().equals("ADMIN")) {
                reviews = reviews.stream()
                    .filter(r -> r.getEmployee().getId().equals(loggedInUser.getId()))
                    .collect(Collectors.toList());
            }
            for (PerformanceReview r : reviews) {
                model.addRow(new Object[]{
                    r.getId(), r.getEmployee().getFullName(),
                    r.getReviewer().getFullName(), r.getReviewPeriod(),
                    r.getTechnicalScore(), r.getSoftSkillsScore(),
                    r.getOverallRating(), r.getReviewDate()
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
