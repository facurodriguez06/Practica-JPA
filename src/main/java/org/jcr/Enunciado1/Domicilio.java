package org.jcr.Enunciado1;
import jakarta.persistence.*;
import lombok.*;

@Data
@Table(name = "domicilio")
@Entity
public class Domicilio {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    @Column(name = "calle", nullable = false, length = 125)
    private String calle;
    @Column(name = "ciudad", nullable = false, length = 80)
    private String ciudad;

}
