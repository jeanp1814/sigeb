import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;

// Acceso a prestamos, detalles_prestamo y al estado Disponible/Prestado de los ejemplares.
public class PrestamoDAO {
    private Connection conexion;
    private static final String HISTORIAL = """
            SELECT p.id_prestamo, p.fecha_prestamo, p.id_lector, CONCAT(u.nombres, ' ', u.apellidos) AS lector,
                   d.id_detalle, d.id_ejemplar, e.codigo_inventario, l.titulo, d.fecha_limite,
                   d.fecha_devolucion, n.monto AS monto_penalizacion, n.resuelta AS penalizacion_resuelta
            FROM prestamos p JOIN usuarios u ON u.id_usuario = p.id_lector
            JOIN detalles_prestamo d ON d.id_prestamo = p.id_prestamo
            JOIN ejemplares e ON e.id_ejemplar = d.id_ejemplar
            JOIN libros l ON l.id_libro = e.id_libro
            LEFT JOIN penalizaciones n ON n.id_detalle = d.id_detalle
            """;

    public PrestamoDAO(Connection conexion) {
        this.conexion = conexion;
    }

    // Inserta la cabecera y recupera el ID AUTO_INCREMENT.
    public int insertarPrestamo(LocalDate fecha, int idLector, int idAdmin) {
        try {
            String sql = "INSERT INTO prestamos (fecha_prestamo, id_lector, id_admin_registro) VALUES (?, ?, ?)";
            try (PreparedStatement ps = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, fecha.toString());
                ps.setInt(2, idLector);
                ps.setInt(3, idAdmin);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        return rs.getInt(1);
                    }
                }
            }
            throw new ConexionBD.ErrorBD("No se pudo registrar el préstamo");
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
    }

    // Pasa el ejemplar de Disponible a Prestado; false si no estaba disponible (0 filas)
    public boolean marcarPrestado(int idEjemplar) {
        try {
            String sql = "UPDATE ejemplares SET estado = 'Prestado' WHERE id_ejemplar = ? AND estado = 'Disponible'";
            try (PreparedStatement ps = conexion.prepareStatement(sql)) {
                ps.setInt(1, idEjemplar);
                return ps.executeUpdate() == 1;
            }
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
    }

    public int insertarDetalle(int idPrestamo, int idEjemplar, LocalDate fechaLimite) {
        try {
            String sql = "INSERT INTO detalles_prestamo (id_prestamo, id_ejemplar, fecha_limite, observacion) VALUES (?, ?, ?, '')";
            try (PreparedStatement ps = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, idPrestamo);
                ps.setInt(2, idEjemplar);
                ps.setString(3, fechaLimite.toString());
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        return rs.getInt(1);
                    }
                }
            }
            throw new ConexionBD.ErrorBD("No se pudo registrar el detalle");
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
    }

    // false (0 filas) si el detalle no existe o ya estaba devuelto
    public boolean registrarDevolucion(int idDetalle, LocalDate fecha, int idAdmin, String observacion) {
        try {
            String sql = "UPDATE detalles_prestamo SET fecha_devolucion = ?, id_admin_devolucion = ?, observacion = ? WHERE id_detalle = ? AND fecha_devolucion IS NULL";
            try (PreparedStatement ps = conexion.prepareStatement(sql)) {
                ps.setString(1, fecha.toString());
                ps.setInt(2, idAdmin);
                ps.setString(3, observacion);
                ps.setInt(4, idDetalle);
                return ps.executeUpdate() == 1;
            }
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
    }

    // Pasa el ejemplar de Prestado a Disponible
    public boolean liberarEjemplar(int idEjemplar) {
        try {
            String sql = "UPDATE ejemplares SET estado = 'Disponible' WHERE id_ejemplar = ? AND estado = 'Prestado'";
            try (PreparedStatement ps = conexion.prepareStatement(sql)) {
                ps.setInt(1, idEjemplar);
                return ps.executeUpdate() == 1;
            }
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
    }

    // Ejemplares que el lector todavía no devuelve
    public int contarPendientesPorLector(int idLector) {
        try {
            String sql = "SELECT COUNT(*) AS pendientes FROM prestamos p JOIN detalles_prestamo d ON d.id_prestamo = p.id_prestamo WHERE p.id_lector = ? AND d.fecha_devolucion IS NULL";
            try (PreparedStatement ps = conexion.prepareStatement(sql)) {
                ps.setInt(1, idLector);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getInt("pendientes") : 0;
                }
            }
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
    }

    // Las listas devuelven una fila por ejemplar prestado
    public Object[] buscarDetalle(int idDetalle) {
        try {
            String sql = HISTORIAL + "WHERE d.id_detalle = ?";
            try (PreparedStatement ps = conexion.prepareStatement(sql)) {
                ps.setInt(1, idDetalle);
                ArrayList<Object[]> filas = leerFilas(ps);
                return filas.isEmpty() ? null : filas.get(0);
            }
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
    }

    public ArrayList<Object[]> listarHistorial() {
        try {
            String sql = HISTORIAL + "ORDER BY p.fecha_prestamo DESC, p.id_prestamo DESC, d.id_detalle";
            try (PreparedStatement ps = conexion.prepareStatement(sql)) {
                return leerFilas(ps);
            }
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
    }

    public ArrayList<Object[]> listarPendientes() {
        try {
            String sql = HISTORIAL + "WHERE d.fecha_devolucion IS NULL ORDER BY d.fecha_limite, d.id_detalle";
            try (PreparedStatement ps = conexion.prepareStatement(sql)) {
                return leerFilas(ps);
            }
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
    }

    public ArrayList<Object[]> listarVencidos(LocalDate hoy) {
        try {
            String sql = HISTORIAL + "WHERE d.fecha_devolucion IS NULL AND d.fecha_limite < ? ORDER BY d.fecha_limite, d.id_detalle";
            try (PreparedStatement ps = conexion.prepareStatement(sql)) {
                ps.setString(1, hoy.toString());
                return leerFilas(ps);
            }
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
    }

    private ArrayList<Object[]> leerFilas(PreparedStatement ps) {
        try {
            ArrayList<Object[]> lista = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new Object[] {rs.getInt("id_prestamo"), rs.getString("fecha_prestamo"), rs.getInt("id_lector"),
                            rs.getString("lector"), rs.getInt("id_detalle"), rs.getInt("id_ejemplar"),
                            rs.getString("codigo_inventario"), rs.getString("titulo"), rs.getString("fecha_limite"),
                            rs.getString("fecha_devolucion"), rs.getString("monto_penalizacion"),
                            rs.getString("penalizacion_resuelta")});
                }
            }
            return lista;
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
    }

    // Selector de usuarios activos de un rol ("LECTOR" o "ADMINISTRADOR"). Cada fila: {id, texto}
    public ArrayList<Object[]> listarUsuariosActivos(String rol) {
        try {
            String sql = "SELECT id_usuario, nombres, apellidos FROM usuarios WHERE rol = ? AND activo = 1 ORDER BY apellidos, nombres";
            ArrayList<Object[]> lista = new ArrayList<>();
            try (PreparedStatement ps = conexion.prepareStatement(sql)) {
                ps.setString(1, rol);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        lista.add(new Object[] {rs.getInt("id_usuario"),
                                rs.getInt("id_usuario") + " - " + rs.getString("nombres") + " " + rs.getString("apellidos")});
                    }
                }
            }
            return lista;
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
    }

    // Selector de ejemplares disponibles. Cada fila: {id, texto}
    public ArrayList<Object[]> listarEjemplaresDisponibles() {
        try {
            String sql = "SELECT e.id_ejemplar, e.codigo_inventario, l.titulo FROM ejemplares e JOIN libros l ON l.id_libro = e.id_libro "
                    + "WHERE e.estado = 'Disponible' ORDER BY l.titulo, e.codigo_inventario";
            ArrayList<Object[]> lista = new ArrayList<>();
            try (PreparedStatement ps = conexion.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new Object[] {rs.getInt("id_ejemplar"), rs.getString("codigo_inventario") + " - " + rs.getString("titulo")});
                }
            }
            return lista;
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
    }

}
