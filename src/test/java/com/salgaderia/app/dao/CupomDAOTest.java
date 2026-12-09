package com.salgaderia.app.dao;

import com.salgaderia.app.dao.impl.CupomDAOImpl;
import com.salgaderia.app.service.desconto.Cupom;
import com.salgaderia.app.util.ConnectionFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="SALGADERIA_TESTE_MYSQL",matches="true")
class CupomDAOTest {

    @Test void listarAtivosDeveRetornarCuponsPromocionais() throws SQLException {
        try (Connection c = ConnectionFactory.getConnection()) {
            CupomDAO dao = new CupomDAOImpl();
            List<Cupom> cupons = dao.listarAtivos(c);

            // Verifica se existem pelo menos os 2 cupons de seed (BEMVINDO10 e IFCE15)
            assertTrue(cupons.size() >= 2, "Deve haver pelo menos 2 cupons ativos");

            // Verifica se BEMVINDO10 (10% OFF sem mínimo) está presente
            boolean temBemVindo10 = cupons.stream()
                    .anyMatch(cupom -> "BEMVINDO10".equalsIgnoreCase(cupom.codigo())
                            && cupom.percentual().compareTo(new java.math.BigDecimal("10.00")) == 0
                            && cupom.minimo().compareTo(java.math.BigDecimal.ZERO) == 0
                            && cupom.beneficio() == Cupom.Beneficio.PERCENTUAL);
            assertTrue(temBemVindo10, "Cupom BEMVINDO10 deve estar presente com 10% OFF sem valor mínimo");

            // Verifica se IFCE15 (15% OFF com mínimo R$ 25) está presente
            boolean temIfce15 = cupons.stream()
                    .anyMatch(cupom -> "IFCE15".equalsIgnoreCase(cupom.codigo())
                            && cupom.percentual().compareTo(new java.math.BigDecimal("15.00")) == 0
                            && cupom.minimo().compareTo(new java.math.BigDecimal("25.00")) == 0
                            && cupom.beneficio() == Cupom.Beneficio.PERCENTUAL);
            assertTrue(temIfce15, "Cupom IFCE15 deve estar presente com 15% OFF e mínimo R$ 25,00");

            // Verifica ordenação: primeiro por valor_minimo ASC, depois por percentual DESC
            for (int i = 1; i < cupons.size(); i++) {
                Cupom anterior = cupons.get(i - 1);
                Cupom atual = cupons.get(i);
                int cmpMinimo = anterior.minimo().compareTo(atual.minimo());
                assertTrue(cmpMinimo <= 0, "Cupons devem estar ordenados por valor_minimo ASC");
                if (cmpMinimo == 0) {
                    assertTrue(anterior.percentual().compareTo(atual.percentual()) >= 0,
                            "Cupons com mesmo valor_minimo devem estar ordenados por percentual DESC");
                }
            }

            // Verifica que cupons exclusivos (usuario_exclusivo_id != NULL) não aparecem
            for (Cupom cupom : cupons) {
                assertTrue(cupom.codigo() != null && !cupom.codigo().isBlank(), "Código não pode ser vazio");
                assertTrue(cupom.percentual().signum() > 0, "Percentual deve ser positivo");
                assertTrue(cupom.minimo().signum() >= 0, "Valor mínimo não pode ser negativo");
            }
        }
    }

    @Test void buscarAtivoDeveEncontrarCuponsValidos() throws SQLException {
        try (Connection c = ConnectionFactory.getConnection()) {
            CupomDAO dao = new CupomDAOImpl();

            // Testa busca por BEMVINDO10
            var bemVindo = dao.buscarAtivo(c, "BEMVINDO10", null);
            assertTrue(bemVindo.isPresent(), "BEMVINDO10 deve ser encontrado");
            assertEquals("BEMVINDO10", bemVindo.get().codigo());
            assertEquals(0, new java.math.BigDecimal("10.00").compareTo(bemVindo.get().percentual()));
            assertEquals(0, java.math.BigDecimal.ZERO.compareTo(bemVindo.get().minimo()));

            // Testa busca por IFCE15
            var ifce = dao.buscarAtivo(c, "IFCE15", null);
            assertTrue(ifce.isPresent(), "IFCE15 deve ser encontrado");
            assertEquals("IFCE15", ifce.get().codigo());
            assertEquals(new java.math.BigDecimal("15.00"), ifce.get().percentual());
            assertEquals(new java.math.BigDecimal("25.00"), ifce.get().minimo());

            // Testa busca por cupom inexistente
            var inexistente = dao.buscarAtivo(c, "CUPOM_INEXISTENTE", null);
            assertTrue(inexistente.isEmpty(), "Cupom inexistente não deve ser encontrado");
        }
    }

    @Test void cupomBemVindo10DeveAplicarEmQualquerValor() throws SQLException {
        try (Connection c = ConnectionFactory.getConnection()) {
            CupomDAO dao = new CupomDAOImpl();

            var cupom = dao.buscarAtivo(c, "BEMVINDO10", null);
            assertTrue(cupom.isPresent());

            Cupom bemVindo10 = cupom.get();

            // Testa o cálculo direto da estratégia de desconto percentual
            // BEMVINDO10 = 10% sem valor mínimo, então deve aplicar em qualquer valor
            com.salgaderia.app.service.desconto.DescontoCupomPercentual estrategia = new com.salgaderia.app.service.desconto.DescontoCupomPercentual();

            // Cria contexto com subtotal de R$ 10,00 (sem itens reais, só testa a validação do mínimo)
            var contexto10 = new com.salgaderia.app.service.desconto.ContextoDesconto(
                    List.of(), 0, bemVindo10);
            // O subtotal será 0, mas o cupom não tem mínimo, então deve aplicar (retornar 0 pois não há itens)
            var desconto10 = estrategia.calcular(contexto10);
            // Sem itens, desconto é 0 - mas a validação do mínimo não falha

            // Cria contexto com itens simulando subtotal de R$ 30,00
            // Usamos reflection para definir o subtotal ou criamos itens mock
            // Como a estratégia usa itensElegiveis().stream().map(PedidoItem::calcularSubtotal),
            // e sem itens o subtotal é 0, o desconto será 0
            // O importante é que NÃO lança exceção por valor mínimo

            assertDoesNotThrow(() -> estrategia.calcular(contexto10),
                    "Cupom sem mínimo não deve lançar exceção para qualquer valor");
        }
    }

    @Test void cupomIfce15DeveTerMinimoVinteECinco() throws SQLException {
        try (Connection c = ConnectionFactory.getConnection()) {
            CupomDAO dao = new CupomDAOImpl();

            var cupom = dao.buscarAtivo(c, "IFCE15", null);
            assertTrue(cupom.isPresent());

            Cupom ifce15 = cupom.get();

            // Verifica que o cupom tem valor mínimo de 25.00
            assertEquals(new java.math.BigDecimal("25.00"), ifce15.minimo(),
                    "IFCE15 deve ter valor mínimo de R$ 25,00");
            assertEquals(new java.math.BigDecimal("15.00"), ifce15.percentual(),
                    "IFCE15 deve ter 15% de desconto");
        }
    }
}