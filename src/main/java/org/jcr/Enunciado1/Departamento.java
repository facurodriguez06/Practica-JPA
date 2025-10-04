package org.jcr.Enunciado1;
import jakarta.persistence.*;
import lombok.Data;
@Table(name="departamento")
@Entity
@Data
public class Departamento {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(name = "nombre", nullable = false, length = 125)
    private String nombre;

}
