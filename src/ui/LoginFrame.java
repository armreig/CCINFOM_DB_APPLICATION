package ui;

import dao.MemberDAO;
import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import model.Member;

public class LoginFrame extends JFrame {
    private final JTextField txtLoginId = new JTextField(20);
    private final JPasswordField txtPassword = new JPasswordField(20);
    private final MemberDAO memberDAO = new MemberDAO();

    public LoginFrame() {
        setTitle("Taft Academic Library Network - Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(450, 290);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(new EmptyBorder(18, 22, 18, 22));
        root.setBackground(Color.WHITE);

        JPanel header = new JPanel(new GridLayout(2, 1));
        header.setBackground(new Color(27, 67, 50));
        header.setBorder(new EmptyBorder(12, 14, 12, 14));
        JLabel lblTitle = new JLabel("Taft Academic Library Network");
        lblTitle.setFont(new Font("SansSerif", Font.BOLD, 17));
        lblTitle.setForeground(Color.WHITE);
        JLabel lblSub = new JLabel("Authenticated Circulation & Inventory System");
        lblSub.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblSub.setForeground(new Color(200, 230, 215));
        header.add(lblTitle);
        header.add(lblSub);
        root.add(header, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 6, 8, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        form.add(new JLabel("Member ID or Email:"), gbc);
        gbc.gridx = 1;
        form.add(txtLoginId, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        form.add(new JLabel("Password:"), gbc);
        gbc.gridx = 1;
        form.add(txtPassword, gbc);

        root.add(form, BorderLayout.CENTER);

        JButton btnLogin = new JButton("Sign In");
        btnLogin.setFont(new Font("SansSerif", Font.BOLD, 13));
        btnLogin.setBackground(new Color(45, 106, 79));
        btnLogin.setForeground(Color.WHITE);
        btnLogin.setFocusPainted(false);
        btnLogin.setPreferredSize(new Dimension(200, 38));
        btnLogin.addActionListener(e -> handleLogin());

        getRootPane().setDefaultButton(btnLogin);
        root.add(btnLogin, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private void handleLogin() {
        String id = txtLoginId.getText().trim();
        String pw = new String(txtPassword.getPassword());

        if (id.isEmpty() || pw.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter both your Member ID/Email and Password.",
                "Missing Credentials", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            Member user = memberDAO.authenticate(id, pw);
            if (user == null) {
                JOptionPane.showMessageDialog(this, "Invalid credentials. Check your ID/Email and Password.",
                    "Authentication Failed", JOptionPane.ERROR_MESSAGE);
                return;
            }
            dispose();
            SwingUtilities.invokeLater(() -> new MainDashboardFrame(user).setVisible(true));
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Login Error: " + ex.getMessage(),
                "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}