package org.example;

import Entidades.Ejemplar;
import Entidades.Libro;
import Entidades.Prestamo;
import Entidades.Usuario;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Scanner;

public class EjemploPrincipal {
    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);
        EntityManagerFactory emf = Persistence.createEntityManagerFactory("bibliotecahibernate");
        EntityManager em = emf.createEntityManager();

        menuIniciarSesion(sc, em);
    }

    private static void menuIniciarSesion(Scanner sc, EntityManager em) {
        while (true) {
            System.out.println("---Iniciar Sesión---");
            System.out.println("1. Comenzar");
            System.out.println("2. Salir");

            int opcion = sc.nextInt();
            sc.nextLine();

            switch (opcion) {
                case 1 -> iniciarSesion(sc, em);
                case 2 -> System.exit(0);
                default -> System.out.println("Opción inválida");
            }
        }
    }

    private static void iniciarSesion(Scanner sc, EntityManager em) {
        System.out.println("Correo electrónico:");
        String correo = sc.nextLine();

        if (!comprobarCorreo(em, correo)) {
            System.out.println("Correo no registrado");
            return;
        }

        Query q = em.createQuery("SELECT u FROM Usuario u WHERE u.email = :correo");
        q.setParameter("correo", correo);
        Usuario usuario = (Usuario) q.getSingleResult();

        System.out.println("Contraseña:");
        String password = sc.nextLine();

        if (!password.equals(usuario.getPassword())) {
            System.out.println("Contraseña incorrecta");
            return;
        }

        System.out.println("Bienvenido " + usuario.getNombre());

        if (usuario.getTipo().equals("administrador")) {
            menuPrincipalAdmin(sc, em, usuario);
        } else {
            menuPrincipalNormal(sc, em, usuario);
        }
    }

    private static void menuPrincipalAdmin(Scanner sc, EntityManager em, Usuario usuario) {
        while (true) {
            System.out.println("---MENÚ ADMIN---");
            System.out.println("1. Libros");
            System.out.println("2. Ejemplares");
            System.out.println("3. Usuarios");
            System.out.println("4. Préstamos");
            System.out.println("5. Salir");

            int numeroElegido = sc.nextInt();
            sc.nextLine();

            switch (numeroElegido) {
                case 1 -> menuLibros(sc, em);
                case 2 -> menuEjemplares(sc, em);
                case 3 -> menuUsuarios(sc, em);
                case 4 -> menuPrestamos(sc, em);
                case 5 -> System.exit(0);
                default -> System.out.println("Opción inválida");
            }
        }
    }

    private static void menuPrincipalNormal(Scanner sc, EntityManager em, Usuario usuario) {
        while (true) {
            System.out.println("---MENÚ USUARIO---");
            System.out.println("1. Ver mis préstamos");
            System.out.println("2. Salir");

            int numeroElegido = sc.nextInt();
            sc.nextLine();

            switch (numeroElegido) {
                case 1 -> verMisPrestamos(sc, em, usuario);
                case 2 -> {
                    System.out.println("Saliendo...");
                    return;
                }
                default -> System.out.println("Opción no válida");
            }
        }
    }

    private static void verMisPrestamos(Scanner sc, EntityManager em, Usuario usuario) {
        Query query = em.createQuery("SELECT p FROM Prestamo p WHERE p.usuario.id = :id");
        query.setParameter("id", usuario.getId());

        List<Prestamo> prestamos = query.getResultList();
        if (prestamos.isEmpty()) {
            System.out.println("No tienes préstamos activos");
            return;
        }

        System.out.println("--- MIS PRÉSTAMOS ---");
        for (Prestamo p : prestamos) {
            String titulo = p.getEjemplar().getIsbn().getTitulo();
            String devuelto;

            if (p.getFechaDevolucion() == null) {
                devuelto = "No devuelto";
            } else {
                devuelto = p.getFechaDevolucion().toString();
            }

            LocalDate limite = p.getFechaInicio().plusDays(15);

            System.out.println("ID: " + p.getId() +
                    "\n Libro: " + titulo +
                    "\n Inicio: " + p.getFechaInicio() +
                    "\n Límite: " + limite +
                    "\n Devuelto: " + devuelto + "\n");
        }
    }

    private static void menuLibros(Scanner sc, EntityManager em) {
        while (true) {
            System.out.println("--- MENÚ LIBROS ---");
            System.out.println("1. Registrar Libro");
            System.out.println("2. Ver stock de un libro");
            System.out.println("3. Volver");

            int numeroElegido = sc.nextInt();
            sc.nextLine();

            switch (numeroElegido) {
                case 1 -> registrarLibro(sc, em);
                case 2 -> mirarStockDeLibro(sc, em);
                case 3 -> {return;}
                default -> System.out.println("Opción inválida");
            }
        }
    }

    private static void registrarLibro(Scanner sc, EntityManager em) {
        System.out.println("Escribe el ISBN:");
        String isbn = sc.nextLine();

        if (existeIsbn(em, isbn)) {
            System.out.println("Ya existe un libro con este ISBN");
            return;
        }

        System.out.println("Título:");
        String titulo = sc.nextLine();
        System.out.println("Autor:");
        String autor = sc.nextLine();

        em.getTransaction().begin();
        Libro libro = new Libro(isbn, titulo, autor);
        em.persist(libro);
        em.getTransaction().commit();

        System.out.println("Libro registrado correctamente");
    }

    private static void mirarStockDeLibro(Scanner sc, EntityManager em) {
        System.out.println("Escribe el ISBN del libro:");
        String isbn = sc.nextLine();

        if (!existeIsbn(em, isbn)) {
            System.out.println("No existe un libro con este ISBN");
            return;
        }

        Long stock = contarEjemplaresPorIsbn(em, isbn);
        System.out.println("Stock disponible: " + stock);
    }

    private static void menuEjemplares(Scanner sc, EntityManager em) {
        while (true) {
            System.out.println("--- MENÚ EJEMPLARES ---");
            System.out.println("1. Registrar Ejemplar");
            System.out.println("2. Volver");

            int opcion = sc.nextInt();
            sc.nextLine();

            switch (opcion) {
                case 1 -> registrarEjemplares(sc, em);
                case 2 -> {
                    return;
                }
                default -> System.out.println("Opción inválida");
            }
        }
    }

    private static void registrarEjemplares(Scanner sc, EntityManager em) {
        System.out.println("ISBN del libro:");
        String isbn = sc.nextLine();
        Libro libro = em.find(Libro.class, isbn);

        if (libro == null) {
            System.out.println("El libro no existe");
            return;
        }

        System.out.println("Selecciona el estado:");
        System.out.println("1. Disponible");
        System.out.println("2. Prestado");
        System.out.println("3. Dañado");

        String estado;
        int opcion;

        try {
            opcion = Integer.parseInt(sc.nextLine());
        } catch (NumberFormatException e) {
            System.out.println("Opción inválida");
            return;
        }

        switch (opcion) {
            case 1 -> estado = "Disponible";
            case 2 -> estado = "Prestado";
            case 3 -> estado = "Dañado";
            default -> {
                System.out.println("Opción inválida");
                return;
            }
        }

        em.getTransaction().begin();
        Ejemplar ejemplar = new Ejemplar(libro, estado);
        em.persist(ejemplar);
        em.getTransaction().commit();

        System.out.println("Ejemplar registrado correctamente");
    }

    private static void menuUsuarios(Scanner sc, EntityManager em) {
        while (true) {
            System.out.println("--- MENÚ USUARIOS ---");
            System.out.println("1. Registrar Usuario");
            System.out.println("2. Penalizar Usuario");
            System.out.println("3. Volver");

            int opcion = sc.nextInt();
            sc.nextLine();

            switch (opcion) {
                case 1 -> registrarUsuarios(sc, em);
                case 2 -> registrarPenalizacion(sc, em);
                case 3 -> {
                    return;
                }
                default -> System.out.println("Opción inválida");
            }
        }
    }

    private static void registrarUsuarios(Scanner sc, EntityManager em) {
        System.out.println("DNI:");
        String dni = sc.nextLine();

        System.out.println("Nombre:");
        String nombre = sc.nextLine();

        System.out.println("Email:");
        String email = sc.nextLine();

        System.out.println("Password:");
        String password = sc.nextLine();

        System.out.println("Tipo 1. normal | 2. administrador");
        int eleccion = sc.nextInt();
        sc.nextLine();
        String tipo = (eleccion == 1) ? "normal" : "administrador";

        em.getTransaction().begin();
        Usuario u = new Usuario(dni, nombre, email, password, tipo);
        em.persist(u);
        em.getTransaction().commit();

        System.out.println("Usuario registrado correctamente");
    }

    private static void registrarPenalizacion(Scanner sc, EntityManager em) {
        System.out.println("ID Usuario:");
        int usuarioId = sc.nextInt();
        sc.nextLine();

        em.getTransaction().begin();

        Usuario u = em.find(Usuario.class, usuarioId);
        LocalDate hoy = LocalDate.now();
        LocalDate penalizacionActual = u.getPenalizacionHasta();
        LocalDate nuevaPenalizacion;

        if (penalizacionActual != null && penalizacionActual.isAfter(hoy)) {
            nuevaPenalizacion = penalizacionActual.plusDays(15);
        } else {
            nuevaPenalizacion = hoy.plusDays(15);
        }

        u.setPenalizacionHasta(nuevaPenalizacion);
        em.getTransaction().commit();

        System.out.println("Usuario penalizado hasta: " + nuevaPenalizacion);
    }

    private static void menuPrestamos(Scanner sc, EntityManager em) {
        while (true) {
            System.out.println("--- MENÚ PRÉSTAMOS ---");
            System.out.println("1. Registrar préstamo");
            System.out.println("2. Registrar devolución");
            System.out.println("3. Ver todos los préstamos");
            System.out.println("4. Volver");

            int opcion = sc.nextInt();
            sc.nextLine();

            switch (opcion) {
                case 1 -> registrarPrestamos(sc, em);
                case 2 -> registrarDevolucion(sc, em);
                case 3 -> verTodosPrestamos(em);
                case 4 -> {
                    return;
                }
                default -> System.out.println("Opción inválida");
            }
        }
    }

    private static void registrarPrestamos(Scanner sc, EntityManager em) {
        System.out.println("ID Usuario:");
        int usuarioId = sc.nextInt();
        sc.nextLine();
        Usuario u = em.find(Usuario.class, usuarioId);

        if (u == null) {
            System.out.println("Usuario no encontrado");
            return;
        }

        if (u.getPenalizacionHasta() != null && u.getPenalizacionHasta().isAfter(LocalDate.now())) {
            System.out.println("Este usuario tiene sanción");
            return;
        }

        System.out.println("ID Ejemplar:");
        int ejemplarId = sc.nextInt();
        sc.nextLine();
        Ejemplar e = em.find(Ejemplar.class, ejemplarId);

        if (e == null || !"Disponible".equals(e.getEstado())) {
            System.out.println("Ejemplar no disponible");
            return;
        }

        Query q = em.createQuery("SELECT p FROM Prestamo p WHERE p.usuario.id = :id AND p.fechaDevolucion IS NULL");
        q.setParameter("id", u.getId());
        if (q.getResultList().size() >= 3) {
            System.out.println("El usuario ya tiene 3 préstamos activos");
            return;
        }

        em.getTransaction().begin();
        e.setEstado("Prestado");
        Prestamo p = new Prestamo(u, e, LocalDate.now(), null);
        em.persist(p);
        em.getTransaction().commit();

        System.out.println("Préstamo registrado");
    }

    private static void registrarDevolucion(Scanner sc, EntityManager em) {
        System.out.println("ID Préstamo:");
        int prestamoId = sc.nextInt();
        sc.nextLine();

        Prestamo p = em.find(Prestamo.class, prestamoId);
        if (p == null || p.getFechaDevolucion() != null) {
            System.out.println("Préstamo inválido o ya devuelto");
            return;
        }

        em.getTransaction().begin();

        LocalDate hoy = LocalDate.now();
        p.setFechaDevolucion(hoy);

        Ejemplar e = p.getEjemplar();
        e.setEstado("Disponible");

        Usuario u = p.getUsuario();
        LocalDate fechaLimite = p.getFechaInicio().plusDays(15);

        if (hoy.isAfter(fechaLimite)) {
            LocalDate penalizacionActual = u.getPenalizacionHasta();
            LocalDate nuevaPenalizacion;

            if (penalizacionActual != null && penalizacionActual.isAfter(hoy)) {
                nuevaPenalizacion = penalizacionActual.plusDays(15);
            } else {
                nuevaPenalizacion = hoy.plusDays(15);
            }

            u.setPenalizacionHasta(nuevaPenalizacion);
        }

        em.getTransaction().commit();
        System.out.println("Devolución registrada correctamente");
    }

    private static void verTodosPrestamos(EntityManager em) {
        List<Prestamo> prestamos = em.createQuery("SELECT p FROM Prestamo p", Prestamo.class).getResultList();

        if (prestamos.isEmpty()) {
            System.out.println("No hay préstamos");
            return;
        }

        for (Prestamo p : prestamos) {
            System.out.println("ID: " + p.getId() +
                    " Usuario: " + p.getUsuario().getNombre() +
                    " Libro: " + p.getEjemplar().getIsbn().getTitulo() +
                    " Inicio: " + p.getFechaInicio() +
                    " Devuelto: " + p.getFechaDevolucion());
        }
    }

    private static boolean comprobarCorreo(EntityManager em, String correo) {
        Query q = em.createQuery("SELECT u FROM Usuario u WHERE u.email = :correo");
        q.setParameter("correo", correo);

        try {
            q.getSingleResult();
        } catch (NoResultException e) {
            return false;
        }
        return true;
    }

    private static boolean existeIsbn(EntityManager em, String isbn) {
        Query q = em.createQuery("SELECT l FROM Libro l WHERE l.isbn = :isbn");
        q.setParameter("isbn", isbn);
        try {
            q.getSingleResult();
        } catch (NoResultException e) {
            return false;
        }
        return true;
    }

    private static Long contarEjemplaresPorIsbn(EntityManager em, String isbn) {
        Query q = em.createQuery(
                "SELECT COUNT(e) FROM Ejemplar e WHERE e.isbn.isbn = :isbn AND e.estado = :estado"
        );
        q.setParameter("isbn", isbn);
        q.setParameter("estado", "Disponible");
        return (Long) q.getSingleResult();
    }
}
