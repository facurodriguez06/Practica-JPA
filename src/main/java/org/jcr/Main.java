package org.jcr;

import jakarta.persistence.*;
import java.util.List;


import org.jcr.Enunciado1.*;


public class Main {

    public static void main(String[] args) {
        EntityManagerFactory emf = Persistence.createEntityManagerFactory("pruebaJpa_PU");
        EntityManager em = emf.createEntityManager();

        try {
            // Limpieza completa, respetando relaciones
            cleanAll(em);

            // ====== EJERCICIO 1: CRUD básico ======
            em.getTransaction().begin();
            Persona a = build("Lautaro", "Sosa", 20);
            Persona b = build("Facundo", "Rodríguez", 22);
            Persona c = build("Nicolás", "Díaz Ruiz", 21);
            em.persist(a); em.persist(b); em.persist(c);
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
            em.remove(paraBorrar);
            em.getTransaction().commit();

            // ====== EJERCICIO 2A: OneToOne Persona ↔ Domicilio ======
            em.getTransaction().begin();
            Domicilio dom = new Domicilio();
            dom.setCalle("CnelRodriguez 5342");
            dom.setCiudad("Mendoza");

            Persona per = new Persona();
            per.setNombre("Lautaro Emanuel");
            per.setApellido("Sosa");
            per.setEdad(30);
            per.setDomicilio(dom); // cascade=PERSIST → persiste el domicilio también
            em.persist(per);
            em.getTransaction().commit();

            Long personaId = per.getId();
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
            Departamento dptoVentas = new Departamento();   dptoVentas.setNombre("Ventas");
            Departamento dptoFinanzas = new Departamento(); dptoFinanzas.setNombre("Finanzas");
            em.persist(dptoVentas); em.persist(dptoFinanzas);

            Empleado e1 = empleado("Juan",  dptoVentas);
            Empleado e2 = empleado("Ana",   dptoFinanzas);
            Empleado e3 = empleado("Jorge", dptoFinanzas);
            Empleado e4 = empleado("Raúl",  dptoVentas);
            em.persist(e1); em.persist(e2); em.persist(e3); em.persist(e4);
            em.getTransaction().commit();

            // JPQL CORRECTA (alias + parámetro correcto)
            List<Empleado> emVentas = em.createQuery(
                            "SELECT e FROM Empleado e WHERE e.departamento.nombre = :nombreDepto",
                            Empleado.class
                    )
                    .setParameter("nombreDepto", "Ventas")
                    .getResultList();

            System.out.println("Empleados en Ventas:");
            for (Empleado e : emVentas) {
                System.out.println(" - [" + e.getId() + "] " + e.getNombre());
            }

        } catch (Exception ex) {
            ex.printStackTrace();
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
        } finally {
            em.close();
            emf.close();
        }
    }

    private static Persona build(String nombre, String apellido, int edad) {
        Persona p = new Persona();
        p.setNombre(nombre);
        p.setApellido(apellido);
        p.setEdad(edad);
        return p;
    }

    // Si tu entidad usa 'depto' como campo, el setter es setDepto(...)
    private static Empleado empleado(String nombre, Departamento d) {
        Empleado e = new Empleado();
        e.setNombre(nombre);
        // usa el setter que tenga tu entidad:
        // e.setDepto(d);        // si el campo se llama 'depto'
        e.setDepartamento(d);    // si el campo se llama 'departamento'
        return e;
    }

    // Limpieza total segura (bulk JPQL salteando cascadas)
    private static void cleanAll(EntityManager em) {
        em.getTransaction().begin();
        // 1) cortar relación Persona→Domicilio para no violar FK
        em.createQuery("UPDATE Persona p SET p.domicilio = null").executeUpdate();
        // 2) borrar dependientes primero
        em.createQuery("DELETE FROM Empleado").executeUpdate();
        em.createQuery("DELETE FROM Persona").executeUpdate();
        em.createQuery("DELETE FROM Domicilio").executeUpdate();
        em.createQuery("DELETE FROM Departamento").executeUpdate();
        em.getTransaction().commit();
    }
}
