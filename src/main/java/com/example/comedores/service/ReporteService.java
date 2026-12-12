package com.example.comedores.service;

import java.time.LocalDate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.comedores.config.Tiempo;
import com.example.comedores.dto.ResumenDTO;
import com.example.comedores.repository.BeneficiarioRepository;
import com.example.comedores.repository.ComedorRepository;
import com.example.comedores.repository.InsumoRepository;
import com.example.comedores.repository.RacionRepository;
import com.example.comedores.seguridad.ContextoSeguridad;

/** Indicadores para el panel y para medir el impacto social del sistema. */
@Service
public class ReporteService {

    private final ComedorRepository comedorRepository;
    private final BeneficiarioRepository beneficiarioRepository;
    private final RacionRepository racionRepository;
    private final InsumoRepository insumoRepository;
    private final ContextoSeguridad contexto;

    public ReporteService(ComedorRepository comedorRepository, BeneficiarioRepository beneficiarioRepository,
                          RacionRepository racionRepository, InsumoRepository insumoRepository,
                          ContextoSeguridad contexto) {
        this.comedorRepository = comedorRepository;
        this.beneficiarioRepository = beneficiarioRepository;
        this.racionRepository = racionRepository;
        this.insumoRepository = insumoRepository;
        this.contexto = contexto;
    }

    @Transactional(readOnly = true)
    public ResumenDTO resumen() {
        Long alcance = contexto.comedorParaLeer(null); // null = todos los comedores
        LocalDate hoy = Tiempo.hoy();
        LocalDate hace6 = hoy.minusDays(6);

        long comedores = alcance == null ? comedorRepository.countByActivoTrue() : 1;
        return new ResumenDTO(
                comedores,
                beneficiarioRepository.contarActivos(alcance),
                racionRepository.contarEntre(hoy, hoy, alcance),
                racionRepository.contarEntre(hace6, hoy, alcance),
                racionRepository.contarPersonasEntre(hace6, hoy, alcance),
                insumoRepository.contarBajoStock(alcance));
    }
}
