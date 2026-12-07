import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

public class PersistenciaPrestamos {
    public void importar(Connection conexion, File carpeta) {
        String[] nombres = {"prestamos.txt", "detalles.txt", "penalizaciones.txt"};
        int[] columnas = {4, 7, 6};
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
        String sinDetalle = "SELECT p.id_prestamo FROM prestamos p "
                + "WHERE NOT EXISTS (SELECT 1 FROM detalles_prestamo d WHERE d.id_prestamo = p.id_prestamo)";
        if (existe(conexion, sinDetalle)) throw new ConexionBD.ErrorBD("Hay un préstamo importado sin detalles.");
    }

    private void insertar(Connection conexion, int archivo, String[] c) {
        int id = Integer.parseInt(c[0]);
        if (archivo == 0) {
            int lector = Integer.parseInt(c[2]);
            int admin = Integer.parseInt(c[3]);
            validarRol(conexion, lector, "LECTOR");
            validarRol(conexion, admin, "ADMINISTRADOR");
            ConexionBD.cambiarUnaFila(conexion,
                    "INSERT INTO prestamos (id_prestamo, fecha_prestamo, id_lector, id_admin_registro) VALUES (?, ?, ?, ?)",
                    id, LocalDate.parse(c[1]).toString(), lector, admin);
        } else if (archivo == 1) {
            int prestamo = Integer.parseInt(c[1]);
            int ejemplar = Integer.parseInt(c[2]);
            LocalDate limite = LocalDate.parse(c[3]);
            LocalDate devolucion = c[4].isEmpty() ? null : LocalDate.parse(c[4]);
            Integer admin = c[5].isEmpty() ? null : Integer.valueOf(c[5]);
            if (devolucion == null) {
                if (admin != null || !c[6].isEmpty()
                        || !existe(conexion, "SELECT id_ejemplar FROM ejemplares WHERE id_ejemplar = ? AND estado = 'Prestado'", ejemplar)
                        || existe(conexion, "SELECT id_detalle FROM detalles_prestamo WHERE id_ejemplar = ? AND fecha_devolucion IS NULL", ejemplar)) {
                    throw new IllegalArgumentException("El detalle pendiente no coincide con el estado del ejemplar.");
                }
            } else {
                if (admin == null) throw new IllegalArgumentException("Falta el administrador de la devolución.");
                validarRol(conexion, admin, "ADMINISTRADOR");
            }
            String fechaAnterior = "SELECT id_prestamo FROM prestamos WHERE id_prestamo = ? AND fecha_prestamo > ?";
            if (existe(conexion, fechaAnterior, prestamo, limite.toString())
                    || (devolucion != null && existe(conexion, fechaAnterior, prestamo, devolucion.toString())))
                throw new IllegalArgumentException("Fecha anterior a la del préstamo.");
            ConexionBD.cambiarUnaFila(conexion, "INSERT INTO detalles_prestamo "
                    + "(id_detalle, id_prestamo, id_ejemplar, fecha_limite, fecha_devolucion, id_admin_devolucion, observacion) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)", id, prestamo, ejemplar, limite.toString(),
                    devolucion == null ? null : devolucion.toString(), admin, c[6]);
        } else {
            int detalle = Integer.parseInt(c[1]);
            int dias = Integer.parseInt(c[3]);
            if (dias <= 0 || !existe(conexion,
                    "SELECT id_detalle FROM detalles_prestamo WHERE id_detalle = ? AND fecha_devolucion IS NOT NULL", detalle)) {
                throw new IllegalArgumentException("La penalización requiere una devolución y días positivos.");
            }
            ConexionBD.cambiarUnaFila(conexion, "INSERT INTO penalizaciones "
                    + "(id_penalizacion, id_detalle, motivo, dias_retraso, monto, resuelta) VALUES (?, ?, ?, ?, ?, ?)",
                    id, detalle, c[2], dias, Dinero.mostrar(Dinero.leer(c[4])), ArchivoTexto.booleano(c[5]) ? 1 : 0);
        }
    }

    private void validarRol(Connection conexion, int id, String rol) {
        if (!existe(conexion, "SELECT id_usuario FROM usuarios WHERE id_usuario = ? AND rol = ?", id, rol))
            throw new IllegalArgumentException("El usuario " + id + " debe tener rol " + rol + ".");
    }

    private boolean existe(Connection conexion, String sql, Object... valores) {
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            for (int i = 0; i < valores.length; i++) consulta.setObject(i + 1, valores[i]);
            try (ResultSet fila = consulta.executeQuery()) {
                return fila.next();
            }
        } catch (SQLException error) {
            throw new ConexionBD.ErrorBD(error);
        }
    }
}
