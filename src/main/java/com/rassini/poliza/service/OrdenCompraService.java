package com.rassini.poliza.service;

import com.rassini.poliza.dto.CrearOrdenCompraRequest;
import com.rassini.poliza.dto.OrdenCompraResponse;

public interface OrdenCompraService {

    OrdenCompraResponse crearOrdenCompra(CrearOrdenCompraRequest request, String actingUser);
}
