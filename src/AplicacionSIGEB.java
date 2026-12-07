import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JOptionPane;

public class AplicacionSIGEB {
    public static void main(String[] args) {
        Connection conexion = null;
        try {
            conexion = ConexionBD.desdeEntorno().abrir();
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
                    + "Comprueba MySQL y ejecuta sql/01_tablas.sql una vez.\n" + error.getMessage(),
                    "Error de inicio", JOptionPane.ERROR_MESSAGE);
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
