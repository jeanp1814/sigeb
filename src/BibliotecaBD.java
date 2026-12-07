import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;

public class BibliotecaBD extends Biblioteca {
    private final Connection conexion;
    private final UsuarioDAO usuarios = new UsuarioDAO();
    private final PoliticaPrestamoDAO politica = new PoliticaPrestamoDAO();
    private final CatalogoDAO catalogo = new CatalogoDAO();

    public BibliotecaBD(Connection conexion) {
        super("SIGEB", new PoliticaPrestamo(7, 3, 150L, true));
        this.conexion = conexion;
    }

    @Override public ArrayList<Usuario> getUsuarios() {
        return usuarios.listar(conexion);
    }

    @Override public PoliticaPrestamo getPolitica() {
        return politica.obtener(conexion);
    }

    @Override public ArrayList<Autor> getAutores() {
        return catalogo.listarAutores(conexion);
    }

    @Override public ArrayList<Categoria> getCategorias() {
        return catalogo.listarCategorias(conexion);
    }

    @Override public ArrayList<Libro> getLibros() {
        return catalogo.listarLibros(conexion);
    }

    @Override public void registrarUsuario(Usuario usuario) {
        usuarios.insertar(conexion, usuario);
    }

    @Override public void actualizarUsuario(Usuario usuario) {
        editarUsuario(usuario.getIdUsuario(), usuario.getNombres(), usuario.getApellidos(), usuario.getCorreo());
    }

    @Override public void editarUsuario(int id, String nombres, String apellidos, String correo) {
        usuarios.actualizar(conexion, id, nombres, apellidos, correo);
    }

    @Override public void desactivarUsuario(int id) {
        usuarios.desactivar(conexion, id);
    }

    @Override public void actualizarPolitica(PoliticaPrestamo nueva) {
        politica.actualizar(conexion, nueva);
    }

    @Override public void registrarAutor(Autor autor) {
        catalogo.insertarAutor(conexion, autor);
    }

    @Override public void editarAutor(Autor autor, String nombre) {
        catalogo.actualizarAutor(conexion, autor.getIdAutor(), nombre);
    }

    @Override public void registrarCategoria(Categoria categoria) {
        catalogo.insertarCategoria(conexion, categoria);
    }

    @Override public void editarCategoria(Categoria categoria, String nombre, String descripcion) {
        catalogo.actualizarCategoria(conexion, categoria.getIdCategoria(), nombre, descripcion);
    }

    @Override public void registrarLibro(Libro libro) {
        catalogo.insertarLibro(conexion, libro);
    }

    @Override public void actualizarLibro(Libro libro) {
        editarLibro(libro, libro.getTitulo(), libro.getEditorial(), libro.getAñoPublicacion());
    }

    @Override public void editarLibro(Libro libro, String titulo, String editorial, int año) {
        catalogo.actualizarLibro(conexion, libro.getIdLibro(), titulo, editorial, año);
    }

    @Override public void asignarAutor(Libro libro, Autor autor) {
        catalogo.asignarAutor(conexion, libro.getIdLibro(), autor.getIdAutor());
    }

    @Override public void registrarEjemplar(Libro libro, Ejemplar ejemplar) {
        catalogo.insertarEjemplar(conexion, libro.getIdLibro(), ejemplar);
    }

    @Override public void cambiarEstadoEjemplar(Ejemplar ejemplar, String estado) {
        catalogo.cambiarEstadoEjemplar(conexion, ejemplar.getIdEjemplar(), estado);
    }

    @Override public void darDeBajaEjemplar(Ejemplar ejemplar) {
        cambiarEstadoEjemplar(ejemplar, "Baja");
    }

    @Override public boolean tienePrestamoPendiente(Ejemplar ejemplar) {
        String sql = "SELECT id_detalle FROM detalles_prestamo WHERE id_ejemplar = ? AND fecha_devolucion IS NULL";
        try (java.sql.PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, ejemplar.getIdEjemplar());
            try (java.sql.ResultSet fila = consulta.executeQuery()) {
                return fila.next();
            }
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
    }

    @Override public Prestamo registrarPrestamo(Lector lector, ArrayList<Ejemplar> ejemplares, Administrador admin) {
        throw operacionPendiente();
    }

    @Override public void registrarDevolucion(DetallePrestamo detalle, LocalDate fecha, Administrador admin) {
        throw operacionPendiente();
    }

    @Override public void resolverPenalizacion(Penalizacion penalizacion) {
        throw operacionPendiente();
    }

    private UnsupportedOperationException operacionPendiente() {
        return new UnsupportedOperationException("Utilice PrestamoServicio para operaciones de préstamos en MySQL.");
    }

}
