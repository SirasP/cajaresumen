package com.resumencaja;

import javafx.beans.property.*;


public class MovimientoCaja {
    private transient StringProperty fecha;
    private transient StringProperty tipo;
    private transient DoubleProperty monto;
    private transient StringProperty descripcion;
    private transient StringProperty usuario;

    // Constructor principal
    public MovimientoCaja(String fecha, String tipo, double monto, String descripcion, String usuario) {
        this.fecha = new SimpleStringProperty(fecha);
        this.tipo = new SimpleStringProperty(tipo);
        this.monto = new SimpleDoubleProperty(monto);
        this.descripcion = new SimpleStringProperty(descripcion);
        this.usuario = new SimpleStringProperty(usuario);
    }

    // Constructor vacío para Gson
    public MovimientoCaja() {
        this.fecha = new SimpleStringProperty();
        this.tipo = new SimpleStringProperty();
        this.monto = new SimpleDoubleProperty();
        this.descripcion = new SimpleStringProperty();
        this.usuario = new SimpleStringProperty();
    }

    public String getFecha() {
        return fecha.get();
    }

    public void setFecha(String fecha) {
        this.fecha.set(fecha);
    }

    public StringProperty fechaProperty() {
        return fecha;
    }

    public String getTipo() {
        return tipo.get();
    }

    public void setTipo(String tipo) {
        this.tipo.set(tipo);
    }

    public StringProperty tipoProperty() {
        return tipo;
    }

    public double getMonto() {
        return monto.get();
    }

    public void setMonto(double monto) {
        this.monto.set(monto);
    }

    public DoubleProperty montoProperty() {
        return monto;
    }

    public String getDescripcion() {
        return descripcion.get();
    }

    public void setDescripcion(String descripcion) {
        this.descripcion.set(descripcion);
    }

    public StringProperty descripcionProperty() {
        return descripcion;
    }

    public String getUsuario() {
        return usuario.get();
    }

    public void setUsuario(String usuario) {
        this.usuario.set(usuario);
    }

    public StringProperty usuarioProperty() {
        return usuario;
    }
}
