import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class ConexionBD {
    private static final String ARCHIVO_CONFIG = "sigeb.properties";
    private static final String URL_POR_DEFECTO = "jdbc:h2:file:./datos/sigeb;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE";

    private final String url;
    private final String usuario;
    private String clave;

    public ConexionBD(String url, String usuario, String clave) {
        this.url = url;
        this.usuario = usuario;
        this.clave = clave;
    }

    public static ConexionBD desdeEntorno() {
        Properties config = leerConfiguracion();
        return new ConexionBD(
                valor("SIGEB_JDBC_URL", "url", config, URL_POR_DEFECTO),
                valor("SIGEB_DB_USUARIO", "usuario", config, "sa"),
                valor("SIGEB_DB_CLAVE", "clave", config, ""));
    }

    public Connection abrir() {
        Connection conexion = null;
        try {
            conexion = DriverManager.getConnection(url, usuario, clave);
            prepararEsquema(conexion);
            return conexion;
        } catch (SQLException error) {
            cerrarSilencioso(conexion);
            throw new ErrorBD(error);
        } catch (RuntimeException error) {
            cerrarSilencioso(conexion);
            throw error;
        }
    }

    public void guardarClave(String nuevaClave) {
        this.clave = nuevaClave;
        Properties config = leerConfiguracion();
        config.setProperty("clave", nuevaClave);
        config.setProperty("usuario", usuario);
        config.setProperty("url", url);
        try (OutputStreamWriter salida = new OutputStreamWriter(
                new FileOutputStream(new File(ARCHIVO_CONFIG)), StandardCharsets.UTF_8)) {
            config.store(salida, null);
        } catch (IOException error) {
            System.err.println("No se pudo guardar " + ARCHIVO_CONFIG + ": " + error.getMessage());
        }
    }

    private static void prepararEsquema(Connection conexion) throws SQLException {
        try (Statement consulta = conexion.createStatement();
             ResultSet fila = consulta.executeQuery("SELECT COUNT(*) FROM information_schema.tables "
                     + "WHERE LOWER(table_name) = 'sigeb_migracion'")) {
            fila.next();
            if (fila.getInt(1) > 0) return;
        }
        ejecutarScript(conexion, buscarScript("01_tablas.sql"));
        File demo = buscarScriptOpcional("02_demo.sql");
        if (demo != null) {
            ejecutarScript(conexion, demo);
        }
    }

    private static void ejecutarScript(Connection conexion, File script) throws SQLException {
        String contenido;
        try {
            contenido = new String(Files.readAllBytes(script.toPath()), StandardCharsets.UTF_8);
        } catch (IOException error) {
            throw new ErrorBD("No se pudo leer " + script + ": " + error.getMessage());
        }
        try (Statement consulta = conexion.createStatement()) {
            for (String sentencia : dividir(contenido)) {
                consulta.execute(sentencia);
            }
        }
    }

    private static File buscarScript(String nombre) {
        File archivo = buscarScriptOpcional(nombre);
        if (archivo != null) return archivo;
        throw new ErrorBD("No se encontró sql/" + nombre + ". Ejecuta SIGEB desde la carpeta raíz del proyecto.");
    }

    private static File buscarScriptOpcional(String nombre) {
        File[] candidatos = {
            new File("sql/" + nombre),
            new File("sigeb/sql/" + nombre),
            new File("../sql/" + nombre)
        };
        for (File candidato : candidatos) {
            if (candidato.isFile()) return candidato;
        }
        return null;
    }

    private static List<String> dividir(String script) {
        StringBuilder limpio = new StringBuilder();
        for (String linea : script.split("\r?\n")) {
            if (!linea.trim().startsWith("--")) limpio.append(linea).append('\n');
        }
        List<String> sentencias = new ArrayList<>();
        for (String parte : limpio.toString().split(";")) {
            String sql = parte.trim();
            if (!sql.isEmpty()) sentencias.add(sql);
        }
        return sentencias;
    }

    private static Properties leerConfiguracion() {
        Properties config = new Properties();
        File archivo = new File(ARCHIVO_CONFIG);
        if (archivo.isFile()) {
            try (InputStreamReader entrada = new InputStreamReader(
                    new FileInputStream(archivo), StandardCharsets.UTF_8)) {
                config.load(entrada);
            } catch (IOException error) {
                System.err.println("No se pudo leer " + ARCHIVO_CONFIG + ": " + error.getMessage());
            }
        }
        return config;
    }

    private static String valor(String variable, String clave, Properties config, String defecto) {
        String delEntorno = System.getenv(variable);
        if (delEntorno != null) return delEntorno;
        return config.getProperty(clave, defecto);
    }

    private static void cerrarSilencioso(Connection conexion) {
        if (conexion != null) {
            try {
                conexion.close();
            } catch (SQLException ignorado) {
            }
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
        private final boolean accesoDenegado;

        ErrorBD(String mensaje) {
            super(mensaje);
            this.accesoDenegado = false;
        }

        ErrorBD(SQLException causa) {
            super(causa.getMessage(), causa);
            this.accesoDenegado = causa.getErrorCode() == 28000 || causa.getErrorCode() == 1045;
        }

        public boolean esAccesoDenegado() {
            return accesoDenegado;
        }
    }
}