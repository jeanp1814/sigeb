import java.io.File;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class MigracionTxt {
    public void migrarSiEsNecesario(Connection conexion, File carpetaTxt) {
        try (Statement consulta = conexion.createStatement()) {
            consulta.execute("SET SESSION sql_mode = CONCAT_WS(',', NULLIF(@@sql_mode, ''), 'NO_AUTO_VALUE_ON_ZERO')");
            conexion.setAutoCommit(false);
            try {
                boolean completada;
                try (ResultSet fila = consulta.executeQuery("SELECT completada FROM sigeb_migracion WHERE id = 1 FOR UPDATE")) {
                    if (!fila.next()) throw new ConexionBD.ErrorBD("Ejecute sql/01_tablas.sql en la base sigeb.");
                    completada = fila.getInt(1) == 1;
                }
                if (!completada) {
                    if (!hayDatos(consulta)) new PersistenciaSIGEB().importar(conexion, carpetaTxt);
                    ConexionBD.cambiarUnaFila(conexion, "UPDATE sigeb_migracion SET completada = 1 WHERE id = 1");
                }
                conexion.commit();
            } catch (RuntimeException | SQLException error) {
                try {
                    conexion.rollback();
                    conexion.setAutoCommit(true);
                } catch (SQLException reversa) {
                    error.addSuppressed(reversa);
                    try {
                        conexion.close();
                    } catch (SQLException cierre) {
                        error.addSuppressed(cierre);
                    }
                }
                throw error;
            }
            conexion.setAutoCommit(true);
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
    }

    private boolean hayDatos(Statement consulta) {
        try (ResultSet fila = consulta.executeQuery("SELECT EXISTS (SELECT 1 FROM usuarios) OR "
                + "EXISTS (SELECT 1 FROM autores) OR EXISTS (SELECT 1 FROM categorias) "
                + "OR EXISTS (SELECT 1 FROM libros) OR EXISTS (SELECT 1 FROM prestamos) OR "
                + "EXISTS (SELECT 1 FROM politica_prestamo WHERE dias_prestamo <> 7 OR maximo_ejemplares_activos <> 3 "
                + "OR penalizacion_por_dia <> 1.50 OR bloquear_por_penalizacion <> 1)")) {
            return fila.next() && fila.getInt(1) != 0;
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
    }
}
