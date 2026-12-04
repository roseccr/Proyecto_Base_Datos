import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class PanelInformes extends JPanel {

    private final JComboBox<String> cmbTipoInforme;
    private final JButton btnGenerar;
    private final JTable tablaInforme;
    private final DefaultTableModel modeloTabla;

    // Ajusta estos datos de conexión
    private static final String URL = "jdbc:postgresql://localhost:5432/Biblioteca";
    private static final String USER = "postgres";
    private static final String PASSWORD = "rossethebest";

    public PanelInformes() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // selector de informe + botón generar
        JPanel panelSuperior = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        panelSuperior.add(new JLabel("Seleccionar informe:"));

        cmbTipoInforme = new JComboBox<>(new String[]{
                "Catálogo de Libros y Disponibilidad",
                "Préstamos y Devoluciones",
                "Multas Registradas"
        });
        panelSuperior.add(cmbTipoInforme);

        btnGenerar = new JButton("Generar informe");
        panelSuperior.add(btnGenerar);

        add(panelSuperior, BorderLayout.NORTH);

        // Tabla para mostrar los resultados
        modeloTabla = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Evita editar celdas directo en el reporte
            }
        };
        tablaInforme = new JTable(modeloTabla);
        tablaInforme.setFillsViewportHeight(true);

        add(new JScrollPane(tablaInforme), BorderLayout.CENTER);

        btnGenerar.addActionListener(e -> generarInformeSeleccionado());

        generarInformeSeleccionado();
    }

    private void generarInformeSeleccionado() {
        int indice = cmbTipoInforme.getSelectedIndex();

        switch (indice) {
            case 0 -> cargarConsulta(
                    new String[]{"ID", "ISBN", "Título", "Autor", "Categoría", "Total", "Disponibles", "Prestados"},
                    """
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
                    """
            );
            case 1 -> cargarConsulta(
                    new String[]{"ID Préstamo", "Usuario", "Tipo", "Libro", "Fecha Préstamo", "Fecha Límite", "Estado", "Devolución", "Estado Dev."},
                    """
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
                    """
            );
            case 2 -> cargarConsulta(
                    new String[]{"ID Multa", "ID Préstamo", "Usuario", "Monto", "Motivo", "Estado Pago"},
                    """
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
                    """
            );
        }
    }

    private void cargarConsulta(String[] columnas, String sql) {
        modeloTabla.setRowCount(0);
        modeloTabla.setColumnIdentifiers(columnas);

        try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            int numColumnas = columnas.length;
            while (rs.next()) {
                Object[] fila = new Object[numColumnas];
                for (int i = 0; i < numColumnas; i++) {
                    fila[i] = rs.getObject(i + 1);
                }
                modeloTabla.addRow(fila);
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Error al generar el informe: " + ex.getMessage(),
                    "Error de base de datos",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }
}