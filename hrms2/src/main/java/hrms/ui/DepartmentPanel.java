package hrms.ui;

import hrms.dao.DepartmentDAO;
import hrms.domain.Department;
import hrms.domain.Employee;
import hrms.service.EmployeeService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;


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
        String[] cols = {"ID", "Ad", "Konum", "Butce Kodu", "Calisma Tipi", "Yonetici"};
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
        JButton btnAdd     = new JButton("➕  Departman Ekle");
        JButton btnRefresh = new JButton("🔄  Yenile");
        JButton btnDelete  = new JButton("🗑  Sil");
        JButton btnEdit    = new JButton("✏️  Departman Duzenle");
        JButton btnDetails = new JButton("📋 Detaylar");

        btnAdd.addActionListener(e -> showAddDialog());
        btnRefresh.addActionListener(e -> loadData());
        btnDelete.addActionListener(e -> deactivateSelected());
        btnEdit.addActionListener(e -> showEditDialog());
        btnDetails.addActionListener(e -> showDetailsDialog());

        toolbar.add(btnAdd);
        toolbar.add(btnRefresh);
        toolbar.add(btnDelete);
        toolbar.add(btnEdit);
        toolbar.add(btnDetails);

        if (!hasAdminOrHRPermission()) {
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
            Dialogs.error(this, "Hata: " + ex.getMessage());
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
            cbManager.addItem(null); // Yonetici yok secenegi
            for (Employee e : employees) {
                cbManager.addItem(e);
            }
            cbManager.setRenderer((list, value, idx, sel, focus) -> {
                if (value == null) return new JLabel("Yonetici Yok");
                return new JLabel(value.getFullName());
            });

            JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
            form.add(new JLabel("Departman Adi:")); form.add(name);
            form.add(new JLabel("Konum:"));         form.add(location);
            form.add(new JLabel("Butce Kodu:"));    form.add(budgetCode);
            form.add(new JLabel("Calisma Tipi:"));  form.add(cbType);
            form.add(new JLabel("Yonetici:"));      form.add(cbManager);

            int res = Dialogs.confirmOkCancel(this, form, "Departman Ekle");
            if (res != JOptionPane.OK_OPTION) return;

            if (name.getText().isBlank()) {
                Dialogs.error(this, "Departman adi zorunludur.");
                return;
            }

            Department d = new Department(name.getText().trim(),
                location.getText().trim(), budgetCode.getText().trim(),
                Department.WorkType.valueOf(cbType.getSelectedItem().toString()));
            deptDAO.save(d);

            // Yonetici secildiyse ata
            Employee manager = (Employee) cbManager.getSelectedItem();
            if (manager != null) {
                d.setManager(manager);
                deptDAO.updateManager(d);
            }

            loadData();
            Dialogs.success(this, "Departman eklendi! ID: " + d.getId());
        } catch (Exception ex) {
            Dialogs.error(this, "Hata: " + ex.getMessage());
        }
    }

    private void showEditDialog() {
        int row = table.getSelectedRow();
        if (row < 0) {
            Dialogs.warn(this, "Duzenlemek icin bir departman secin.");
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
            cbManager.addItem(null); // Yonetici yok secenegi
            for (Employee e : employees) {
                cbManager.addItem(e);
            }
            // ID'ye gore yonetici sec (DAO cagrilarinda nesneler farkli olabilir)
            if (department.getManager() != null && department.getManager().getId() != null) {
                for (int i = 0; i < cbManager.getItemCount(); i++) {
                    Employee e = cbManager.getItemAt(i);
                    if (e != null && e.getId() != null
                            && e.getId().equals(department.getManager().getId())) {
                        cbManager.setSelectedIndex(i);
                        break;
                    }
                }
            } else {
                cbManager.setSelectedItem(null);
            }
            cbManager.setRenderer((list, value, idx, sel, focus) -> {
                if (value == null) return new JLabel("Yonetici Yok");
                return new JLabel(value.getFullName());
            });

            JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
            form.add(new JLabel("Departman Adi:")); form.add(name);
            form.add(new JLabel("Konum:"));         form.add(location);
            form.add(new JLabel("Butce Kodu:"));    form.add(budgetCode);
            form.add(new JLabel("Calisma Tipi:"));  form.add(cbType);
            form.add(new JLabel("Yonetici:"));      form.add(cbManager);

            int res = Dialogs.confirmOkCancel(this, form, "Departman Duzenle");
            if (res != JOptionPane.OK_OPTION) return;

            if (name.getText().isBlank()) {
                Dialogs.error(this, "Departman adi zorunludur.");
                return;
            }

            department.setName(name.getText().trim());
            department.setLocation(location.getText().trim());
            department.setBudgetCode(budgetCode.getText().trim());
            department.setWorkType(Department.WorkType.valueOf(cbType.getSelectedItem().toString()));

            // Yonetici secildiyse ata
            Employee manager = (Employee) cbManager.getSelectedItem();
            if (manager != null) {
                department.setManager(manager);
            } else {
                department.setManager(null);
            }

            deptDAO.updateDepartment(department);
            deptDAO.updateManager(department);

            // Kaliciligi dogrulamak ve guvenilir kullanici geri bildirimi vermek icin DB'den tekrar oku
            Department persisted = deptDAO.findById(department.getId());
            boolean verified = UpdateVerify.verifyDepartment(persisted, department);

            loadData();
            if (verified) {
                Dialogs.success(this, "Departman guncellendi ve veritabanindan dogrulandi!");
            } else {
                Dialogs.warn(this,
                    "Departman guncelleme gonderildi, ancak dogrulama uyusmazligi tespit edildi. Lutfen yenileyip tekrar kontrol edin.");
            }
        } catch (Exception ex) {
            Dialogs.error(this, "Hata: " + ex.getMessage());
        }
    }

    private void deactivateSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            Dialogs.warn(this, "Silmek icin bir departman secin.");
            return;
        }

        Long id = (Long) model.getValueAt(row, 0);
        String name = (String) model.getValueAt(row, 1);

        int confirm = Dialogs.confirmYesNo(this,
            "\"" + name + "\" departmanini silmek istediginize emin misiniz?", "Silmeyi Onayla");
        if (confirm != JOptionPane.YES_OPTION) return;

        try {
            deptDAO.softDelete(id, loggedInUser.getId());
            loadData();
            Dialogs.info(this, "Departman pasife alindi.");
        } catch (Exception ex) {
            Dialogs.error(this, "Hata: " + ex.getMessage());
        }
    }

    private void showDetailsDialog() {
        int row = table.getSelectedRow();
        if (row < 0) {
            Dialogs.warn(this, "Detaylarini gormek icin bir departman secin.");
            return;
        }

        try {
            Long id = (Long) model.getValueAt(row, 0);
            Department dept = deptDAO.findById(id);
            List<Employee> employees = empService.getByDepartmentForReporting(id);

            JPanel panel = new JPanel(new BorderLayout());
            JTextArea textArea = new JTextArea();
            textArea.setEditable(false);
            textArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
            StringBuilder sb = new StringBuilder();
            sb.append("Departman Detaylari:\n");
            sb.append("ID: ").append(dept.getId()).append("\n");
            sb.append("Ad: ").append(dept.getName()).append("\n");
            sb.append("Konum: ").append(dept.getLocation()).append("\n");
            sb.append("Butce Kodu: ").append(dept.getBudgetCode()).append("\n");
            sb.append("Calisma Tipi: ").append(dept.getWorkType()).append("\n");
            sb.append("Aktif: ").append(dept.isActive()).append("\n");
            sb.append("Yonetici: ").append(dept.getManager() != null ? dept.getManager().getFullName() : "Yok").append("\n");
            sb.append("\nBu departmandaki calisanlar:\n");
            if (employees.isEmpty()) {
                sb.append("Calisan bulunamadi.\n");
            } else {
                for (Employee e : employees) {
                    sb.append("- ").append(e.getFullName())
                      .append(" (").append(e.getRole().getTitle()).append(")")
                      .append(e.isActive() ? "" : " [PASIF]")
                      .append("\n");
                }
            }
            textArea.setText(sb.toString());
            panel.add(new JScrollPane(textArea), BorderLayout.CENTER);
            Dialogs.info(this, panel, "Departman Detaylari");
        } catch (Exception ex) {
            Dialogs.error(this, "Hata: " + ex.getMessage());
        }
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
}
