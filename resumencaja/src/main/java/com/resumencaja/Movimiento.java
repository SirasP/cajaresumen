package com.resumencaja;

public class Movimiento {

    private String hora;
    private int id; // 👈 este es obligatorio para poder eliminar
    private String tipo;
    private String descripcion;
    private double monto;
    private String usuario;
    private String tipoDocumento;
    private String numeroDocumento;
    private String metodoPago;

    public Movimiento(int id, String hora, String tipo, String descripcion, double monto,
            String usuario, String tipoDocumento, String numeroDocumento, String metodoPago) {
        this.id = id;
        this.hora = hora;
        this.tipo = tipo;
        this.descripcion = descripcion;
        this.monto = monto;
        this.usuario = usuario;
        this.tipoDocumento = tipoDocumento;
        this.numeroDocumento = numeroDocumento;
        this.metodoPago = metodoPago;
    }

    public Movimiento() {
        // Constructor vacío necesario para Gson
    }

    public String getMetodoPago() {
        return metodoPago;
    }

    public int getId() {
        return id;
    }

    // Getters
    public String getTipoDocumento() {
        return tipoDocumento;
    }

    public String getNumeroDocumento() {
        return numeroDocumento;
    }

    public String getHora() {
        return hora;
    }

    public String getTipo() {
        return tipo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public double getMonto() {
        return monto;
    }

    public String getUsuario() {
        return usuario;
    }
}
