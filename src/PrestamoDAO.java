import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;

// Acceso a prestamos, detalles_prestamo y al estado Disponible/Prestado de los ejemplares.
public class PrestamoDAO {
    private Connection conexion;

    public PrestamoDAO(Connection conexion) {
        this.conexion = conexion;
    }

    // Inserta la cabecera; SQLite asigna el ID y se recupera con RETURNING
    public int insertarPrestamo(LocalDate fecha, int idLector, int idAdmin) throws SQLException {
        String sql = "INSERT INTO prestamos (fecha_prestamo, id_lector, id_admin_registro) VALUES (?, ?, ?) RETURNING id_prestamo";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, fecha.toString());
            ps.setInt(2, idLector);
            ps.setInt(3, idAdmin);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("id_prestamo");
                }
            }
        }
        throw new SQLException("No se pudo registrar el préstamo");
    }

    // Pasa el ejemplar de Disponible a Prestado; false si no estaba disponible (0 filas)
    public boolean marcarPrestado(int idEjemplar) throws SQLException {
        String sql = "UPDATE ejemplares SET estado = 'Prestado' WHERE id_ejemplar = ? AND estado = 'Disponible'";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, idEjemplar);
            return ps.executeUpdate() == 1;
        }
    }

    public int insertarDetalle(int idPrestamo, int idEjemplar, LocalDate fechaLimite) throws SQLException {
        String sql = "INSERT INTO detalles_prestamo (id_prestamo, id_ejemplar, fecha_limite) VALUES (?, ?, ?) RETURNING id_detalle";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, idPrestamo);
            ps.setInt(2, idEjemplar);
            ps.setString(3, fechaLimite.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("id_detalle");
                }
            }
        }
        throw new SQLException("No se pudo registrar el detalle");
    }

    // false (0 filas) si el detalle no existe o ya estaba devuelto
    public boolean registrarDevolucion(int idDetalle, LocalDate fecha, int idAdmin, String observacion) throws SQLException {
        String sql = "UPDATE detalles_prestamo SET fecha_devolucion = ?, id_admin_devolucion = ?, observacion = ? WHERE id_detalle = ? AND fecha_devolucion IS NULL";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, fecha.toString());
            ps.setInt(2, idAdmin);
            ps.setString(3, observacion);
            ps.setInt(4, idDetalle);
            return ps.executeUpdate() == 1;
        }
    }

    // Pasa el ejemplar de Prestado a Disponible
    public boolean liberarEjemplar(int idEjemplar) throws SQLException {
        String sql = "UPDATE ejemplares SET estado = 'Disponible' WHERE id_ejemplar = ? AND estado = 'Prestado'";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, idEjemplar);
            return ps.executeUpdate() == 1;
        }
    }

    // Ejemplares que el lector todavía no devuelve
    public int contarPendientesPorLector(int idLector) throws SQLException {
        String sql = "SELECT COUNT(*) AS pendientes FROM v_historial_prestamos WHERE id_lector = ? AND fecha_devolucion IS NULL";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, idLector);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("pendientes") : 0;
            }
        }
    }

    // Las listas devuelven una fila por ejemplar prestado
    public Object[] buscarDetalle(int idDetalle) throws SQLException {
        String sql = "SELECT * FROM v_historial_prestamos WHERE id_detalle = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, idDetalle);
            ArrayList<Object[]> filas = leerFilas(ps);
            return filas.isEmpty() ? null : filas.get(0);
        }
    }

    public ArrayList<Object[]> listarHistorial() throws SQLException {
        String sql = "SELECT * FROM v_historial_prestamos ORDER BY fecha_prestamo DESC, id_prestamo DESC, id_detalle";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            return leerFilas(ps);
        }
    }

    public ArrayList<Object[]> listarPendientes() throws SQLException {
        String sql = "SELECT * FROM v_historial_prestamos WHERE fecha_devolucion IS NULL ORDER BY fecha_limite, id_detalle";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            return leerFilas(ps);
        }
    }

    public ArrayList<Object[]> listarVencidos(LocalDate hoy) throws SQLException {
        String sql = "SELECT * FROM v_historial_prestamos WHERE fecha_devolucion IS NULL AND fecha_limite < ? ORDER BY fecha_limite, id_detalle";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, hoy.toString());
            return leerFilas(ps);
        }
    }

    private ArrayList<Object[]> leerFilas(PreparedStatement ps) throws SQLException {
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
    }

    // Selector de usuarios activos de un rol ("LECTOR" o "ADMINISTRADOR"). Cada fila: {id, texto}
    public ArrayList<Object[]> listarUsuariosActivos(String rol) throws SQLException {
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
    }

    // Selector de ejemplares disponibles. Cada fila: {id, texto}
    public ArrayList<Object[]> listarEjemplaresDisponibles() throws SQLException {
        String sql = "SELECT e.id_ejemplar, e.codigo_inventario, l.titulo FROM ejemplares e JOIN libros l ON l.id_libro = e.id_libro "
                + "WHERE e.estado = 'Disponible' ORDER BY l.titulo, e.codigo_inventario";
        ArrayList<Object[]> lista = new ArrayList<>();
        try (PreparedStatement ps = conexion.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new Object[] {rs.getInt("id_ejemplar"), rs.getString("codigo_inventario") + " - " + rs.getString("titulo")});
            }
        }
        return lista;
    }

    //  Migración de prestamos.txt, detalles.txt y penalizaciones.txt 

    public ArrayList<String> importarHistorial(Path directorio) throws IOException, SQLException {
        if (conexion.getAutoCommit()) {
            throw new SQLException("La importación debe hacerse dentro de la transacción de la carga");
        }
        String sqlPrestamo = "INSERT INTO prestamos (id_prestamo, fecha_prestamo, id_lector, id_admin_registro) VALUES (?, ?, ?, ?)";
        String sqlDetalle = "INSERT INTO detalles_prestamo (id_detalle, id_prestamo, id_ejemplar, fecha_limite, fecha_devolucion, id_admin_devolucion, observacion) VALUES (?, ?, ?, ?, ?, ?, ?)";
        String sqlPenalizacion = "INSERT INTO penalizaciones (id_penalizacion, id_detalle, motivo, dias_retraso, monto, resuelta) VALUES (?, ?, ?, ?, ?, ?)";
        int prestamos = importarArchivo(directorio.resolve("prestamos.txt"), 4, sqlPrestamo);
        int detalles = importarArchivo(directorio.resolve("detalles.txt"), 7, sqlDetalle);
        int penalizaciones = importarArchivo(directorio.resolve("penalizaciones.txt"), 6, sqlPenalizacion);
        // Comparar el conteo de filas con los TXT
        comprobarConteo("prestamos.txt", "prestamos", prestamos);
        comprobarConteo("detalles.txt", "detalles_prestamo", detalles);
        comprobarConteo("penalizaciones.txt", "penalizaciones", penalizaciones);
        // Cada préstamo debe tener al menos un detalle
        String sqlSinDetalle = "SELECT p.id_prestamo FROM prestamos p WHERE NOT EXISTS (SELECT 1 FROM detalles_prestamo d WHERE d.id_prestamo = p.id_prestamo)";
        try (PreparedStatement ps = conexion.prepareStatement(sqlSinDetalle); ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                throw new IOException("prestamos.txt: el préstamo " + rs.getInt("id_prestamo") + " no tiene detalles.");
            }
        }
        try (PreparedStatement ps = conexion.prepareStatement("PRAGMA foreign_key_check"); ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                throw new IOException("Referencia inexistente en la tabla " + rs.getString(1) + ", fila " + rs.getString(2) + ".");
            }
        }
        // Se conserva el estado Prestado, pero se avisa para revisarlo
        String sqlReporte = "SELECT e.id_ejemplar, e.codigo_inventario FROM ejemplares e WHERE e.estado = 'Prestado' "
                + "AND NOT EXISTS (SELECT 1 FROM detalles_prestamo d WHERE d.id_ejemplar = e.id_ejemplar AND d.fecha_devolucion IS NULL)";
        ArrayList<String> reporte = new ArrayList<>();
        try (PreparedStatement ps = conexion.prepareStatement(sqlReporte); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                reporte.add("Ejemplar " + rs.getInt("id_ejemplar") + " (" + rs.getString("codigo_inventario")
                        + ") está Prestado y no tiene detalle pendiente.");
            }
        }
        return reporte;
    }

    // Lee un TXT con ArchivoTexto.leer (que indica archivo y línea si falla) e inserta cada registro.
    // Devuelve cuántos registros leyó.
    private int importarArchivo(Path archivo, int cantidad, String sql) throws IOException, SQLException {
        int[] leidos = {0};
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ArchivoTexto.leer(archivo, cantidad, campos -> {
                try {
                    asignarCampos(ps, campos);
                    ps.executeUpdate(); // un ID repetido o una referencia rota lanza SQLException
                    leidos[0]++;
                } catch (SQLException e) {
                    throw new IllegalArgumentException(e.getMessage(), e);
                }
            });
        }
        return leidos[0];
    }

    // Convierte los campos del TXT a los tipos de la base. Se distingue el archivo por su cantidad de campos.
    private void asignarCampos(PreparedStatement ps, String[] c) throws SQLException {
        ps.setInt(1, Integer.parseInt(c[0]));
        if (c.length == 4) { // prestamos.txt
            ps.setString(2, fecha(c[1]));
            ps.setInt(3, Integer.parseInt(c[2]));
            ps.setInt(4, Integer.parseInt(c[3]));
        } else if (c.length == 7) { // detalles.txt
            ps.setInt(2, Integer.parseInt(c[1]));
            ps.setInt(3, Integer.parseInt(c[2]));
            ps.setString(4, fecha(c[3]));
            if (c[4].isEmpty()) { // pendiente: sin fecha, administrador ni observación
                if (!c[5].isEmpty() || !c[6].isEmpty()) {
                    throw new IllegalArgumentException("Un detalle pendiente no puede tener administrador ni observación.");
                }
                ps.setNull(5, Types.VARCHAR);
                ps.setNull(6, Types.INTEGER);
            } else {
                ps.setString(5, fecha(c[4]));
                ps.setInt(6, Integer.parseInt(c[5]));
            }
            ps.setString(7, c[6]);
        } else { // penalizaciones.txt
            ps.setInt(2, Integer.parseInt(c[1]));
            ps.setString(3, c[2]);
            ps.setInt(4, Integer.parseInt(c[3]));
            BigDecimal monto = new BigDecimal(c[4]);
            if (monto.signum() < 0) {
                throw new IllegalArgumentException("El monto no puede ser negativo.");
            }
            ps.setString(5, monto.toPlainString()); // texto decimal exacto
            ps.setInt(6, ArchivoTexto.booleano(c[5]) ? 1 : 0);
        }
    }

    // Valida el formato AAAA-MM-DD
    private String fecha(String texto) {
        try {
            return LocalDate.parse(texto).toString();
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Fecha inválida: " + texto + ".", e);
        }
    }

    private void comprobarConteo(String archivo, String tabla, int leidos) throws IOException, SQLException {
        try (PreparedStatement ps = conexion.prepareStatement("SELECT COUNT(*) FROM " + tabla); ResultSet rs = ps.executeQuery()) {
            int guardados = rs.next() ? rs.getInt(1) : 0;
            if (guardados != leidos) {
                throw new IOException(archivo + ": se leyeron " + leidos + " registros y la tabla tiene " + guardados + ".");
            }
        }
    }
}
