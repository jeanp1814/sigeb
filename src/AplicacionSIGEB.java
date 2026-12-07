import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;

public class AplicacionSIGEB {
    private static final int MAX_INTENTOS_CLAVE = 3;

    public static void main(String[] args) {
        Connection conexion = null;
        try {
            conexion = abrirConexion();
            if (conexion == null) return;
            new MigracionTxt().migrarSiEsNecesario(conexion, new File("."));
            BibliotecaBD biblioteca = new BibliotecaBD(conexion);
            PrestamoServicio servicio = new PrestamoServicio(conexion);
            VentanaPrincipal ventana = new VentanaPrincipal(biblioteca, servicio);
            final Connection activa = conexion;
            ventana.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent evento) {
                    cerrar(activa);
                }
            });
        } catch (RuntimeException error) {
            cerrar(conexion);
            JOptionPane.showMessageDialog(null, "No se pudo abrir SIGEB.\n"
                    + "Verifica que el archivo JAR de H2 esté en la carpeta lib y configurado en el proyecto.\n"
                    + error.getMessage(),
                    "Error de inicio", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static Connection abrirConexion() {
        ConexionBD bd = ConexionBD.desdeEntorno();
        for (int intento = 1; ; intento++) {
            try {
                return bd.abrir();
            } catch (ConexionBD.ErrorBD error) {
                if (!error.esAccesoDenegado() || intento > MAX_INTENTOS_CLAVE) throw error;
                JPasswordField campo = new JPasswordField(20);
                Object[] contenido = {
                    "La base de datos rechazó el acceso configurado.\nEscribe la clave:", campo
                };
                int opcion = JOptionPane.showConfirmDialog(null, contenido, "Clave de Base de Datos",
                        JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
                if (opcion != JOptionPane.OK_OPTION) return null;
                bd.guardarClave(new String(campo.getPassword()));
            }
        }
    }

    private static void cerrar(Connection conexion) {
        if (conexion != null) {
            try {
                conexion.close();
            } catch (SQLException error) {
                System.err.println(error.getMessage());
            }
        }
    }
}