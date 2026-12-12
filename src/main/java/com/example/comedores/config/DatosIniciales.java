package com.example.comedores.config;

import java.math.BigDecimal;
import java.security.SecureRandom;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.example.comedores.model.Comedor;
import com.example.comedores.model.EstadoUsuario;
import com.example.comedores.model.Insumo;
import com.example.comedores.model.Rol;
import com.example.comedores.model.Usuario;
import com.example.comedores.repository.ComedorRepository;
import com.example.comedores.repository.InsumoRepository;
import com.example.comedores.repository.UsuarioRepository;

/**
 * Al primer arranque crea la cuenta del administrador y, si se pide, datos de ejemplo FICTICIOS.
 * La clave del administrador viene de la variable APP_ADMIN_PASSWORD; si no existe se genera una
 * al azar y se muestra una sola vez en la consola (nunca hay una clave fija en el codigo).
 */
@Component
public class DatosIniciales implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);
    private static final String LETRAS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";

    private final UsuarioRepository usuarioRepository;
    private final ComedorRepository comedorRepository;
    private final InsumoRepository insumoRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminUsuario;
    private final String adminCorreo;
    private final String adminPassword;
    private final boolean cargarDemo;

    public DatosIniciales(UsuarioRepository usuarioRepository, ComedorRepository comedorRepository,
                          InsumoRepository insumoRepository, PasswordEncoder passwordEncoder,
                          @Value("${app.admin.usuario}") String adminUsuario,
                          @Value("${app.admin.correo}") String adminCorreo,
                          @Value("${app.admin.password}") String adminPassword,
                          @Value("${app.demo.datos}") boolean cargarDemo) {
        this.usuarioRepository = usuarioRepository;
        this.comedorRepository = comedorRepository;
        this.insumoRepository = insumoRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminUsuario = adminUsuario.trim().toLowerCase(java.util.Locale.ROOT);
        this.adminCorreo = adminCorreo;
        this.adminPassword = adminPassword;
        this.cargarDemo = cargarDemo;
    }

    @Override
    public void run(String... args) {
        crearAdministrador();
        if (cargarDemo) {
            crearDatosDemo();
        }
    }

    private void crearAdministrador() {
        if (usuarioRepository.existsByUsuario(adminUsuario)) {
            return;
        }
        boolean generada = adminPassword == null || adminPassword.isBlank();
        String clave = generada ? generarClave(16) : adminPassword;

        Usuario admin = new Usuario();
        admin.setUsuario(adminUsuario);
        admin.setCorreo(adminCorreo);
        admin.setNombreCompleto("Administrador del sistema");
        admin.setPasswordHash(passwordEncoder.encode(clave));
        admin.setRol(Rol.ADMIN);
        admin.setEstado(EstadoUsuario.ACTIVO);
        usuarioRepository.save(admin);

        if (generada) {
            log.warn("=====================================================================");
            log.warn(" CUENTA DE ADMINISTRADOR CREADA");
            log.warn(" usuario: {}   contrasena inicial: {}", adminUsuario, clave);
            log.warn(" Anotala ahora: no se volvera a mostrar. Cambiala al ingresar.");
            log.warn("=====================================================================");
        } else {
            log.info("Cuenta de administrador '{}' creada con la clave de APP_ADMIN_PASSWORD", adminUsuario);
        }
    }

    private void crearDatosDemo() {
        if (comedorRepository.count() > 0) {
            return;
        }
        // Zonas reales de la provincia de Huancayo (Junin). Los comedores son de PRUEBA: reemplazalos con los reales
        // desde el sistema (Comedores > Nuevo). No se cargan personas ni DNI de ejemplo: los datos personales reales
        // solo deben registrarse con el consentimiento de cada beneficiario.
        Comedor c1 = comedorRepository.save(new Comedor("Comedor Popular - Zona Ferrocarril", "Av. Ferrocarril (referencial)", "Huancayo", 80));
        Comedor c2 = comedorRepository.save(new Comedor("Comedor Popular - Zona Mariscal Castilla", "Av. Mariscal Castilla (referencial)", "El Tambo", 60));
        Comedor c3 = comedorRepository.save(new Comedor("Comedor Popular - Zona Evitamiento", "Av. Evitamiento (referencial)", "Chilca", 50));

        for (Comedor c : new Comedor[] { c1, c2, c3 }) {
            insumo(c, "Arroz", "kg", "40", "10");
            insumo(c, "Papa", "kg", "60", "20");
            insumo(c, "Menestras (lentejas)", "kg", "15", "8");
            insumo(c, "Aceite", "litros", "12", "5");
            insumo(c, "Quinua", "kg", "10", "4");
        }
        log.info("Datos iniciales cargados (3 comedores de prueba en Huancayo, El Tambo y Chilca)");
    }

    private void insumo(Comedor comedor, String nombre, String unidad, String stock, String minimo) {
        Insumo i = new Insumo();
        i.setComedor(comedor);
        i.setNombre(nombre);
        i.setUnidad(unidad);
        i.setStock(new BigDecimal(stock));
        i.setStockMinimo(new BigDecimal(minimo));
        insumoRepository.save(i);
    }

    private static String generarClave(int largo) {
        SecureRandom azar = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        // Garantiza mayuscula, minuscula y numero para cumplir la politica de contrasenas
        sb.append("Ab3");
        for (int i = sb.length(); i < largo; i++) {
            sb.append(LETRAS.charAt(azar.nextInt(LETRAS.length())));
        }
        return sb.toString();
    }
}
