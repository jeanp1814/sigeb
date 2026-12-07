
public class Penalizacion {

    private int idPenalizacion;
    private String motivo;
    private int diasRetraso;
    private long monto;
    private boolean resuelta;

    public Penalizacion(int id, String motivo, int dias) {
        this(id, motivo, dias, 0L, false);
    }

    Penalizacion(int id, String motivo, int dias, long monto, boolean resuelta) {
        this.idPenalizacion = id;
        this.motivo = motivo;
        this.diasRetraso = dias;
        this.monto = monto;
        this.resuelta = resuelta;
    }

    public void calcularMonto(long tarifa) {
        monto = Dinero.multiplicar(tarifa, diasRetraso);
    }

    public void resolver() {
        resuelta = true;
    }

    public int getIdPenalizacion() {
        return idPenalizacion;
    }

    public String getMotivo() {
        return motivo;
    }

    public int getDiasRetraso() {
        return diasRetraso;
    }

    public boolean getResuelta() {
        return resuelta;
    }

    public long getMonto() {
        return monto;
    }
}
