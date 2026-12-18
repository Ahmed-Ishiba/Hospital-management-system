/*
 * PaymentDialog.java - the modal form a cashier fills in to record one payment.
 * It shows the outstanding balance (pre-filled into the amount field), asks for amount,
 * method and reference, and calls PaymentService.pay(). On refusal it stays open and shows
 * the service message; on success it closes and exposes the recorded Payment.
 */
package careflow.ui.dialogs;

import careflow.core.validation.OperationResult;
import careflow.core.validation.ResultCode;
import careflow.domain.billing.Payment;
import careflow.service.PaymentService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;

public final class PaymentDialog extends JDialog {

    private final PaymentService payments;
    private final String invoiceId;

    private final JTextField amountField = new JTextField(12);
    private final JComboBox<Payment.Method> methodBox = new JComboBox<>(Payment.Method.values());
    private final JTextField referenceField = new JTextField(16);
    private final JLabel messageLabel = new JLabel(" ");

    private Payment recorded;

    public PaymentDialog(Window owner, PaymentService payments, String invoiceId, BigDecimal balance) {
        super(owner, "Record payment - " + invoiceId, ModalityType.APPLICATION_MODAL);
        this.payments = payments;
        this.invoiceId = invoiceId;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setBorder(new EmptyBorder(16, 16, 12, 16));

        JLabel balanceLabel = new JLabel("Outstanding balance: " + balance.toPlainString());
        balanceLabel.setFont(balanceLabel.getFont().deriveFont(Font.BOLD, 14f));
        content.add(balanceLabel, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
        form.add(new JLabel("Amount"));
        amountField.setText(balance.toPlainString());
        form.add(amountField);

        form.add(new JLabel("Method"));
        form.add(methodBox);

        form.add(new JLabel("Reference"));
        referenceField.setToolTipText("Required for card and insurance, optional for cash");
        form.add(referenceField);
        content.add(form, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout(0, 8));
        messageLabel.setForeground(new Color(0xB0, 0x1C, 0x1C));
        south.add(messageLabel, BorderLayout.NORTH);

        JButton payButton = new JButton("Record payment");
        JButton cancelButton = new JButton("Cancel");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(cancelButton);
        buttons.add(payButton);
        south.add(buttons, BorderLayout.SOUTH);
        content.add(south, BorderLayout.SOUTH);

        payButton.addActionListener(event -> submit());
        cancelButton.addActionListener(event -> dispose());
        getRootPane().setDefaultButton(payButton);
        getRootPane().registerKeyboardAction(
                event -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        setContentPane(content);
        pack();
        setLocationRelativeTo(owner);
        SwingUtilities.invokeLater(amountField::requestFocusInWindow);
    }

    public Payment recorded() {
        return recorded;
    }

    public boolean wasRecorded() {
        return recorded != null;
    }

    private void submit() {
        BigDecimal amount;
        try {
            amount = new BigDecimal(amountField.getText().trim());
        } catch (NumberFormatException invalid) {
            messageLabel.setText("Enter an amount like 150.00");
            amountField.requestFocusInWindow();
            return;
        }
        Payment.Method method = (Payment.Method) methodBox.getSelectedItem();
        OperationResult<Payment> result = payments.pay(invoiceId, amount, method, referenceField.getText());
        if (!result.ok()) {
            messageLabel.setText(result.message());
            if (result.code() == ResultCode.OVERPAYMENT || result.code() == ResultCode.INVALID_AMOUNT) {
                amountField.selectAll();
                amountField.requestFocusInWindow();
            } else if (result.code() == ResultCode.DUPLICATE_REFERENCE) {
                referenceField.selectAll();
                referenceField.requestFocusInWindow();
            }
            return;
        }
        recorded = result.value();
        dispose();
    }
}