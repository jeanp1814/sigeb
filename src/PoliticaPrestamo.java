import java.time.LocalDate;

public class PoliticaPrestamo {

    private int diasPrestamo;
    private int maximoEjemplaresActivos;
    private long penalizacionPorDia;
    private boolean bloquearPorPenalizacion;

    public PoliticaPrestamo(int diasPrestamo, int maximoEjemplaresActivos, long penalizacionPorDia, boolean bloquearPorPenalizacion) {
        this.diasPrestamo = diasPrestamo;
        this.maximoEjemplaresActivos = maximoEjemplaresActivos;
        this.penalizacionPorDia = penalizacionPorDia;
        this.bloquearPorPenalizacion = bloquearPorPenalizacion;
    }

    public LocalDate calcularFechaLimite(LocalDate inicio){
        return inicio.plusDays(diasPrestamo);
    }

    public void actualizarReglas(int dias, int maximo, long tarifa, boolean bloquear) {
        this.diasPrestamo = dias;
        this.maximoEjemplaresActivos = maximo;
        this.penalizacionPorDia = tarifa;
        this.bloquearPorPenalizacion = bloquear;
    }
    
    public int getDiasPrestamo() {
        return diasPrestamo;
    }

    public int getMaximoEjemplaresActivos() {
        return maximoEjemplaresActivos;
    }

    public long getPenalizacionPorDia() {
        return penalizacionPorDia;
    }

    public boolean getBloquearPorPenalizacion() {
        return bloquearPorPenalizacion;
    }
}
