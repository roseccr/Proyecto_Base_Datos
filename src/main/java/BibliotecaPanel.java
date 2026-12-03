import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class BibliotecaPanel extends JPanel {
    private static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/biblioteca";
    private static final String DEFAULT_USER = "postgres";

    private final DefaultTableModel modeloTabla;
    private final JTable tablaLibros;

    private final JTextField txtFiltroTitulo;
    private final JTextField txtIsbn;
    private final JTextField txtTitulo;
    private final JTextField txtAutor;
    private final JTextField txtAnio;
    private final JTextField txtIdCategoria;
    private final JTextField txtCantidad;

    private Integer idLibroSeleccionado = null;

    public BibliotecaPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // 1. Panel superior: búsqueda
        JPanel panelSuperior = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        txtFiltroTitulo = new JPanelCampo(20).campo;
        JButton btnBuscar = new JButton("Consultar libros");
        JButton btnVerTodos = new JButton("Ver todos");

        panelSuperior.add(new JLabel("Buscar título:"));
        panelSuperior.add(txtFiltroTitulo);
        panelSuperior.add(btnBuscar);
        panelSuperior.add(btnVerTodos);
        add(panelSuperior, BorderLayout.NORTH);

        // 2. Panel central: tabla de libros
        modeloTabla = new DefaultTableModel(
                new String[]{"ID", "ISBN", "Título", "Autor", "Año", "Cat. ID", "Disponibles", "Total"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tablaLibros = new JTable(modeloTabla);
        tablaLibros.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(tablaLibros), BorderLayout.CENTER);

        // 3. Panel inferior: formulario + botones CRUD
        JPanel panelInferior = new JPanel(new BorderLayout(8, 8));

        JPanel panelCampos = new JPanel(new GridLayout(2, 6, 8, 6));
        txtIsbn = new JTextField();
        txtTitulo = new JTextField();
        txtAutor = new JTextField();
        txtAnio = new JTextField();
        txtIdCategoria = new JTextField();
        txtCantidad = new JTextField();

        panelCampos.add(new JLabel("ISBN:"));
        panelCampos.add(new JLabel("Título:"));
        panelCampos.add(new JLabel("Autor:"));
        panelCampos.add(new JLabel("Año:"));
        panelCampos.add(new JLabel("ID Categoría:"));
        panelCampos.add(new JLabel("Cantidad total:"));

        panelCampos.add(txtIsbn);
        panelCampos.add(txtTitulo);
        panelCampos.add(txtAutor);
        panelCampos.add(txtAnio);
        panelCampos.add(txtIdCategoria);
        panelCampos.add(txtCantidad);

        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        JButton btnAgregar = new JButton("Agregar");
        JButton btnActualizar = new JButton("Actualizar");
        JButton btnEliminar = new JButton("Eliminar");
        JButton btnLimpiar = new JButton("Limpiar");

        panelBotones.add(btnAgregar);
        panelBotones.add(btnActualizar);
        panelBotones.add(btnEliminar);
        panelBotones.add(btnLimpiar);

        panelInferior.add(panelCampos, BorderLayout.CENTER);
        panelInferior.add(panelBotones, BorderLayout.SOUTH);
        add(panelInferior, BorderLayout.SOUTH);

        // Eventos
        btnBuscar.addActionListener(e -> cargarLibros(txtFiltroTitulo.getText().trim()));
        btnVerTodos.addActionListener(e -> {
            txtFiltroTitulo.setText("");
            cargarLibros("");
        });
        btnAgregar.addActionListener(e -> agregarLibro());
        btnActualizar.addActionListener(e -> actualizarLibro());
        btnEliminar.addActionListener(e -> eliminarLibro());
        btnLimpiar.addActionListener(e -> limpiarFormulario());

        tablaLibros.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                cargarFilaSeleccionada();
            }
        });

        cargarLibros("");
    }

    private static class JPanelCampo {
        final JTextField campo;
        JPanelCampo(int cols) {
            this.campo = new JTextField(cols);
        }
    }

    private Connection obtenerConexion() throws SQLException {
        String url = obtenerVariable("DB_URL", DEFAULT_URL);
        String usuario = obtenerVariable("DB_USER", DEFAULT_USER);
        String contrasena = obtenerVariable("DB_PASSWORD", "");
        return DriverManager.getConnection(url, usuario, contrasena);
    }

    private String obtenerVariable(String nombre, String porDefecto) {
        String valor = System.getenv(nombre);
        return (valor == null || valor.isBlank()) ? porDefecto : valor;
    }

    // LEER (Read)
    private void cargarLibros(String filtroTitulo) {
        modeloTabla.setRowCount(0);

        String sql = """
                SELECT id_libro, isbn, titulo, autor, anio_publicacion,
                       id_categoria, libros_disponibles, cantidad_libros
                FROM libros
                WHERE (? = '' OR titulo ILIKE ?)
                ORDER BY id_libro
                """;

        try (
                Connection conn = obtenerConexion();
                PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setString(1, filtroTitulo);
            ps.setString(2, "%" + filtroTitulo + "%");

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    modeloTabla.addRow(new Object[]{
                            rs.getInt("id_libro"),
                            rs.getString("isbn"),
                            rs.getString("titulo"),
                            rs.getString("autor"),
                            rs.getObject("anio_publicacion"),
                            rs.getInt("id_categoria"),
                            rs.getInt("libros_disponibles"),
                            rs.getInt("cantidad_libros")
                    });
                }
            }
        } catch (SQLException ex) {
            mostrarError("Error al consultar libros", ex);
        }
    }

    // CREAR (Create)
    private void agregarLibro() {
        String isbn = txtIsbn.getText().trim();
        String titulo = txtTitulo.getText().trim();
        String autor = txtAutor.getText().trim();

        if (isbn.isEmpty() || titulo.isEmpty() || autor.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Completa ISBN, Título y Autor.", "Validación", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int anio;
        int idCategoria;
        int cantidad;
        try {
            anio = Integer.parseInt(txtAnio.getText().trim());
            idCategoria = Integer.parseInt(txtIdCategoria.getText().trim());
            cantidad = Integer.parseInt(txtCantidad.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Año, ID Categoría y Cantidad deben ser números enteros.", "Validación", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String sql = """
                INSERT INTO libros (isbn, titulo, autor, anio_publicacion, id_categoria, cantidad_libros, libros_disponibles)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        try (
                Connection conn = obtenerConexion();
                PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setString(1, isbn);
            ps.setString(2, titulo);
            ps.setString(3, autor);
            ps.setInt(4, anio);
            ps.setInt(5, idCategoria);
            ps.setInt(6, cantidad);
            ps.setInt(7, cantidad);
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this, "Libro agregado correctamente.");
            limpiarFormulario();
            cargarLibros("");
        } catch (SQLException ex) {
            mostrarError("No se pudo agregar el libro", ex);
        }
    }

    // ACTUALIZAR (Update)
    private void actualizarLibro() {
        if (idLibroSeleccionado == null) {
            JOptionPane.showMessageDialog(this, "Selecciona un libro en la tabla primero.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String isbn = txtIsbn.getText().trim();
        String titulo = txtTitulo.getText().trim();
        String autor = txtAutor.getText().trim();

        int anio;
        int idCategoria;
        int nuevaCantidad;
        try {
            anio = Integer.parseInt(txtAnio.getText().trim());
            idCategoria = Integer.parseInt(txtIdCategoria.getText().trim());
            nuevaCantidad = Integer.parseInt(txtCantidad.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Año, ID Categoría y Cantidad deben ser números enteros.", "Validación", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String sql = """
                UPDATE libros
                SET isbn = ?,
                    titulo = ?,
                    autor = ?,
                    anio_publicacion = ?,
                    id_categoria = ?,
                    cantidad_libros = ?,
                    libros_disponibles = GREATEST(0, LEAST(?, libros_disponibles + (? - cantidad_libros)))
                WHERE id_libro = ?
                """;

        try (
                Connection conn = obtenerConexion();
                PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setString(1, isbn);
            ps.setString(2, titulo);
            ps.setString(3, autor);
            ps.setInt(4, anio);
            ps.setInt(5, idCategoria);
            ps.setInt(6, nuevaCantidad);
            ps.setInt(7, nuevaCantidad);
            ps.setInt(8, nuevaCantidad);
            ps.setInt(9, idLibroSeleccionado);

            int filas = ps.executeUpdate();
            if (filas > 0) {
                JOptionPane.showMessageDialog(this, "Libro actualizado correctamente.");
                limpiarFormulario();
                cargarLibros("");
            }
        } catch (SQLException ex) {
            mostrarError("No se pudo actualizar el libro", ex);
        }
    }

    // ELIMINAR (Delete)
    private void eliminarLibro() {
        if (idLibroSeleccionado == null) {
            JOptionPane.showMessageDialog(this, "Selecciona un libro en la tabla para eliminar.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int confirmacion = JOptionPane.showConfirmDialog(
                this,
                "¿Seguro que deseas eliminar el libro seleccionado?",
                "Confirmar eliminación",
                JOptionPane.YES_NO_OPTION
        );

        if (confirmacion != JOptionPane.YES_OPTION) {
            return;
        }

        String sql = "DELETE FROM libros WHERE id_libro = ?";

        try (
                Connection conn = obtenerConexion();
                PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setInt(1, idLibroSeleccionado);
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this, "Libro eliminado correctamente.");
            limpiarFormulario();
            cargarLibros("");
        } catch (SQLException ex) {
            mostrarError("No se pudo eliminar el libro (puede tener préstamos asociados)", ex);
        }
    }

    private void cargarFilaSeleccionada() {
        int fila = tablaLibros.getSelectedRow();
        if (fila < 0) {
            return;
        }
        idLibroSeleccionado = (Integer) modeloTabla.getValueAt(fila, 0);
        txtIsbn.setText(String.valueOf(modeloTabla.getValueAt(fila, 1)));
        txtTitulo.setText(String.valueOf(modeloTabla.getValueAt(fila, 2)));
        txtAutor.setText(String.valueOf(modeloTabla.getValueAt(fila, 3)));
        Object anioObj = modeloTabla.getValueAt(fila, 4);
        txtAnio.setText(anioObj != null ? anioObj.toString() : "");
        txtIdCategoria.setText(String.valueOf(modeloTabla.getValueAt(fila, 5)));
        txtCantidad.setText(String.valueOf(modeloTabla.getValueAt(fila, 7)));
    }

    private void limpiarFormulario() {
        idLibroSeleccionado = null;
        txtIsbn.setText("");
        txtTitulo.setText("");
        txtAutor.setText("");
        txtAnio.setText("");
        txtIdCategoria.setText("");
        txtCantidad.setText("");
        tablaLibros.clearSelection();
    }

    private void mostrarError(String titulo, SQLException ex) {
        JOptionPane.showMessageDialog(
                this,
                titulo + ":\n" + ex.getMessage(),
                "Error SQL",
                JOptionPane.ERROR_MESSAGE
        );
    }
}