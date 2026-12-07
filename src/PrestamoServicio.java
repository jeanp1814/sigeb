import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;

public class PrestamoServicio {
    private final Connection conexion;
    private final PrestamoDAO prestamoDAO;
    private final PenalizacionDAO penalizacionDAO;
    private final PoliticaPrestamoDAO politicaDAO = new PoliticaPrestamoDAO();

    public PrestamoServicio(Connection conexion) {
        this.conexion = conexion;
        prestamoDAO = new PrestamoDAO(conexion);
        penalizacionDAO = new PenalizacionDAO(conexion);
    }

    public int registrarPrestamo(int idLector, int idAdmin, ArrayList<Integer> ejemplares) {
        iniciar();
        try {
            if (!usuarioActivo(idLector, "LECTOR") || !usuarioActivo(idAdmin, "ADMINISTRADOR"))
                throw new ConexionBD.ErrorBD("Seleccione un lector y un administrador activos.");
            if (ejemplares == null || ejemplares.isEmpty())
                throw new ConexionBD.ErrorBD("Seleccione al menos un ejemplar.");
            PoliticaPrestamo politica = politicaDAO.obtener(conexion);
            if (prestamoDAO.contarPendientesPorLector(idLector) + ejemplares.size() > politica.getMaximoEjemplaresActivos())
                throw new ConexionBD.ErrorBD("Se superó el máximo de ejemplares activos.");
            if (politica.getBloquearPorPenalizacion() && penalizacionDAO.existePendientePorLector(idLector))
                throw new ConexionBD.ErrorBD("El lector tiene penalizaciones pendientes.");
            LocalDate hoy = LocalDate.now();
            int id = prestamoDAO.insertarPrestamo(hoy, idLector, idAdmin);
            for (int copia : ejemplares) {
                if (!prestamoDAO.marcarPrestado(copia))
                    throw new ConexionBD.ErrorBD("El ejemplar " + copia + " no está disponible o está repetido.");
                prestamoDAO.insertarDetalle(id, copia, politica.calcularFechaLimite(hoy));
            }
            confirmar();
            return id;
        } catch (RuntimeException error) {
            cancelar(error);
            throw error;
        }
    }

    public long registrarDevolucion(int idDetalle, LocalDate fecha, int idAdmin, String observacion) {
        iniciar();
        try {
            if (!usuarioActivo(idAdmin, "ADMINISTRADOR"))
                throw new ConexionBD.ErrorBD("Seleccione un administrador activo.");
            Object[] detalle = prestamoDAO.buscarDetalle(idDetalle);
            if (detalle == null || detalle[9] != null)
                throw new ConexionBD.ErrorBD("Ese detalle no existe o ya se devolvió.");
            LocalDate origen = LocalDate.parse((String) detalle[1]);
            LocalDate limite = LocalDate.parse((String) detalle[8]);
            if (fecha == null || fecha.isBefore(origen) || fecha.isAfter(LocalDate.now()))
                throw new ConexionBD.ErrorBD("La fecha debe estar entre el préstamo y hoy.");
            if (!prestamoDAO.registrarDevolucion(idDetalle, fecha, idAdmin, observacion)
                    || !prestamoDAO.liberarEjemplar((int) detalle[5]))
                throw new ConexionBD.ErrorBD("No se pudo completar la devolución.");
            long monto = 0;
            if (fecha.isAfter(limite)) {
                int dias = (int) ChronoUnit.DAYS.between(limite, fecha);
                monto = Dinero.multiplicar(politicaDAO.obtener(conexion).getPenalizacionPorDia(), dias);
                penalizacionDAO.insertar(idDetalle, "Devolución tardía", dias, monto);
            }
            confirmar();
            return monto;
        } catch (IllegalArgumentException error) {
            cancelar(error);
            throw new ConexionBD.ErrorBD(error.getMessage());
        } catch (RuntimeException error) {
            cancelar(error);
            throw error;
        }
    }

    public void resolverPenalizacion(int id) {
        if (!penalizacionDAO.resolver(id))
            throw new ConexionBD.ErrorBD("La penalización no existe o ya estaba resuelta.");
    }

    public ArrayList<Object[]> historial() { return prestamoDAO.listarHistorial(); }
    public ArrayList<Object[]> pendientes() { return prestamoDAO.listarPendientes(); }
    public ArrayList<Object[]> vencidos() { return prestamoDAO.listarVencidos(LocalDate.now()); }
    public ArrayList<Object[]> penalizaciones() { return penalizacionDAO.listarTodas(); }
    public ArrayList<Object[]> lectoresActivos() { return prestamoDAO.listarUsuariosActivos("LECTOR"); }
    public ArrayList<Object[]> administradoresActivos() { return prestamoDAO.listarUsuariosActivos("ADMINISTRADOR"); }
    public ArrayList<Object[]> ejemplaresDisponibles() { return prestamoDAO.listarEjemplaresDisponibles(); }

    private boolean usuarioActivo(int id, String rol) {
        try (PreparedStatement sql = conexion.prepareStatement(
                "SELECT activo FROM usuarios WHERE id_usuario = ? AND rol = ? FOR UPDATE")) {
            sql.setInt(1, id);
            sql.setString(2, rol);
            try (ResultSet fila = sql.executeQuery()) {
                return fila.next() && fila.getInt(1) == 1;
            }
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
    }

    private void iniciar() {
        try {
            if (!conexion.getAutoCommit()) throw new ConexionBD.ErrorBD("Ya hay una transacción activa.");
            conexion.setAutoCommit(false);
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
    }

    private void confirmar() {
        try {
            conexion.commit();
            conexion.setAutoCommit(true);
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
    }

    private void cancelar(RuntimeException causa) {
        try {
            conexion.rollback();
            conexion.setAutoCommit(true);
        } catch (SQLException error) {
            causa.addSuppressed(error);
            try {
                conexion.close();
            } catch (SQLException cierre) {
                causa.addSuppressed(cierre);
            }
        }
    }
}
