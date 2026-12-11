-- @table assinaturas_clientes
CREATE TABLE IF NOT EXISTS `assinaturas_clientes` (
  `usuario_id` bigint unsigned NOT NULL,
  `plano_id` bigint unsigned NOT NULL,
  `valida_ate` date DEFAULT NULL,
  `desconto_vigente` decimal(5,2) NOT NULL DEFAULT '0.00',
  `cancelada` tinyint(1) NOT NULL DEFAULT '0',
  PRIMARY KEY (`usuario_id`),
  KEY `plano_id` (`plano_id`),
  CONSTRAINT `assinaturas_clientes_ibfk_1` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE CASCADE,
  CONSTRAINT `assinaturas_clientes_ibfk_2` FOREIGN KEY (`plano_id`) REFERENCES `planos_assinatura` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- @table avaliacoes
CREATE TABLE IF NOT EXISTS `avaliacoes` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `usuario_id` bigint unsigned NOT NULL,
  `produto_id` bigint unsigned NOT NULL,
  `nota` tinyint unsigned NOT NULL,
  `comentario` text COLLATE utf8mb4_unicode_ci,
  `resposta_admin` text COLLATE utf8mb4_unicode_ci,
  `criado_em` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `foto_url` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `usuario_id` (`usuario_id`),
  KEY `produto_id` (`produto_id`),
  CONSTRAINT `avaliacoes_ibfk_1` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `avaliacoes_ibfk_2` FOREIGN KEY (`produto_id`) REFERENCES `produtos` (`id`),
  CONSTRAINT `avaliacoes_chk_1` CHECK ((`nota` between 1 and 5))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- @table bairros_entrega
CREATE TABLE IF NOT EXISTS `bairros_entrega` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `nome` varchar(100) NOT NULL,
  `taxa_entrega` decimal(10,2) NOT NULL DEFAULT '0.00',
  `tempo_estimado_min` int unsigned NOT NULL DEFAULT '30',
  `ativo` tinyint(1) NOT NULL DEFAULT '1',
  PRIMARY KEY (`id`),
  UNIQUE KEY `nome` (`nome`),
  CONSTRAINT `bairros_entrega_chk_1` CHECK ((`taxa_entrega` >= 0)),
  CONSTRAINT `bairros_entrega_chk_2` CHECK ((`tempo_estimado_min` > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- @table categorias
CREATE TABLE IF NOT EXISTS `categorias` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `nome` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `descricao` text COLLATE utf8mb4_unicode_ci,
  `ativa` tinyint(1) NOT NULL DEFAULT '1',
  PRIMARY KEY (`id`),
  UNIQUE KEY `nome` (`nome`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- @table cliente_conquistas
CREATE TABLE IF NOT EXISTS `cliente_conquistas` (
  `usuario_id` bigint unsigned NOT NULL,
  `conquista_id` bigint unsigned NOT NULL,
  `desbloqueada_em` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`usuario_id`,`conquista_id`),
  KEY `conquista_id` (`conquista_id`),
  CONSTRAINT `cliente_conquistas_ibfk_1` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE CASCADE,
  CONSTRAINT `cliente_conquistas_ibfk_2` FOREIGN KEY (`conquista_id`) REFERENCES `conquistas` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- @table cliente_favoritos
CREATE TABLE IF NOT EXISTS `cliente_favoritos` (
  `cliente_id` bigint unsigned NOT NULL,
  `produto_id` bigint unsigned NOT NULL,
  PRIMARY KEY (`cliente_id`,`produto_id`),
  KEY `produto_id` (`produto_id`),
  CONSTRAINT `cliente_favoritos_ibfk_1` FOREIGN KEY (`cliente_id`) REFERENCES `contatos` (`id`) ON DELETE CASCADE,
  CONSTRAINT `cliente_favoritos_ibfk_2` FOREIGN KEY (`produto_id`) REFERENCES `produtos` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- @table cliente_pontos_lotes
CREATE TABLE IF NOT EXISTS `cliente_pontos_lotes` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `cliente_id` bigint unsigned NOT NULL,
  `pedido_id` bigint unsigned NOT NULL,
  `pontos_disponiveis` bigint unsigned NOT NULL,
  `expira_em` datetime NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `pedido_id` (`pedido_id`),
  KEY `idx_lotes_consumo` (`cliente_id`,`expira_em`,`id`),
  CONSTRAINT `cliente_pontos_lotes_ibfk_1` FOREIGN KEY (`cliente_id`) REFERENCES `contatos` (`id`) ON DELETE CASCADE,
  CONSTRAINT `cliente_pontos_lotes_ibfk_2` FOREIGN KEY (`pedido_id`) REFERENCES `pedidos` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- @table cliente_pontos_resgates
CREATE TABLE IF NOT EXISTS `cliente_pontos_resgates` (
  `pedido_id` bigint unsigned NOT NULL,
  `lote_id` bigint unsigned NOT NULL,
  `pontos` int unsigned NOT NULL,
  PRIMARY KEY (`pedido_id`,`lote_id`),
  KEY `lote_id` (`lote_id`),
  CONSTRAINT `cliente_pontos_resgates_ibfk_1` FOREIGN KEY (`pedido_id`) REFERENCES `pedidos` (`id`) ON DELETE CASCADE,
  CONSTRAINT `cliente_pontos_resgates_ibfk_2` FOREIGN KEY (`lote_id`) REFERENCES `cliente_pontos_lotes` (`id`) ON DELETE CASCADE,
  CONSTRAINT `cliente_pontos_resgates_chk_1` CHECK ((`pontos` > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- @table comanda_atendimentos
CREATE TABLE IF NOT EXISTS `comanda_atendimentos` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `mesa_id` bigint unsigned NOT NULL,
  `aberto_em` datetime NOT NULL,
  `fechado_em` datetime DEFAULT NULL,
  `pedido_id` bigint unsigned DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `mesa_id` (`mesa_id`),
  KEY `pedido_id` (`pedido_id`),
  CONSTRAINT `comanda_atendimentos_ibfk_1` FOREIGN KEY (`mesa_id`) REFERENCES `comandas_mesa` (`id`),
  CONSTRAINT `comanda_atendimentos_ibfk_2` FOREIGN KEY (`pedido_id`) REFERENCES `pedidos` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- @table comanda_itens
CREATE TABLE IF NOT EXISTS `comanda_itens` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `atendimento_id` bigint unsigned NOT NULL,
  `produto_id` bigint unsigned NOT NULL,
  `quantidade` decimal(12,3) NOT NULL,
  `preco_unitario` decimal(10,2) NOT NULL,
  `custo_unitario` decimal(10,2) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `atendimento_id` (`atendimento_id`),
  KEY `produto_id` (`produto_id`),
  CONSTRAINT `comanda_itens_ibfk_1` FOREIGN KEY (`atendimento_id`) REFERENCES `comanda_atendimentos` (`id`),
  CONSTRAINT `comanda_itens_ibfk_2` FOREIGN KEY (`produto_id`) REFERENCES `produtos` (`id`),
  CONSTRAINT `comanda_itens_chk_1` CHECK ((`quantidade` > 0)),
  CONSTRAINT `comanda_itens_chk_2` CHECK ((`preco_unitario` >= 0)),
  CONSTRAINT `comanda_itens_chk_3` CHECK ((`custo_unitario` >= 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- @table comanda_pagamentos_parciais
CREATE TABLE IF NOT EXISTS `comanda_pagamentos_parciais` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `atendimento_id` bigint unsigned NOT NULL,
  `item_id` bigint unsigned DEFAULT NULL,
  `quantidade` decimal(12,3) DEFAULT NULL,
  `pessoa` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `forma_pagamento` enum('DINHEIRO','PIX','CARTAO','CARTAO_CREDITO','CARTAO_DEBITO') COLLATE utf8mb4_unicode_ci NOT NULL,
  `valor` decimal(10,2) NOT NULL,
  `criado_em` datetime NOT NULL,
  PRIMARY KEY (`id`),
  KEY `atendimento_id` (`atendimento_id`),
  KEY `item_id` (`item_id`),
  CONSTRAINT `comanda_pagamentos_parciais_ibfk_1` FOREIGN KEY (`atendimento_id`) REFERENCES `comanda_atendimentos` (`id`),
  CONSTRAINT `comanda_pagamentos_parciais_ibfk_2` FOREIGN KEY (`item_id`) REFERENCES `comanda_itens` (`id`),
  CONSTRAINT `comanda_pagamentos_parciais_chk_1` CHECK ((`valor` > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- @table comandas_mesa
CREATE TABLE IF NOT EXISTS `comandas_mesa` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `numero` int NOT NULL,
  `nome` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` enum('LIVRE','OCUPADA') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'LIVRE',
  PRIMARY KEY (`id`),
  UNIQUE KEY `numero` (`numero`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- @table configuracao_loja
CREATE TABLE IF NOT EXISTS `configuracao_loja` (
  `id` tinyint NOT NULL,
  `aberta_manualmente` tinyint(1) NOT NULL DEFAULT '1',
  `horario_abertura` time NOT NULL DEFAULT '08:00:00',
  `horario_fechamento` time NOT NULL DEFAULT '23:00:00',
  `respeitar_horario_automatico` tinyint(1) NOT NULL DEFAULT '1',
  `pedido_minimo_entrega` decimal(10,2) NOT NULL DEFAULT '20.00',
  `modo_chuva_ativo` tinyint(1) NOT NULL DEFAULT '0',
  `acrescimo_tempo_chuva_min` int unsigned NOT NULL DEFAULT '15',
  `acrescimo_taxa_chuva` decimal(10,2) NOT NULL DEFAULT '2.00',
  `cardapio_inicial_aplicado` tinyint(1) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  CONSTRAINT `ck_loja_pedido_minimo` CHECK ((`pedido_minimo_entrega` >= 0)),
  CONSTRAINT `configuracao_loja_chk_1` CHECK ((`id` = 1)),
  CONSTRAINT `configuracao_loja_chk_2` CHECK (((`horario_abertura` >= '00:00:00') and (`horario_abertura` < '24:00:00') and (`horario_fechamento` >= '00:00:00') and (`horario_fechamento` < '24:00:00') and (`horario_abertura` <> `horario_fechamento`))),
  CONSTRAINT `configuracao_loja_chk_3` CHECK ((`acrescimo_taxa_chuva` >= 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- @table conquistas
CREATE TABLE IF NOT EXISTS `conquistas` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `codigo` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL,
  `nome` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `descricao` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `codigo` (`codigo`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- @table contatos
CREATE TABLE IF NOT EXISTS `contatos` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `tipo` enum('CLIENTE','FORNECEDOR') COLLATE utf8mb4_unicode_ci NOT NULL,
  `nome` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `telefone` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `email` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `documento` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `endereco` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `observacoes` text COLLATE utf8mb4_unicode_ci,
  `whatsapp` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `ponto_referencia` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nome_empresa` varchar(150) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `categoria_insumo` enum('FARINHA','OLEO','FRANGO','QUEIJO','EMBALAGENS','BEBIDAS','OUTROS') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `prazo_entrega_dias` int unsigned DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- @table cupons
CREATE TABLE IF NOT EXISTS `cupons` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `codigo` varchar(40) COLLATE utf8mb4_unicode_ci NOT NULL,
  `percentual` decimal(5,2) NOT NULL,
  `valor_minimo` decimal(10,2) NOT NULL DEFAULT '0.00',
  `ativo` tinyint(1) NOT NULL DEFAULT '1',
  `usuario_exclusivo_id` bigint unsigned DEFAULT NULL,
  `valido_ate` datetime DEFAULT NULL,
  `brinde_descricao` varchar(150) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `beneficio` enum('PERCENTUAL','FRETE','BRINDE','PONTOS_DOBRO') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PERCENTUAL',
  `valor_beneficio` decimal(10,2) NOT NULL DEFAULT '0.00',
  `usado_pedido_id` bigint unsigned DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `codigo` (`codigo`),
  KEY `usuario_exclusivo_id` (`usuario_exclusivo_id`),
  KEY `usado_pedido_id` (`usado_pedido_id`),
  CONSTRAINT `cupons_ibfk_1` FOREIGN KEY (`usuario_exclusivo_id`) REFERENCES `usuarios` (`id`) ON DELETE CASCADE,
  CONSTRAINT `chk_cupom_percentual` CHECK ((((`beneficio` = _utf8mb4'PERCENTUAL') and (`percentual` > 0) and (`percentual` <= 100)) or ((`beneficio` <> _utf8mb4'PERCENTUAL') and (`percentual` = 0)))),
  CONSTRAINT `cupons_chk_2` CHECK ((`valor_minimo` >= 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- @table entregadores
CREATE TABLE IF NOT EXISTS `entregadores` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `nome` varchar(100) NOT NULL,
  `telefone` varchar(30) DEFAULT NULL,
  `placa_veiculo` varchar(10) DEFAULT NULL,
  `ativo` tinyint(1) NOT NULL DEFAULT '1',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- @table mensalidades_clube
CREATE TABLE IF NOT EXISTS `mensalidades_clube` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `usuario_id` bigint unsigned NOT NULL,
  `plano_id` bigint unsigned NOT NULL,
  `valor` decimal(10,2) NOT NULL,
  `desconto_percentual` decimal(5,2) NOT NULL,
  `status` enum('PENDENTE','CONFIRMADA','CANCELADA') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDENTE',
  `solicitada_em` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `confirmada_em` datetime DEFAULT NULL,
  `confirmada_por` bigint unsigned DEFAULT NULL,
  `periodo_ate` date DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `plano_id` (`plano_id`),
  KEY `confirmada_por` (`confirmada_por`),
  KEY `usuario_id` (`usuario_id`,`status`),
  CONSTRAINT `mensalidades_clube_ibfk_1` FOREIGN KEY (`usuario_id`) REFERENCES `assinaturas_clientes` (`usuario_id`) ON DELETE CASCADE,
  CONSTRAINT `mensalidades_clube_ibfk_2` FOREIGN KEY (`plano_id`) REFERENCES `planos_assinatura` (`id`),
  CONSTRAINT `mensalidades_clube_ibfk_3` FOREIGN KEY (`confirmada_por`) REFERENCES `usuarios` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- @table movimentacoes_estoque
CREATE TABLE IF NOT EXISTS `movimentacoes_estoque` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `produto_id` bigint unsigned NOT NULL,
  `tipo` enum('ENTRADA','SAIDA') COLLATE utf8mb4_unicode_ci NOT NULL,
  `quantidade` decimal(12,3) NOT NULL,
  `observacao` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `criado_em` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `fornecedor_id` bigint unsigned DEFAULT NULL,
  `motivo` enum('VENDA','LOTE','PERDA','AJUSTE') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `custo_unitario` decimal(10,2) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `produto_id` (`produto_id`),
  KEY `fk_mov_fornecedor` (`fornecedor_id`),
  CONSTRAINT `fk_mov_fornecedor` FOREIGN KEY (`fornecedor_id`) REFERENCES `contatos` (`id`),
  CONSTRAINT `movimentacoes_estoque_ibfk_1` FOREIGN KEY (`produto_id`) REFERENCES `produtos` (`id`),
  CONSTRAINT `movimentacoes_estoque_chk_1` CHECK ((`quantidade` > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- @table pedido_itens
CREATE TABLE IF NOT EXISTS `pedido_itens` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `pedido_id` bigint unsigned NOT NULL,
  `produto_id` bigint unsigned NOT NULL,
  `quantidade` decimal(12,3) NOT NULL,
  `preco_unitario` decimal(10,2) NOT NULL,
  `custo_unitario` decimal(10,2) DEFAULT NULL,
  `observacao_personalizada` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `grupo_personalizado` char(36) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `tipo_personalizacao` enum('COMBO','FOME_LEVE','FOME_DE_LEAO','COMBO_SIMPLES','CAIXA_25','CAIXA_40','CAIXA_60') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `restricoes_personalizadas` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `quantidade_baixada` decimal(12,3) DEFAULT NULL,
  `filtros_caixa` json DEFAULT NULL,
  `adicionais_resumo` text COLLATE utf8mb4_unicode_ci,
  `opcionais_ids` json DEFAULT NULL,
  `pontos_resgate` int DEFAULT NULL,
  `valor_resgate` decimal(10,2) NOT NULL DEFAULT '0.00',
  PRIMARY KEY (`id`),
  KEY `pedido_id` (`pedido_id`),
  KEY `produto_id` (`produto_id`),
  CONSTRAINT `pedido_itens_ibfk_1` FOREIGN KEY (`pedido_id`) REFERENCES `pedidos` (`id`),
  CONSTRAINT `pedido_itens_ibfk_2` FOREIGN KEY (`produto_id`) REFERENCES `produtos` (`id`),
  CONSTRAINT `pedido_itens_chk_1` CHECK ((`quantidade` > 0)),
  CONSTRAINT `pedido_itens_chk_2` CHECK ((`preco_unitario` >= 0)),
  CONSTRAINT `pedido_itens_chk_3` CHECK ((`pontos_resgate` > 0)),
  CONSTRAINT `pedido_itens_chk_4` CHECK ((`valor_resgate` >= 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- @table pedidos
CREATE TABLE IF NOT EXISTS `pedidos` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `usuario_id` bigint unsigned DEFAULT NULL,
  `contato_id` bigint unsigned DEFAULT NULL,
  `status` enum('PENDENTE','PREPARANDO','PRONTO','ENTREGUE','CANCELADO','SAIU_ENTREGA') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDENTE',
  `tipo_entrega` enum('RETIRADA','ENTREGA','LOCAL') COLLATE utf8mb4_unicode_ci NOT NULL,
  `endereco_entrega` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `criado_em` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `origem` enum('VITRINE','PDV','COMANDA') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'VITRINE',
  `forma_pagamento` enum('DINHEIRO','PIX','CARTAO_CREDITO','CARTAO_DEBITO','CARTAO','CARTAO_APP') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `valor_recebido` decimal(10,2) DEFAULT NULL,
  `troco` decimal(10,2) DEFAULT NULL,
  `desconto` decimal(10,2) NOT NULL DEFAULT '0.00',
  `estrategia_desconto` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'NENHUM',
  `cupom_codigo` varchar(40) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `agendado_para` datetime DEFAULT NULL,
  `roleta_liberada` tinyint(1) NOT NULL DEFAULT '0',
  `status_pagamento` enum('AGUARDANDO_PIX','PAGO','NA_ENTREGA','AGUARDANDO_CARTAO') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'NA_ENTREGA',
  `transacao_pix_id` varchar(100) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL,
  `pix_provedor` enum('MERCADO_PAGO','DEMO') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `pix_referencia` char(36) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL,
  `pix_pagador_email` varchar(254) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `pix_pagador_documento` varchar(14) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `pix_primeira_tentativa` datetime DEFAULT NULL,
  `pix_payload` varchar(1024) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `taxa_entrega` decimal(10,2) NOT NULL DEFAULT '0.00',
  `brinde_descricao` varchar(150) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nome_entregador` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `bairro_id` bigint unsigned DEFAULT NULL,
  `entregador_id` bigint unsigned DEFAULT NULL,
  `tempo_estimado_min` int unsigned DEFAULT NULL,
  `pago_em` datetime DEFAULT NULL,
  `frete_isento_vip` decimal(10,2) NOT NULL DEFAULT '0.00',
  PRIMARY KEY (`id`),
  UNIQUE KEY `transacao_pix_id` (`transacao_pix_id`),
  UNIQUE KEY `pix_referencia` (`pix_referencia`),
  KEY `usuario_id` (`usuario_id`),
  KEY `contato_id` (`contato_id`),
  KEY `status_pagamento` (`status_pagamento`,`pix_provedor`,`id`),
  KEY `bairro_id` (`bairro_id`),
  KEY `entregador_id` (`entregador_id`),
  KEY `idx_pedidos_pago_em` (`pago_em`),
  CONSTRAINT `pedidos_ibfk_1` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `pedidos_ibfk_2` FOREIGN KEY (`contato_id`) REFERENCES `contatos` (`id`),
  CONSTRAINT `pedidos_ibfk_3` FOREIGN KEY (`bairro_id`) REFERENCES `bairros_entrega` (`id`) ON DELETE SET NULL,
  CONSTRAINT `pedidos_ibfk_4` FOREIGN KEY (`entregador_id`) REFERENCES `entregadores` (`id`) ON DELETE SET NULL,
  CONSTRAINT `pedidos_chk_1` CHECK ((`tempo_estimado_min` > 0)),
  CONSTRAINT `pedidos_chk_2` CHECK ((`frete_isento_vip` >= 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- @table planos_assinatura
CREATE TABLE IF NOT EXISTS `planos_assinatura` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `nome` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `descricao` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL,
  `mensalidade` decimal(10,2) NOT NULL,
  `desconto_percentual` decimal(5,2) NOT NULL,
  `ativo` tinyint(1) NOT NULL DEFAULT '1',
  PRIMARY KEY (`id`),
  UNIQUE KEY `nome` (`nome`),
  CONSTRAINT `chk_plano_ativo_vip` CHECK (((0 = `ativo`) or ((`nome` = _utf8mb4'Clube VIP Ui K\'Fomi') and (`mensalidade` = 99.90) and (`desconto_percentual` = 15.00)))),
  CONSTRAINT `planos_assinatura_chk_1` CHECK ((`mensalidade` > 0)),
  CONSTRAINT `planos_assinatura_chk_2` CHECK (((`desconto_percentual` > 0) and (`desconto_percentual` <= 100)))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- @table produto_opcionais
CREATE TABLE IF NOT EXISTS `produto_opcionais` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `produto_id` bigint unsigned NOT NULL,
  `grupo_nome` varchar(100) NOT NULL,
  `nome` varchar(100) NOT NULL,
  `preco_adicional` decimal(10,2) NOT NULL DEFAULT '0.00',
  `gratis_ate_limite` smallint unsigned NOT NULL DEFAULT '0',
  `maximo_escolhas` smallint unsigned NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_opcional_nome` (`produto_id`,`grupo_nome`,`nome`),
  CONSTRAINT `produto_opcionais_ibfk_1` FOREIGN KEY (`produto_id`) REFERENCES `produtos` (`id`) ON DELETE CASCADE,
  CONSTRAINT `produto_opcionais_chk_1` CHECK ((`preco_adicional` >= 0)),
  CONSTRAINT `produto_opcionais_chk_2` CHECK (((`maximo_escolhas` > 0) and (`gratis_ate_limite` <= `maximo_escolhas`)))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- @table produtos
CREATE TABLE IF NOT EXISTS `produtos` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `categoria_id` bigint unsigned DEFAULT NULL,
  `nome` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `descricao` text COLLATE utf8mb4_unicode_ci,
  `preco_venda` decimal(10,2) NOT NULL,
  `custo_producao` decimal(10,2) NOT NULL DEFAULT '0.00',
  `estoque_atual` decimal(12,3) NOT NULL DEFAULT '0.000',
  `estoque_minimo` decimal(12,3) NOT NULL DEFAULT '0.000',
  `url_imagem` varchar(2048) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `tipo_combo` enum('COXINHA','PASTEL','EMPADA','ESFIHA','ACOMPANHAMENTO') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `recheio_combo` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `contem_queijo` tinyint(1) DEFAULT NULL,
  `contem_calabresa` tinyint(1) DEFAULT NULL,
  `assado_caixa` tinyint(1) NOT NULL DEFAULT '0',
  `disponivel_venda` tinyint(1) NOT NULL DEFAULT '1',
  `etiqueta_destaque` varchar(40) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `pontos_resgate` int DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `categoria_id` (`categoria_id`),
  CONSTRAINT `produtos_ibfk_1` FOREIGN KEY (`categoria_id`) REFERENCES `categorias` (`id`),
  CONSTRAINT `produtos_chk_1` CHECK ((`preco_venda` >= 0)),
  CONSTRAINT `produtos_chk_2` CHECK ((`custo_producao` >= 0)),
  CONSTRAINT `produtos_chk_3` CHECK ((`estoque_atual` >= 0)),
  CONSTRAINT `produtos_chk_4` CHECK ((`estoque_minimo` >= 0)),
  CONSTRAINT `produtos_chk_5` CHECK ((`pontos_resgate` > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- @table roleta_premios
CREATE TABLE IF NOT EXISTS `roleta_premios` (
  `pedido_id` bigint unsigned NOT NULL,
  `usuario_id` bigint unsigned NOT NULL,
  `premio` enum('PONTOS_20','CUPOM_7','PONTOS_50','CUPOM_10','BRINDE_MINI','FRETE_GRATIS','PONTOS_DOBRO','GIRO_EXTRA','SEM_PREMIO','CUPOM_15','COMBO_BRINDE') COLLATE utf8mb4_unicode_ci NOT NULL,
  `cupom_codigo` varchar(40) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `criado_em` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `vip` tinyint(1) NOT NULL DEFAULT '0',
  `premio_extra` enum('CUPOM_10','BRINDE_MINI','FRETE_GRATIS','PONTOS_DOBRO','SEM_PREMIO','CUPOM_15','COMBO_BRINDE') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`pedido_id`),
  KEY `usuario_id` (`usuario_id`),
  KEY `usuario_id_2` (`usuario_id`,`criado_em`),
  CONSTRAINT `roleta_premios_ibfk_1` FOREIGN KEY (`pedido_id`) REFERENCES `pedidos` (`id`) ON DELETE CASCADE,
  CONSTRAINT `roleta_premios_ibfk_2` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- @table usuarios
CREATE TABLE IF NOT EXISTS `usuarios` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `login` varchar(254) COLLATE utf8mb4_unicode_ci NOT NULL,
  `senha` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `perfil` enum('CLIENTE','ADMIN') COLLATE utf8mb4_unicode_ci NOT NULL,
  `criado_em` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `nome` varchar(150) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `ativo` tinyint(1) NOT NULL DEFAULT '1',
  `cliente_id` bigint unsigned DEFAULT NULL,
  `email` varchar(254) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `login` (`login`),
  UNIQUE KEY `uq_usuario_cliente` (`cliente_id`),
  UNIQUE KEY `email` (`email`),
  CONSTRAINT `fk_usuario_cliente` FOREIGN KEY (`cliente_id`) REFERENCES `contatos` (`id`),
  CONSTRAINT `chk_usuarios_login_email` CHECK (((`email` is null) or ((`perfil` = _utf8mb4'CLIENTE') and (cast(`login` as char charset binary) = cast(`email` as char charset binary)))))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

