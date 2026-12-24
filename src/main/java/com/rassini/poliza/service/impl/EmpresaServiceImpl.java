package com.rassini.poliza.service.impl;

import com.rassini.poliza.dto.EmpresaDTO;
import com.rassini.poliza.entity.Empresa;
import com.rassini.poliza.repository.EmpresaRepository;
import com.rassini.poliza.service.EmpresaService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class EmpresaServiceImpl implements EmpresaService {

    private final EmpresaRepository empresaRepository;

    @Override
    @Transactional(readOnly = true)
    public List<EmpresaDTO> listarEmpresas(Boolean activo, String search) {
        String q = search != null ? search.trim().toLowerCase(Locale.ROOT) : "";
        List<Empresa> base = Boolean.TRUE.equals(activo)
                ? empresaRepository.findByActivoTrueOrderByClaveAsc()
                : empresaRepository.findAllByOrderByClaveAsc();

        return base.stream()
                .filter(e -> activo == null || activo.equals(e.getActivo()))
                .filter(e -> q.isEmpty()
                        || (e.getClave() != null && e.getClave().toLowerCase(Locale.ROOT).contains(q))
                        || (e.getRazonSocial() != null && e.getRazonSocial().toLowerCase(Locale.ROOT).contains(q))
                        || (e.getRfc() != null && e.getRfc().toLowerCase(Locale.ROOT).contains(q)))
                .map(this::toDto)
                .toList();
    }

    private EmpresaDTO toDto(Empresa e) {
        List<String> clasifs = e.getClasificaciones() == null
                ? List.of()
                : e.getClasificaciones().stream().sorted().toList();
        return EmpresaDTO.builder()
                .id(e.getId())
                .clave(e.getClave())
                .razonSocial(e.getRazonSocial())
                .rfc(e.getRfc())
                .businessUnitCode(e.getBusinessUnitCode())
                .activo(e.getActivo())
                .clasificaciones(clasifs)
                .build();
    }
}
