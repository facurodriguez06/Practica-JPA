package org.jcr;

import jakarta.persistence.*;
import org.jcr.Enunciado1.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

public class Main {

    public static void main(String[] args) {
        EntityManagerFactory emf = null;
        EntityManager em = null;

        try {
            emf = Persistence.createEntityManagerFactory("pruebaJpa_PU");
            em  = emf.createEntityManager();

            // =========================
            // LIMPIEZA INICIAL (respeta FKs)
            // =========================
            cleanAll(em);

            // ====== EJERCICIO 1: CRUD básico ======
            em.getTransaction().begin();
            Persona a = buildPersona("Lautaro", "Sosa", 20);
            Persona b = buildPersona("Facundo", "Rodríguez", 22);
            Persona c = buildPersona("Nicolás", "Díaz Ruiz", 21);
            em.persist(a);
            em.persist(b);
            em.persist(c);
            em.getTransaction().commit();

            // Read
            Persona recuperada = em.find(Persona.class, b.getId());

            // Update
            em.getTransaction().begin();
            recuperada.setNombre("Facundo Actualizado");
            recuperada.setEdad(23);
            em.getTransaction().commit();

            // Delete
            em.getTransaction().begin();
            Persona paraBorrar = em.find(Persona.class, c.getId());
            if (paraBorrar != null) em.remove(paraBorrar);
            em.getTransaction().commit();

            // ====== EJERCICIO 2A: OneToOne Persona ↔ Domicilio ======
            em.getTransaction().begin();
            Domicilio dom = new Domicilio();
            dom.setCalle("Cnel Rodriguez 5342");
            dom.setCiudad("Mendoza");

            Persona per = new Persona();
            per.setNombre("Lautaro Emanuel");
            per.setApellido("Sosa");
            per.setEdad(30);
            per.setDomicilio(dom); // cascade = PERSIST → guarda Domicilio también
            em.persist(per);
            em.getTransaction().commit();

            Long personaId  = per.getId();
            Long domicilioId = dom.getId();

            // orphanRemoval: cortar vínculo y borrar físicamente el domicilio
            em.getTransaction().begin();
            Persona reloaded = em.find(Persona.class, personaId);
            reloaded.setDomicilio(null);
            em.getTransaction().commit();

            Domicilio domCheck = em.find(Domicilio.class, domicilioId);
            System.out.println("¿Existe domicilio tras orphanRemoval? " + (domCheck != null ? "Sí" : "No")); // esperado: No

            // ====== EJERCICIO 2B: ManyToOne Empleado → Departamento ======
            em.getTransaction().begin();
            Departamento dptoVentas   = new Departamento(); dptoVentas.setNombre("Ventas");
            Departamento dptoFinanzas = new Departamento(); dptoFinanzas.setNombre("Finanzas");
            em.persist(dptoVentas);
            em.persist(dptoFinanzas);

            Empleado e1 = buildEmpleado("Juan",  dptoVentas);
            Empleado e2 = buildEmpleado("Ana",   dptoFinanzas);
            Empleado e3 = buildEmpleado("Jorge", dptoFinanzas);
            Empleado e4 = buildEmpleado("Raúl",  dptoVentas);
            em.persist(e1); em.persist(e2); em.persist(e3); em.persist(e4);
            em.getTransaction().commit();

            // JPQL (alias + campo correcto 'departamento')
            List<Empleado> emVentas = em.createQuery(
                            "SELECT e FROM Empleado e WHERE e.departamento.nombre = :nombreDepto", Empleado.class)
                    .setParameter("nombreDepto", "Ventas")
                    .getResultList();

            System.out.println("Empleados en Ventas:");
            for (Empleado e : emVentas) {
                System.out.println(" - [" + e.getId() + "] " + e.getNombre());
            }

            // ====== EJERCICIO 3A: OneToMany Factura ↔ Item ======
            em.getTransaction().begin();
            Item i1 = buildItem("Teclado mecánico", 2, new BigDecimal("89000.99"));
            Item i2 = buildItem("Procesador I9", 1, new BigDecimal("1000000.00"));
            Item i3 = buildItem("Monitor 27\"", 1, new BigDecimal("175000.00"));

            Factura f = new Factura();
            f.setCliente("Facundo Rodriguez");
            f.setFecha(LocalDate.now());
            f.addItem(i1);
            f.addItem(i2);
            f.addItem(i3);

            em.persist(f); // cascade = ALL en Factura.items → guarda los Items
            em.getTransaction().commit();

            Long facturaId = f.getId();

            // JOIN FETCH para traer items en una sola consulta
            Factura fDb = em.createQuery(
                            "SELECT f FROM Factura f JOIN FETCH f.items WHERE f.id = :id", Factura.class)
                    .setParameter("id", facturaId)
                    .getSingleResult();

            System.out.println("Factura #" + facturaId + " - Items: " + fDb.getItems().size());
            System.out.println("TOTAL = $" + fDb.getTotal());

            // ====== EJERCICIO 3B: ManyToMany Persona ↔ Curso ======
            em.getTransaction().begin();
            Curso c1c = buildCurso("Programación");
            Curso c2c = buildCurso("Base de Datos");
            Curso c3c = buildCurso("Automatización de IA");

            em.persist(c1c); em.persist(c2c); em.persist(c3c);

            // a y b siguen managed en este EM → NO volver a persistir
            a.addCurso(c1c);
            a.addCurso(c2c);
            b.addCurso(c3c);
            b.addCurso(c1c);

            em.getTransaction().commit();

            // JPQL: cursos de una persona
            List<Curso> cursosDeA = em.createQuery(
                            "SELECT c FROM Persona p JOIN p.cursos c WHERE p.id = :id", Curso.class)
                    .setParameter("id", a.getId())
                    .getResultList();

            System.out.println("Cursos de " + a.getNombre() + ": " +
                    cursosDeA.stream().map(Curso::getNombre).collect(Collectors.joining(", ")));

            // JOIN FETCH para traer Persona con cursos cargados
            Persona p1Fetch = em.createQuery(
                            "SELECT DISTINCT p FROM Persona p JOIN FETCH p.cursos WHERE p.id = :id", Persona.class)
                    .setParameter("id", a.getId())
                    .getSingleResult();

            System.out.println("JOIN FETCH → " + p1Fetch.getNombre() +
                    " tiene " + p1Fetch.getCursos().size() + " cursos cargados.");

        } catch (Exception ex) {
            // Diagnóstico rápido: imprime la causa raíz real
            Throwable root = ex;
            while (root.getCause() != null) root = root.getCause();
            System.err.println("\n=== ROOT CAUSE ===");
            root.printStackTrace();

            if (em != null && em.getTransaction().isActive()) em.getTransaction().rollback();
            // rethrow opcional
            // throw ex;
        } finally {
            if (em  != null && em.isOpen())  em.close();
            if (emf != null && emf.isOpen()) emf.close();
        }
    }

    // ----------------- Helpers -----------------

    private static Persona buildPersona(String nombre, String apellido, int edad) {
        Persona p = new Persona();
        p.setNombre(nombre);
        p.setApellido(apellido);
        p.setEdad(edad);
        return p;
    }

    private static Empleado buildEmpleado(String nombre, Departamento d) {
        Empleado e = new Empleado();
        e.setNombre(nombre);
        // usa el setter real de tu entidad (aquí 'departamento')
        e.setDepartamento(d);
        return e;
    }

    private static Item buildItem(String desc, int cant, BigDecimal precio) {
        Item it = new Item();
        it.setDescripcion(desc);
        it.setCantidad(cant);
        it.setPrecioUnitario(precio);
        return it;
    }

    private static Curso buildCurso(String nombre) {
        Curso c = new Curso();
        c.setNombre(nombre);
        return c;
    }

    // Limpieza total segura (orden correcto)
    private static void cleanAll(EntityManager em) {
        em.getTransaction().begin();

        // 1) Many-to-Many: borrar la tabla puente primero (usa el nombre real de @JoinTable)
        em.createNativeQuery("DELETE FROM persona_curso").executeUpdate();

        // 2) One-to-One: cortar FK Persona→Domicilio para no violar restricción
        em.createQuery("UPDATE Persona p SET p.domicilio = null").executeUpdate();

        // 3) One-to-Many: borrar hijos antes que padres
        em.createQuery("DELETE FROM Item").executeUpdate();      // hijo de Factura
        em.createQuery("DELETE FROM Factura").executeUpdate();

        // 4) Many-to-One: borrar dependientes antes que dueños
        em.createQuery("DELETE FROM Empleado").executeUpdate();  // depende de Departamento

        // 5) Sin dependencias: borrar resto
        em.createQuery("DELETE FROM Persona").executeUpdate();
        em.createQuery("DELETE FROM Departamento").executeUpdate();
        em.createQuery("DELETE FROM Domicilio").executeUpdate();
        em.createQuery("DELETE FROM Curso").executeUpdate();

        em.getTransaction().commit();
    }
}
