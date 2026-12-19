package com.restaurant;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;

/** Sign-in: a dark brand panel beside a plain, labelled form. */
final class LoginDialog {
    record Credentials(String username, char[] password) {
    }

    private LoginDialog() {
    }

    static Credentials requestCredentials() {
        JTextField username = new JTextField();
        JPasswordField password = new JPasswordField();
        UiKit.field(username);
        UiKit.field(password);
        username.setColumns(18);
        password.setColumns(18);

        JPanel fields = new JPanel();
        fields.setOpaque(false);
        fields.setLayout(new BoxLayout(fields, BoxLayout.Y_AXIS));
        fields.add(labelled("USERNAME", username));
        fields.add(Box.createVerticalStrut(16));
        fields.add(labelled("PASSWORD", password));

        Credentials[] result = new Credentials[1];
        JDialog dialog = sheet(
                "Sign in",
                "Use your employee account to open the till.",
                fields,
                "Sign in",
                () -> result[0] = new Credentials(username.getText().trim(), password.getPassword()));
        SwingUtilities.invokeLater(username::requestFocusInWindow);
        dialog.setVisible(true);
        return result[0];
    }

    static char[] requestNewPassword() {
        JPasswordField password = new JPasswordField();
        UiKit.field(password);
        password.setColumns(18);
        JPanel fields = new JPanel();
        fields.setOpaque(false);
        fields.setLayout(new BoxLayout(fields, BoxLayout.Y_AXIS));
        fields.add(labelled("ADMINISTRATOR PASSWORD  \u00B7  AT LEAST 10 CHARACTERS", password));

        char[][] result = new char[1][];
        JDialog dialog = sheet(
                "Create the first administrator",
                "This account owns the till and can add other staff later.",
                fields,
                "Create account",
                () -> result[0] = password.getPassword());
        SwingUtilities.invokeLater(password::requestFocusInWindow);
        dialog.setVisible(true);
        return result[0];
    }

    private static JPanel labelled(String label, JComponent field) {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setOpaque(false);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel caption = new JLabel(label);
        caption.setFont(UiKit.tracked(10, Font.BOLD, 0.08f));
        caption.setForeground(UiKit.MUTED);
        panel.add(caption, BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    private static JDialog sheet(String title, String subtitle, JComponent body,
                                 String confirmText, Runnable confirm) {
        JDialog dialog = new JDialog((java.awt.Frame) null, "MIRAGE  \u00B7  " + title, true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiKit.PAPER_CARD);
        root.add(brandPanel(), BorderLayout.WEST);
        root.add(formPanel(title, subtitle, body, confirmText, confirm, dialog), BorderLayout.CENTER);

        dialog.setContentPane(root);
        dialog.pack();
        dialog.setSize(new Dimension(820, Math.max(500, dialog.getHeight())));
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(null);
        return dialog;
    }

    /** The dark half: the mark, the product line, and nothing else. */
    private static JPanel brandPanel() {
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(UiKit.MAROON_DEEP);
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(new java.awt.Color(255, 255, 255, 10));
                g.fillRect(getWidth() - 1, 0, 1, getHeight());
                g.dispose();
            }
        };
        panel.setPreferredSize(new Dimension(320, 0));
        panel.setLayout(new BorderLayout());
        panel.setBorder(UiKit.pad(40, 36, 32, 36));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JLabel mark = new JLabel("MIRAGE");
        mark.setFont(UiKit.displaySerif(27, Font.PLAIN));
        mark.setForeground(UiKit.DARK_TEXT);
        mark.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel sub = new JLabel("RESTAURANT POS");
        sub.setFont(UiKit.tracked(9, Font.BOLD, 0.16f));
        sub.setForeground(UiKit.DARK_MUTED);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(mark);
        top.add(Box.createVerticalStrut(6));
        top.add(sub);
        panel.add(top, BorderLayout.NORTH);

        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        bottom.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (String line : new String[]{"Point of sale", "Orders and payments", "Menu and stock"}) {
            JLabel row = new JLabel("\u2022   " + line);
            row.setFont(UiKit.font(11, Font.PLAIN));
            row.setForeground(UiKit.DARK_MUTED);
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            bottom.add(row);
            bottom.add(Box.createVerticalStrut(7));
        }
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private static JPanel formPanel(String title, String subtitle, JComponent body,
                                    String confirmText, Runnable confirm, JDialog dialog) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(UiKit.PAPER_CARD);
        panel.setBorder(UiKit.pad(44, 44, 32, 44));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        JLabel heading = new JLabel(title);
        heading.setFont(UiKit.heading(23));
heading.setBorder(UiKit.pad(3, 0, 2, 0));
        heading.setForeground(UiKit.INK);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel note = new JLabel(subtitle);
        note.setFont(UiKit.font(12, Font.PLAIN));
        note.setForeground(UiKit.MUTED);
        note.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(heading);
        header.add(Box.createVerticalStrut(8));
        header.add(note);
        header.add(Box.createVerticalStrut(26));
        header.add(rule());
        header.add(Box.createVerticalStrut(26));
        header.add(body);
        panel.add(header, BorderLayout.NORTH);

        JButton submit = UiKit.primary(confirmText);
        submit.setAlignmentX(Component.LEFT_ALIGNMENT);
        submit.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        submit.setPreferredSize(new Dimension(320, 38));

        JButton cancel = UiKit.quiet("Cancel");
        cancel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel buttons = new JPanel(new BorderLayout(10, 0));
        buttons.setOpaque(false);
        buttons.add(submit, BorderLayout.CENTER);
        buttons.add(cancel, BorderLayout.EAST);

        JPanel centre = new JPanel(new BorderLayout());
        centre.setOpaque(false);
        centre.setBorder(UiKit.pad(30, 0, 0, 0));
        centre.add(buttons, BorderLayout.NORTH);
        panel.add(centre, BorderLayout.CENTER);

        JLabel foot = new JLabel("MIRAGE  \u00B7  Restaurant POS");
        foot.setFont(UiKit.font(10, Font.PLAIN));
        foot.setForeground(UiKit.FAINT);
        panel.add(foot, BorderLayout.SOUTH);

        Runnable go = () -> {
            confirm.run();
            dialog.dispose();
        };
        submit.addActionListener(event -> go.run());
        cancel.addActionListener(event -> dialog.dispose());
        dialog.getRootPane().setDefaultButton(submit);
        dialog.getRootPane().registerKeyboardAction(
                (ActionEvent event) -> dialog.dispose(),
                KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        return panel;
    }

    private static JComponent rule() {
        JPanel line = new JPanel();
        line.setOpaque(false);
        line.setPreferredSize(new Dimension(0, 1));
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        line.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UiKit.HAIR));
        return line;
    }
}
