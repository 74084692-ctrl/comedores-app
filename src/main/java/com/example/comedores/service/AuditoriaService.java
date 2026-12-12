package com.example.comedores.service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.locks.ReentrantLock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.example.comedores.dto.AuditoriaDTO;
import com.example.comedores.dto.Pagina;
import com.example.comedores.dto.VerificacionAuditoriaDTO;
import com.example.comedores.model.Auditoria;
import com.example.comedores.repository.AuditoriaRepository;
import com.example.comedores.seguridad.ContextoSeguridad;
import com.example.comedores.seguridad.HashAuditoria;

/**
 * Bitacora de auditoria con cadena de hashes (INTEGRIDAD / no repudio).
 * Cada registro se guarda en su propia transaccion, dentro de un candado, para que la cadena
 * quede en orden aunque dos usuarios actuen a la vez (una sola instancia de la aplicacion).
 */
@Service
public class AuditoriaService {

    private static final Logger log = LoggerFactory.getLogger(AuditoriaService.class);

    private final AuditoriaRepository repo;
    private final ContextoSeguridad contexto;
    private final TransactionTemplate transaccionNueva;
    private final ReentrantLock candado = new ReentrantLock();

    public AuditoriaService(AuditoriaRepository repo, ContextoSeguridad contexto,
                            PlatformTransactionManager transactionManager) {
        this.repo = repo;
        this.contexto = contexto;
        this.transaccionNueva = new TransactionTemplate(transactionManager);
        this.transaccionNueva.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** Registra una accion hecha por el usuario que tiene la sesion abierta. */
    public void registrar(String accion, String entidad, Object entidadId, String detalle) {
        registrarComo(contexto.nombreUsuario(), accion, entidad, entidadId, detalle);
    }

    /** Registra una accion indicando el usuario (por ejemplo, un intento de login fallido). */
    public void registrarComo(String usuario, String accion, String entidad, Object entidadId, String detalle) {
        candado.lock();
        try {
            transaccionNueva.executeWithoutResult(status -> {
                String previo = repo.findFirstByOrderByIdDesc().map(Auditoria::getHash).orElse(HashAuditoria.GENESIS);

                Auditoria a = new Auditoria();
                a.setFecha(LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS));
                a.setUsuario(recortar(limpiar(usuario), 30));
                a.setAccion(recortar(accion, 40));
                a.setEntidad(recortar(entidad, 40));
                a.setEntidadId(entidadId == null ? null : recortar(String.valueOf(entidadId), 40));
                a.setDetalle(recortar(limpiar(detalle), 500));
                a.setIp(ipActual());
                a.setHashPrevio(previo);
                a.setHash(HashAuditoria.calcular(previo, a.getFecha(), a.getUsuario(), a.getAccion(),
                        a.getEntidad(), a.getEntidadId(), a.getDetalle(), a.getIp()));
                repo.save(a);
            });
        } catch (RuntimeException e) {
            // La auditoria no debe tumbar la operacion principal, pero el fallo queda en el log
            log.error("No se pudo registrar la auditoria de la accion {}", accion, e);
        } finally {
            candado.unlock();
        }
    }

    @Transactional(readOnly = true)
    public Pagina<AuditoriaDTO> listar(String accion, int pagina, int tamano) {
        String filtro = (accion == null || accion.isBlank()) ? null : accion.trim();
        Page<Auditoria> p = repo.buscar(filtro, PageRequest.of(Math.max(pagina, 0), Math.min(Math.max(tamano, 1), 100)));
        return new Pagina<>(p.getContent().stream().map(a -> new AuditoriaDTO(a.getId(), a.getFecha(),
                a.getUsuario(), a.getAccion(), a.getEntidad(), a.getEntidadId(), a.getDetalle(), a.getIp())).toList(),
                p.getNumber(), p.getSize(), p.getTotalElements());
    }

    /** Recorre toda la cadena y comprueba que ningun registro fue modificado ni eliminado. */
    @Transactional(readOnly = true)
    public VerificacionAuditoriaDTO verificarCadena() {
        String esperado = HashAuditoria.GENESIS;
        long revisados = 0;
        int numero = 0;
        Page<Auditoria> pagina;
        do {
            pagina = repo.findAllByOrderByIdAsc(PageRequest.of(numero++, 500));
            for (Auditoria a : pagina.getContent()) {
                String calculado = HashAuditoria.calcular(a.getHashPrevio(), a.getFecha(), a.getUsuario(),
                        a.getAccion(), a.getEntidad(), a.getEntidadId(), a.getDetalle(), a.getIp());
                if (!esperado.equals(a.getHashPrevio()) || !calculado.equals(a.getHash())) {
                    return new VerificacionAuditoriaDTO(false, revisados, a.getId());
                }
                esperado = a.getHash();
                revisados++;
            }
        } while (pagina.hasNext());
        return new VerificacionAuditoriaDTO(true, revisados, null);
    }

    private static String ipActual() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            return recortar(attrs.getRequest().getRemoteAddr(), 45);
        }
        return null;
    }

    // Evita que un texto del usuario falsifique lineas en la bitacora (inyeccion de logs)
    private static String limpiar(String texto) {
        return texto == null ? null : texto.replaceAll("[\\r\\n\\t]", " ");
    }

    private static String recortar(String texto, int max) {
        if (texto == null) {
            return null;
        }
        return texto.length() <= max ? texto : texto.substring(0, max);
    }
}
