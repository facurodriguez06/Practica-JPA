package org.jcr.Enunciado1;

import jakarta.persistence.*;
import lombok.Data;

@Table(name = "Curso")
@Entity
@Data
public class Curso {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(name = "nombre", nullable = true, length = 120)
    private String nombre;

}
