import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;

// Acceso a la tabla penalizaciones. No abre ni cierra transacciones: lo hace PrestamoServicio.
public class PenalizacionDAO {
    private Connection conexion;

    public PenalizacionDAO(Connection conexion) {
        this.conexion = conexion;
    }

    // Registra una penalización. El monto se guarda como texto decimal exacto.
    public int insertar(int idDetalle, String motivo, int dias, BigDecimal monto) throws SQLException {
        String sql = "INSERT INTO penalizaciones (id_detalle, motivo, dias_retraso, monto) VALUES (?, ?, ?, ?) RETURNING id_penalizacion";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, idDetalle);
            ps.setString(2, motivo);
            ps.setInt(3, dias);
            ps.setString(4, monto.toPlainString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("id_penalizacion");
                }
            }
        }
        throw new SQLException("No se pudo registrar la penalización");
    }

    // Todas las penalizaciones. Cada fila: {id, id préstamo, lector, código del ejemplar, días, monto, resuelta}
    public ArrayList<Object[]> listarTodas() throws SQLException {
        return listar("", 0);
    }

    public ArrayList<Object[]> listarPorLector(int idLector) throws SQLException {
        return listar("WHERE h.id_lector = ? ", idLector);
    }

    public ArrayList<Object[]> listarPendientes() throws SQLException {
        return listar("WHERE n.resuelta = 0 ", 0);
    }

    private ArrayList<Object[]> listar(String filtro, int idLector) throws SQLException {
        String sql = "SELECT n.id_penalizacion, n.dias_retraso, n.monto, n.resuelta, h.id_prestamo, h.lector, h.codigo_inventario "
                + "FROM penalizaciones n JOIN v_historial_prestamos h ON h.id_penalizacion = n.id_penalizacion "
                + filtro + "ORDER BY n.id_penalizacion";
        ArrayList<Object[]> lista = new ArrayList<>();
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            if (filtro.contains("?")) ps.setInt(1, idLector);
            try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new Object[] {rs.getInt("id_penalizacion"), rs.getInt("id_prestamo"), rs.getString("lector"),
                        rs.getString("codigo_inventario"), rs.getInt("dias_retraso"),
                        new BigDecimal(rs.getString("monto")), rs.getInt("resuelta") == 1});
            }
        }
        }
        return lista;
    }

    public boolean existePendientePorLector(int idLector) throws SQLException {
        String sql = "SELECT EXISTS (SELECT 1 FROM v_historial_prestamos WHERE id_lector = ? AND penalizacion_resuelta = 0) AS pendiente";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, idLector);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt("pendiente") == 1;
            }
        }
    }

    // false si no existe o ya estaba resuelta (0 filas modificadas)
    public boolean resolver(int idPenalizacion) throws SQLException {
        String sql = "UPDATE penalizaciones SET resuelta = 1 WHERE id_penalizacion = ? AND resuelta = 0";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, idPenalizacion);
            return ps.executeUpdate() == 1;
        }
    }
}
