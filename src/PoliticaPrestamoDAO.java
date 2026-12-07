import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class PoliticaPrestamoDAO {
    public PoliticaPrestamo obtener(Connection conexion) {
        String sql = "SELECT dias_prestamo, maximo_ejemplares_activos, penalizacion_por_dia, bloquear_por_penalizacion"
                + " FROM politica_prestamo WHERE id_politica = 1";
        try (PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet fila = consulta.executeQuery()) {
            if (!fila.next()) throw new ConexionBD.ErrorBD("Falta la política de préstamos.");
            return new PoliticaPrestamo(fila.getInt(1), fila.getInt(2),
                    Dinero.leer(fila.getString(3)), fila.getInt(4) != 0);
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
    }

    public void actualizar(Connection conexion, PoliticaPrestamo politica) {
        ConexionBD.cambiarUnaFila(conexion, "UPDATE politica_prestamo "
                + "SET dias_prestamo = ?, maximo_ejemplares_activos = ?, penalizacion_por_dia = ?, bloquear_por_penalizacion = ? "
                + "WHERE id_politica = 1", politica.getDiasPrestamo(), politica.getMaximoEjemplaresActivos(),
                Dinero.mostrar(politica.getPenalizacionPorDia()), politica.getBloquearPorPenalizacion() ? 1 : 0);
    }
}
