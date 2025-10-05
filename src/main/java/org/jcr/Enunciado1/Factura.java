package org.jcr.Enunciado1;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Table(name= "factura")
@Entity
@Data
public class Factura {
@Id
@GeneratedValue(strategy = GenerationType.IDENTITY)
private long id;

@Column(name="Cliente", nullable = true, length = 120)
    private  String cliente;
@Column(name = "Fecha", nullable = false, length = 120)
    private LocalDate fecha;

@OneToMany(cascade = CascadeType.ALL, fetch = FetchType.LAZY)
@JoinColumn(name = "factura_id")
private List<Item> items = new ArrayList<>();

public void addItem(Item i) { items.add(i); }

    @Transient
    public BigDecimal getTotal() {
        return items.stream()
                .map(Item::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

}
