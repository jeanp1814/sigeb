import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;

public class PrestamoServicio {
    private Connection conexion;
    private PrestamoDAO prestamoDAO;
    private PenalizacionDAO penalizacionDAO;

    public PrestamoServicio(Connection conexion) {
        this.conexion = conexion;
        prestamoDAO = new PrestamoDAO(conexion);
        penalizacionDAO = new PenalizacionDAO(conexion);
    }

    // Registra un préstamo con uno o varios ejemplares. Devuelve el ID del préstamo.
    public int registrarPrestamo(int idLector, int idAdmin, ArrayList<Integer> ejemplares) throws SQLException {
        iniciarTransaccion();
        int idPrestamo;
        try {
            if (!usuarioActivo(idLector, "LECTOR")) {
                throw new SQLException("El lector no existe o no está activo.");
            }
            if (!usuarioActivo(idAdmin, "ADMINISTRADOR")) {
                throw new SQLException("El administrador no existe o no está activo.");
            }
            if (ejemplares == null || ejemplares.isEmpty()) {
                throw new SQLException("Seleccione al menos un ejemplar.");
            }
            for (int i = 0; i < ejemplares.size(); i++) {
                for (int j = i + 1; j < ejemplares.size(); j++) {
                    if (ejemplares.get(i).equals(ejemplares.get(j))) {
                        throw new SQLException("Hay un ejemplar repetido en la selección.");
                    }
                }
            }
            PoliticaPrestamo politica = leerPolitica();
            int pendientes = prestamoDAO.contarPendientesPorLector(idLector);
            if (pendientes + ejemplares.size() > politica.getMaximoEjemplaresActivos()) {
                throw new SQLException("Se supera el máximo de ejemplares activos (" + politica.getMaximoEjemplaresActivos() + ").");
            }
            if (politica.getBloquearPorPenalizacion() && penalizacionDAO.existePendientePorLector(idLector)) {
                throw new SQLException("El lector tiene penalizaciones pendientes.");
            }
            LocalDate hoy = LocalDate.now();
            LocalDate fechaLimite = politica.calcularFechaLimite(hoy);
            idPrestamo = prestamoDAO.insertarPrestamo(hoy, idLector, idAdmin);
            for (int i = 0; i < ejemplares.size(); i++) {
                int idEjemplar = ejemplares.get(i);
                if (!prestamoDAO.marcarPrestado(idEjemplar)) { // 0 filas: no estaba disponible
                    throw new SQLException("El ejemplar " + idEjemplar + " no está disponible.");
                }
                prestamoDAO.insertarDetalle(idPrestamo, idEjemplar, fechaLimite);
            }
            conexion.commit();

        } catch (SQLException e) {
            deshacer();
            throw traducir(e);
        } catch (RuntimeException e) {
            deshacer();
            throw e;
        }
        conexion.setAutoCommit(true);
        return idPrestamo;
    }

    // Registra la devolución de un ejemplar en la fecha indicada. Devuelve el monto de la
    // penalización creada, o cero si no hubo retraso.
    public BigDecimal registrarDevolucion(int idDetalle, LocalDate fecha, int idAdmin, String observacion) throws SQLException {
        iniciarTransaccion();
        BigDecimal monto = BigDecimal.ZERO;
        try {
            if (!usuarioActivo(idAdmin, "ADMINISTRADOR")) {
                throw new SQLException("El administrador no existe o no está activo.");
            }
            Object[] detalle = prestamoDAO.buscarDetalle(idDetalle);
            if (detalle == null) {
                throw new SQLException("El detalle de préstamo no existe.");
            }
            if (detalle[9] != null) {
                throw new SQLException("Ese ejemplar ya fue devuelto.");
            }
            LocalDate fechaPrestamo = LocalDate.parse((String) detalle[1]);
            LocalDate fechaLimite = LocalDate.parse((String) detalle[8]);
            if (fecha == null || fecha.isBefore(fechaPrestamo) || fecha.isAfter(LocalDate.now())) {
                throw new SQLException("La fecha debe estar entre el préstamo (" + fechaPrestamo + ") y hoy.");
            }
            // Las tres escrituras se confirman juntas
            if (!prestamoDAO.registrarDevolucion(idDetalle, fecha, idAdmin, observacion)) {
                throw new SQLException("No se pudo registrar la devolución (ya estaba devuelto).");
            }
            if (!prestamoDAO.liberarEjemplar((int) detalle[5])) {
                throw new SQLException("No se pudo liberar el ejemplar.");
            }
            if (fecha.isAfter(fechaLimite)) {
                int dias = (int) ChronoUnit.DAYS.between(fechaLimite, fecha);
                // La tarifa es la vigente en el momento de devolver
                monto = leerPolitica().getPenalizacionPorDia().multiply(BigDecimal.valueOf(dias));
                penalizacionDAO.insertar(idDetalle, "Devolución tardía", dias, monto);
            }
            conexion.commit();

        } catch (SQLException e) {
            deshacer();
            throw traducir(e);
        } catch (RuntimeException e) {
            deshacer();
            throw e;
        }
        conexion.setAutoCommit(true);
        return monto;
    }

    public void resolverPenalizacion(int idPenalizacion) throws SQLException {
        if (!conexion.getAutoCommit()) {
            throw new SQLException("Ya existe una transacción activa.");
        }
        try {
            if (!penalizacionDAO.resolver(idPenalizacion)) {
                throw new SQLException("La penalización no existe o ya estaba resuelta.");
            }
        } catch (SQLException e) {
            throw traducir(e);
        }
    }

    // Consultas para las ventanas 

    public ArrayList<Object[]> historial() throws SQLException {
        return prestamoDAO.listarHistorial();
    }

    public ArrayList<Object[]> pendientes() throws SQLException {
        return prestamoDAO.listarPendientes();
    }

    public ArrayList<Object[]> vencidos() throws SQLException {
        return prestamoDAO.listarVencidos(LocalDate.now());
    }

    public ArrayList<Object[]> penalizaciones() throws SQLException {
        return penalizacionDAO.listarTodas();
    }

    public ArrayList<Object[]> lectoresActivos() throws SQLException {
        return prestamoDAO.listarUsuariosActivos("LECTOR");
    }

    public ArrayList<Object[]> administradoresActivos() throws SQLException {
        return prestamoDAO.listarUsuariosActivos("ADMINISTRADOR");
    }

    public ArrayList<Object[]> ejemplaresDisponibles() throws SQLException {
        return prestamoDAO.listarEjemplaresDisponibles();
    }

    // Métodos auxiliares 

    // Consulta mínima de solo lectura; el usuario debe existir con ese rol y estar activo
    private boolean usuarioActivo(int idUsuario, String rol) throws SQLException {
        String sql = "SELECT activo FROM usuarios WHERE id_usuario = ? AND rol = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            ps.setString(2, rol);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt("activo") == 1;
            }
        }
    }

    // Lee la política vigente (fila con id 1)
    private PoliticaPrestamo leerPolitica() throws SQLException {
        String sql = "SELECT dias_prestamo, maximo_ejemplares_activos, penalizacion_por_dia, bloquear_por_penalizacion FROM politica_prestamo WHERE id_politica = 1";
        try (PreparedStatement ps = conexion.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                throw new SQLException("No existe una política de préstamos.");
            }
            return new PoliticaPrestamo(rs.getInt("dias_prestamo"), rs.getInt("maximo_ejemplares_activos"),
                    new BigDecimal(rs.getString("penalizacion_por_dia")), rs.getInt("bloquear_por_penalizacion") == 1);
        }
    }

    // Si la base está ocupada, se pide reintentar; las demás excepciones pasan igual
    private SQLException traducir(SQLException e) {
        String mensaje = String.valueOf(e.getMessage());
        if (mensaje.contains("BUSY") || mensaje.contains("locked")) {
            return new SQLException("La base de datos está ocupada. Intente de nuevo en unos segundos.", e);
        }
        return e;
    }

    // El servicio solo inicia operaciones cuando no existe otra transacción.
    private void iniciarTransaccion() throws SQLException {
        if (!conexion.getAutoCommit()) {
            throw new SQLException("Ya existe una transacción activa.");
        }
        conexion.setAutoCommit(false);
    }

    private void deshacer() throws SQLException {
        try {
            conexion.rollback();
        } catch (SQLException e) {
            throw new SQLException("Falló rollback. Cierre y revise la conexión.", e);
        }
        conexion.setAutoCommit(true);
    }
}
