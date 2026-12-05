package ui;

import dao.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import model.*;
import util.CsvExportUtil;
import util.SecurityUtil;

public class MainDashboardFrame extends JFrame {
    private final Member currentUser;
    private final boolean isStaff;
    private final boolean isAdmin;

    private final MemberDAO memberDAO = new MemberDAO();
    private final AuthorBookDAO bookDAO = new AuthorBookDAO();
    private final CopyDAO copyDAO = new CopyDAO();
    private final LoanFineDAO loanFineDAO = new LoanFineDAO();
    private final ReportDAO reportDAO = new ReportDAO();

    public MainDashboardFrame(Member user) {
        this.currentUser = user;
        this.isAdmin = "ADMIN".equalsIgnoreCase(user.getRole());
        this.isStaff = isAdmin || "CLERK".equalsIgnoreCase(user.getRole());

        setTitle("Taft Academic Library Network - " + user.getFullName() + " [" + user.getRole() + "]");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1180, 740);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(new Color(27, 67, 50));
        topBar.setBorder(new EmptyBorder(10, 16, 10, 16));

        JLabel lblWelcome = new JLabel(String.format(
            "Taft Academic Library Network  |  Logged in as: %s (%s - %s)  |  PII Masking: %s",
            user.getFullName(), user.getMemberId(), user.getRole(), isAdmin ? "OFF (Full Access)" : "ACTIVE (Privacy Protected)"
        ));
        lblWelcome.setForeground(Color.WHITE);
        lblWelcome.setFont(new Font("SansSerif", Font.BOLD, 13));

        JButton btnLogout = new JButton("Logout");
        btnLogout.addActionListener(e -> {
            dispose();
            new LoginFrame().setVisible(true);
        });

        topBar.add(lblWelcome, BorderLayout.WEST);
        topBar.add(btnLogout, BorderLayout.EAST);
        root.add(topBar, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("SansSerif", Font.BOLD, 12));

        tabs.addTab("1. Catalog & Authors (Member 2)", buildCatalogPanel());
        tabs.addTab("2. Circulation & Fines (Member 4)", buildCirculationPanel());
        if (isStaff) {
            tabs.addTab("3. Physical Copies (Member 3)", buildCopiesPanel());
            tabs.addTab("4. Member Registry (Member 1)", buildMembersPanel());
        }
        tabs.addTab("5. Analytical Reports (Core + Extra Mile)", buildReportsPanel());

        root.add(tabs, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel buildCatalogPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JTextField txtSearch = new JTextField(22);
        JComboBox<String> cmbGenre = new JComboBox<>(new String[]{
            "ALL", "Computer Science", "Mathematics", "Natural Sciences", "Engineering",
            "Literature", "History", "Economics", "Philosophy"
        });
        JButton btnSearch = new JButton("Search Catalog");
        filterBar.add(new JLabel("Keyword (ID/ISBN/Title/Author):"));
        filterBar.add(txtSearch);
        filterBar.add(new JLabel("Genre:"));
        filterBar.add(cmbGenre);
        filterBar.add(btnSearch);

        String[] cols = {"Book ID", "ISBN", "Title", "Author", "Genre", "Year", "Shelf", "Total Copies", "Available"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        table.setRowHeight(24);

        Runnable reload = () -> {
            try {
                model.setRowCount(0);
                List<Object[]> rows = bookDAO.searchCatalog(txtSearch.getText(), (String) cmbGenre.getSelectedItem());
                for (Object[] r : rows) model.addRow(r);
            } catch (Exception ex) {
                showError(ex);
            }
        };
        btnSearch.addActionListener(e -> reload.run());
        reload.run();

        panel.add(filterBar, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        if (isStaff) {
            JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
            JButton btnAddAuthor = new JButton("+ Add Author");
            JButton btnAddBook = new JButton("+ Add Book");
            JButton btnEditBook = new JButton("Edit Selected Book");
            JButton btnDelBook = new JButton("Delete Selected Book");

            btnAddAuthor.addActionListener(e -> {
                JTextField fn = new JTextField();
                JTextField ln = new JTextField();
                JTextField nat = new JTextField("Filipino");
                JTextField by = new JTextField();
                Object[] msg = {"First Name:", fn, "Last Name:", ln, "Nationality:", nat, "Birth Year (optional):", by};
                if (JOptionPane.showConfirmDialog(this, msg, "Register Author", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                    try {
                        Integer birthYr = by.getText().trim().isEmpty() ? null : Integer.parseInt(by.getText().trim());
                        String id = bookDAO.addAuthor(new Author(null, fn.getText(), ln.getText(), nat.getText(), birthYr));
                        JOptionPane.showMessageDialog(this, "Author registered with ID: " + id);
                    } catch (Exception ex) { showError(ex); }
                }
            });

            btnAddBook.addActionListener(e -> {
                JTextField isbn = new JTextField("978-0-100-99999-1");
                JTextField title = new JTextField();
                JTextField aid = new JTextField("AUT-0001");
                JTextField pub = new JTextField("MIT Press");
                JComboBox<String> g = new JComboBox<>(new String[]{
                    "Computer Science", "Mathematics", "Natural Sciences", "Engineering",
                    "Literature", "History", "Economics", "Philosophy"
                });
                JTextField yr = new JTextField("2026");
                JTextField ed = new JTextField("1st Edition");
                JTextField shelf = new JTextField("QA76.9 .N01");
                Object[] msg = {"ISBN-13:", isbn, "Title:", title, "Author ID (AUT-XXXX):", aid,
                    "Publisher:", pub, "Genre:", g, "Year:", yr, "Edition:", ed, "Shelf Code:", shelf};
                if (JOptionPane.showConfirmDialog(this, msg, "Add Catalog Book", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                    try {
                        Book b = new Book(null, isbn.getText(), title.getText(), aid.getText(), pub.getText(),
                            (String) g.getSelectedItem(), Integer.parseInt(yr.getText().trim()), ed.getText(), "English", shelf.getText());
                        String newId = bookDAO.addBook(b);
                        JOptionPane.showMessageDialog(this, "Book added with ID: " + newId);
                        reload.run();
                    } catch (Exception ex) { showError(ex); }
                }
            });

            btnEditBook.addActionListener(e -> {
                int row = table.getSelectedRow();
                if (row < 0) { JOptionPane.showMessageDialog(this, "Select a book row first."); return; }
                String bookId = model.getValueAt(row, 0).toString();
                JTextField title = new JTextField(model.getValueAt(row, 2).toString());
                JTextField ed = new JTextField("Revised Edition");
                JTextField shelf = new JTextField(model.getValueAt(row, 6).toString());
                Object[] msg = {"Title:", title, "Edition:", ed, "Shelf Code:", shelf};
                if (JOptionPane.showConfirmDialog(this, msg, "Update " + bookId, JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                    try {
                        bookDAO.updateBookMetadata(bookId, title.getText(), ed.getText(), shelf.getText());
                        reload.run();
                    } catch (Exception ex) { showError(ex); }
                }
            });

            btnDelBook.addActionListener(e -> {
                int row = table.getSelectedRow();
                if (row < 0) { JOptionPane.showMessageDialog(this, "Select a book row first."); return; }
                String bookId = model.getValueAt(row, 0).toString();
                if (JOptionPane.showConfirmDialog(this, "Confirm deletion of " + bookId + "?", "Confirm Delete", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                    try {
                        bookDAO.deleteBook(bookId);
                        reload.run();
                    } catch (Exception ex) { showError(ex); }
                }
            });

            actions.add(btnAddAuthor);
            actions.add(btnAddBook);
            actions.add(btnEditBook);
            actions.add(btnDelBook);
            panel.add(actions, BorderLayout.SOUTH);
        }

        return panel;
    }

    private JPanel buildCirculationPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        split.setResizeWeight(0.58);

        // Top: Loans
        JPanel loanPanel = new JPanel(new BorderLayout(6, 6));
        JPanel loanFilter = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JTextField txtLoanSearch = new JTextField(18);
        JComboBox<String> cmbState = new JComboBox<>(new String[]{"ALL", "ACTIVE", "OVERDUE", "RETURNED"});
        JButton btnLoanSearch = new JButton("Filter Loans");
        loanFilter.add(new JLabel("Loans Search (Loan/Copy/Member):"));
        loanFilter.add(txtLoanSearch);
        loanFilter.add(new JLabel("State:"));
        loanFilter.add(cmbState);
        loanFilter.add(btnLoanSearch);

        String[] loanCols = {"Loan ID", "Copy ID", "Barcode", "Book Title", "Member ID", "Patron Name", "Borrowed", "Due Date", "Returned", "Renewals", "State"};
        DefaultTableModel loanModel = new DefaultTableModel(loanCols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable loanTable = new JTable(loanModel);
        loanTable.setRowHeight(23);

        JPanel finePanel = new JPanel(new BorderLayout(6, 6));
        JPanel fineFilter = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JComboBox<String> cmbFineStatus = new JComboBox<>(new String[]{"ALL", "UNPAID", "PAID", "WAIVED"});
        JButton btnFineSearch = new JButton("Filter Fines");
        fineFilter.add(new JLabel("Fines Ledger Status:"));
        fineFilter.add(cmbFineStatus);
        fineFilter.add(btnFineSearch);

        String[] fineCols = {"Fine ID", "Loan ID", "Member ID", "Patron Name", "Reason", "Amount (PHP)", "Status", "Assessed Date", "Paid Date"};
        DefaultTableModel fineModel = new DefaultTableModel(fineCols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable fineTable = new JTable(fineModel);
        fineTable.setRowHeight(23);

        Runnable reloadAll = () -> {
            try {
                loanModel.setRowCount(0);
                String kw = isStaff ? txtLoanSearch.getText() : currentUser.getMemberId();
                for (Object[] r : loanFineDAO.searchLoans(kw, (String) cmbState.getSelectedItem())) {
                    loanModel.addRow(r);
                }
                fineModel.setRowCount(0);
                for (Object[] r : loanFineDAO.getAllFines((String) cmbFineStatus.getSelectedItem())) {
                    if (isStaff || currentUser.getMemberId().equals(r[2])) {
                        fineModel.addRow(r);
                    }
                }
            } catch (Exception ex) { showError(ex); }
        };

        btnLoanSearch.addActionListener(e -> reloadAll.run());
        btnFineSearch.addActionListener(e -> reloadAll.run());
        reloadAll.run();

        loanPanel.add(loanFilter, BorderLayout.NORTH);
        loanPanel.add(new JScrollPane(loanTable), BorderLayout.CENTER);

        finePanel.add(fineFilter, BorderLayout.NORTH);
        finePanel.add(new JScrollPane(fineTable), BorderLayout.CENTER);

        split.setTopComponent(loanPanel);
        split.setBottomComponent(finePanel);
        panel.add(split, BorderLayout.CENTER);

        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnRenew = new JButton("Renew Selected Loan (+7 Days)");
        btnRenew.addActionListener(e -> {
            int row = loanTable.getSelectedRow();
            if (row < 0) { JOptionPane.showMessageDialog(this, "Select an active loan row first."); return; }
            String loanId = loanModel.getValueAt(row, 0).toString();
            try {
                LocalDate newDue = loanFineDAO.renewLoan(loanId);
                JOptionPane.showMessageDialog(this, "Loan " + loanId + " renewed! New due date: " + newDue);
                reloadAll.run();
            } catch (Exception ex) { showError(ex); }
        });
        actionBar.add(btnRenew);

        if (isStaff) {
            JButton btnCheckout = new JButton("+ New Checkout (ACID)");
            JButton btnReturn = new JButton("Process Return & Inspection");
            JButton btnPayFine = new JButton("Mark Selected Fine PAID");
            JButton btnWaiveFine = new JButton("Waive Fine (ADMIN)");

            btnCheckout.addActionListener(e -> {
                JTextField copyId = new JTextField("CPY-0001");
                JTextField memId = new JTextField("MEM-0021");
                JTextField days = new JTextField("14");
                Object[] msg = {"Physical Copy ID (CPY-XXXX):", copyId, "Patron Member ID (MEM-XXXX):", memId, "Loan Duration (Days):", days};
                if (JOptionPane.showConfirmDialog(this, msg, "Checkout Book", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                    try {
                        String newLoan = loanFineDAO.checkoutBook(copyId.getText().trim(), memId.getText().trim(),
                            currentUser.getMemberId(), Integer.parseInt(days.getText().trim()));
                        JOptionPane.showMessageDialog(this, "Checkout successful! Loan ID: " + newLoan);
                        reloadAll.run();
                    } catch (Exception ex) { showError(ex); }
                }
            });

            btnReturn.addActionListener(e -> {
                int row = loanTable.getSelectedRow();
                if (row < 0) { JOptionPane.showMessageDialog(this, "Select an unreturned loan row first."); return; }
                String loanId = loanModel.getValueAt(row, 0).toString();
                JComboBox<String> condBox = new JComboBox<>(new String[]{"GOOD", "FAIR", "DAMAGED"});
                Object[] msg = {"Inspect Returned Physical Condition for " + loanId + ":", condBox};
                if (JOptionPane.showConfirmDialog(this, msg, "Book Check-In", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                    try {
                        String summary = loanFineDAO.returnBook(loanId, (String) condBox.getSelectedItem());
                        JOptionPane.showMessageDialog(this, "Book returned!\n" + summary);
                        reloadAll.run();
                    } catch (Exception ex) { showError(ex); }
                }
            });

            btnPayFine.addActionListener(e -> {
                int row = fineTable.getSelectedRow();
                if (row < 0) { JOptionPane.showMessageDialog(this, "Select a fine row first."); return; }
                String fineId = fineModel.getValueAt(row, 0).toString();
                try {
                    loanFineDAO.settleFine(fineId, "PAID", currentUser.getRole());
                    JOptionPane.showMessageDialog(this, "Fine " + fineId + " marked as PAID.");
                    reloadAll.run();
                } catch (Exception ex) { showError(ex); }
            });

            btnWaiveFine.addActionListener(e -> {
                int row = fineTable.getSelectedRow();
                if (row < 0) { JOptionPane.showMessageDialog(this, "Select a fine row first."); return; }
                String fineId = fineModel.getValueAt(row, 0).toString();
                try {
                    loanFineDAO.settleFine(fineId, "WAIVED", currentUser.getRole());
                    JOptionPane.showMessageDialog(this, "Fine " + fineId + " WAIVED by Admin.");
                    reloadAll.run();
                } catch (Exception ex) { showError(ex); }
            });

            actionBar.add(btnCheckout);
            actionBar.add(btnReturn);
            actionBar.add(btnPayFine);
            actionBar.add(btnWaiveFine);
        }

        panel.add(actionBar, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildCopiesPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JTextField txtSearch = new JTextField(18);
        JComboBox<String> cmbCond = new JComboBox<>(new String[]{"ALL", "NEW", "GOOD", "FAIR", "DAMAGED", "LOST"});
        JComboBox<String> cmbAvail = new JComboBox<>(new String[]{"ALL", "AVAILABLE", "BORROWED", "MAINTENANCE", "RETIRED"});
        JButton btnSearch = new JButton("Filter Copies");
        filterBar.add(new JLabel("Search (Copy/Barcode/Book):"));
        filterBar.add(txtSearch);
        filterBar.add(new JLabel("Condition:"));
        filterBar.add(cmbCond);
        filterBar.add(new JLabel("Availability:"));
        filterBar.add(cmbAvail);
        filterBar.add(btnSearch);

        String[] cols = {"Copy ID", "Book ID", "Book Title", "Barcode", "Condition", "Availability", "Acquired Date"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        table.setRowHeight(24);

        Runnable reload = () -> {
            try {
                model.setRowCount(0);
                for (Object[] r : copyDAO.searchCopies(txtSearch.getText(), (String) cmbCond.getSelectedItem(), (String) cmbAvail.getSelectedItem())) {
                    model.addRow(r);
                }
            } catch (Exception ex) { showError(ex); }
        };
        btnSearch.addActionListener(e -> reload.run());
        reload.run();

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnAdd = new JButton("+ Accession New Copy");
        JButton btnUpdate = new JButton("Update Condition / Status");
        JButton btnDelete = new JButton("Delete Unloaned Copy");

        btnAdd.addActionListener(e -> {
            JTextField bid = new JTextField("BOK-0001");
            JTextField barcode = new JTextField("LIB-2026-" + (System.currentTimeMillis() % 100000));
            JComboBox<String> cond = new JComboBox<>(new String[]{"NEW", "GOOD", "FAIR"});
            Object[] msg = {"Book ID (BOK-XXXX):", bid, "Barcode:", barcode, "Initial Condition:", cond};
            if (JOptionPane.showConfirmDialog(this, msg, "Accession Physical Copy", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                try {
                    String id = copyDAO.addCopy(new BookCopy(null, bid.getText(), barcode.getText(), (String) cond.getSelectedItem(), "AVAILABLE", LocalDate.now()));
                    JOptionPane.showMessageDialog(this, "Copy accessioned with ID: " + id);
                    reload.run();
                } catch (Exception ex) { showError(ex); }
            }
        });

        btnUpdate.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) { JOptionPane.showMessageDialog(this, "Select a physical copy row first."); return; }
            String copyId = model.getValueAt(row, 0).toString();
            String currAvail = model.getValueAt(row, 5).toString();
            JComboBox<String> cond = new JComboBox<>(new String[]{"NEW", "GOOD", "FAIR", "DAMAGED", "LOST"});
            cond.setSelectedItem(model.getValueAt(row, 4).toString());
            JComboBox<String> avail = new JComboBox<>(new String[]{"AVAILABLE", "BORROWED", "MAINTENANCE", "RETIRED"});
            avail.setSelectedItem(currAvail);
            Object[] msg = {"Condition Status:", cond, "Availability Status:", avail};
            if (JOptionPane.showConfirmDialog(this, msg, "Update " + copyId, JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                try {
                    copyDAO.updateCopyStatus(copyId, (String) cond.getSelectedItem(), (String) avail.getSelectedItem(), currAvail);
                    reload.run();
                } catch (Exception ex) { showError(ex); }
            }
        });

        btnDelete.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) { JOptionPane.showMessageDialog(this, "Select a physical copy row first."); return; }
            String copyId = model.getValueAt(row, 0).toString();
            if (JOptionPane.showConfirmDialog(this, "Confirm deletion of " + copyId + "?", "Confirm Delete", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                try {
                    copyDAO.deleteCopy(copyId);
                    reload.run();
                } catch (Exception ex) { showError(ex); }
            }
        });

        actions.add(btnAdd);
        actions.add(btnUpdate);
        actions.add(btnDelete);

        panel.add(filterBar, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildMembersPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JTextField txtSearch = new JTextField(18);
        JComboBox<String> cmbRole = new JComboBox<>(new String[]{"ALL", "STUDENT", "FACULTY", "CLERK", "ADMIN"});
        JComboBox<String> cmbStatus = new JComboBox<>(new String[]{"ALL", "ACTIVE", "SUSPENDED", "GRADUATED"});
        JButton btnSearch = new JButton("Filter Members");
        filterBar.add(new JLabel("Search (ID/School ID/Name):"));
        filterBar.add(txtSearch);
        filterBar.add(new JLabel("Role:"));
        filterBar.add(cmbRole);
        filterBar.add(new JLabel("Status:"));
        filterBar.add(cmbStatus);
        filterBar.add(btnSearch);

        String[] cols = {"Member ID", "School ID", "Full Name", "Email (PII Protected)", "Phone (PII Protected)", "Role", "Department", "Status"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        table.setRowHeight(24);

        Runnable reload = () -> {
            try {
                model.setRowCount(0);
                List<Member> list = memberDAO.searchMembers(txtSearch.getText(), (String) cmbRole.getSelectedItem(), "ALL", (String) cmbStatus.getSelectedItem());
                for (Member m : list) {
                    model.addRow(new Object[]{
                        m.getMemberId(),
                        m.getSchoolIdNumber(),
                        m.getFullName(),
                        SecurityUtil.maskEmail(m.getEmail(), currentUser.getRole()),
                        SecurityUtil.maskPhone(m.getPhone(), currentUser.getRole()),
                        m.getRole(),
                        m.getDepartment(),
                        m.getAccountStatus()
                    });
                }
            } catch (Exception ex) { showError(ex); }
        };
        btnSearch.addActionListener(e -> reload.run());
        reload.run();

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnRegister = new JButton("+ Register Member");
        JButton btnStatus = new JButton("Change Account Status");
        JButton btnDelete = new JButton("Delete Member");

        btnRegister.addActionListener(e -> {
            JTextField sid = new JTextField("12499999");
            JTextField name = new JTextField();
            JTextField email = new JTextField("new.patron@library.edu.ph");
            JTextField phone = new JTextField("+63-917-5551234");
            JComboBox<String> role = new JComboBox<>(new String[]{"STUDENT", "FACULTY", "CLERK"});
            JTextField dept = new JTextField("Mathematics & Statistics");
            JPasswordField pw = new JPasswordField("Library@2026");
            Object[] msg = {"School ID:", sid, "Full Name:", name, "Email:", email, "Phone (+63-9XX-XXXXXXX):", phone,
                "Role:", role, "Department:", dept, "Initial Password:", pw};
            if (JOptionPane.showConfirmDialog(this, msg, "Register New Member", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                try {
                    Member m = new Member(null, sid.getText(), name.getText(), email.getText(), phone.getText(),
                        (String) role.getSelectedItem(), dept.getText(), null, "ACTIVE", LocalDate.now());
                    String newId = memberDAO.registerMember(m, new String(pw.getPassword()));
                    JOptionPane.showMessageDialog(this, "Member registered with ID: " + newId);
                    reload.run();
                } catch (Exception ex) { showError(ex); }
            }
        });

        btnStatus.addActionListener(e -> {
            if (!isAdmin) {
                JOptionPane.showMessageDialog(this, "Only ADMIN users can edit unmasked member records.", "Access Restricted", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int row = table.getSelectedRow();
            if (row < 0) { JOptionPane.showMessageDialog(this, "Select a member row first."); return; }
            String memId = model.getValueAt(row, 0).toString();
            String currStatus = model.getValueAt(row, 7).toString();
            JComboBox<String> stBox = new JComboBox<>(new String[]{"ACTIVE", "SUSPENDED", "GRADUATED"});
            stBox.setSelectedItem(currStatus);
            if (JOptionPane.showConfirmDialog(this, new Object[]{"New Account Status for " + memId + ":", stBox}, "Update Status", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                try {
                    Member m = new Member(memId, model.getValueAt(row, 1).toString(), model.getValueAt(row, 2).toString(),
                        model.getValueAt(row, 3).toString(), model.getValueAt(row, 4).toString(),
                        model.getValueAt(row, 5).toString(), model.getValueAt(row, 6).toString(), null,
                        (String) stBox.getSelectedItem(), LocalDate.now());
                    memberDAO.updateMember(m, currStatus);
                    reload.run();
                } catch (Exception ex) { showError(ex); }
            }
        });

        btnDelete.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) { JOptionPane.showMessageDialog(this, "Select a member row first."); return; }
            String memId = model.getValueAt(row, 0).toString();
            if (JOptionPane.showConfirmDialog(this, "Confirm deletion of " + memId + "?", "Confirm Delete", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                try {
                    memberDAO.deleteMember(memId);
                    reload.run();
                } catch (Exception ex) { showError(ex); }
            }
        });

        actions.add(btnRegister);
        actions.add(btnStatus);
        actions.add(btnDelete);

        panel.add(filterBar, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildReportsPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel topControls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JComboBox<String> cmbReport = new JComboBox<>(new String[]{
            "Report 1 (Member 1): Active Member Borrowing & Account Standing",
            "Report 2 (Member 2): Most Borrowed Books & Genre Popularity",
            "Report 3 (Member 3): Physical Copy Availability & Condition Audit",
            "Report 4 (Member 4): Overdue Books & Unpaid Fines Aging",
            "Report 5 (Extra Mile Subquery): Zero-Stock High-Demand Procurement",
            "Report 6 (Extra Mile Matrix): Department-by-Genre Circulation Share"
        });
        JButton btnRun = new JButton("Generate Report");
        JButton btnExport = new JButton("Export to CSV");

        topControls.add(new JLabel("Select Report:"));
        topControls.add(cmbReport);
        topControls.add(btnRun);
        topControls.add(btnExport);

        DefaultTableModel model = new DefaultTableModel() {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        table.setRowHeight(24);

        Runnable runReport = () -> {
            int idx = cmbReport.getSelectedIndex();
            try {
                model.setRowCount(0);
                if (idx == 0) {
                    model.setColumnIdentifiers(new String[]{"Member ID", "School ID", "Full Name", "Role", "Department", "Status", "Total Loans", "Active Loans", "Unpaid Fines (PHP)"});
                    for (Object[] r : reportDAO.getMemberStandingReport("ALL")) model.addRow(r);
                } else if (idx == 1) {
                    model.setColumnIdentifiers(new String[]{"Book ID", "Title", "Author", "Genre", "Total Copies", "Available", "Times Borrowed", "Turnover / Copy"});
                    for (Object[] r : reportDAO.getMostBorrowedBooksReport("ALL", 1)) model.addRow(r);
                } else if (idx == 2) {
                    model.setColumnIdentifiers(new String[]{"Genre", "Condition Status", "Availability Status", "Physical Copy Count"});
                    for (Object[] r : reportDAO.getCopyConditionAuditReport()) model.addRow(r);
                } else if (idx == 3) {
                    model.setColumnIdentifiers(new String[]{"Loan ID", "Member ID", "Borrower", "Email (PII Masked)", "Book Title", "Barcode", "Due Date", "Days Overdue", "Accrued Fine (PHP)", "Fine Status"});
                    for (Object[] r : reportDAO.getOverdueAgingReport(currentUser.getRole())) model.addRow(r);
                } else if (idx == 4) {
                    model.setColumnIdentifiers(new String[]{"Book ID", "ISBN", "Title", "Genre", "Owned Copies", "Total Historical Borrows"});
                    for (Object[] r : reportDAO.getZeroStockProcurementReport()) model.addRow(r);
                } else if (idx == 5) {
                    model.setColumnIdentifiers(new String[]{"Department", "Genre", "Genre Loans", "% Share of Dept Borrowing"});
                    for (Object[] r : reportDAO.getDeptGenreMatrixReport()) model.addRow(r);
                }
            } catch (Exception ex) { showError(ex); }
        };

        btnRun.addActionListener(e -> runReport.run());
        btnExport.addActionListener(e -> CsvExportUtil.exportTableToCsv(this, table, "Taft_Library_Report_" + (cmbReport.getSelectedIndex() + 1)));
        runReport.run();

        panel.add(topControls, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private void showError(Exception ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Operation Blocked / Error", JOptionPane.ERROR_MESSAGE);
    }
}