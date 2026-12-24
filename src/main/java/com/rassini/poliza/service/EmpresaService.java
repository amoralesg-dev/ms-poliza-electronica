package com.rassini.poliza.service;

import com.rassini.poliza.dto.EmpresaDTO;

import java.util.List;

public interface EmpresaService {

    List<EmpresaDTO> listarEmpresas(Boolean activo, String search);
}
