package com.example.comedores.mapper;

import java.time.LocalDateTime;

import com.example.comedores.dto.BeneficiarioDTO;
import com.example.comedores.dto.ComedorDTO;
import com.example.comedores.dto.InsumoDTO;
import com.example.comedores.dto.RacionDTO;
import com.example.comedores.dto.UsuarioDTO;
import com.example.comedores.model.Beneficiario;
import com.example.comedores.model.Comedor;
import com.example.comedores.model.Insumo;
import com.example.comedores.model.Racion;
import com.example.comedores.model.Usuario;

/** Convierte entidades en DTO. Los DTO nunca incluyen datos secretos (hash de clave, DNI completo). */
public final class Mapeador {

    private Mapeador() {
    }

    public static UsuarioDTO aDTO(Usuario u) {
        Comedor c = u.getComedor();
        boolean bloqueado = u.getBloqueadoHasta() != null && u.getBloqueadoHasta().isAfter(LocalDateTime.now());
        return new UsuarioDTO(u.getId(), u.getUsuario(), u.getCorreo(), u.getNombreCompleto(), u.getRol().name(),
                u.getEstado().name(), c == null ? null : c.getId(), c == null ? null : c.getNombre(), bloqueado,
                u.getUltimoAcceso(), u.getCreadoEn());
    }

    public static ComedorDTO aDTO(Comedor c) {
        return new ComedorDTO(c.getId(), c.getNombre(), c.getDireccion(), c.getDistrito(), c.getCapacidad(), c.isActivo());
    }

    /** El DNI llega ya enmascarado: el mapeador no conoce la clave de descifrado. */
    public static BeneficiarioDTO aDTO(Beneficiario b, String dniEnmascarado) {
        return new BeneficiarioDTO(b.getId(), b.getComedor().getId(), b.getComedor().getNombre(), b.getNombreCompleto(),
                dniEnmascarado, b.getCategoria().name(), b.isConsentimiento(), b.isActivo());
    }

    public static RacionDTO aDTO(Racion r) {
        return new RacionDTO(r.getId(), r.getComedor().getId(), r.getComedor().getNombre(), r.getBeneficiario().getId(),
                r.getBeneficiario().getNombreCompleto(), r.getFecha(), r.getTipo().name(), r.getRegistradoPor());
    }

    public static InsumoDTO aDTO(Insumo i) {
        boolean bajo = i.getStock().compareTo(i.getStockMinimo()) <= 0;
        return new InsumoDTO(i.getId(), i.getComedor().getId(), i.getComedor().getNombre(), i.getNombre(), i.getUnidad(),
                i.getStock(), i.getStockMinimo(), bajo);
    }
}
