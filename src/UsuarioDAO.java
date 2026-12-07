import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

public class UsuarioDAO {
    public ArrayList<Usuario> listar(Connection conexion) {
        ArrayList<Usuario> usuarios = new ArrayList<Usuario>();
        String sql = "SELECT id_usuario, rol, documento, nombres, apellidos, correo, activo, codigo FROM usuarios ORDER BY id_usuario";
        try (PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet fila = consulta.executeQuery()) {
            while (fila.next()) {
                Usuario usuario;
                if (fila.getString("rol").equals("LECTOR")) {
                    usuario = new Lector(fila.getInt("id_usuario"), fila.getString("documento"),
                            fila.getString("nombres"), fila.getString("apellidos"), fila.getString("correo"), fila.getString("codigo"));
                } else {
                    usuario = new Administrador(fila.getInt("id_usuario"), fila.getString("documento"),
                            fila.getString("nombres"), fila.getString("apellidos"), fila.getString("correo"), fila.getString("codigo"));
                }
                if (fila.getInt("activo") == 0) usuario.desactivar();
                usuarios.add(usuario);
            }
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
        return usuarios;
    }

    public void insertar(Connection conexion, Usuario usuario) {
        String rol;
        String codigo;
        if (usuario instanceof Lector) {
            rol = "LECTOR";
            codigo = ((Lector) usuario).getCodigoLector();
        } else {
            rol = "ADMINISTRADOR";
            codigo = ((Administrador) usuario).getCodigoAdministrador();
        }
        ConexionBD.cambiarUnaFila(conexion,
                "INSERT INTO usuarios (id_usuario, rol, documento, nombres, apellidos, correo, activo, codigo) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                usuario.getIdUsuario(), rol, usuario.getDocumento(), usuario.getNombres(),
                usuario.getApellidos(), usuario.getCorreo(), usuario.getActivo() ? 1 : 0, codigo);
    }

    public void actualizar(Connection conexion, int id, String nombres, String apellidos, String correo) {
        ConexionBD.cambiarUnaFila(conexion,
                "UPDATE usuarios SET nombres = ?, apellidos = ?, correo = ? WHERE id_usuario = ?",
                nombres, apellidos, correo, id);
    }

    public void desactivar(Connection conexion, int id) {
        ConexionBD.cambiarUnaFila(conexion, "UPDATE usuarios SET activo = 0 WHERE id_usuario = ?", id);
    }
}
