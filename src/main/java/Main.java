import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Sistema de Gestión de Biblioteca");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(950, 620);
            frame.setLocationRelativeTo(null);

            ProcesosBibliotecaService service = new ProcesosBibliotecaService();

            JTabbedPane tabs = new JTabbedPane();
            tabs.addTab("Catálogo de Libros", new BibliotecaPanel());
            tabs.addTab("Préstamos y Devoluciones", crearPanelPrestamosYDevoluciones(service));
            tabs.addTab("Multas", crearPanelMultas(service));

            frame.setContentPane(tabs);
            frame.setVisible(true);
        });
    }

    private static JPanel crearPanelPrestamosYDevoluciones(ProcesosBibliotecaService service) {
        JPanel root = new JPanel(new GridLayout(2, 1, 10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        // --- Bloque superior: Registrar Préstamo ---
        JPanel panelPrestamo = new JPanel(new GridLayout(4, 2, 8, 8));
        panelPrestamo.setBorder(BorderFactory.createTitledBorder("Registrar Préstamo"));

        JTextField txtIdUsuario = new JTextField();
        JTextField txtDiasPrestamo = new JTextField("7");
        JTextField txtIdsLibros = new JTextField("1"); // Ej: 1, 2
        JButton btnRegistrarPrestamo = new JButton("Registrar Préstamo");

        panelPrestamo.add(new JLabel("ID Usuario:"));
        panelPrestamo.add(txtIdUsuario);
        panelPrestamo.add(new JLabel("Días de préstamo (fecha límite):"));
        panelPrestamo.add(txtDiasPrestamo);
        panelPrestamo.add(new JLabel("IDs de Libros (separados por coma):"));
        panelPrestamo.add(txtIdsLibros);
        panelPrestamo.add(new JLabel(""));
        panelPrestamo.add(btnRegistrarPrestamo);

        btnRegistrarPrestamo.addActionListener(e -> {
            try {
                int idUsuario = Integer.parseInt(txtIdUsuario.getText().trim());
                int dias = Integer.parseInt(txtDiasPrestamo.getText().trim());
                LocalDate fechaLimite = LocalDate.now().plusDays(dias);

                List<Integer> idsLibros = Arrays.stream(txtIdsLibros.getText().split(","))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .map(Integer::parseInt)
                        .collect(Collectors.toList());

                if (idsLibros.isEmpty()) {
                    JOptionPane.showMessageDialog(root, "Ingresa al menos un ID de libro.");
                    return;
                }

                int idPrestamo = service.registrarPrestamo(idUsuario, fechaLimite, idsLibros);
                JOptionPane.showMessageDialog(root, "Préstamo registrado con ID: " + idPrestamo);
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(root, "Revisa que los IDs y días sean números válidos.");
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(root, "Error SQL: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        // --- Bloque inferior: Registrar Devolución ---
        JPanel panelDevolucion = new JPanel(new GridLayout(3, 2, 8, 8));
        panelDevolucion.setBorder(BorderFactory.createTitledBorder("Registrar Devolución"));

        JTextField txtIdDetalle = new JTextField();
        JComboBox<String> cmbEstadoDev = new JComboBox<>(new String[]{"BUENO", "PERDIDO"});
        JButton btnRegistrarDevolucion = new JButton("Registrar Devolución");

        panelDevolucion.add(new JLabel("ID Detalle Préstamo:"));
        panelDevolucion.add(txtIdDetalle);
        panelDevolucion.add(new JLabel("Estado de devolución:"));
        panelDevolucion.add(cmbEstadoDev);
        panelDevolucion.add(new JLabel(""));
        panelDevolucion.add(btnRegistrarDevolucion);

        btnRegistrarDevolucion.addActionListener(e -> {
            try {
                int idDetalle = Integer.parseInt(txtIdDetalle.getText().trim());
                String estado = (String) cmbEstadoDev.getSelectedItem();
                service.registrarDevolucion(idDetalle, estado);
                JOptionPane.showMessageDialog(root, "Devolución registrada correctamente.");
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(root, "El ID de detalle debe ser un número.");
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(root, "Error SQL: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        root.add(panelPrestamo);
        root.add(panelDevolucion);
        return root;
    }

    private static JPanel crearPanelMultas(ProcesosBibliotecaService service) {
        JPanel panel = new JPanel(new GridLayout(4, 2, 8, 8));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(15, 15, 15, 15),
                BorderFactory.createTitledBorder("Generar Multa")
        ));

        JTextField txtIdPrestamo = new JTextField();
        JTextField txtMonto = new JTextField("50.00");
        JComboBox<String> cmbMotivo = new JComboBox<>(new String[]{"RETRASO", "LIBRO_DANADO", "LIBRO_PERDIDO"});
        JButton btnGenerarMulta = new JButton("Generar Multa");

        panel.add(new JLabel("ID Préstamo:"));
        panel.add(txtIdPrestamo);
        panel.add(new JLabel("Monto:"));
        panel.add(txtMonto);
        panel.add(new JLabel("Motivo:"));
        panel.add(cmbMotivo);
        panel.add(new JLabel(""));
        panel.add(btnGenerarMulta);

        btnGenerarMulta.addActionListener(e -> {
            try {
                int idPrestamo = Integer.parseInt(txtIdPrestamo.getText().trim());
                BigDecimal monto = new BigDecimal(txtMonto.getText().trim());
                String motivo = (String) cmbMotivo.getSelectedItem();

                service.generarMulta(idPrestamo, monto, motivo);
                JOptionPane.showMessageDialog(panel, "Multa registrada y usuario suspendido si aplicaba.");
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(panel, "Revisa que el ID de préstamo y el monto sean válidos.");
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(panel, "Error SQL: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        return panel;
    }
}
