import java.io.File;
import java.sql.Connection;

public class PersistenciaSIGEB {
    public void importar(Connection conexion, File carpeta) {
        int numero = 0;
        UsuarioDAO usuarios = new UsuarioDAO();
        for (String[] c : ArchivoTexto.leer(new File(carpeta, "usuarios.txt"), 8)) {
            numero++;
            try {
                int id = Integer.parseInt(c[1]);
                Usuario usuario;
                if (c[0].equals("LECTOR")) {
                    usuario = new Lector(id, c[2], c[3], c[4], c[5], c[7]);
                } else if (c[0].equals("ADMINISTRADOR")) {
                    usuario = new Administrador(id, c[2], c[3], c[4], c[5], c[7]);
                } else {
                    throw new IllegalArgumentException("Rol desconocido: " + c[0]);
                }
                if (!ArchivoTexto.booleano(c[6])) usuario.desactivar();
                usuarios.insertar(conexion, usuario);
            } catch (RuntimeException error) {
                throw ArchivoTexto.errorFila("usuarios.txt", numero, error);
            }
        }

        numero = 0;
        for (String[] c : ArchivoTexto.leer(new File(carpeta, "politica.txt"), 4)) {
            numero++;
            try {
                int dias = Integer.parseInt(c[0]);
                int maximo = Integer.parseInt(c[1]);
                if (numero > 1 || dias <= 0 || maximo <= 0)
                    throw new IllegalArgumentException("La política necesita una sola fila con días y máximo positivos.");
                PoliticaPrestamo politica = new PoliticaPrestamo(dias, maximo, Dinero.leer(c[2]), ArchivoTexto.booleano(c[3]));
                new PoliticaPrestamoDAO().actualizar(conexion, politica);
            } catch (RuntimeException error) {
                throw ArchivoTexto.errorFila("politica.txt", numero, error);
            }
        }
        new PersistenciaCatalogo().importar(conexion, carpeta);
        new PersistenciaPrestamos().importar(conexion, carpeta);
    }
}
