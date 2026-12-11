package com.salgaderia.app.service;

import com.salgaderia.app.service.desconto.Cupom;
import java.util.List;

/** Consulta os cupons promocionais disponíveis para a vitrine. */
public interface CupomService {
    List<Cupom> listarDisponiveis();
}
