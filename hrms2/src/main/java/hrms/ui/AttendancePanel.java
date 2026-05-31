package hrms.ui;

import hrms.domain.Attendance;
import hrms.domain.Employee;
import hrms.domain.Shift;
import hrms.domain.ShiftAssignment;
import hrms.service.AttendanceService;
import hrms.service.EmployeeService;
import hrms.service.ShiftService;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.nio.file.Files;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;


public class AttendancePanel extends JPanel {

    private final Employee loggedInUser;
    private final AttendanceService attendanceService = new AttendanceService();
    private final ShiftService shiftService = new ShiftService();
    private final EmployeeService employeeService = new EmployeeService();

    private final DefaultTableModel attendanceModel;
    private final DefaultTableModel shiftModel;
    private final DefaultTableModel assignmentModel;

    private final JTable attendanceTable;
    private final JTable shiftTable;
    private final JTable assignmentTable;

    private List<Attendance> currentAttendance = new ArrayList<>();
    private List<Shift> currentShifts = new ArrayList<>();
    private List<ShiftAssignment> currentAssignments = new ArrayList<>();

    public AttendancePanel(Employee loggedInUser) {
        this.loggedInUser = loggedInUser;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        attendanceModel = new DefaultTableModel(
                new Object[]{"ID", "Employee", "Date", "Check In", "Check Out", "Entry Type", "Planned Shift", "Status", "Worked"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        shiftModel = new DefaultTableModel(
                new Object[]{"ID", "Shift Name", "Start", "End", "Break", "Grace", "Work Type", "Active"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        assignmentModel = new DefaultTableModel(
                new Object[]{"ID", "Employee", "Shift", "Effective From", "Effective To", "Active"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        attendanceTable = new JTable(attendanceModel);
        shiftTable = new JTable(shiftModel);
        assignmentTable = new JTable(assignmentModel);

        add(buildHeader(), BorderLayout.NORTH);
        add(buildTabs(), BorderLayout.CENTER);

        refreshAll();
    }

    private JComponent buildHeader() {
        JPanel panel = new JPanel(new BorderLayout());
        JLabel title = new JLabel("Attendance & Shift Management");
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        panel.add(title, BorderLayout.WEST);

        JLabel subtitle = new JLabel("Logged in as: " + loggedInUser.getFullName() + " (" + loggedInUser.getSystemRole() + ")");
        subtitle.setForeground(new Color(70, 70, 70));
        panel.add(subtitle, BorderLayout.EAST);
        return panel;
    }

    private JComponent buildTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Attendance", buildAttendanceTab());
        tabs.addTab("Shift Management", buildShiftTab());
        return tabs;
    }

    private JComponent buildAttendanceTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton checkInBtn = new JButton("Check In");
        JButton checkOutBtn = new JButton("Check Out");
        JButton todayShiftBtn = new JButton("Today's Shift");
        JButton shiftHistoryBtn = new JButton("Shift History");
        JButton refreshBtn = new JButton("Refresh");
        JButton exportBtn = new JButton("📥 Export Report");

        checkInBtn.addActionListener(e -> handleCheckIn());
        checkOutBtn.addActionListener(e -> handleCheckOut());
        todayShiftBtn.addActionListener(e -> showTodayShift());
        shiftHistoryBtn.addActionListener(e -> showShiftHistory());
        refreshBtn.addActionListener(e -> refreshAttendanceData());
        exportBtn.addActionListener(e -> exportAttendanceReport());

        actions.add(checkInBtn);
        actions.add(checkOutBtn);
        actions.add(todayShiftBtn);
        actions.add(shiftHistoryBtn);
        actions.add(refreshBtn);
        actions.add(exportBtn);

        if (canManageTeam()) {
            JButton employeeHistoryBtn = new JButton("Employee History");
            employeeHistoryBtn.addActionListener(e -> showEmployeeHistory());
            actions.add(employeeHistoryBtn);
        }

        panel.add(actions, BorderLayout.NORTH);
        panel.add(new JScrollPane(attendanceTable), BorderLayout.CENTER);
        return panel;
    }

    private JComponent buildShiftTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));

        JPanel topActions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton addShiftBtn = new JButton("Add Shift");
        JButton editShiftBtn = new JButton("Edit Selected Shift");
        JButton assignShiftBtn = new JButton("Assign Shift");
        JButton removeAssignmentBtn = new JButton("Remove Selected Assignment");
        JButton refreshBtn = new JButton("Refresh");
        JButton exportBtn = new JButton("📥 Export Shifts");

        boolean canManageShifts = canManageTeam();
        addShiftBtn.setEnabled(canManageShifts);
        editShiftBtn.setEnabled(canManageShifts);
        assignShiftBtn.setEnabled(canManageShifts);
        removeAssignmentBtn.setEnabled(canRemoveAssignments());

        addShiftBtn.addActionListener(e -> showShiftDialog(null));
        editShiftBtn.addActionListener(e -> editSelectedShift());
        assignShiftBtn.addActionListener(e -> showAssignShiftDialog());
        removeAssignmentBtn.addActionListener(e -> removeSelectedAssignment());
        refreshBtn.addActionListener(e -> refreshShiftData());
        exportBtn.addActionListener(e -> exportShiftReport());

        topActions.add(addShiftBtn);
        topActions.add(editShiftBtn);
        topActions.add(assignShiftBtn);
        topActions.add(removeAssignmentBtn);
        topActions.add(refreshBtn);
        topActions.add(exportBtn);

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(shiftTable),
                new JScrollPane(assignmentTable));
        splitPane.setResizeWeight(0.55);

        panel.add(topActions, BorderLayout.NORTH);
        panel.add(splitPane, BorderLayout.CENTER);
        return panel;
    }

    private void handleCheckIn() {
        try {
            Employee employee = resolveTargetEmployee();
            if (employee == null) return;

            String[] entryTypes = {"OFFICE", "REMOTE", "FIELD", "HYBRID"};
            ShiftAssignment todayAssignment = attendanceService.getShiftForDate(employee.getId(), LocalDate.now());
            String suggestedEntryType = (todayAssignment != null && todayAssignment.getShift() != null)
                    ? todayAssignment.getShift().getWorkType()
                    : entryTypes[0];
            String entryType = (String) JOptionPane.showInputDialog(
                    this,
                    "Select entry type:" +
                            (todayAssignment != null && todayAssignment.getShift() != null
                                    ? "\nAssigned Shift: " + todayAssignment.getShift().getName()
                                    : ""),
                    "Check In",
                    JOptionPane.PLAIN_MESSAGE,
                    null,
                    entryTypes,
                    suggestedEntryType);
            if (entryType == null) return;

            Attendance attendance = attendanceService.checkIn(employee, entryType);
            refreshAttendanceData();
            Dialogs.success(this,
                    employee.getFullName() + " checked in at " + attendance.getCheckIn() + " (" + attendance.getStatus() + ")");
        } catch (Exception ex) {
            Dialogs.error(this, ex.getMessage());
        }
    }

    private void handleCheckOut() {
        try {
            Employee employee = resolveTargetEmployee();
            if (employee == null) return;

            Attendance attendance = attendanceService.checkOut(employee);
            refreshAttendanceData();
            Dialogs.success(this,
                    employee.getFullName() + " checked out at " + attendance.getCheckOut() + ".");
        } catch (Exception ex) {
            Dialogs.error(this, ex.getMessage());
        }
    }

    private void showTodayShift() {
        try {
            Employee employee = resolveTargetEmployee();
            if (employee == null) return;

            ShiftAssignment assignment = shiftService.getCurrentAssignment(employee.getId(), LocalDate.now());
            if (assignment == null || assignment.getShift() == null) {
                ShiftAssignment upcoming = shiftService.getNextAssignment(employee.getId(), LocalDate.now());
                if (upcoming != null && upcoming.getShift() != null) {
                    Shift nextShift = upcoming.getShift();
                    String nextMessage = employee.getFullName() + " does not have an active shift for today."
                            + "\nNext shift starts on: " + upcoming.getEffectiveFrom()
                            + "\nShift: " + nextShift.getName()
                            + " (" + nextShift.getStartTime() + " - " + nextShift.getEndTime() + ")";
                    Dialogs.info(this, nextMessage, "Upcoming Shift");
                } else {
                    Dialogs.info(this, employee.getFullName() + " does not have an active shift assignment for today.");
                }
                return;
            }

            Shift shift = assignment.getShift();
            String message = "Employee: " + employee.getFullName()
                    + "\nShift: " + shift.getName()
                    + "\nTime: " + shift.getStartTime() + " - " + shift.getEndTime()
                    + "\nWork Type: " + shift.getWorkType()
                    + "\nGrace: " + shift.getGraceMinutes() + " min"
                    + "\nEffective From: " + assignment.getEffectiveFrom();
            Dialogs.info(this, message, "Today's Shift");
        } catch (Exception ex) {
            Dialogs.error(this, ex.getMessage());
        }
    }

    private void showEmployeeHistory() {
        try {
            List<Employee> employees = employeeService.getAllForReportingSelection();
            JComboBox<Employee> employeeBox = new JComboBox<>(employees.toArray(new Employee[0]));
            employeeBox.setRenderer((list, value, idx, sel, focus) -> {
                String text = "";
                if (value != null) {
                    text = value.getFullName() + (value.isActive() ? "" : " [INACTIVE]");
                }
                return new JLabel(text);
            });
            int result = Dialogs.confirmOkCancel(this, employeeBox, "Select Employee");
            if (result != JOptionPane.OK_OPTION) return;

            Employee employee = (Employee) employeeBox.getSelectedItem();
            if (employee == null) return;

            List<Attendance> history = attendanceService.getEmployeeAttendance(employee.getId());
            if (history.isEmpty()) {
                Dialogs.info(this, employee.getFullName() + " has no attendance history yet.");
                return;
            }

            DefaultTableModel model = new DefaultTableModel(
                    new Object[]{"Date", "Check In", "Check Out", "Entry Type", "Status", "Worked"}, 0);
            for (Attendance attendance : history) {
                model.addRow(new Object[]{
                        attendance.getWorkDate(),
                        attendance.getCheckIn(),
                        attendance.getCheckOut(),
                        attendance.getEntryType(),
                        attendance.getStatus(),
                        attendanceService.calculateWorkedHours(attendance)
                });
            }
            JTable table = new JTable(model);
            table.setEnabled(false);
            Dialogs.info(this, new JScrollPane(table), employee.getFullName() + " - Attendance History");
        } catch (Exception ex) {
            Dialogs.error(this, ex.getMessage());
        }
    }

    private void showShiftHistory() {
        try {
            Employee employee = resolveTargetEmployee();
            if (employee == null) return;

            List<ShiftAssignment> history = shiftService.getAssignmentsForEmployee(employee.getId());
            if (history.isEmpty()) {
                Dialogs.info(this, employee.getFullName() + " has no shift assignment history yet.");
                return;
            }

            DefaultTableModel model = new DefaultTableModel(
                    new Object[]{"Shift", "Start", "End", "Work Type", "Effective From", "Effective To", "Active"}, 0);
            for (ShiftAssignment assignment : history) {
                Shift shift = assignment.getShift();
                model.addRow(new Object[]{
                        shift != null ? shift.getName() : "-",
                        shift != null ? shift.getStartTime() : "-",
                        shift != null ? shift.getEndTime() : "-",
                        shift != null ? shift.getWorkType() : "-",
                        assignment.getEffectiveFrom(),
                        assignment.getEffectiveTo(),
                        assignment.isActive() ? "Yes" : "No"
                });
            }

            JTable table = new JTable(model);
            table.setEnabled(false);
            Dialogs.info(this, new JScrollPane(table), employee.getFullName() + " - Shift History");
        } catch (Exception ex) {
            Dialogs.error(this, ex.getMessage());
        }
    }

    private void showShiftDialog(Shift existingShift) {
        JTextField nameField = new JTextField(existingShift != null ? existingShift.getName() : "", 20);
        JTextField startField = new JTextField(existingShift != null ? existingShift.getStartTime().toString() : "09:00", 10);
        JTextField endField = new JTextField(existingShift != null ? existingShift.getEndTime().toString() : "18:00", 10);
        JSpinner breakSpinner = new JSpinner(new SpinnerNumberModel(existingShift != null ? existingShift.getBreakMinutes() : 60, 0, 240, 5));
        JSpinner graceSpinner = new JSpinner(new SpinnerNumberModel(existingShift != null ? existingShift.getGraceMinutes() : 15, 0, 120, 5));
        JComboBox<String> workTypeBox = new JComboBox<>(new String[]{"OFFICE", "REMOTE", "HYBRID", "FIELD"});
        JCheckBox activeBox = new JCheckBox("Active", existingShift == null || existingShift.isActive());
        if (existingShift != null) workTypeBox.setSelectedItem(existingShift.getWorkType());

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Shift Name:"));
        form.add(nameField);
        form.add(new JLabel("Start Time (HH:mm):"));
        form.add(startField);
        form.add(new JLabel("End Time (HH:mm):"));
        form.add(endField);
        form.add(new JLabel("Break Minutes:"));
        form.add(breakSpinner);
        form.add(new JLabel("Grace Minutes:"));
        form.add(graceSpinner);
        form.add(new JLabel("Work Type:"));
        form.add(workTypeBox);
        form.add(new JLabel("Status:"));
        form.add(activeBox);

        int result = Dialogs.confirmOkCancel(this, form, existingShift == null ? "Add Shift" : "Edit Shift");
        if (result != JOptionPane.OK_OPTION) return;

        try {
            Shift shift = existingShift == null
                    ? new Shift(nameField.getText().trim(), parseTime(startField.getText()), parseTime(endField.getText()),
                    (String) workTypeBox.getSelectedItem())
                    : existingShift;

            shift.setName(nameField.getText().trim());
            shift.setStartTime(parseTime(startField.getText()));
            shift.setEndTime(parseTime(endField.getText()));
            shift.setBreakMinutes((Integer) breakSpinner.getValue());
            shift.setGraceMinutes((Integer) graceSpinner.getValue());
            shift.setWorkType((String) workTypeBox.getSelectedItem());
            shift.setActive(activeBox.isSelected());

            shiftService.saveShift(shift);
            refreshShiftData();
            Dialogs.success(this, "Shift saved successfully.");
        } catch (Exception ex) {
            Dialogs.error(this, "Shift could not be saved: " + ex.getMessage());
        }
    }

    private void editSelectedShift() {
        int row = shiftTable.getSelectedRow();
        if (row < 0 || row >= currentShifts.size()) {
            Dialogs.warn(this, "Please select a shift first.");
            return;
        }
        showShiftDialog(currentShifts.get(row));
    }

    private void showAssignShiftDialog() {
        try {
            List<Employee> employees = employeeService.getAllActive();
            List<Shift> shifts = shiftService.getActiveShifts();
            if (employees.isEmpty()) {
                Dialogs.warn(this, "No active employees found.");
                return;
            }
            if (shifts.isEmpty()) {
                Dialogs.warn(this, "Please create a shift before assigning one.");
                return;
            }

            JComboBox<Employee> employeeBox = new JComboBox<>(employees.toArray(new Employee[0]));
            JComboBox<Shift> shiftBox = new JComboBox<>(shifts.toArray(new Shift[0]));
            JTextField effectiveFromField = new JTextField(LocalDate.now().toString(), 10);
            JCheckBox applyTodayBox = new JCheckBox("Apply immediately (today)", true);
            effectiveFromField.setEnabled(false);
            applyTodayBox.addActionListener(e -> effectiveFromField.setEnabled(!applyTodayBox.isSelected()));

            JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
            form.add(new JLabel("Employee:"));
            form.add(employeeBox);
            form.add(new JLabel("Shift:"));
            form.add(shiftBox);
            form.add(new JLabel("Timing:"));
            form.add(applyTodayBox);
            form.add(new JLabel("Effective From (YYYY-MM-DD):"));
            form.add(effectiveFromField);

            int result = Dialogs.confirmOkCancel(this, form, "Assign Shift");
            if (result != JOptionPane.OK_OPTION) return;

            Employee employee = (Employee) employeeBox.getSelectedItem();
            Shift shift = (Shift) shiftBox.getSelectedItem();
            LocalDate effectiveFrom = applyTodayBox.isSelected()
                    ? LocalDate.now()
                    : LocalDate.parse(effectiveFromField.getText().trim());
            if (employee == null || shift == null) return;

            if (effectiveFrom.isAfter(LocalDate.now())) {
                int confirm = Dialogs.confirmYesNo(this,
                        "This shift will start on " + effectiveFrom + ", not today. Continue?",
                        "Future-Dated Shift");
                if (confirm != JOptionPane.YES_OPTION) return;
            }

            shiftService.assignShift(employee.getId(), shift.getId(), effectiveFrom);

            int deletedTodayAttendance = 0;
            if (effectiveFrom.equals(LocalDate.now())) {
                // Bugunku vardiya degistiyse, kullanicinin yeni vardiya ile giris yapabilmesi icin eski devam kaydini temizle.
                deletedTodayAttendance = attendanceService.clearAttendanceForDate(employee.getId(), LocalDate.now());
            }

            refreshShiftData();
            refreshAttendanceData();
            String msg = "Shift assigned to " + employee.getFullName() + " (effective: " + effectiveFrom + ").";
            if (effectiveFrom.isAfter(LocalDate.now())) {
                msg += "\nEmployee will see this as upcoming shift until that date.";
            }
            if (deletedTodayAttendance > 0) {
                msg += "\nOld attendance record for today was cleared.";
            }
            Dialogs.success(this, msg);
        } catch (Exception ex) {
            Dialogs.error(this, "Shift assignment failed: " + ex.getMessage());
        }
    }

    private void removeSelectedAssignment() {
        if (!canRemoveAssignments()) {
            Dialogs.warn(this, "Only HR/Admin can remove shift assignments.");
            return;
        }

        int row = assignmentTable.getSelectedRow();
        if (row < 0 || row >= currentAssignments.size()) {
            Dialogs.warn(this, "Please select an assignment to remove.");
            return;
        }

        ShiftAssignment assignment = currentAssignments.get(row);
        String message = "Remove assignment for " + assignment.getEmployee().getFullName()
                + "?\nShift: " + assignment.getShift().getName()
                + "\nEffective: " + assignment.getEffectiveFrom()
                + " - " + (assignment.getEffectiveTo() == null ? "ongoing" : assignment.getEffectiveTo());
        int confirm = Dialogs.confirmYesNo(this, message, "Confirm Remove Assignment");
        if (confirm != JOptionPane.YES_OPTION) return;

        try {
            shiftService.removeAssignment(assignment.getId());
            refreshShiftData();
            Dialogs.success(this, "Shift assignment removed successfully.");
        } catch (Exception ex) {
            Dialogs.error(this, "Could not remove assignment: " + ex.getMessage());
        }
    }

    private Employee resolveTargetEmployee() throws SQLException {
        if (!canManageTeam()) {
            return loggedInUser;
        }

        Object[] options = {"Myself", "Choose Employee", "Cancel"};
        int choice = JOptionPane.showOptionDialog(
                this,
                "Apply action for which employee?",
                "Select Employee",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                options[0]);

        if (choice == 0) return loggedInUser;
        if (choice != 1) return null;

        List<Employee> employees = employeeService.getAllActive();
        JComboBox<Employee> employeeBox = new JComboBox<>(employees.toArray(new Employee[0]));
        int result = Dialogs.confirmOkCancel(this, employeeBox, "Select Employee");
        if (result != JOptionPane.OK_OPTION) return null;
        return (Employee) employeeBox.getSelectedItem();
    }

    private LocalTime parseTime(String text) {
        try {
            return LocalTime.parse(text.trim());
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Invalid time format. Use HH:mm");
        }
    }

    private void refreshAll() {
        refreshAttendanceData();
        refreshShiftData();
    }

    private void refreshAttendanceData() {
        attendanceModel.setRowCount(0);
        try {
            currentAttendance = canManageTeam()
                    ? attendanceService.getRecentAttendance()
                    : attendanceService.getEmployeeAttendance(loggedInUser.getId());

            if (!canManageTeam()) {
                ensureTodayPlannedShiftRow();
            }

            for (Attendance attendance : currentAttendance) {
                String plannedShift = resolvePlannedShift(attendance.getEmployee().getId(), attendance.getWorkDate());
                attendanceModel.addRow(new Object[]{
                        attendance.getId() == null ? "-" : attendance.getId(),
                        attendance.getEmployee().getFullName(),
                        attendance.getWorkDate(),
                        attendance.getCheckIn(),
                        attendance.getCheckOut(),
                        attendance.getEntryType(),
                        plannedShift,
                        attendance.getStatus(),
                        attendanceService.calculateWorkedHours(attendance)
                });
            }
        } catch (Exception ex) {
            Dialogs.error(this, "Attendance data could not be loaded: " + ex.getMessage());
        }
    }

    private void ensureTodayPlannedShiftRow() {
        LocalDate today = LocalDate.now();
        boolean hasTodayAttendance = false;
        for (Attendance attendance : currentAttendance) {
            if (today.equals(attendance.getWorkDate())) {
                hasTodayAttendance = true;
                break;
            }
        }
        if (hasTodayAttendance) return;

        try {
            ShiftAssignment assignment = attendanceService.getShiftForDate(loggedInUser.getId(), today);
            if (assignment == null || assignment.getShift() == null) return;

            Attendance placeholder = new Attendance();
            placeholder.setEmployee(loggedInUser);
            placeholder.setWorkDate(today);
            placeholder.setEntryType(assignment.getShift().getWorkType());
            placeholder.setStatus("NOT_CHECKED_IN");
            currentAttendance.add(0, placeholder);
        } catch (Exception ignored) {
            // Vardiya sorgusu basarisiz olursa mevcut devam listesini oldugu gibi birak.
        }
    }

    private void refreshShiftData() {
        shiftModel.setRowCount(0);
        assignmentModel.setRowCount(0);

        try {
            currentShifts = shiftService.getAllShifts();
            currentAssignments = canManageTeam()
                    ? shiftService.getAllAssignments()
                    : shiftService.getAssignmentsForEmployee(loggedInUser.getId());

            for (Shift shift : currentShifts) {
                shiftModel.addRow(new Object[]{
                        shift.getId(),
                        shift.getName(),
                        shift.getStartTime(),
                        shift.getEndTime(),
                        shift.getBreakMinutes(),
                        shift.getGraceMinutes(),
                        shift.getWorkType(),
                        shift.isActive() ? "Yes" : "No"
                });
            }

            for (ShiftAssignment assignment : currentAssignments) {
                assignmentModel.addRow(new Object[]{
                        assignment.getId(),
                        assignment.getEmployee().getFullName(),
                        assignment.getShift().getName(),
                        assignment.getEffectiveFrom(),
                        assignment.getEffectiveTo(),
                        assignment.isActive() ? "Yes" : "No"
                });
            }
        } catch (Exception ex) {
            Dialogs.error(this, "Shift data could not be loaded: " + ex.getMessage());
        }
    }

    private void exportAttendanceReport() {
        try {
            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
            fileChooser.setSelectedFile(new java.io.File("attendance_report.csv"));
            fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("CSV Files (*.csv)", "csv"));

            int result = fileChooser.showSaveDialog(this);
            if (result != JFileChooser.APPROVE_OPTION) return;

            java.io.File file = fileChooser.getSelectedFile();
            exportToCSV(file);
            Dialogs.success(this, "Attendance report exported successfully to:\n" + file.getAbsolutePath());
        } catch (Exception ex) {
            Dialogs.error(this, "Export failed: " + ex.getMessage());
        }
    }

    private void exportToCSV(java.io.File file) throws Exception {
        StringBuilder csv = new StringBuilder();

        // Baslik
        csv.append("ID,Employee,Date,Check In,Check Out,Entry Type,Status,Worked Hours\n");

        // Veri satirlari
        for (Attendance attendance : currentAttendance) {
            csv.append(attendance.getId()).append(",");
            csv.append("\"").append(attendance.getEmployee().getFullName()).append("\",");
            csv.append(attendance.getWorkDate()).append(",");
            csv.append(attendance.getCheckIn() != null ? attendance.getCheckIn() : "").append(",");
            csv.append(attendance.getCheckOut() != null ? attendance.getCheckOut() : "").append(",");
            csv.append(attendance.getEntryType()).append(",");
            csv.append(attendance.getStatus()).append(",");
            csv.append(attendanceService.calculateWorkedHours(attendance)).append("\n");
        }

        java.nio.file.Files.write(file.toPath(), csv.toString().getBytes());
    }

    private void exportShiftReport() {
        try {
            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
            fileChooser.setSelectedFile(new java.io.File("shift_report.csv"));
            fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("CSV Files (*.csv)", "csv"));

            int result = fileChooser.showSaveDialog(this);
            if (result != JFileChooser.APPROVE_OPTION) return;

            java.io.File file = fileChooser.getSelectedFile();
            exportShiftsToCSV(file);
            Dialogs.success(this, "Shift report exported successfully to:\n" + file.getAbsolutePath());
        } catch (Exception ex) {
            Dialogs.error(this, "Export failed: " + ex.getMessage());
        }
    }

    private void exportShiftsToCSV(java.io.File file) throws Exception {
        StringBuilder csv = new StringBuilder();

        // Vardiyalar bolumu
        csv.append("SHIFTS\n");
        csv.append("ID,Name,Start Time,End Time,Break (min),Grace (min),Work Type,Active\n");
        for (Shift shift : currentShifts) {
            csv.append(shift.getId()).append(",");
            csv.append("\"").append(shift.getName()).append("\",");
            csv.append(shift.getStartTime()).append(",");
            csv.append(shift.getEndTime()).append(",");
            csv.append(shift.getBreakMinutes()).append(",");
            csv.append(shift.getGraceMinutes()).append(",");
            csv.append(shift.getWorkType()).append(",");
            csv.append(shift.isActive() ? "Yes" : "No").append("\n");
        }

        csv.append("\n\nSHIFT ASSIGNMENTS\n");
        csv.append("ID,Employee,Shift,Effective From,Effective To,Active\n");
        for (ShiftAssignment assignment : currentAssignments) {
            csv.append(assignment.getId()).append(",");
            csv.append("\"").append(assignment.getEmployee().getFullName()).append("\",");
            csv.append("\"").append(assignment.getShift().getName()).append("\",");
            csv.append(assignment.getEffectiveFrom()).append(",");
            csv.append(assignment.getEffectiveTo() != null ? assignment.getEffectiveTo() : "").append(",");
            csv.append(assignment.isActive() ? "Yes" : "No").append("\n");
        }

        java.nio.file.Files.write(file.toPath(), csv.toString().getBytes());
    }

    private boolean canManageTeam() {
        // Rol unvani Intern ise hicbir islem yapamasin
        if ("Intern".equalsIgnoreCase(loggedInUser.getRole().getTitle())) {
            return false;
        }
        String role = loggedInUser.getSystemRole();
        return "ADMIN".equalsIgnoreCase(role)
                || "HR".equalsIgnoreCase(role)
                || "MANAGER".equalsIgnoreCase(role);
    }

    private boolean canRemoveAssignments() {
        String role = loggedInUser.getSystemRole();
        return "ADMIN".equalsIgnoreCase(role) || "HR".equalsIgnoreCase(role);
    }

    private String resolvePlannedShift(Long employeeId, LocalDate workDate) {
        try {
            ShiftAssignment assignment = attendanceService.getShiftForDate(employeeId, workDate);
            if (assignment == null || assignment.getShift() == null) {
                return "-";
            }
            return assignment.getShift().getName();
        } catch (Exception ignored) {
            return "-";
        }
    }
}

