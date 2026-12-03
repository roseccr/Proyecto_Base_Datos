import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.List;

public class ProcesosBibliotecaService {

    private Connection getConnection() throws SQLException {
        String url = System.getenv("DB_URL");
        String user = System.getenv("DB_USER");
        String password = System.getenv("DB_PASSWORD");
        return DriverManager.getConnection(url, user, password);
    }

    // PROCESO 1: Registro de préstamo de libros con validación de usuario y descuento de inventario
    public int registrarPrestamo(int idUsuario, LocalDate fechaLimite, List<Integer> idsLibros) throws SQLException {
        String sqlCheckUsuario = "SELECT estado FROM usuarios WHERE id_usuario = ?";
        String sqlInsertPrestamo = "INSERT INTO prestamos (id_usuario, fecha_prestamo, fecha_limite, estado) VALUES (?, CURRENT_DATE, ?, 'ACTIVO') RETURNING id_prestamo";
        String sqlUpdateStock = "UPDATE libros SET libros_disponibles = libros_disponibles - 1 WHERE id_libro = ? AND libros_disponibles > 0";
        String sqlInsertDetalle = "INSERT INTO detalle_prestamo (id_prestamo, id_libro) VALUES (?, ?)";

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                // 1. Validar que el usuario exista y esté ACTIVO
                try (PreparedStatement psUser = conn.prepareStatement(sqlCheckUsuario)) {
                    psUser.setInt(1, idUsuario);
                    try (ResultSet rs = psUser.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("El usuario con ID " + idUsuario + " no existe.");
                        }
                        if (!"ACTIVO".equals(rs.getString("estado"))) {
                            throw new SQLException("El usuario está SUSPENDIDO y no puede solicitar préstamos.");
                        }
                    }
                }

                // 2. Insertar cabecera del préstamo
                int idPrestamoGenerado;
                try (PreparedStatement psPrestamo = conn.prepareStatement(sqlInsertPrestamo)) {
                    psPrestamo.setInt(1, idUsuario);
                    psPrestamo.setDate(2, Date.valueOf(fechaLimite));
                    try (ResultSet rs = psPrestamo.executeQuery()) {
                        rs.next();
                        idPrestamoGenerado = rs.getInt(1);
                    }
                }

                // 3. Descontar disponibilidad e insertar detalles por cada libro
                try (PreparedStatement psStock = conn.prepareStatement(sqlUpdateStock);
                     PreparedStatement psDetalle = conn.prepareStatement(sqlInsertDetalle)) {
                    for (int idLibro : idsLibros) {
                        psStock.setInt(1, idLibro);
                        int filasAfectadas = psStock.executeUpdate();
                        if (filasAfectadas == 0) {
                            throw new SQLException("No hay ejemplares disponibles para el libro ID " + idLibro);
                        }

                        psDetalle.setInt(1, idPrestamoGenerado);
                        psDetalle.setInt(2, idLibro);
                        psDetalle.executeUpdate();
                    }
                }

                conn.commit();
                return idPrestamoGenerado;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // PROCESO 2: Devolución de libro, reintegro de stock y cierre automático del préstamo
    public void registrarDevolucion(int idDetalle, String estadoDevolucion) throws SQLException {
        String sqlInfoDetalle = "SELECT id_prestamo, id_libro, fecha_devolucion_real FROM detalle_prestamo WHERE id_detalle = ?";
        String sqlUpdateDetalle = "UPDATE detalle_prestamo SET fecha_devolucion_real = CURRENT_DATE, estado_devolucion = ? WHERE id_detalle = ?";
        String sqlRestaurarStock = "UPDATE libros SET libros_disponibles = libros_disponibles + 1 WHERE id_libro = ?";
        String sqlPendientes = "SELECT COUNT(*) FROM detalle_prestamo WHERE id_prestamo = ? AND fecha_devolucion_real IS NULL";
        String sqlCerrarPrestamo = "UPDATE prestamos SET estado = 'DEVUELTO' WHERE id_prestamo = ?";

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                int idPrestamo;
                int idLibro;

                try (PreparedStatement psInfo = conn.prepareStatement(sqlInfoDetalle)) {
                    psInfo.setInt(1, idDetalle);
                    try (ResultSet rs = psInfo.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("El detalle de préstamo no existe.");
                        }
                        if (rs.getDate("fecha_devolucion_real") != null) {
                            throw new SQLException("Este libro ya fue devuelto anteriormente.");
                        }
                        idPrestamo = rs.getInt("id_prestamo");
                        idLibro = rs.getInt("id_libro");
                    }
                }

                // 1. Marcar fecha y estado de devolución
                try (PreparedStatement psUpd = conn.prepareStatement(sqlUpdateDetalle)) {
                    psUpd.setString(1, estadoDevolucion);
                    psUpd.setInt(2, idDetalle);
                    psUpd.executeUpdate();
                }

                // 2. Si el libro regresó en buen estado, reintegrarlo al inventario disponible
                if ("BUENO".equalsIgnoreCase(estadoDevolucion)) {
                    try (PreparedStatement psStock = conn.prepareStatement(sqlRestaurarStock)) {
                        psStock.setInt(1, idLibro);
                        psStock.executeUpdate();
                    }
                }

                // 3. Verificar si todos los libros del préstamo ya fueron devueltos
                try (PreparedStatement psCount = conn.prepareStatement(sqlPendientes)) {
                    psCount.setInt(1, idPrestamo);
                    try (ResultSet rs = psCount.executeQuery()) {
                        rs.next();
                        if (rs.getInt(1) == 0) {
                            try (PreparedStatement psCerrar = conn.prepareStatement(sqlCerrarPrestamo)) {
                                psCerrar.setInt(1, idPrestamo);
                                psCerrar.executeUpdate();
                            }
                        }
                    }
                }

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // PROCESO 3: Generación de multa y suspensión preventiva del usuario
    public void generarMulta(int idPrestamo, BigDecimal monto, String motivo) throws SQLException {
        String sqlInsertMulta = "INSERT INTO multas (id_prestamo, monto, motivo, estado_pago) VALUES (?, ?, ?, 'PENDIENTE')";
        String sqlSuspenderUsuario = "UPDATE usuarios SET estado = 'SUSPENDIDO' WHERE id_usuario = (SELECT id_usuario FROM prestamos WHERE id_prestamo = ?)";

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement psMulta = conn.prepareStatement(sqlInsertMulta)) {
                    psMulta.setInt(1, idPrestamo);
                    psMulta.setBigDecimal(2, monto);
                    psMulta.setString(3, motivo);
                    psMulta.executeUpdate();
                }

                try (PreparedStatement psUser = conn.prepareStatement(sqlSuspenderUsuario)) {
                    psUser.setInt(1, idPrestamo);
                    psUser.executeUpdate();
                }

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }
}