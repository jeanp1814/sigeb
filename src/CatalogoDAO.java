import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

public class CatalogoDAO {
    public ArrayList<Autor> listarAutores(Connection conexion) {
        ArrayList<Autor> autores = new ArrayList<Autor>();
        try (PreparedStatement consulta = conexion.prepareStatement(
                "SELECT id_autor, nombre_completo FROM autores ORDER BY id_autor");
             ResultSet fila = consulta.executeQuery()) {
            while (fila.next()) autores.add(new Autor(fila.getInt(1), fila.getString(2)));
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
        return autores;
    }

    public ArrayList<Categoria> listarCategorias(Connection conexion) {
        ArrayList<Categoria> categorias = new ArrayList<Categoria>();
        try (PreparedStatement consulta = conexion.prepareStatement(
                "SELECT id_categoria, nombre, descripcion FROM categorias ORDER BY id_categoria");
             ResultSet fila = consulta.executeQuery()) {
            while (fila.next()) categorias.add(new Categoria(fila.getInt(1), fila.getString(2), fila.getString(3)));
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
        return categorias;
    }

    public ArrayList<Libro> listarLibros(Connection conexion) {
        ArrayList<Libro> libros = new ArrayList<Libro>();
        String sql = "SELECT l.id_libro, l.isbn, l.titulo, l.editorial, l.`año_publicacion`, "
                + "c.id_categoria, c.nombre, c.descripcion FROM libros l "
                + "JOIN categorias c ON l.id_categoria = c.id_categoria ORDER BY l.id_libro";
        try (PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet fila = consulta.executeQuery()) {
            while (fila.next()) {
                Categoria categoria = new Categoria(fila.getInt(6), fila.getString(7), fila.getString(8));
                libros.add(new Libro(fila.getInt(1), fila.getString(2), fila.getString(3),
                        fila.getString(4), fila.getInt(5), categoria));
            }
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }

        try (PreparedStatement consulta = conexion.prepareStatement(
                "SELECT la.id_libro, a.id_autor, a.nombre_completo FROM libro_autor la "
                        + "JOIN autores a ON la.id_autor = a.id_autor ORDER BY la.id_libro, la.orden");
             ResultSet fila = consulta.executeQuery()) {
            while (fila.next()) {
                Libro libro = buscarLibro(libros, fila.getInt(1));
                if (libro != null) libro.agregarAutor(new Autor(fila.getInt(2), fila.getString(3)));
            }
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }

        try (PreparedStatement consulta = conexion.prepareStatement(
                "SELECT id_libro, id_ejemplar, codigo_inventario, ubicacion, estado FROM ejemplares ORDER BY id_ejemplar");
             ResultSet fila = consulta.executeQuery()) {
            while (fila.next()) {
                Libro libro = buscarLibro(libros, fila.getInt(1));
                if (libro != null) {
                    Ejemplar ejemplar = new Ejemplar(fila.getInt(2), fila.getString(3), fila.getString(4));
                    ejemplar.cambiarEstado(fila.getString(5));
                    libro.agregarEjemplar(ejemplar);
                }
            }
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
        return libros;
    }

    private Libro buscarLibro(ArrayList<Libro> libros, int id) {
        for (Libro libro : libros) {
            if (libro.getIdLibro() == id) return libro;
        }
        return null;
    }

    public void insertarAutor(Connection c, Autor autor) {
        ConexionBD.cambiarUnaFila(c, "INSERT INTO autores (id_autor, nombre_completo) VALUES (?, ?)",
                autor.getIdAutor(), autor.getNombreCompleto());
    }

    public void actualizarAutor(Connection c, int id, String nombre) {
        ConexionBD.cambiarUnaFila(c, "UPDATE autores SET nombre_completo = ? WHERE id_autor = ?", nombre, id);
    }

    public void insertarCategoria(Connection c, Categoria categoria) {
        ConexionBD.cambiarUnaFila(c, "INSERT INTO categorias (id_categoria, nombre, descripcion) VALUES (?, ?, ?)",
                categoria.getIdCategoria(), categoria.getNombre(), categoria.getDescripcion());
    }

    public void actualizarCategoria(Connection c, int id, String nombre, String descripcion) {
        ConexionBD.cambiarUnaFila(c, "UPDATE categorias SET nombre = ?, descripcion = ? WHERE id_categoria = ?",
                nombre, descripcion, id);
    }

    public void insertarLibro(Connection c, Libro libro) {
        ConexionBD.cambiarUnaFila(c, """
                INSERT INTO libros (id_libro, isbn, titulo, editorial, `año_publicacion`, id_categoria)
                VALUES (?, ?, ?, ?, ?, ?)
                """, libro.getIdLibro(), libro.getIsbn(), libro.getTitulo(), libro.getEditorial(),
                libro.getAñoPublicacion(), libro.getCategoria().getIdCategoria());
    }

    public void actualizarLibro(Connection c, int id, String titulo, String editorial, int año) {
        ConexionBD.cambiarUnaFila(c, """
                UPDATE libros SET titulo = ?, editorial = ?, `año_publicacion` = ? WHERE id_libro = ?
                """, titulo, editorial, año, id);
    }

    public void asignarAutor(Connection c, int idLibro, int idAutor) {
        ConexionBD.cambiarUnaFila(c, """
                INSERT INTO libro_autor (id_libro, id_autor, orden)
                SELECT ?, ?, COALESCE(MAX(orden), 0) + 1 FROM libro_autor WHERE id_libro = ?
                """, idLibro, idAutor, idLibro);
    }

    public void insertarEjemplar(Connection c, int idLibro, Ejemplar ejemplar) {
        ConexionBD.cambiarUnaFila(c, """
                INSERT INTO ejemplares (id_ejemplar, id_libro, codigo_inventario, ubicacion, estado)
                VALUES (?, ?, ?, ?, ?)
                """, ejemplar.getIdEjemplar(), idLibro, ejemplar.getCodigoInventario(),
                ejemplar.getUbicacion(), ejemplar.getEstado());
    }

    public void cambiarEstadoEjemplar(Connection c, int idEjemplar, String estado) {
        ConexionBD.cambiarUnaFila(c, """
                UPDATE ejemplares SET estado = ? WHERE id_ejemplar = ? AND ? <> 'Prestado'
                AND NOT EXISTS (
                    SELECT 1 FROM detalles_prestamo WHERE id_ejemplar = ? AND fecha_devolucion IS NULL
                )
                """, estado, idEjemplar, estado, idEjemplar);
    }

}
