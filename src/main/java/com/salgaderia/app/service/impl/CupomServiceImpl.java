package com.salgaderia.app.service.impl;

import com.salgaderia.app.dao.CupomDAO;
import com.salgaderia.app.dao.impl.CupomDAOImpl;
import com.salgaderia.app.service.CupomService;
import com.salgaderia.app.service.desconto.Cupom;
import com.salgaderia.app.util.ConnectionFactory;
import java.util.List;
import java.util.Objects;

public final class CupomServiceImpl implements CupomService {
    private final CupomDAO cupons;

    public CupomServiceImpl() { this(new CupomDAOImpl()); }

    public CupomServiceImpl(CupomDAO cupons) { this.cupons = Objects.requireNonNull(cupons); }

    @Override public List<Cupom> listarDisponiveis() {
        return ConnectionFactory.executarEmTransacao(cupons::listarAtivos);
    }
}
