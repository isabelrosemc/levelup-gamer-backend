
package com.levelupgamer.backend.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "boletas")
public class Boleta {

    // ==========================================
    // IDENTIFICADOR DE LA BOLETA
    // ==========================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ==========================================
    // FECHA DE LA COMPRA
    // ==========================================

    @Column(nullable = false)
    private LocalDateTime fecha = LocalDateTime.now();

    // ==========================================
    // VALORES DE LA COMPRA
    // ==========================================

    @Column(nullable = false)
    private Integer subtotal;

    @Column(nullable = false)
    private Integer descuentoAplicado = 0;

    @Column(nullable = false)
    private Integer total;

    // ==========================================
    // INFORMACIÓN DEL DESPACHO
    // ==========================================

    @Column(name = "tipo_entrega", length = 20)
    private String tipoEntrega = "estandar";

    @Column(name = "costo_envio")
    private Integer costoEnvio = 0;

    // ==========================================
    // RELACIÓN CON EL USUARIO
    // ==========================================

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    // ==========================================
    // RELACIÓN CON LOS DETALLES DE LA COMPRA
    // ==========================================

    @OneToMany(
        mappedBy = "boleta",
        cascade = CascadeType.ALL,
        orphanRemoval = true
    )
    private List<DetalleBoleta> detalles = new ArrayList<>();

    // ==========================================
    // CONSTRUCTOR VACÍO
    // ==========================================

    public Boleta() {
    }

    // ==========================================
    // GETTERS Y SETTERS
    // ==========================================

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public void setFecha(LocalDateTime fecha) {
        this.fecha = fecha;
    }

    public Integer getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(Integer subtotal) {
        this.subtotal = subtotal;
    }

    public Integer getDescuentoAplicado() {
        return descuentoAplicado;
    }

    public void setDescuentoAplicado(Integer descuentoAplicado) {
        this.descuentoAplicado = descuentoAplicado;
    }

    public Integer getTotal() {
        return total;
    }

    public void setTotal(Integer total) {
        this.total = total;
    }

    public String getTipoEntrega() {
        return tipoEntrega;
    }

    public void setTipoEntrega(String tipoEntrega) {
        this.tipoEntrega = tipoEntrega;
    }

    public Integer getCostoEnvio() {
        return costoEnvio;
    }

    public void setCostoEnvio(Integer costoEnvio) {
        this.costoEnvio = costoEnvio;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public List<DetalleBoleta> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<DetalleBoleta> detalles) {
        this.detalles = detalles;
    }
}
