import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class Main {

    // Cambia estos datos por los de tu base de datos en PostgreSQL
    private static final String DB_URL = "jdbc:postgresql://localhost:5432/Biblioteca";
    private static final String DB_USER = "postgres";
    private static final String DB_PASSWORD = "rossethebest";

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
            tabs.addTab("Informes", crearPanelInformes());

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

    private static JPanel crearPanelInformes() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JPanel barraSuperior = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        barraSuperior.add(new JLabel("Tipo de informe:"));

        JComboBox<String> cmbInformes = new JComboBox<>(new String[]{
                "Catálogo de Libros y Disponibilidad",
                "Préstamos y Devoluciones",
                "Multas Registradas"
        });
        JButton btnGenerar = new JButton("Generar Informe");

        barraSuperior.add(cmbInformes);
        barraSuperior.add(btnGenerar);
        panel.add(barraSuperior, BorderLayout.NORTH);

        DefaultTableModel modelo = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tabla = new JTable(modelo);
        tabla.setFillsViewportHeight(true);
        panel.add(new JScrollPane(tabla), BorderLayout.CENTER);

        Runnable cargarInforme = () -> {
            int seleccion = cmbInformes.getSelectedIndex();
            String[] columnas;
            String sql;

            if (seleccion == 0) {
                columnas = new String[]{"ID", "ISBN", "Título", "Autor", "Categoría", "Total", "Disponibles", "Prestados"};
                sql = """
                        SELECT
                            l.id_libro,
                            l.isbn,
                            l.titulo,
                            l.autor,
                            c.nombre AS categoria,
                            l.cantidad_libros AS total,
                            l.libros_disponibles AS disponibles,
                            (l.cantidad_libros - l.libros_disponibles) AS prestados
                        FROM libros l
                        JOIN categorias c ON l.id_categoria = c.id_categoria
                        ORDER BY l.id_libro
                        """;
            } else if (seleccion == 1) {
                columnas = new String[]{"ID Préstamo", "Usuario", "Tipo", "Libro", "Fecha Préstamo", "Fecha Límite", "Estado", "Devolución", "Estado Dev."};
                sql = """
                        SELECT
                            p.id_prestamo,
                            u.nombre AS usuario,
                            u.tipo_usuario,
                            l.titulo AS libro,
                            p.fecha_prestamo,
                            p.fecha_limite,
                            p.estado AS estado_prestamo,
                            dp.fecha_devolucion_real,
                            dp.estado_devolucion
                        FROM prestamos p
                        JOIN usuarios u ON p.id_usuario = u.id_usuario
                        JOIN detalle_prestamo dp ON p.id_prestamo = dp.id_prestamo
                        JOIN libros l ON dp.id_libro = l.id_libro
                        ORDER BY p.id_prestamo DESC, dp.id_detalle
                        """;
            } else {
                columnas = new String[]{"ID Multa", "ID Préstamo", "Usuario", "Monto", "Motivo", "Estado Pago"};
                sql = """
                        SELECT
                            m.id_multa,
                            m.id_prestamo,
                            u.nombre AS usuario,
                            m.monto,
                            m.motivo,
                            m.estado_pago
                        FROM multas m
                        JOIN prestamos p ON m.id_prestamo = p.id_prestamo
                        JOIN usuarios u ON p.id_usuario = u.id_usuario
                        ORDER BY m.id_multa
                        """;
            }

            modelo.setRowCount(0);
            modelo.setColumnIdentifiers(columnas);

            try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
                 PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    Object[] fila = new Object[columnas.length];
                    for (int i = 0; i < columnas.length; i++) {
                        fila[i] = rs.getObject(i + 1);
                    }
                    modelo.addRow(fila);
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(
                        panel,
                        "Error al cargar el informe: " + ex.getMessage(),
                        "Error SQL",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        };

        btnGenerar.addActionListener(e -> cargarInforme.run());
        cargarInforme.run();

        return panel;
    }
}