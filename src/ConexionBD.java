import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class ConexionBD {
    private final String url;
    private final String usuario;
    private final String clave;

    public ConexionBD(String url, String usuario, String clave) {
        this.url = url;
        this.usuario = usuario;
        this.clave = clave;
    }

    public static ConexionBD desdeEntorno() {
        return new ConexionBD(System.getenv().getOrDefault("SIGEB_JDBC_URL", "jdbc:mysql://localhost:3306/sigeb"),
                System.getenv().getOrDefault("SIGEB_DB_USUARIO", "root"),
                System.getenv().getOrDefault("SIGEB_DB_CLAVE", ""));
    }

    public Connection abrir() {
        try {
            return DriverManager.getConnection(url, usuario, clave);
        } catch (SQLException error) {
            throw new ErrorBD(error);
        }
    }

    public static int cambiar(Connection conexion, String sql, Object... valores) {
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            for (int i = 0; i < valores.length; i++) {
                consulta.setObject(i + 1, valores[i]);
            }
            return consulta.executeUpdate();
        } catch (SQLException error) {
            throw new ErrorBD(error);
        }
    }

    public static void cambiarUnaFila(Connection conexion, String sql, Object... valores) {
        if (cambiar(conexion, sql, valores) != 1) {
            throw new ErrorBD("El registro no existe o su estado cambió.");
        }
    }

    public static class ErrorBD extends RuntimeException {
        ErrorBD(String mensaje) {
            super(mensaje);
        }

        ErrorBD(SQLException causa) {
            super(causa.getMessage(), causa);
        }
    }
}
