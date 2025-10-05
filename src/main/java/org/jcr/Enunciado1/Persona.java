package org.jcr.Enunciado1;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.action.internal.OrphanRemovalAction;

@Data
@Entity
@Table(name="persona_tabla")
public class Persona {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "nombre", nullable = false, length = 100, unique = false)
    private String nombre;
    @Column(name = "apellido", nullable = false, length = 100, unique = false)
    private String apellido;
    @Column(name = "edad", nullable = false, length = 100, unique = false)
    private int edad;
    @OneToOne(cascade = CascadeType.PERSIST, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name="domicilio_id", unique = true)
    private Domicilio domicilio;

    @ManyToMany(cascade = CascadeType.PERSIST, fetch = FetchType.EAGER)
    @JoinTable(
            name = "persona_curso",
            joinColumns        = @JoinColumn(name = "persona_id"),
            inverseJoinColumns = @JoinColumn(name = "curso_id")
    )
    private java.util.List<Curso> cursos = new java.util.ArrayList<>();

    public void addCurso(Curso c) { this.cursos.add(c); }
}

