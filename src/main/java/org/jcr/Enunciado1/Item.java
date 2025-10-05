package org.jcr.Enunciado1;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;

@Table(name="Item")
@Entity
@Data
public class Item {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(name = "descripcion", nullable = false, length = 200)
    private String descripcion;

    @Column(name = "precioUnitario", nullable = false, length = 120)
    private BigDecimal precioUnitario;

    @Column(name="Cantidad", nullable = false, length = 120)
    private int cantidad;


    @Transient
    public BigDecimal getSubtotal() {
        return precioUnitario.multiply(BigDecimal.valueOf(cantidad));
    }
}
