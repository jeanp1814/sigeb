import java.sql.*;
import java.util.ArrayList;

// Acceso a la tabla penalizaciones. No abre ni cierra transacciones: lo hace PrestamoServicio.
public class PenalizacionDAO {
    private Connection conexion;

    public PenalizacionDAO(Connection conexion) {
        this.conexion = conexion;
    }

    // Registra una penalización. El monto en céntimos se convierte a decimal al guardar.
    public int insertar(int idDetalle, String motivo, int dias, long monto) {
        try {
            String sql = "INSERT INTO penalizaciones (id_detalle, motivo, dias_retraso, monto) VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, idDetalle);
                ps.setString(2, motivo);
                ps.setInt(3, dias);
                ps.setString(4, Dinero.mostrar(monto));
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        return rs.getInt(1);
                    }
                }
            }
            throw new ConexionBD.ErrorBD("No se pudo registrar la penalización");
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
    }

    // Todas las penalizaciones. Cada fila: {id, id préstamo, lector, código del ejemplar, días, monto, resuelta}
    public ArrayList<Object[]> listarTodas() {
        return listar("", 0);
    }

    public ArrayList<Object[]> listarPorLector(int idLector) {
        return listar("WHERE p.id_lector = ? ", idLector);
    }

    public ArrayList<Object[]> listarPendientes() {
        return listar("WHERE n.resuelta = 0 ", 0);
    }

    private ArrayList<Object[]> listar(String filtro, int idLector) {
        try {
            String sql = "SELECT n.id_penalizacion, n.dias_retraso, n.monto, n.resuelta, p.id_prestamo, CONCAT(u.nombres, ' ', u.apellidos) AS lector, e.codigo_inventario "
                    + "FROM penalizaciones n JOIN detalles_prestamo d ON d.id_detalle = n.id_detalle JOIN prestamos p ON p.id_prestamo = d.id_prestamo JOIN usuarios u ON u.id_usuario = p.id_lector JOIN ejemplares e ON e.id_ejemplar = d.id_ejemplar "
                    + filtro + "ORDER BY n.id_penalizacion";
            ArrayList<Object[]> lista = new ArrayList<>();
            try (PreparedStatement ps = conexion.prepareStatement(sql)) {
                if (filtro.contains("?")) ps.setInt(1, idLector);
                try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new Object[] {rs.getInt("id_penalizacion"), rs.getInt("id_prestamo"), rs.getString("lector"),
                            rs.getString("codigo_inventario"), rs.getInt("dias_retraso"),
                            rs.getString("monto"), rs.getInt("resuelta") == 1});
                }
            }
            }
            return lista;
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
    }

    public boolean existePendientePorLector(int idLector) {
        try {
            String sql = "SELECT EXISTS (SELECT 1 FROM penalizaciones n JOIN detalles_prestamo d ON n.id_detalle = d.id_detalle JOIN prestamos p ON d.id_prestamo = p.id_prestamo WHERE p.id_lector = ? AND n.resuelta = 0) AS pendiente";
            try (PreparedStatement ps = conexion.prepareStatement(sql)) {
                ps.setInt(1, idLector);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() && rs.getInt("pendiente") == 1;
                }
            }
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
    }

    // false si no existe o ya estaba resuelta (0 filas modificadas)
    public boolean resolver(int idPenalizacion) {
        try {
            String sql = "UPDATE penalizaciones SET resuelta = 1 WHERE id_penalizacion = ? AND resuelta = 0";
            try (PreparedStatement ps = conexion.prepareStatement(sql)) {
                ps.setInt(1, idPenalizacion);
                return ps.executeUpdate() == 1;
            }
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
    }
}
