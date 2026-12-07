import java.io.File;
import java.sql.Connection;

public class PersistenciaCatalogo {
    public void importar(Connection conexion, File carpeta) {
        String[] nombres = {"autores.txt", "categorias.txt", "libros.txt", "ejemplares.txt"};
        int[] columnas = {2, 3, 7, 5};
        for (int archivo = 0; archivo < nombres.length; archivo++) {
            int numero = 0;
            for (String[] c : ArchivoTexto.leer(new File(carpeta, nombres[archivo]), columnas[archivo])) {
                numero++;
                try {
                    insertar(conexion, archivo, c);
                } catch (RuntimeException error) {
                    throw ArchivoTexto.errorFila(nombres[archivo], numero, error);
                }
            }
        }
    }

    private void insertar(Connection conexion, int archivo, String[] c) {
        int id = Integer.parseInt(c[0]);
        CatalogoDAO catalogo = new CatalogoDAO();
        if (archivo == 0) {
            catalogo.insertarAutor(conexion, new Autor(id, c[1]));
        } else if (archivo == 1) {
            catalogo.insertarCategoria(conexion, new Categoria(id, c[1], c[2]));
        } else if (archivo == 2) {
            ConexionBD.cambiarUnaFila(conexion,
                    "INSERT INTO libros (id_libro, isbn, titulo, editorial, `año_publicacion`, id_categoria) VALUES (?, ?, ?, ?, ?, ?)",
                    id, c[1], c[2], c[3], Integer.parseInt(c[4]), Integer.parseInt(c[5]));
            if (!c[6].isEmpty()) {
                for (String autor : c[6].split(",", -1)) {
                    catalogo.asignarAutor(conexion, id, Integer.parseInt(autor));
                }
            }
        } else {
            if (!c[4].equals("Disponible") && !c[4].equals("Prestado") && !c[4].equals("Mantenimiento")
                    && !c[4].equals("Perdido") && !c[4].equals("Baja")) {
                throw new IllegalArgumentException("Estado de ejemplar inválido: " + c[4]);
            }
            Ejemplar ejemplar = new Ejemplar(id, c[2], c[3]);
            ejemplar.cambiarEstado(c[4]);
            catalogo.insertarEjemplar(conexion, Integer.parseInt(c[1]), ejemplar);
        }
    }
}
