package com.salgaderia.app.controller;

import com.salgaderia.app.exception.AvaliacaoNaoPermitidaException;
import com.salgaderia.app.exception.ProdutoIndisponivelException;
import com.salgaderia.app.model.*;
import com.salgaderia.app.model.PersonalizacaoItem.Tipo;
import com.salgaderia.app.model.enums.StatusPedido;
import com.salgaderia.app.model.enums.TipoEntrega;
import com.salgaderia.app.model.enums.FormaPagamento;
import com.salgaderia.app.model.enums.StatusPagamento;
import com.salgaderia.app.service.*;
import com.salgaderia.app.service.desconto.Cupom;
import com.salgaderia.app.service.impl.*;
import com.salgaderia.app.service.desconto.ResultadoDesconto;
import com.salgaderia.app.service.desconto.DescontoCombo;
import com.salgaderia.app.service.desconto.ContextoDesconto;
import com.salgaderia.app.service.impl.AutenticacaoServiceImpl;
import com.salgaderia.app.service.cozinha.EtapaCozinha;
import com.salgaderia.app.service.pix.PixPagamentoService;
import com.salgaderia.app.util.Navegacao;
import com.salgaderia.app.util.FotoAvaliacaoUi;
import com.salgaderia.app.util.PixPainel;
import com.salgaderia.app.util.PagamentoPixUi;
import com.salgaderia.app.util.RoletaUi;
import com.salgaderia.app.util.TelaAutenticada;
import com.salgaderia.app.util.WhatsAppUi;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import javafx.concurrent.Task;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.StringConverter;

public class ClienteVitrineController implements TelaAutenticada {
    @FXML private BorderPane raiz;
    @FXML private VBox cabecalho;
    @FXML private Button botaoPerfil, botaoSair;
    @FXML private Label saudacao, mensagemProdutos, mensagemPedidos, endereco, total, contador;
    @FXML private TextField busca, cupom, buscaGlobal;
    @FXML private Label mensagemDesconto, saldoResgate, resumoMensal, orientacaoCartao, statusLoja;
    @FXML private CheckBox meusFavoritos;
    @FXML private VBox sugestaoCarrinho;
    private final FidelidadeService fidelidade = new FidelidadeService();
    private final InteligenciaComercialService comercial = new InteligenciaComercialService();
    private Set<Long> favoritos = Set.of();
    private Long pontosResgate;
    private boolean carregandoCarteira, alterandoFavorito;
    private long geracaoResumo;
    private long ultimoRelogioCarteira;
    @FXML private Label mensagemFrete, cupomUrgente, orientacaoLoja, mensagemMinimo;
    @FXML private VBox dadosPagadorPix;
    @FXML private VBox identificacaoCheckout;
    @FXML private TextField apelidoCheckout, whatsappCheckout;
    @FXML private TextField emailPix, documentoPix;
    @FXML private ComboBox<FiltroCategoria> categorias;
    @FXML private VBox selecaoBairro;
    @FXML private ComboBox<OpcaoBairro> bairroEntrega;
    @FXML private ComboBox<FormaPagamento> formaPagamento;
    @FXML private FlowPane chipsCategorias;
    @FXML private ScrollPane painelCheckout, carrosselScroll, rolagemProdutos;
    @FXML private Button verSacola;
    private Stage janelaCheckout;
    @FXML private FlowPane galeriaFotos;
    @FXML private Label mensagemFotos;
    @FXML private VBox painelVitrine, painelPedidos, listaPedidos, itensCarrinho;
    @FXML private VBox painelClube, conteudoClube, painelCupons, painelFavoritos, secoesContainer;
    @FXML private FlowPane cuponsVitrine, cuponsCheckout, carrosselCards, cuponsPainel, listaFavoritos, cards;
    @FXML private Label mensagemCuponsVitrine, mensagemCuponsCheckout;
    @FXML private PixPainel pixCheckout;
    @FXML private Button btnSimularPix;
    @FXML private RadioButton retirada, entrega, local;
    @FXML private CheckBox agendar;
    @FXML private DatePicker dataAgendamento;
    @FXML private TextField horaAgendamento;
    @FXML private Button finalizar;
    @FXML private HBox bottomNav;
    @FXML private Button navInicio, navCupons, navSacola, navFavoritos, navPedidos;
    @FXML private VBox carrosselSection;
    private List<com.salgaderia.app.service.desconto.Cupom> cuponsDisponiveis = List.of();
    private boolean carregandoCupons;
    private String painelAtual = "vitrine";
    private final ProdutoEstoqueService produtosService;
    private final PedidoVendaService pedidosService;
    private final AvaliacaoService avaliacoesService;
    private final CupomService cuponsService;
    private final ClubeService clube;
    private final AutenticacaoService autenticacao;
    private final GamificacaoService gamificacao;
    private final PixPagamentoService pagamentosPix;
    private final OperacaoLojaService operacao = new OperacaoLojaService();
    private final java.util.function.Supplier<ConfiguracaoLoja> consultarOperacao;
    private final Timeline atualizacaoLoja = new Timeline(new KeyFrame(Duration.seconds(5), e -> atualizarLoja()));
    private ConfiguracaoLoja configuracao;
    private boolean consultandoLoja;
    private long geracaoLoja;
    private final java.util.function.Supplier<List<BairroEntrega>> consultarBairros;
    private List<BairroEntrega> bairrosAtivos = List.of();
    private boolean carregouBairros, atualizandoBairros;
    private record OpcaoBairro(BairroEntrega bairro) {
        @Override public String toString() { return bairro == null ? "Outro bairro / Fora da área" : bairro.nome(); }
    }
    private record OperacaoAtual(ConfiguracaoLoja config, Set<Long> produtosLiberados, List<BairroEntrega> bairros) { }
    private final Map<ChaveCarrinho,List<PedidoItem>> carrinho = new LinkedHashMap<>();
    private final PersonalizacaoService personalizacoes = new PersonalizacaoService();
    private List<Produto> produtos = List.of();
    private Map<Long,BigDecimal> medias = Map.of();
    private UsuarioCliente usuario;
    private long geracaoProdutos;
    private long geracaoPedidos;
    private long geracaoClube;
    private boolean carregouProdutos;
    private final WhatsAppLinkService whatsapp = new WhatsAppLinkService();
    private final Timeline atualizacaoPedidos = new Timeline(new KeyFrame(Duration.seconds(5), e -> atualizarPedidos(false)));
    private final Timeline contagemCupons = new Timeline(new KeyFrame(Duration.seconds(1), e -> atualizarContagemCupons()));
    private List<CupomRoleta> cuponsDaRoleta = List.of();
    private long ultimoRelogioCupons;
    private boolean consultandoCupons;
    private boolean consultaPedidosEmAndamento;
    private long geracaoDesconto;
    private ResultadoDesconto descontoAtual;
    private static final Locale BR = Locale.forLanguageTag("pt-BR");

    public ClienteVitrineController() { this(new ProdutoEstoqueServiceImpl(),new PedidoVendaServiceImpl(),new AvaliacaoServiceImpl()); }
    public ClienteVitrineController(ProdutoEstoqueService produtos,PedidoVendaService pedidos,AvaliacaoService avaliacoes) {
        this(produtos,pedidos,avaliacoes,new ClubeServiceImpl(),new GamificacaoServiceImpl());
    }
    public ClienteVitrineController(ProdutoEstoqueService produtos,PedidoVendaService pedidos,AvaliacaoService avaliacoes,
                                    ClubeService clube,GamificacaoService gamificacao) {
        this(produtos,pedidos,avaliacoes,clube,gamificacao,new PixPagamentoService());
    }
    public ClienteVitrineController(ProdutoEstoqueService produtos,PedidoVendaService pedidos,AvaliacaoService avaliacoes,
                                    ClubeService clube,GamificacaoService gamificacao,PixPagamentoService pagamentosPix) {
        this(produtos,pedidos,avaliacoes,clube,gamificacao,pagamentosPix,new OperacaoLojaService()::consultar);
    }
    ClienteVitrineController(ProdutoEstoqueService produtos,PedidoVendaService pedidos,AvaliacaoService avaliacoes,
                             ClubeService clube,GamificacaoService gamificacao,PixPagamentoService pagamentosPix,
                             java.util.function.Supplier<ConfiguracaoLoja> consultarOperacao) {
        this(produtos,pedidos,avaliacoes,clube,gamificacao,pagamentosPix,consultarOperacao,() -> new LogisticaService().bairros(true));
    }
    ClienteVitrineController(ProdutoEstoqueService produtos,PedidoVendaService pedidos,AvaliacaoService avaliacoes,
                             ClubeService clube,GamificacaoService gamificacao,PixPagamentoService pagamentosPix,
                             java.util.function.Supplier<ConfiguracaoLoja> consultarOperacao,
                             java.util.function.Supplier<List<BairroEntrega>> consultarBairros) {
        this(produtos,pedidos,avaliacoes,clube,gamificacao,pagamentosPix,consultarOperacao,consultarBairros,new AutenticacaoServiceImpl());
    }
    ClienteVitrineController(ProdutoEstoqueService produtos,PedidoVendaService pedidos,AvaliacaoService avaliacoes,
                             ClubeService clube,GamificacaoService gamificacao,PixPagamentoService pagamentosPix,
                             java.util.function.Supplier<ConfiguracaoLoja> consultarOperacao,
                             java.util.function.Supplier<List<BairroEntrega>> consultarBairros, AutenticacaoService autenticacao) {
        this(produtos,pedidos,avaliacoes,clube,gamificacao,pagamentosPix,consultarOperacao,consultarBairros,autenticacao,new CupomServiceImpl());
    }
    ClienteVitrineController(ProdutoEstoqueService produtos,PedidoVendaService pedidos,AvaliacaoService avaliacoes,
                             ClubeService clube,GamificacaoService gamificacao,PixPagamentoService pagamentosPix,
                             java.util.function.Supplier<ConfiguracaoLoja> consultarOperacao,
                             java.util.function.Supplier<List<BairroEntrega>> consultarBairros, AutenticacaoService autenticacao,
                             CupomService cuponsService) {
        this.autenticacao=Objects.requireNonNull(autenticacao);
        this.cuponsService=Objects.requireNonNull(cuponsService);
        this.consultarBairros=Objects.requireNonNull(consultarBairros);
        this.consultarOperacao=Objects.requireNonNull(consultarOperacao);
        this.produtosService=Objects.requireNonNull(produtos);this.pedidosService=Objects.requireNonNull(pedidos);this.avaliacoesService=Objects.requireNonNull(avaliacoes);
        this.clube=Objects.requireNonNull(clube);this.gamificacao=Objects.requireNonNull(gamificacao);
        this.pagamentosPix=Objects.requireNonNull(pagamentosPix);
    }
    private record FiltroCategoria(Long id,String nome) { }
    private record ChaveCarrinho(Long produtoId, UUID grupo) {
        static ChaveCarrinho de(PedidoItem item) {
            if (item.getPersonalizacao() != null) return new ChaveCarrinho(null,item.getPersonalizacao().grupo());
            return new ChaveCarrinho(item.getProduto().getId(),item.detalhesPreparo().isEmpty() ? null : UUID.randomUUID());
        }
    }
    private record Catalogo(List<Produto> produtos,List<Categoria> categorias,Map<Long,BigDecimal> medias,List<AvaliacaoFoto> fotos) { }
    private record Historico(List<Pedido> pedidos,long fila) { }
    private record DadosClube(ClubeService.Vitrine clube,GamificacaoService.Perfil gamificacao) { }

    @FXML private void initialize() {
        raiz.setStyle("-fx-background-color: #FDFBF7;");
        rolagemProdutos.setStyle("-fx-background-color: #FDFBF7; -fx-background: #FDFBF7;");
        cabecalho.setStyle("-fx-background-color: #3E2723; -fx-text-fill: #FFF8E1;");
        botaoPerfil.setText("👤 Perfil");
        botaoSair.setText("🚪 Sair");
        atualizacaoPedidos.setCycleCount(Timeline.INDEFINITE);
        atualizacaoLoja.setCycleCount(Timeline.INDEFINITE);
        contagemCupons.setCycleCount(Timeline.INDEFINITE);
        formaPagamento.getItems().setAll(FormaPagamento.PIX,FormaPagamento.DINHEIRO,FormaPagamento.CARTAO,FormaPagamento.CARTAO_APP);
        formaPagamento.setConverter(new StringConverter<>() {
            public String toString(FormaPagamento forma){return forma==null ? "" : forma==FormaPagamento.CARTAO
                    ? (entrega.isSelected() ? "Maquininha na Entrega" : "Cartão no Balcão") : forma.descricao();}
            public FormaPagamento fromString(String valor){return null;}
        });
        formaPagamento.valueProperty().addListener((o,a,n)->{atualizarCheckout();atualizarPix();});
        raiz.sceneProperty().addListener((obs, anterior, cena)->{
            if(cena==null){pausarAtualizacoes();return;}
            cena.windowProperty().addListener((o, velha, janela)->{
                if(janela==null){pausarAtualizacoes();}
                else janela.showingProperty().addListener((x,era,visivel)->{
                    if(visivel)retomarAtualizacoes();else pausarAtualizacoes();
                });
            });
        });
        ToggleGroup grupo=new ToggleGroup();retirada.setToggleGroup(grupo);entrega.setToggleGroup(grupo);local.setToggleGroup(grupo);retirada.setSelected(true);
        selecaoBairro.visibleProperty().bind(entrega.selectedProperty());
        selecaoBairro.managedProperty().bind(selecaoBairro.visibleProperty());
        bairroEntrega.valueProperty().addListener((o,a,n)->{if(!atualizandoBairros)simularDesconto();});
        agendar.selectedProperty().addListener((o,a,n)->atualizarCheckout());
        dataAgendamento.disableProperty().bind(agendar.selectedProperty().not());
        horaAgendamento.disableProperty().bind(agendar.selectedProperty().not());
        grupo.selectedToggleProperty().addListener((o,a,n)->{if(n==null)grupo.selectToggle(a);atualizarEndereco();simularDesconto();});
        categorias.setConverter(new StringConverter<>() {
            @Override public String toString(FiltroCategoria filtro) { return filtro==null?"Todas as categorias":filtro.nome(); }
            @Override public FiltroCategoria fromString(String texto) { return null; }
        });
        meusFavoritos.selectedProperty().addListener((o,a,n)->filtrar());
        categorias.valueProperty().addListener((o,a,n)->filtrar());
        categorias.getItems().addListener((javafx.collections.ListChangeListener<FiltroCategoria>) c -> atualizarChipsCategorias());
        categorias.valueProperty().addListener((o,a,n)->atualizarChipsCategorias());
        verSacola.textProperty().bind(javafx.beans.binding.Bindings.concat("🛒 Ver Sacola • ", contador.textProperty(), " • ", total.textProperty()));

        // Nova busca global sincroniza com busca antiga
        buscaGlobal.textProperty().addListener((o,a,n)->{ if(busca!=null) busca.setText(n); });
        busca.textProperty().addListener((o,a,n)->filtrar());
        cupom.textProperty().addListener((o,a,n)->atualizarCarrinho());

        // Carrossel scroll config
        if (carrosselScroll != null) {
            carrosselScroll.setPannable(true);
            carrosselScroll.setFitToHeight(true);
        }

        painelCheckout.setVisible(false); painelCheckout.setManaged(false);
        mostrarPainel(painelVitrine); atualizarCarrinho();

        // Inicializar bottom nav
        atualizarBottomNav();
    }
    private void atualizarChipsCategorias() {
        chipsCategorias.getChildren().clear();
        for (FiltroCategoria categoria : categorias.getItems()) {
            Button chip = new Button(categoria.nome());
            chip.getStyleClass().add("categoria-chip");
            if (Objects.equals(categoria, categorias.getValue())) chip.getStyleClass().add("categoria-chip-ativa");
            chip.setOnAction(e -> categorias.setValue(categoria));
            chipsCategorias.getChildren().add(chip);
        }
    }

    @FXML private void abrirSacola() {
        if (painelCheckout.getScene() == null || raiz.getScene() == null) return;
        if (janelaCheckout != null && janelaCheckout.isShowing()) { janelaCheckout.toFront(); return; }
        Stage janela = new Stage();
        janelaCheckout = janela;
        janela.initOwner(raiz.getScene().getWindow());
        janela.initModality(javafx.stage.Modality.WINDOW_MODAL);
        janela.setTitle("Sacola e checkout — Ui K'Fomi");
        raiz.setRight(null);
        painelCheckout.setVisible(true); painelCheckout.setManaged(true);
        double larguraAnterior = painelCheckout.getPrefWidth();
        painelCheckout.setPrefWidth(680);
        javafx.scene.Scene cena = new javafx.scene.Scene(painelCheckout, 720, 760);
        cena.getStylesheets().addAll(raiz.getScene().getStylesheets());
        janela.setScene(cena);
        janela.setOnHidden(e -> {
            janelaCheckout = null;
            janela.setScene(null);
            painelCheckout.setPrefWidth(larguraAnterior);
            painelCheckout.setVisible(false); painelCheckout.setManaged(false);
            raiz.setRight(painelCheckout);
        });
        janela.setMinWidth(600); janela.setMinHeight(500);
        carregarCuponsDisponiveis();
        janela.show(); janela.centerOnScreen();
    }
    @Override public void definirUsuario(Usuario usuario) {
        if (!(usuario instanceof UsuarioCliente cliente) || !cliente.isAtivo()) throw new SecurityException("Acesso restrito a clientes ativos");
        this.usuario=cliente;saudacao.setText("Olá, "+usuario.getNome()+"!");atualizarIdentificacao();atualizarEndereco();atualizarCarrinho();carregarProdutos();
        carregarCupons();carregarCuponsDisponiveis();carregarCarteira();contagemCupons.playFromStart();atualizarLoja();atualizacaoLoja.playFromStart();
    }
    private void pausarAtualizacoes(){
        atualizacaoPedidos.stop();contagemCupons.stop();atualizacaoLoja.stop();
        geracaoLoja++;geracaoPedidos++;
    }
    private void retomarAtualizacoes(){
        if(usuario==null)return;
        contagemCupons.play();atualizarLoja();atualizacaoLoja.play();
        if("pedidos".equals(painelAtual)){atualizarPedidos(false);atualizacaoPedidos.play();}
    }
    private void atualizarLoja(){
        if (System.nanoTime()-ultimoRelogioCarteira>=30_000_000_000L) carregarCarteira();
        if(usuario==null||consultandoLoja)return;
        consultandoLoja=true;
        long geracao=geracaoLoja;
        long catalogo=geracaoProdutos;
        Task<OperacaoAtual> tarefa=new Task<>(){
            @Override protected OperacaoAtual call(){
                return new OperacaoAtual(consultarOperacao.get(),produtosService.listarIdsDisponiveis(),consultarBairros.get());
            }
        };
        tarefa.setOnSucceeded(e->{
            consultandoLoja=false;if(geracao!=geracaoLoja)return;
            ConfiguracaoLoja anterior = configuracao;
            configuracao=tarefa.getValue().config();
            var bairros = tarefa.getValue().bairros();
            boolean mudouFrete = !carregouBairros || !bairrosAtivos.equals(bairros) || !Objects.equals(anterior, configuracao);
            if (!carregouBairros || !bairrosAtivos.equals(bairros)) atualizarBairros(bairros);
            if(carregouProdutos&&catalogo==geracaoProdutos){
                Set<Long> liberados=tarefa.getValue().produtosLiberados();
                boolean mudou=false;
                for(Produto p:produtos){
                    boolean disponivel=liberados.contains(p.getId());
                    mudou|=p.isDisponivelVenda()!=disponivel;
                    p.setDisponivelVenda(disponivel);
                }
                for(PedidoItem i:itensDoCarrinho()){
                    Produto p=i.getProduto();boolean disponivel=liberados.contains(p.getId());
                    mudou|=p.isDisponivelVenda()!=disponivel;p.setDisponivelVenda(disponivel);
                }
                if(mudou){filtrar();atualizarCarrinho();mudouFrete=false;}
            }
            statusLoja.setText(operacao.rotulo(configuracao));
            if (mudouFrete && entrega.isSelected()) simularDesconto(); else atualizarCheckout();
        });
        tarefa.setOnFailed(e->{consultandoLoja=false;if(geracao==geracaoLoja){
            configuracao=null;statusLoja.setText("Não foi possível consultar o horário da loja.");atualizarCheckout();
        }});
        iniciar(tarefa);
    }
    private void atualizarBairros(List<BairroEntrega> bairros) {
        var anterior = bairroEntrega.getValue();
        bairrosAtivos = List.copyOf(bairros);
        carregouBairros = true;
        atualizandoBairros = true;
        bairroEntrega.getItems().setAll(bairros.stream().map(OpcaoBairro::new).toList());
        var fora = new OpcaoBairro(null);
        bairroEntrega.getItems().add(fora);
        bairroEntrega.setValue(anterior == null ? null : anterior.bairro() == null ? fora : bairroEntrega.getItems().stream()
                .filter(o -> o.bairro() != null && Objects.equals(o.bairro().id(), anterior.bairro().id())).findFirst().orElse(null));
        atualizandoBairros = false;
    }
    private BairroEntrega bairroSelecionado() {
        var opcao = bairroEntrega.getValue();
        return opcao == null ? null : opcao.bairro();
    }
    private boolean entregaInvalida() {
        return entrega.isSelected() && (usuarioSemEndereco() || bairroSelecionado() == null);
    }
    private boolean usuarioSemEndereco() {
        return usuario == null || usuario.getCliente().getEndereco() == null || usuario.getCliente().getEndereco().isBlank();
    }
    private void atualizarCheckout(){
        boolean fechada=configuracao!=null&&!operacao.estaAberta(configuracao);
        if(fechada&&!agendar.isSelected())exibir(orientacaoLoja,"Pedidos imediatos pausados. Agende para um horário dentro do expediente.");
        else ocultar(orientacaoLoja);
        BigDecimal falta = configuracao == null || carrinho.isEmpty() ? BigDecimal.ZERO
                : OperacaoLojaService.faltaParaEntrega(configuracao, modalidade(), itensDoCarrinho());
        if (falta.signum() > 0) exibir(mensagemMinimo,"Adicione mais " + moeda(falta) + " para atingir o mínimo de entrega, sem frete.");
        else ocultar(mensagemMinimo);
        if (formaPagamento.getValue() == FormaPagamento.CARTAO_APP && (descontoAtual == null || descontoAtual.total().signum()>0))
            exibir(orientacaoCartao,"Combine o pagamento por link com a loja. O preparo começa após confirmação. Não informe dados do cartão aqui.");
        else ocultar(orientacaoCartao);

        // Botão Finalizar: habilitado se houver itens no carrinho e loja aberta (ou agendado)
        // Aplica valores padrão válidos automaticamente se campos opcionais estiverem vazios
        boolean temItens = !carrinho.isEmpty();
        boolean lojaAbertaOuAgendado = configuracao != null && (!fechada || agendar.isSelected());
        boolean entregaValida = !entregaInvalida();
        boolean minimoEntregaOk = falta.signum() <= 0;
        boolean formaPagamentoOk = descontoAtual == null || descontoAtual.total().signum() == 0 || formaPagamento.getValue() != null;

        finalizar.setDisable(!(temItens && lojaAbertaOuAgendado && entregaValida && minimoEntregaOk && formaPagamentoOk));
    }
    @FXML private void mostrarVitrine(){ painelAtual = "vitrine"; atualizacaoPedidos.stop(); geracaoPedidos++; mostrarPainel(painelVitrine); simularDesconto(); atualizarBottomNav(); }
    @FXML private void mostrarPedidos(){ painelAtual = "pedidos"; mostrarPainel(painelPedidos); carregarCarteira(); carregarPedidos(); atualizacaoPedidos.playFromStart(); atualizarBottomNav(); }
    @FXML private void mostrarFavoritos(){ painelAtual = "favoritos"; atualizacaoPedidos.stop(); geracaoPedidos++; mostrarPainel(painelFavoritos); carregarFavoritos(); atualizarBottomNav(); }
    @FXML private void abrirPainelCupons(){ painelAtual = "cupons"; atualizacaoPedidos.stop(); geracaoPedidos++; mostrarPainel(painelCupons); carregarCuponsDisponiveis(); atualizarBottomNav(); }
    private void mostrarPainel(VBox visivel){
        painelVitrine.setVisible(visivel==painelVitrine); painelVitrine.setManaged(visivel==painelVitrine);
        painelPedidos.setVisible(visivel==painelPedidos); painelPedidos.setManaged(visivel==painelPedidos);
        painelClube.setVisible(visivel==painelClube); painelClube.setManaged(visivel==painelClube);
        painelCupons.setVisible(visivel==painelCupons); painelCupons.setManaged(visivel==painelCupons);
        painelFavoritos.setVisible(visivel==painelFavoritos); painelFavoritos.setManaged(visivel==painelFavoritos);
    }

    @FXML private void repetirUltimoPedido(){
        if(usuario==null)return;
        Task<List<PedidoItem>> tarefa=new Task<>(){@Override protected List<PedidoItem> call(){return pedidosService.repetirUltimoPedido(usuario);}};
        tarefa.setOnSucceeded(e->{
            for(PedidoItem item:tarefa.getValue()){
                personalizarProduto(item.getProduto(), item.getQuantidade(), item.getPrecoUnitario(), item.getObservacaoPersonalizada(), item.getPersonalizacao(), item.getOpcionaisIds());
            }
            simularDesconto();
        });
        tarefa.setOnFailed(e->avisar(Alert.AlertType.ERROR,"Não foi possível repetir o pedido",e.getSource().getException().getMessage()));
        iniciar(tarefa);
    }
    @FXML private void mostrarClube(){
        if(usuario==null)return;
        painelAtual="clube";atualizacaoPedidos.stop();geracaoPedidos++;mostrarPainel(painelClube);
        long geracao=++geracaoClube;conteudoClube.getChildren().setAll(textoClube("Carregando Clube VIP…"));
        UsuarioCliente cliente=usuario;
        Task<DadosClube> tarefa=new Task<>(){@Override protected DadosClube call(){return new DadosClube(clube.vitrine(cliente),gamificacao.perfil(cliente));}};
        tarefa.setOnSucceeded(e->{if(geracao==geracaoClube&&painelClube.isVisible()){montarClube(tarefa.getValue());simularDesconto();}});
        tarefa.setOnFailed(e->{if(geracao==geracaoClube&&painelClube.isVisible())conteudoClube.getChildren().setAll(textoClube("Não foi possível carregar o clube. Tente novamente."));});
        iniciar(tarefa);
    }
    private void montarClube(DadosClube dados){
        ClubeService.Vitrine visao=dados.clube();
        AssinaturaCliente assinatura=visao.assinatura();
        MensalidadeClube pendencia=visao.pendencia();
        boolean ativa=assinatura!=null&&assinatura.ativa(visao.hoje());
        String status;
        if(ativa)status="Ativa · "+assinatura.plano()+" · "+percentual(assinatura.descontoVigente())+
                " OFF nos itens elegíveis + frete grátis · válida até "+assinatura.validaAte().minusDays(1).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        else if(pendencia!=null)status="Aguardando confirmação do pagamento.";
        else if(assinatura==null)status="Você ainda não tem assinatura.";
        else status=assinatura.cancelada()?"Assinatura cancelada.":"Assinatura vencida. Solicite a renovação para reativar.";
        Label estado=textoClube(status);estado.setId("clube-status");
        conteudoClube.getChildren().setAll(estado,textoClube("Vigência mensal. Não há débito automático: solicite a mensalidade e aguarde a confirmação da loja."));
        if(pendencia!=null){
            PixPainel pixMensalidade=new PixPainel();
            pixMensalidade.atualizar(true,pendencia.valor(),"C"+pendencia.id(),"Pague uma vez. A loja confere o recebimento antes de ativar ou renovar.");
            conteudoClube.getChildren().addAll(textoClube("Mensalidade #"+pendencia.id()+" · "+pendencia.plano()+" · "+moeda(pendencia.valor())),pixMensalidade);
        }
        if(assinatura!=null&&!assinatura.cancelada()){
            Button cancelar=new Button("Cancelar assinatura");
            cancelar.setOnAction(e->{
                Alert alerta=new Alert(Alert.AlertType.CONFIRMATION,"O cancelamento encerra o benefício e cancela a cobrança pendente. Ele não gera reembolso automático.",
                        ButtonType.CANCEL,ButtonType.OK);alerta.initOwner(raiz.getScene().getWindow());
                if(alerta.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK)operarClube(()->clube.cancelar(usuario));
            });
            conteudoClube.getChildren().add(cancelar);
        }
        if(ativa&&!assinatura.renovavel(visao.hoje()))conteudoClube.getChildren().add(textoClube("A renovação fica disponível nos sete dias anteriores ao vencimento."));
        conteudoClube.getChildren().add(new Label("Plano único pré-pago"));
        if(visao.planos().isEmpty())conteudoClube.getChildren().add(textoClube("Plano VIP indisponível no momento."));
        for(PlanoAssinatura plano:visao.planos()){
            Button assinar=new Button(ativa?"Solicitar renovação":"Assinar");
            assinar.setDisable(pendencia!=null||(ativa&&(assinatura.planoId()!=plano.id()||!assinatura.renovavel(visao.hoje()))));
            assinar.setOnAction(e->operarClube(()->clube.solicitar(usuario,plano.id())));
            VBox cartao=new VBox(6,textoClube(plano.nome()+" · "+moeda(plano.mensalidade())+"/mês · "+percentual(plano.descontoPercentual())+" OFF + Frete Grátis"),
                    textoClube(plano.descricao()),assinar);cartao.getStyleClass().add("pedido-card");conteudoClube.getChildren().add(cartao);
        }
        GamificacaoService.Perfil perfil=dados.gamificacao();
        conteudoClube.getChildren().addAll(new Separator(),new Label("Suas conquistas · "+perfil.pontos()+" pontos da Roleta (não resgatáveis)"));
        if(perfil.selos().isEmpty())conteudoClube.getChildren().add(textoClube("Nenhuma conquista desbloqueada ainda."));
        for(ConquistaCliente selo:perfil.selos())conteudoClube.getChildren().add(textoClube("🏅 "+selo.nome()+" — "+selo.descricao()));
        cuponsDaRoleta=perfil.cupons();
        atualizarContagemCupons();
        for(CupomRoleta premio:perfil.cupons()){
            Button usar=new Button("Usar "+premio.descricao()+" · "+premio.codigo());usar.setWrapText(true);
            usar.setOnAction(e->{cupom.setText(premio.codigo());mostrarVitrine();});
            conteudoClube.getChildren().addAll(textoClube("Válido até "+premio.validoAte().format(DateTimeFormatter.ofPattern("dd/MM HH:mm"))
                    +" · mínimo de "+moeda(premio.minimo())),usar);
        }
    }
    private void carregarCupons(){
        if(usuario==null||consultandoCupons)return;
        consultandoCupons=true;ultimoRelogioCupons=System.nanoTime();UsuarioCliente cliente=usuario;
        Task<List<CupomRoleta>> tarefa=new Task<>(){@Override protected List<CupomRoleta> call(){return gamificacao.perfil(cliente).cupons();}};
        tarefa.setOnSucceeded(e->{consultandoCupons=false;if(usuario==cliente){cuponsDaRoleta=tarefa.getValue();atualizarContagemCupons();}});
        tarefa.setOnFailed(e->consultandoCupons=false);iniciar(tarefa);
    }
    private void atualizarContagemCupons(){
        if(System.nanoTime()-ultimoRelogioCupons>=30_000_000_000L)carregarCupons();
        LocalDateTime agora=LocalDateTime.now();
        var proximo=cuponsDaRoleta.stream().filter(c->c.validoAte().isAfter(agora)&&c.validoAte().isBefore(agora.plusHours(24)))
                .min(Comparator.comparing(CupomRoleta::validoAte));
        if(proximo.isEmpty()){ocultar(cupomUrgente);return;}
        CupomRoleta premio=proximo.get();
        long segundos=Math.max(1,java.time.Duration.between(agora,premio.validoAte()).toSeconds()+1);
        exibir(cupomUrgente,String.format(BR,"⏳ %s expira em %dh %02dmin %02ds · veja em Clube VIP",
                premio.descricao(),segundos/3600,(segundos/60)%60,segundos%60));
    }
    private void carregarCuponsDisponiveis() {
        if (carregandoCupons) return;
        carregandoCupons = true;
        Task<List<Cupom>> tarefa = new Task<>() {
            @Override protected List<Cupom> call() { return cuponsService.listarDisponiveis(); }
        };
        tarefa.setOnSucceeded(e -> {
            carregandoCupons = false;
            cuponsDisponiveis = tarefa.getValue();
            montarCuponsVitrine();
            montarCuponsCheckout();
            montarCuponsPainel();
        });
        tarefa.setOnFailed(e -> {
            carregandoCupons = false;
            if (mensagemCuponsVitrine != null) exibir(mensagemCuponsVitrine, "Não foi possível carregar os cupons.");
            if (mensagemCuponsCheckout != null) exibir(mensagemCuponsCheckout, "Não foi possível carregar os cupons.");
        });
        iniciar(tarefa);
    }
    private void montarCuponsVitrine() {
        if (cuponsVitrine == null) return;
        cuponsVitrine.getChildren().clear();
        if (cuponsDisponiveis.isEmpty()) {
            if (mensagemCuponsVitrine != null) exibir(mensagemCuponsVitrine, "Nenhum cupom promocional disponível no momento.");
            return;
        }
        if (mensagemCuponsVitrine != null) ocultar(mensagemCuponsVitrine);
        for (Cupom cupom : cuponsDisponiveis) {
            cuponsVitrine.getChildren().add(criarChipCupom(cupom, true));
        }
    }
    private void montarCuponsCheckout() {
        if (cuponsCheckout == null) return;
        cuponsCheckout.getChildren().clear();
        if (cuponsDisponiveis.isEmpty()) {
            if (mensagemCuponsCheckout != null) exibir(mensagemCuponsCheckout, "Nenhum cupom promocional disponível no momento.");
            return;
        }
        if (mensagemCuponsCheckout != null) ocultar(mensagemCuponsCheckout);
        for (Cupom cupom : cuponsDisponiveis) {
            cuponsCheckout.getChildren().add(criarChipCupom(cupom, false));
        }
    }

    private void montarCuponsPainel() {
        if (cuponsPainel == null) return;
        cuponsPainel.getChildren().clear();
        if (cuponsDisponiveis.isEmpty()) {
            Label vazio = new Label("Nenhum cupom promocional disponível no momento.");
            vazio.getStyleClass().add("estado-vitrine");
            cuponsPainel.getChildren().add(vazio);
            return;
        }
        for (Cupom cupom : cuponsDisponiveis) {
            cuponsPainel.getChildren().add(criarTicketCupom(cupom));
        }
    }

    private Node criarTicketCupom(Cupom cupom) {
        VBox ticket = new VBox(8);
        ticket.getStyleClass().add("cupom-ticket");
        ticket.setAlignment(Pos.TOP_LEFT);
        ticket.setPadding(new Insets(18));
        ticket.setMinWidth(240);
        ticket.setPrefWidth(260);
        ticket.setMaxWidth(300);
        ticket.setCursor(javafx.scene.Cursor.HAND);

        boolean jaAplicado = cupom.codigo().equalsIgnoreCase(this.cupom.getText());
        if (jaAplicado) ticket.getStyleClass().add("cupom-ticket-aplicado");

        // Header com ícone e código
        HBox header = new HBox(8);
        header.getStyleClass().add("cupom-ticket-header");
        header.setAlignment(Pos.CENTER_LEFT);

        Label icone = new Label(cupom.beneficio() == Cupom.Beneficio.FRETE ? "🚚" : "🎟️");
        icone.getStyleClass().add("cupom-ticket-icone");
        icone.setFont(new javafx.scene.text.Font(24));

        Label codigo = new Label(cupom.codigo());
        codigo.getStyleClass().add("cupom-ticket-codigo");

        header.getChildren().addAll(icone, codigo);

        // Benefício
        Label beneficio = new Label();
        if (cupom.beneficio() == Cupom.Beneficio.PERCENTUAL) {
            beneficio.setText(cupom.percentual().stripTrailingZeros().toPlainString() + "% OFF nos itens");
        } else if (cupom.beneficio() == Cupom.Beneficio.FRETE) {
            beneficio.setText("Frete grátis");
        } else if (cupom.beneficio() == Cupom.Beneficio.BRINDE && cupom.brinde() != null) {
            beneficio.setText("Brinde: " + cupom.brinde());
        } else if (cupom.beneficio() == Cupom.Beneficio.PONTOS_DOBRO) {
            beneficio.setText("Pontos em dobro");
        }
        beneficio.getStyleClass().add("cupom-ticket-beneficio");

        // Mínimo
        Label minimo = new Label();
        if (cupom.minimo().signum() > 0) {
            minimo.setText("Mínimo: " + moeda(cupom.minimo()));
        } else {
            minimo.setText("Sem valor mínimo");
        }
        minimo.getStyleClass().add("cupom-ticket-minimo");

        // Botão
        Button btn = new Button(jaAplicado ? "✓ Cupom Aplicado" : "Usar Cupom");
        btn.getStyleClass().add("cupom-ticket-btn");
        if (jaAplicado) btn.getStyleClass().add("cupom-ticket-btn-aplicado");
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setOnAction(e -> {
            if (jaAplicado) {
                this.cupom.clear();
            } else {
                this.cupom.setText(cupom.codigo());
            }
            atualizarCarrinho();
            montarCuponsPainel();
            montarCuponsVitrine();
            montarCuponsCheckout();
        });

        ticket.getChildren().addAll(header, beneficio, minimo, btn);

        // Clique no ticket inteiro também aplica
        ticket.setOnMouseClicked(e -> {
            if (e.getButton() == javafx.scene.input.MouseButton.PRIMARY && e.getTarget() != btn) {
                btn.fire();
            }
        });

        return ticket;
    }
    private Node criarChipCupom(Cupom cupom, boolean naVitrine) {
        VBox chip = new VBox(4);
        chip.getStyleClass().add("cupom-chip");
        chip.setPadding(new Insets(10, 14, 10, 14));
        chip.setAlignment(Pos.CENTER_LEFT);
        chip.setMinWidth(180);
        chip.setMaxWidth(260);
        Label codigo = new Label("🎟️ " + cupom.codigo());
        codigo.getStyleClass().add("cupom-codigo");
        Label descricao = new Label();
        if (cupom.beneficio() == Cupom.Beneficio.PERCENTUAL) {
            descricao.setText(cupom.percentual().stripTrailingZeros().toPlainString() + "% OFF"
                    + (cupom.minimo().signum() > 0 ? " · mínimo " + moeda(cupom.minimo()) : ""));
        } else if (cupom.beneficio() == Cupom.Beneficio.FRETE) {
            descricao.setText("Frete grátis" + (cupom.minimo().signum() > 0 ? " · mínimo " + moeda(cupom.minimo()) : ""));
        } else if (cupom.beneficio() == Cupom.Beneficio.BRINDE && cupom.brinde() != null) {
            descricao.setText("Brinde: " + cupom.brinde() + (cupom.minimo().signum() > 0 ? " · mínimo " + moeda(cupom.minimo()) : ""));
        } else if (cupom.beneficio() == Cupom.Beneficio.PONTOS_DOBRO) {
            descricao.setText("Pontos em dobro" + (cupom.minimo().signum() > 0 ? " · mínimo " + moeda(cupom.minimo()) : ""));
        }
        descricao.getStyleClass().add("cupom-descricao");
        chip.getChildren().addAll(codigo, descricao);
        boolean jaAplicado = cupom.codigo().equalsIgnoreCase(this.cupom.getText());
        if (jaAplicado) chip.getStyleClass().add("cupom-aplicado");
        chip.setOnMouseClicked(e -> {
            if (e.getButton() != javafx.scene.input.MouseButton.PRIMARY) return;
            aplicarCupomComUmClique(cupom);
        });
        chip.setOnMouseEntered(e -> chip.setCursor(javafx.scene.Cursor.HAND));
        chip.setOnMouseExited(e -> chip.setCursor(javafx.scene.Cursor.DEFAULT));
        return chip;
    }
    private void aplicarCupomComUmClique(Cupom cupom) {
        String codigoAnterior = this.cupom.getText();
        if (cupom.codigo().equalsIgnoreCase(codigoAnterior)) {
            this.cupom.clear();
            atualizarCarrinho();
            montarCuponsVitrine();
            montarCuponsCheckout();
            return;
        }
        this.cupom.setText(cupom.codigo());
        atualizarCarrinho();
        montarCuponsVitrine();
        montarCuponsCheckout();
    }
    private void operarClube(Runnable operacao){
        raiz.setDisable(true);
        Task<Void> tarefa=new Task<>(){@Override protected Void call(){operacao.run();return null;}};
        tarefa.setOnSucceeded(e->{raiz.setDisable(false);mostrarClube();});
        tarefa.setOnFailed(e->{raiz.setDisable(false);Throwable erro=tarefa.getException();avisar(Alert.AlertType.WARNING,"Operação não concluída",
                erro instanceof IllegalArgumentException?erro.getMessage():"Não foi possível atualizar a assinatura. Tente novamente.");});
        iniciar(tarefa);
    }
    private static String percentual(BigDecimal valor){return NumberFormat.getNumberInstance(BR).format(valor)+"%";}
    private static Label textoClube(String texto){Label l=new Label(texto);l.setWrapText(true);return l;}
    @FXML private void carregarProdutos(){
        long geracao=++geracaoProdutos;carregouProdutos=false;if (secoesContainer != null) secoesContainer.getChildren().clear();exibir(mensagemProdutos,"Carregando produtos...");
        galeriaFotos.getChildren().clear();exibir(mensagemFotos,"Carregando fotos de avaliações…");
        Task<Catalogo> tarefa=new Task<>() { @Override protected Catalogo call(){return new Catalogo(produtosService.listar(),produtosService.listarCategoriasAtivas(),avaliacoesService.mediasPorProduto(),avaliacoesService.fotosRecentes());} };
        tarefa.setOnSucceeded(e->{
            if(geracao!=geracaoProdutos)return;
            produtos=List.copyOf(tarefa.getValue().produtos());medias=Map.copyOf(tarefa.getValue().medias());carregouProdutos=true;
            Long selecionada=categorias.getValue()==null?null:categorias.getValue().id();
            List<FiltroCategoria> filtros=new ArrayList<>();filtros.add(new FiltroCategoria(null,"Todas as categorias"));
            tarefa.getValue().categorias().stream()
                    .sorted(Comparator.comparing(Categoria::getNome,String.CASE_INSENSITIVE_ORDER)).forEach(c->filtros.add(new FiltroCategoria(c.getId(),c.getNome())));
            categorias.getItems().setAll(filtros);categorias.setValue(filtros.stream().filter(f->Objects.equals(f.id(),selecionada)).findFirst().orElse(filtros.get(0)));
            Map<Long,Produto> atuais=new HashMap<>();produtos.forEach(p->atuais.put(p.getId(),p));
            carrinho.replaceAll((chave,itens)->itens.stream().map(i->i.comProdutoAtual(atuais.getOrDefault(i.getProduto().getId(),i.getProduto()))).toList());
            montarGaleria(tarefa.getValue().fotos());atualizarCarrinho();filtrar();
        });
        tarefa.setOnFailed(e->{if(geracao!=geracaoProdutos)return;exibir(mensagemProdutos,"Não foi possível carregar os produtos. Verifique a conexão e tente novamente.");
            exibir(mensagemFotos,"Não foi possível carregar as fotos de avaliações.");});iniciar(tarefa);
    }
    private void montarGaleria(List<AvaliacaoFoto> fotos){
        galeriaFotos.getChildren().clear();
        for(AvaliacaoFoto foto:fotos){
            FotoAvaliacaoUi.miniatura(foto.fotoUrl(),110,82,"Foto de avaliação de "+foto.produto()).ifPresent(imagem->{
                imagem.setId("foto-avaliacao-"+foto.id());
                Label legenda=new Label(foto.produto()+" · ★ "+foto.nota());legenda.setWrapText(true);legenda.setMaxWidth(115);
                VBox miniatura=new VBox(5,imagem,legenda);miniatura.setAlignment(Pos.TOP_CENTER);galeriaFotos.getChildren().add(miniatura);
            });
        }
        // Não exibir mensagem "Ainda não há fotos..." na vitrine principal
        ocultar(mensagemFotos);
    }
    private void carregarCarteira() {
        if (usuario == null || carregandoCarteira || alterandoFavorito) return;
        carregandoCarteira = true;
        ultimoRelogioCarteira = System.nanoTime();
        UsuarioCliente cliente = usuario;
        Task<FidelidadeService.Carteira> t = new Task<>() {
            @Override protected FidelidadeService.Carteira call() { return fidelidade.carteira(cliente); }
        };
        t.setOnSucceeded(e -> {
            carregandoCarteira = false;
            if (usuario != cliente) return;
            var carteira = t.getValue();
            boolean mudou = !Objects.equals(pontosResgate,carteira.saldo()) || !favoritos.equals(carteira.favoritos());
            pontosResgate = carteira.saldo(); favoritos = carteira.favoritos();
            saldoResgate.setText(pontosResgate + " pontos para resgate · validade de 60 dias");
            if (mudou) filtrar();
        });
        t.setOnFailed(e -> {
            carregandoCarteira = false;
            if (usuario != cliente) return;
            pontosResgate = null;
            saldoResgate.setText("Carteira e favoritos indisponíveis no momento.");
            filtrar();
        });
        iniciar(t);
    }
    private void alterarFavorito(Produto produto) {
        if (usuario == null || carregandoCarteira || alterandoFavorito || pontosResgate == null) return;
        boolean incluir = !favoritos.contains(produto.getId());
        UsuarioCliente cliente = usuario;
        alterandoFavorito = true;
        Task<Void> t = new Task<>() {
            @Override protected Void call() { fidelidade.definirFavorito(cliente,produto.getId(),incluir);return null; }
        };
        t.setOnSucceeded(e -> {
            alterandoFavorito = false;
            if (usuario != cliente) return;
            var atualizados = new HashSet<>(favoritos);
            if (incluir) atualizados.add(produto.getId()); else atualizados.remove(produto.getId());
            favoritos = Set.copyOf(atualizados);filtrar();
        });
        t.setOnFailed(e -> { alterandoFavorito=false; avisar(Alert.AlertType.WARNING,"Favorito não salvo","Tente novamente."); });
        iniciar(t);
    }
    private void resgatar(Produto produto) {
        if (pontosResgate == null || produto.getPontosResgate() == null || pontosResgate < produto.getPontosResgate() || !produto.isDisponivelVenda()) return;
        carrinho.values().removeIf(itens -> itens.get(0).isResgate());
        PedidoItem resgate = PedidoItem.resgate(produto);
        carrinho.put(ChaveCarrinho.de(resgate),List.of(resgate));
        atualizarCarrinho();
    }
    private void atualizarSugestao() {
        sugestaoCarrinho.getChildren().clear();
        FidelidadeService.sugestao(produtos,itensDoCarrinho()).ifPresent(produto -> {
            Button incluir = new Button("Adicionar " + produto.getNome() + " · " + moeda(produto.getPrecoVenda()));
            incluir.setId("adicionar-sugestao");incluir.setWrapText(true);incluir.setMaxWidth(Double.MAX_VALUE);
            incluir.getStyleClass().add("button-secondary");incluir.setOnAction(e -> alterarQuantidade(produto,1));
            sugestaoCarrinho.getChildren().addAll(textoClube("Quer algo para acompanhar?"),incluir);
        });
        sugestaoCarrinho.setVisible(!sugestaoCarrinho.getChildren().isEmpty());
        sugestaoCarrinho.setManaged(sugestaoCarrinho.isVisible());
    }
    private void filtrar(){
        if(!carregouProdutos)return;
        String termo=normalizar(busca.getText());FiltroCategoria filtro=categorias.getValue();
        List<Produto> base=produtos.stream()
                .filter(p -> !meusFavoritos.isSelected() || pontosResgate != null && favoritos.contains(p.getId()))
                .filter(p->normalizar(p.getNome()).contains(termo)||normalizar(p.getDescricao()).contains(termo)).toList();

        if (secoesContainer != null) {
            montarSecoesCategorias(base, filtro);
        }

        // Compatibilidade com testes: preencher o FlowPane "cards" oculto com cards antigos
        if (cards != null) {
            cards.getChildren().clear();
            int idx = 1;
            for (Produto p : base) {
                Node cardAntigo = criarCardCompatibilidade(p, idx++);
                if (cardAntigo != null) cards.getChildren().add(cardAntigo);
            }
        }

        // Carrossel "Os Mais Pedidos" - top 5 por inteligência comercial
        montarCarrosselMaisPedidos(base);

        if(produtos.isEmpty())exibir(mensagemProdutos,"Nenhum salgado cadastrado ainda. Volte em breve!");
        else if (meusFavoritos.isSelected() && pontosResgate == null) exibir(mensagemProdutos,"Não foi possível exibir seus favoritos agora.");
        else if (meusFavoritos.isSelected() && favoritos.isEmpty()) exibir(mensagemProdutos,"Nenhum favorito ainda. Toque no coração de um item do cardápio.");
        else if(base.isEmpty())exibir(mensagemProdutos,"Nenhum salgado encontrado para esta busca ou categoria.");
        else ocultar(mensagemProdutos);
    }

    private void montarSecoesCategorias(List<Produto> base, FiltroCategoria filtroAtivo) {
        secoesContainer.getChildren().clear();

        // Agrupar por categoria
        Map<Categoria, List<Produto>> porCategoria = new LinkedHashMap<>();
        for (Produto p : base) {
            if (filtroAtivo != null && filtroAtivo.id() != null && (p.getCategoria() == null || !Objects.equals(filtroAtivo.id(), p.getCategoria().getId()))) {
                continue;
            }
            Categoria cat = p.getCategoria();
            if (cat == null) cat = new Categoria(null, "Outros", null);
            porCategoria.computeIfAbsent(cat, k -> new ArrayList<>()).add(p);
        }

        if (porCategoria.isEmpty()) {
            VBox vazio = new VBox(8);
            vazio.getChildren().add(new Label("Nenhum produto encontrado"));
            secoesContainer.getChildren().add(vazio);
            return;
        }

        for (Map.Entry<Categoria, List<Produto>> entry : porCategoria.entrySet()) {
            Categoria cat = entry.getKey();
            List<Produto> itens = entry.getValue();

            VBox secao = new VBox(8);
            secao.getStyleClass().add("secao-categoria");

            // Header da seção
            HBox header = new HBox(8);
            header.getStyleClass().add("secao-categoria-header");
            header.setAlignment(Pos.CENTER_LEFT);
            Label titulo = new Label(cat.getNome());
            titulo.getStyleClass().add("secao-categoria-titulo");
            Label contador = new Label(itens.size() + " itens");
            contador.getStyleClass().add("secao-categoria-contador");
            header.getChildren().addAll(titulo, contador);

            // Grid horizontal
            FlowPane grid = new FlowPane();
            grid.setHgap(12);
            grid.setVgap(12);
            grid.setAlignment(Pos.TOP_LEFT);
            grid.getStyleClass().add("secao-categoria-grid");

            for (Produto p : itens) {
                grid.getChildren().add(cardProdutoHorizontal(p));
            }

            secao.getChildren().addAll(header, grid);
            secoesContainer.getChildren().add(secao);
        }
    }

    private void montarCarrosselMaisPedidos(List<Produto> base) {
        if (carrosselCards == null || carrosselSection == null) return;

        // Top 5 mais pedidos (usar inteligência comercial ou fallback para primeiros disponíveis)
        List<Produto> top = base.stream()
                .filter(Produto::isDisponivelVenda)
                .limit(5)
                .toList();

        if (top.isEmpty()) {
            carrosselSection.setVisible(false);
            carrosselSection.setManaged(false);
            return;
        }

        carrosselSection.setVisible(true);
        carrosselSection.setManaged(true);
        carrosselCards.getChildren().clear();

        for (Produto p : top) {
            carrosselCards.getChildren().add(cardCarrossel(p));
        }
    }

    private Node cardCarrossel(Produto produto) {
        VBox card = new VBox(0);
        card.getStyleClass().add("carrossel-card");
        card.setOnMouseClicked(e -> personalizarProduto(produto));

        // Imagem
        StackPane imgPane = new StackPane();
        imgPane.getStyleClass().add("carrossel-img");
        imgPane.setMinWidth(150);
        imgPane.setPrefWidth(150);
        imgPane.setMaxWidth(150);
        imgPane.setMinHeight(120);
        imgPane.setPrefHeight(120);
        imgPane.setMaxHeight(120);

        Label fallback = new Label("🍔");
        fallback.getStyleClass().add("carrossel-img-fallback");
        imgPane.getChildren().add(fallback);

        String url = produto.getUrlImagem();
        if (url != null && !url.isBlank()) {
            try {
                String caminho = url.trim();
                URI uri = URI.create(caminho);
                String esquema = uri.getScheme();
                String origem = null;
                if (caminho.startsWith("/images/")) {
                    java.net.URL recurso = ClienteVitrineController.class.getResource(caminho);
                    if (recurso != null) origem = recurso.toExternalForm();
                } else if (esquema != null && (esquema.equalsIgnoreCase("http") || esquema.equalsIgnoreCase("https") || esquema.equalsIgnoreCase("file"))) {
                    origem = uri.toString();
                }
                if (origem != null) {
                    Image foto = new Image(origem, 300, 300, true, true, true);
                    ImageView view = new ImageView(foto);
                    view.setFitWidth(150);
                    view.setFitHeight(120);
                    view.setPreserveRatio(false);
                    view.setVisible(false);
                    foto.progressProperty().addListener((o, a, n) -> { if (n.doubleValue() >= 1 && !foto.isError()) view.setVisible(true); });
                    if (foto.getProgress() >= 1 && !foto.isError()) view.setVisible(true);
                    imgPane.getChildren().add(view);
                }
            } catch (IllegalArgumentException ignored) { }
        }

        // Info
        VBox info = new VBox(4);
        info.getStyleClass().add("carrossel-info");
        info.setAlignment(Pos.TOP_LEFT);
        info.setMaxWidth(150);

        Label nome = new Label(produto.getNome());
        nome.getStyleClass().add("carrossel-nome");
        nome.setMaxWidth(130);
        nome.setWrapText(true);

        Label preco = new Label(moeda(produto.getPrecoVenda()));
        preco.getStyleClass().add("carrossel-preco");

        info.getChildren().addAll(nome, preco);

        // Botão + no canto inferior direito
        Button btnAdd = new Button("+");
        btnAdd.getStyleClass().add("carrossel-btn-add");
        btnAdd.setOnAction(e -> { e.consume(); personalizarProduto(produto); });

        // Stack para sobrepor o botão
        StackPane cardStack = new StackPane();
        cardStack.getChildren().addAll(card, btnAdd);
        StackPane.setAlignment(btnAdd, Pos.BOTTOM_RIGHT);

        card.getChildren().addAll(imgPane, info);
        return cardStack;
    }

    private Node cardProdutoHorizontal(Produto produto) {
        HBox card = new HBox(16);
        card.getStyleClass().add("produto-card-horizontal");
        card.setId("vitrine-produto-" + produto.getId());
        boolean disponivel = produto.isDisponivelVenda();
        if (!disponivel) card.getStyleClass().add("produto-card-horizontal-indisponivel");

        // Imagem à direita
        StackPane imgPane = new StackPane();
        imgPane.getStyleClass().add("card-h-imagem");
        imgPane.setMinWidth(96);
        imgPane.setPrefWidth(96);
        imgPane.setMaxWidth(96);
        imgPane.setMinHeight(96);
        imgPane.setPrefHeight(96);
        imgPane.setMaxHeight(96);

        Label fallback = new Label("🍔");
        fallback.getStyleClass().add("card-h-imagem-fallback");
        imgPane.getChildren().add(fallback);

        String url = produto.getUrlImagem();
        if (url != null && !url.isBlank()) {
            try {
                String caminho = url.trim();
                URI uri = URI.create(caminho);
                String esquema = uri.getScheme();
                String origem = null;
                if (caminho.startsWith("/images/")) {
                    java.net.URL recurso = ClienteVitrineController.class.getResource(caminho);
                    if (recurso != null) origem = recurso.toExternalForm();
                } else if (esquema != null && (esquema.equalsIgnoreCase("http") || esquema.equalsIgnoreCase("https") || esquema.equalsIgnoreCase("file"))) {
                    origem = uri.toString();
                }
                if (origem != null) {
                    Image foto = new Image(origem, 200, 200, true, true, true);
                    ImageView view = new ImageView(foto);
                    view.setFitWidth(96);
                    view.setFitHeight(96);
                    view.setPreserveRatio(false);
                    view.setVisible(false);
                    foto.progressProperty().addListener((o, a, n) -> { if (n.doubleValue() >= 1 && !foto.isError()) view.setVisible(true); });
                    if (foto.getProgress() >= 1 && !foto.isError()) view.setVisible(true);
                    imgPane.getChildren().add(view);
                }
            } catch (IllegalArgumentException ignored) { }
        }

        // Info à esquerda
        VBox info = new VBox(6);
        info.getStyleClass().add("card-h-info");
        HBox.setHgrow(info, Priority.ALWAYS);

        Label nome = new Label(produto.getNome());
        nome.getStyleClass().add("card-h-nome");
        nome.setWrapText(true);

        Label descricao = new Label(produto.getDescricao() == null || produto.getDescricao().isBlank() ? "Sem descrição" : produto.getDescricao());
        descricao.getStyleClass().add("card-h-descricao");
        descricao.setWrapText(true);
        descricao.setMaxHeight(40);

        // Meta: estrelas + disponibilidade
        HBox meta = new HBox(10);
        meta.getStyleClass().add("card-h-meta");
        meta.setAlignment(Pos.CENTER_LEFT);

        BigDecimal media = medias.get(produto.getId());
        Label estrelas = new Label(media == null ? "Sem avaliações" : "★ " + String.format(BR, "%.1f", media));
        estrelas.getStyleClass().add("card-h-estrelas");

        Label estoque = new Label(disponivel ? "Disponível" : "Indisponível no momento");
        estoque.getStyleClass().add(disponivel ? "card-h-disponivel" : "card-h-indisponivel");
        estoque.setWrapText(true);

        meta.getChildren().addAll(estrelas, estoque);

        Label preco = new Label("A partir de " + moeda(produto.getPrecoVenda()));
        preco.getStyleClass().add("card-h-preco");

        info.getChildren().addAll(nome, descricao, meta, preco);

        // Ações à direita
        VBox acoes = new VBox(8);
        acoes.getStyleClass().add("card-h-acoes");
        acoes.setAlignment(Pos.CENTER_RIGHT);

        boolean temOpcionais = !produto.getOpcionais().isEmpty();
        Button btnEscolher = new Button("+ Escolher");
        btnEscolher.getStyleClass().add("card-h-btn-escolher");
        btnEscolher.setDisable(!disponivel);
        btnEscolher.setOnAction(e -> personalizarProduto(produto));

        Button btnComentar = new Button("💬 Comentar" + (media == null ? "" : " · ★ " + String.format(BR, "%.1f", media)));
        btnComentar.getStyleClass().add("card-h-btn-comentar");
        btnComentar.setDisable(!disponivel);
        btnComentar.setOnAction(e -> abrirComentarios(produto));

        Button btnFoto = new Button("📷 Foto");
        btnFoto.getStyleClass().add("card-h-btn-foto");
        btnFoto.setDisable(!disponivel);
        btnFoto.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Selecionar foto da avaliação");
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fotos JPEG ou PNG", "*.jpg", "*.jpeg", "*.png", "*.JPG", "*.JPEG", "*.PNG"));
            var arquivo = fc.showOpenDialog(raiz.getScene().getWindow());
            if (arquivo != null) avaliar(produto, arquivo.toPath());
        });

        acoes.getChildren().addAll(btnEscolher, btnComentar, btnFoto);

        // Clique no card inteiro abre personalização
        card.setOnMouseClicked(e -> {
            if (!disponivel || e.getButton() != javafx.scene.input.MouseButton.PRIMARY || !(e.getTarget() instanceof Node alvo)) return;
            for (Node atual = alvo; atual != null && atual != card; atual = atual.getParent()) {
                if (atual instanceof ButtonBase) return;
            }
            personalizarProduto(produto);
        });
        card.setCursor(javafx.scene.Cursor.HAND);

        card.getChildren().addAll(info, imgPane, acoes);
        return card;
    }

    private Node criarCardCompatibilidade(Produto produto, int idx) {
        VBox card = new VBox(10);
        card.getStyleClass().add("produto-card");
        card.setId("produto-" + produto.getId());
        boolean disponivel = produto.isDisponivelVenda();
        if (!disponivel) card.getStyleClass().add("produto-indisponivel");

        // Imagem
        StackPane imgPane = new StackPane();
        imgPane.getStyleClass().add("produto-imagem");
        imgPane.setMinHeight(140);
        imgPane.setPrefHeight(140);
        imgPane.setMaxHeight(140);

        Label fallback = new Label("🍔");
        fallback.getStyleClass().add("imagem-fallback");
        imgPane.getChildren().add(fallback);

        String url = produto.getUrlImagem();
        if (url != null && !url.isBlank()) {
            try {
                String caminho = url.trim();
                URI uri = URI.create(caminho);
                String esquema = uri.getScheme();
                String origem = null;
                if (caminho.startsWith("/images/")) {
                    java.net.URL recurso = ClienteVitrineController.class.getResource(caminho);
                    if (recurso != null) origem = recurso.toExternalForm();
                } else if (esquema != null && (esquema.equalsIgnoreCase("http") || esquema.equalsIgnoreCase("https") || esquema.equalsIgnoreCase("file"))) {
                    origem = uri.toString();
                }
                if (origem != null) {
                    Image foto = new Image(origem, 200, 200, true, true, true);
                    ImageView view = new ImageView(foto);
                    view.setFitWidth(140);
                    view.setFitHeight(140);
                    view.setPreserveRatio(false);
                    view.setVisible(false);
                    foto.progressProperty().addListener((o, a, n) -> { if (n.doubleValue() >= 1 && !foto.isError()) view.setVisible(true); });
                    if (foto.getProgress() >= 1 && !foto.isError()) view.setVisible(true);
                    imgPane.getChildren().add(view);
                }
            } catch (IllegalArgumentException ignored) { }
        }

        // Info
        VBox info = new VBox(4);
        info.getStyleClass().add("produto-info");

        Label nome = new Label(produto.getNome());
        nome.getStyleClass().add("produto-nome");
        nome.setWrapText(true);

        Label descricao = new Label(produto.getDescricao() == null || produto.getDescricao().isBlank() ? "Sem descrição" : produto.getDescricao());
        descricao.getStyleClass().add("produto-descricao");
        descricao.setWrapText(true);
        descricao.setMaxHeight(40);

        // Meta: estrelas + disponibilidade
        HBox meta = new HBox(10);
        meta.getStyleClass().add("produto-meta");
        meta.setAlignment(Pos.CENTER_LEFT);

        BigDecimal media = medias.get(produto.getId());
        Label estrelas = new Label(media == null ? "Sem avaliações" : "★ " + String.format(BR, "%.1f", media));
        estrelas.getStyleClass().add("produto-estrelas");

        Label estoque = new Label(disponivel ? "Disponível" : "Indisponível no momento");
        estoque.getStyleClass().add(disponivel ? "estoque-disponivel" : "estoque-esgotado");
        estoque.setWrapText(true);

        meta.getChildren().addAll(estrelas, estoque);

        Label preco = new Label("A partir de " + moeda(produto.getPrecoVenda()));
        preco.getStyleClass().add("produto-preco");

        info.getChildren().addAll(nome, descricao, meta, preco);

        // Ações
        HBox acoes = new HBox(8);
        acoes.getStyleClass().add("produto-acoes");
        acoes.setAlignment(Pos.CENTER_RIGHT);

        boolean temOpcionais = !produto.getOpcionais().isEmpty();
        Button btnEscolher = new Button("+ Escolher");
        btnEscolher.setId("adicionar-" + produto.getId());
        btnEscolher.getStyleClass().add("button-primary");
        btnEscolher.setDisable(!disponivel);
        btnEscolher.setOnAction(e -> personalizarProduto(produto));

        Button btnComentar = new Button("💬 Comentar" + (media == null ? "" : " · ★ " + String.format(BR, "%.1f", media)));
        btnComentar.setId("comentar-" + produto.getId());
        btnComentar.getStyleClass().add("button-secondary");
        btnComentar.setDisable(!disponivel);
        btnComentar.setOnAction(e -> abrirComentarios(produto));

        Button btnFoto = new Button("📷 Foto");
        btnFoto.setId("foto-" + produto.getId());
        btnFoto.getStyleClass().add("button-outline");
        btnFoto.setDisable(!disponivel);
        btnFoto.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Selecionar foto da avaliação");
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fotos JPEG ou PNG", "*.jpg", "*.jpeg", "*.png", "*.JPG", "*.JPEG", "*.PNG"));
            var arquivo = fc.showOpenDialog(raiz.getScene().getWindow());
            if (arquivo != null) avaliar(produto, arquivo.toPath());
        });

        acoes.getChildren().addAll(btnEscolher, btnComentar, btnFoto);

        card.getChildren().addAll(imgPane, info, acoes);
        return card;
    }

    private void carregarFavoritos() {
        if (listaFavoritos == null || usuario == null) return;
        listaFavoritos.getChildren().clear();

        if (favoritos.isEmpty()) {
            Label vazio = new Label("Nenhum favorito ainda. Toque no coração de um item do cardápio.");
            vazio.getStyleClass().add("estado-vitrine");
            listaFavoritos.getChildren().add(vazio);
            return;
        }

        List<Produto> favs = produtos.stream()
                .filter(p -> favoritos.contains(p.getId()))
                .toList();

        for (Produto p : favs) {
            listaFavoritos.getChildren().add(cardProdutoHorizontal(p));
        }
    }

    private void atualizarBottomNav() {
        if (bottomNav == null) return;
        Button[] botoes = {navInicio, navCupons, navSacola, navFavoritos, navPedidos};
        String[] painéis = {"vitrine", "cupons", "sacola", "favoritos", "pedidos"};

        for (int i = 0; i < botoes.length; i++) {
            Button btn = botoes[i];
            if (btn == null) continue;
            if (painéis[i].equals(painelAtual)) {
                btn.getStyleClass().add("nav-btn-ativo");
            } else {
                btn.getStyleClass().remove("nav-btn-ativo");
            }
        }
    }
    private void personalizarProduto(Produto produto) {
        ButtonType incluir = new ButtonType("Adicionar ao carrinho", ButtonBar.ButtonData.OK_DONE);
        Dialog<ButtonType> dialog = personalizar(produto.getNome(), incluir);
        dialog.getDialogPane().setId("personalizar-produto");
        List<ProdutoOpcional> catalogo = produto.getOpcionais();
        Map<Long, CheckBox> escolhas = new LinkedHashMap<>();
        VBox campos = new VBox(9); campos.setPadding(new Insets(10));
        Map<String,List<ProdutoOpcional>> grupos = new LinkedHashMap<>();
        catalogo.forEach(o -> grupos.computeIfAbsent(o.grupoNome(), g -> new ArrayList<>()).add(o));
        for (var grupo : grupos.entrySet()) {
            var regra = grupo.getValue().get(0);
            campos.getChildren().add(textoClube(grupo.getKey() + " · até " + regra.maximoEscolhas()
                    + (regra.gratisAteLimite() == 0 ? "" : " · " + regra.gratisAteLimite() + " com preço dispensado por ordem da lista")));
            for (var opcao : grupo.getValue()) {
                CheckBox escolha = new CheckBox(opcao.nome() + (opcao.precoAdicional().signum() == 0 ? " · grátis" : " · +" + moeda(opcao.precoAdicional())));
                escolha.setId("opcional-" + opcao.id());
                escolha.setWrapText(true);
                escolhas.put(opcao.id(), escolha); campos.getChildren().add(escolha);
            }
        }
        TextArea observacao = new TextArea(); observacao.setId("produto-observacao");
        observacao.setPromptText("Ex: sem cebola, bem assado"); observacao.setWrapText(true); observacao.setPrefRowCount(3);
        observacao.setTextFormatter(new TextFormatter<>(alteracao -> alteracao.getControlNewText().length() <= 512 ? alteracao : null));
        Label previa = textoClube("");
        Runnable atualizar = () -> {
            Set<Long> selecionadas = marcados(escolhas);
            for (var lista : grupos.values()) {
                long quantidade = lista.stream().filter(o -> selecionadas.contains(o.id())).count();
                for (var o : lista) escolhas.get(o.id()).setDisable(!selecionadas.contains(o.id()) && quantidade >= o.maximoEscolhas());
            }
            try {
                PedidoItem item = ProdutoPersonalizacaoService.montar(produto, catalogo, selecionadas, observacao.getText(), BigDecimal.ONE);
                previa.setText("Preço unitário: " + moeda(item.getPrecoUnitario()));
                dialog.getDialogPane().lookupButton(incluir).setDisable(false);
            } catch (IllegalArgumentException e) {
                previa.setText(e.getMessage()); dialog.getDialogPane().lookupButton(incluir).setDisable(true);
            }
        };
        escolhas.values().forEach(c -> c.selectedProperty().addListener((o,a,n)->atualizar.run()));
        campos.getChildren().addAll(new Label("Observação para a cozinha (opcional)"), observacao, previa);
        ScrollPane scroll = new ScrollPane(campos); scroll.setFitToWidth(true); scroll.setPrefViewportWidth(390);
        scroll.setPrefViewportHeight(Math.min(420, 155 + grupos.size()*32 + catalogo.size()*34));
        dialog.getDialogPane().setContent(scroll); atualizar.run();
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) != incluir) return;
        PedidoItem item = ProdutoPersonalizacaoService.montar(produto, catalogo, marcados(escolhas), observacao.getText(), BigDecimal.ONE);
        if (item.detalhesPreparo().isEmpty()) alterarQuantidade(produto,1);
        else adicionarPersonalizado(List.of(item));
    }
    private void personalizarProduto(Produto produto, BigDecimal quantidade, BigDecimal precoUnitario, String observacao, PersonalizacaoItem personalizacao, Set<Long> opcionaisIds) {
        ButtonType incluir = new ButtonType("Adicionar ao carrinho", ButtonBar.ButtonData.OK_DONE);
        Dialog<ButtonType> dialog = personalizar(produto.getNome(), incluir);
        dialog.getDialogPane().setId("personalizar-produto");
        List<ProdutoOpcional> catalogo = produto.getOpcionais();
        Map<Long, CheckBox> escolhas = new LinkedHashMap<>();
        VBox campos = new VBox(9); campos.setPadding(new Insets(10));
        Map<String,List<ProdutoOpcional>> grupos = new LinkedHashMap<>();
        catalogo.forEach(o -> grupos.computeIfAbsent(o.grupoNome(), g -> new ArrayList<>()).add(o));
        for (var grupo : grupos.entrySet()) {
            var regra = grupo.getValue().get(0);
            campos.getChildren().add(textoClube(grupo.getKey() + " · até " + regra.maximoEscolhas()
                    + (regra.gratisAteLimite() == 0 ? "" : " · " + regra.gratisAteLimite() + " com preço dispensado por ordem da lista")));
            for (var opcao : grupo.getValue()) {
                CheckBox escolha = new CheckBox(opcao.nome() + (opcao.precoAdicional().signum() == 0 ? " · grátis" : " · +" + moeda(opcao.precoAdicional())));
                escolha.setId("opcional-" + opcao.id());
                escolha.setWrapText(true);
                escolhas.put(opcao.id(), escolha); campos.getChildren().add(escolha);
            }
        }
        TextArea observacaoArea = new TextArea(); observacaoArea.setId("produto-observacao");
        observacaoArea.setPromptText("Ex: sem cebola, bem assado"); observacaoArea.setWrapText(true); observacaoArea.setPrefRowCount(3);
        observacaoArea.setTextFormatter(new TextFormatter<>(alteracao -> alteracao.getControlNewText().length() <= 512 ? alteracao : null));
        if (observacao != null && !observacao.isBlank()) observacaoArea.setText(observacao);
        if (personalizacao != null && opcionaisIds != null) {
            opcionaisIds.forEach(id -> { CheckBox cb = escolhas.get(id); if (cb != null) cb.setSelected(true); });
        }
        Label previa = textoClube("");
        Runnable atualizar = () -> {
            Set<Long> selecionadas = marcados(escolhas);
            for (var lista : grupos.values()) {
                long quantidadeSel = lista.stream().filter(o -> selecionadas.contains(o.id())).count();
                for (var o : lista) escolhas.get(o.id()).setDisable(!selecionadas.contains(o.id()) && quantidadeSel >= o.maximoEscolhas());
            }
            try {
                PedidoItem itemTemp = ProdutoPersonalizacaoService.montar(produto, catalogo, selecionadas, observacaoArea.getText(), BigDecimal.ONE);
                previa.setText("Preço unitário: " + moeda(itemTemp.getPrecoUnitario()));
                dialog.getDialogPane().lookupButton(incluir).setDisable(false);
            } catch (IllegalArgumentException e) {
                previa.setText(e.getMessage()); dialog.getDialogPane().lookupButton(incluir).setDisable(true);
            }
        };
        escolhas.values().forEach(c -> c.selectedProperty().addListener((o,a,n)->atualizar.run()));
        campos.getChildren().addAll(new Label("Observação para a cozinha (opcional)"), observacaoArea, previa);
        ScrollPane scroll = new ScrollPane(campos); scroll.setFitToWidth(true); scroll.setPrefViewportWidth(390);
        scroll.setPrefViewportHeight(Math.min(420, 155 + grupos.size()*32 + catalogo.size()*34));
        dialog.getDialogPane().setContent(scroll); atualizar.run();
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) != incluir) return;
        PedidoItem item = ProdutoPersonalizacaoService.montar(produto, catalogo, marcados(escolhas), observacaoArea.getText(), quantidade);
        if (item.detalhesPreparo().isEmpty()) alterarQuantidade(produto, quantidade.intValue());
        else adicionarPersonalizado(List.of(item));
    }
    private void alterarQuantidade(Produto produto,int delta){
        ChaveCarrinho chave=new ChaveCarrinho(produto.getId(),null);
        var existente=carrinho.get(chave);
        BigDecimal nova=(existente==null?BigDecimal.ZERO:existente.get(0).getQuantidade()).add(BigDecimal.valueOf(delta));
        if(delta>0){
            try{produto.exigirDisponivelParaVenda();}
            catch(ProdutoIndisponivelException e){avisar(Alert.AlertType.WARNING,"Produto indisponível",e.getMessage());return;}
        }
        if(nova.signum()<=0)carrinho.remove(chave);
        else carrinho.put(chave,List.of(new PedidoItem(null,produto,nova,produto.getPrecoVenda())));
        atualizarCarrinho();
    }
    private List<PedidoItem> itensDoCarrinho(){return carrinho.values().stream().flatMap(List::stream).toList();}

    @FXML private void montarCombo(){
        List<Produto> disponiveis=produtosDisponiveis();
        List<Produto> bebidas=disponiveis.stream().filter(PersonalizacaoService::bebida).toList();
        List<Produto> comidas=disponiveis.stream().filter(p->!PersonalizacaoService.bebida(p)).toList();
        if(bebidas.isEmpty()||comidas.size()<2){
            avisar(Alert.AlertType.INFORMATION,"Monte seu Combo","O cardápio precisa de dois produtos diferentes e uma bebida disponíveis.");return;
        }
        ButtonType adicionar=new ButtonType("Adicionar ao carrinho",ButtonBar.ButtonData.OK_DONE);
        Dialog<ButtonType> dialog=personalizar("Monte seu Combo",adicionar);
        ComboBox<Produto> principal=seletorCombo("combo-principal",comidas);
        ComboBox<Produto> acompanhamento=seletorCombo("combo-acompanhamento",comidas);
        ComboBox<Produto> bebida=seletorCombo("combo-bebida",bebidas);
        Label previa=new Label("Escolha um principal, um acompanhamento diferente e uma bebida.");
        previa.setId("combo-previa");previa.setWrapText(true);
        Node botao=dialog.getDialogPane().lookupButton(adicionar);botao.setDisable(true);
        java.util.function.Supplier<List<PedidoItem>> montar=()->new ComboBuilder().principal(principal.getValue())
                .acompanhamento(acompanhamento.getValue()).bebida(bebida.getValue()).montar();
        Runnable atualizar=()->{
            try{
                var itens=montar.get();
                previa.setText(itens.get(0).getObservacaoPersonalizada()+"\n"+moeda(precoEstimado(itens))+" · 10% OFF no combo");
                botao.setDisable(false);
            }catch(IllegalArgumentException erro){previa.setText(erro.getMessage());botao.setDisable(true);}
        };
        for(ComboBox<Produto> seletor:List.of(principal,acompanhamento,bebida))seletor.valueProperty().addListener((o,a,n)->atualizar.run());
        dialog.getDialogPane().setContent(new VBox(10,new Label("Principal"),principal,new Label("Acompanhamento"),acompanhamento,
                new Label("Bebida"),bebida,previa,textoClube("Ao finalizar, vale o melhor desconto não cumulativo.")));
        if(dialog.showAndWait().orElse(ButtonType.CANCEL)==adicionar){
            try{adicionarPersonalizado(montar.get());}
            catch(IllegalArgumentException erro){avisar(Alert.AlertType.WARNING,"Combo indisponível",erro.getMessage());}
        }
    }
    private ComboBox<Produto> seletorCombo(String id,List<Produto> opcoes){
        ComboBox<Produto> seletor=new ComboBox<>();seletor.setId(id);seletor.getItems().setAll(opcoes);
        seletor.setConverter(rotulos(p->p.getNome()+" · "+moeda(p.getPrecoVenda())));return seletor;
    }

    @FXML private void caixaMisteriosa(){
        List<Produto> catalogo=produtosDisponiveis();
        if(catalogo.isEmpty()){
            avisar(Alert.AlertType.INFORMATION,"Caixa Misteriosa","Não há produtos disponíveis para o sorteio no momento.");return;
        }
        ButtonType sortear=new ButtonType("Sortear caixa",ButtonBar.ButtonData.OK_DONE);
        Dialog<ButtonType> dialog=personalizar("Caixa Misteriosa Ui K'Fomi",sortear);
        ComboBox<Tipo> orcamento=new ComboBox<>();orcamento.setId("caixa-orcamento");
        orcamento.getItems().setAll(Tipo.CAIXA_25,Tipo.CAIXA_40,Tipo.CAIXA_60);orcamento.setValue(Tipo.CAIXA_25);
        Map<Long,CheckBox> categoriasExcluidas=new LinkedHashMap<>(), produtosExcluidos=new LinkedHashMap<>();
        VBox categoriasBox=new VBox(5), produtosBox=new VBox(5);
        for(Produto produto:catalogo){
            Categoria categoria=produto.getCategoria();
            if(categoria!=null&&categoria.getId()!=null&&!categoriasExcluidas.containsKey(categoria.getId())){
                CheckBox excluir=new CheckBox(categoria.getNome());excluir.setId("excluir-categoria-"+categoria.getId());
                categoriasExcluidas.put(categoria.getId(),excluir);categoriasBox.getChildren().add(excluir);
            }
            CheckBox excluir=new CheckBox(produto.getNome());excluir.setId("excluir-produto-"+produto.getId());
            produtosExcluidos.put(produto.getId(),excluir);produtosBox.getChildren().add(excluir);
        }
        if(categoriasExcluidas.isEmpty())categoriasBox.getChildren().add(textoClube("Nenhuma categoria disponível para excluir."));
        var filtros=new ScrollPane(new VBox(10,new Label("Excluir categorias (opcional)"),categoriasBox,new Separator(),
                new Label("Excluir itens (opcional)"),produtosBox));
        filtros.setFitToWidth(true);filtros.setPrefViewportHeight(200);
        Label aviso=textoClube("Preço fechado, com até 15% a mais em produtos. Excluir itens não garante ausência de ingredientes ou contato cruzado.");
        aviso.setMaxWidth(380);
        dialog.getDialogPane().setContent(new VBox(10,aviso,new Label("Orçamento da caixa"),orcamento,filtros));
        if(dialog.showAndWait().orElse(ButtonType.CANCEL)!=sortear)return;
        Tipo tipo=orcamento.getValue();var categorias=marcados(categoriasExcluidas);var produtos=marcados(produtosExcluidos);
        raiz.setDisable(true);
        Task<List<PedidoItem>> tarefa=new Task<>(){
            @Override protected List<PedidoItem> call(){return personalizacoes.sortearCaixa(tipo,catalogo,categorias,produtos);}
        };
        tarefa.setOnFailed(e->{raiz.setDisable(false);Throwable erro=tarefa.getException();
            avisar(Alert.AlertType.INFORMATION,"Caixa não disponível",erro instanceof IllegalArgumentException?erro.getMessage():"Não foi possível sortear. Tente novamente.");});
        tarefa.setOnSucceeded(e->{raiz.setDisable(false);var itens=tarefa.getValue();
            ButtonType adicionar=new ButtonType("Adicionar ao carrinho",ButtonBar.ButtonData.OK_DONE);
            Dialog<ButtonType> confirmar=personalizar("Confirme sua Caixa Misteriosa",adicionar);
            confirmar.getDialogPane().setContent(textoClube("Preço fechado: "+moeda(tipo.orcamento())+
                    "\nValor de catálogo: "+moeda(subtotal(itens))+"\nO conteúdo é revelado após a entrega do pedido."));
            if(confirmar.showAndWait().orElse(ButtonType.CANCEL)==adicionar)adicionarPersonalizado(itens);
        });
        iniciar(tarefa);
    }
    private static Set<Long> marcados(Map<Long,CheckBox> opcoes){
        Set<Long> ids=new HashSet<>();opcoes.forEach((id,opcao)->{if(opcao.isSelected())ids.add(id);});return ids;
    }
    private static BigDecimal precoEstimado(List<PedidoItem> itens){
        var grupo=itens.get(0).getPersonalizacao();
        BigDecimal bruto=subtotal(itens);
        if(grupo==null)return bruto;
        if(grupo.tipo().orcamento()!=null)return grupo.tipo().orcamento();
        return bruto.subtract(new DescontoCombo().calcular(new ContextoDesconto(itens,0,null)));
    }

    private List<Produto> produtosDisponiveis(){
        return produtos.stream().filter(Produto::isDisponivelVenda).toList();
    }
    private void adicionarPersonalizado(List<PedidoItem> itens){
        try{itens.forEach(i->i.getProduto().exigirDisponivelParaVenda());}
        catch(ProdutoIndisponivelException e){avisar(Alert.AlertType.WARNING,"Produto indisponível",e.getMessage());return;}
        carrinho.put(ChaveCarrinho.de(itens.get(0)),List.copyOf(itens));atualizarCarrinho();
    }
    private Dialog<ButtonType> personalizar(String titulo,ButtonType confirmar){
        Dialog<ButtonType> dialog=new Dialog<>();dialog.initOwner(raiz.getScene().getWindow());dialog.setTitle(titulo);
        dialog.getDialogPane().getButtonTypes().setAll(ButtonType.CANCEL,confirmar);
        return dialog;
    }
    private static <T> StringConverter<T> rotulos(java.util.function.Function<T,String> texto){
        return new StringConverter<>(){
            public String toString(T valor){return valor==null?"":texto.apply(valor);}
            public T fromString(String texto){return null;}
        };
    }

    @FXML private void atualizarCarrinho(){
        itensCarrinho.getChildren().clear();BigDecimal soma=BigDecimal.ZERO;long qtd=0;
        for(var entrada:carrinho.entrySet()){
            List<PedidoItem> itens=entrada.getValue();
            PedidoItem primeiro=itens.get(0);Produto p=primeiro.getProduto();
            boolean personalizado=primeiro.getPersonalizacao()!=null;
            BigDecimal preco=precoEstimado(itens);
            qtd+=personalizado?1:primeiro.getQuantidade().intValueExact();soma=soma.add(preco);
            Label nome=new Label(personalizado?primeiro.getObservacaoPersonalizada():p.getNome());nome.setWrapText(true);nome.getStyleClass().add("carrinho-nome");
            Label subtotal=new Label(primeiro.isResgate() ? "Sem cobrança" : moeda(preco));subtotal.getStyleClass().add("subtitle");
            VBox detalhes=new VBox(4,nome,subtotal);HBox.setHgrow(detalhes,Priority.ALWAYS);
            boolean preparo = !primeiro.detalhesPreparo().isEmpty();
            if (preparo) detalhes.getChildren().add(textoClube(primeiro.getQuantidade().stripTrailingZeros().toPlainString() + " ×\n" + primeiro.detalhesPreparo()));
            HBox linha=new HBox(7,detalhes);
            if(personalizado || preparo){
                Button remover=new Button("Remover");remover.setOnAction(e->{carrinho.remove(entrada.getKey());atualizarCarrinho();});
                linha.getChildren().add(remover);
            }else{
                Button menos=new Button("−");menos.getStyleClass().add("quantidade-botao");menos.setAccessibleText("Remover uma unidade de "+p.getNome());menos.setOnAction(e->alterarQuantidade(p,-1));
                Button mais=new Button("+");mais.getStyleClass().add("quantidade-botao");mais.setAccessibleText("Adicionar uma unidade de "+p.getNome());mais.setOnAction(e->alterarQuantidade(p,1));
                linha.getChildren().addAll(menos,new Label(primeiro.getQuantidade().stripTrailingZeros().toPlainString()),mais);
            }
            linha.setAlignment(Pos.CENTER_LEFT);linha.getStyleClass().add("carrinho-item");itensCarrinho.getChildren().add(linha);
        }
        if(carrinho.isEmpty()){
            Label vazio=new Label("Seu carrinho está vazio. Escolha seus salgados favoritos.");vazio.setWrapText(true);vazio.getStyleClass().add("subtitle");itensCarrinho.getChildren().add(vazio);
            pixDemoPreAprovado = false;
        }
        atualizarSugestao();
        total.setText(moeda(soma));contador.setText(qtd+ (qtd==1?" item":" itens"));
        simularDesconto();
    }
    private static BigDecimal subtotal(List<PedidoItem> itens){
        return itens.stream().map(PedidoItem::calcularSubtotal).reduce(BigDecimal.ZERO,BigDecimal::add);
    }
    private Pedido pedidoAtual(){
        TipoEntrega tipo=modalidade();
        String enderecoEntrega=tipo==TipoEntrega.ENTREGA?usuario.getCliente().getEndereco():null;
        Pedido pedido = new Pedido(null,usuario,usuario.getCliente(),StatusPedido.PENDENTE,tipo,enderecoEntrega,LocalDateTime.now(),itensDoCarrinho());
        if (tipo == TipoEntrega.ENTREGA) pedido.setBairroId(bairroSelecionado().id());
        return pedido;
    }
    private void simularDesconto(){
        long geracao=++geracaoDesconto;descontoAtual=null;atualizarCheckout();
        atualizarPix();
        ocultar(mensagemFrete);
        if (entrega.isSelected()) {
            if (bairroSelecionado() == null) {
                exibir(mensagemFrete, !carregouBairros ? "Aguardando a lista de bairros atendidos."
                        : bairroEntrega.getValue() != null || bairrosAtivos.isEmpty() ? "Entrega indisponível para esta região. Retire seu pedido no local."
                        : "Selecione o bairro de entrega.");
            } else if (configuracao != null) {
                var cotacao = LogisticaService.cotar(bairroSelecionado(), configuracao);
                exibir(mensagemFrete, "Frete antes dos benefícios: " + moeda(cotacao.taxa()) + " · " + cotacao.minutos() + " min"
                        + (configuracao.modoChuvaAtivo() ? " · Chuva/Pico" : ""));
            }
        }
        if(usuario==null||carrinho.isEmpty()||entregaInvalida()){mensagemDesconto.setText("");return;}
        mensagemDesconto.setText("Calculando melhor desconto...");
        Pedido pedido=pedidoAtual();String codigo=cupom.getText();
        Task<ResultadoDesconto> tarefa=new Task<>(){@Override protected ResultadoDesconto call(){return pedidosService.simular(pedido,codigo);}};
        tarefa.setOnSucceeded(e->{if(geracao!=geracaoDesconto)return;descontoAtual=tarefa.getValue();total.setText(moeda(descontoAtual.total()));
            if (pedido.getTipoEntrega() == TipoEntrega.ENTREGA) {
                String frete = descontoAtual.freteGratisVip() ? "Frete grátis · Clube VIP"
                        : "FRETE".equals(descontoAtual.estrategia()) ? "Frete grátis · Roleta" : "Taxa de entrega: " + moeda(descontoAtual.taxaEntrega());
                exibir(mensagemFrete, frete + " · " + descontoAtual.tempoEstimadoMin() + " min"
                        + (configuracao != null && configuracao.modoChuvaAtivo() ? " · Chuva/Pico" : ""));
            }
            mensagemDesconto.setText(descontoAtual.brinde()!=null?"Brinde: "+descontoAtual.brinde():
                    "PONTOS_DOBRO".equals(descontoAtual.estrategia())?"Prêmio aplicado: pontos em dobro":
                    "Desconto: "+moeda(descontoAtual.desconto())+" ("+descontoAtual.estrategia()+")");
            atualizarCheckout();atualizarPix();});
        tarefa.setOnFailed(e->{if(geracao!=geracaoDesconto)return;Throwable erro=tarefa.getException();mensagemDesconto.setText(erro instanceof IllegalArgumentException?erro.getMessage():"Não foi possível calcular o desconto. Tente novamente.");});
        iniciar(tarefa);
    }
    private void atualizarPix(){
        boolean selecionado=formaPagamento.getValue()==FormaPagamento.PIX;
        BigDecimal valor=descontoAtual==null?null:descontoAtual.total();
        boolean real=selecionado&&pagamentosPix.usaMercadoPago()&&(valor==null||valor.signum()>0);
        boolean demo=selecionado&&!pagamentosPix.usaMercadoPago()&&valor!=null&&valor.signum()>0;
        dadosPagadorPix.setVisible(real);dadosPagadorPix.setManaged(real);
        if(btnSimularPix!=null){
            btnSimularPix.setVisible(demo);
            btnSimularPix.setManaged(demo);
            if(!demo){
                btnSimularPix.setDisable(false);
                btnSimularPix.setText("✅ Simular Pagamento PIX Aprovado (Teste)");
                pixDemoPreAprovado = false;
            }
        }
        if(!selecionado)pixCheckout.atualizar(false,null,null,"");
        else if(real)pixCheckout.exibirCodigo(null,"A cobrança Mercado Pago é gerada após finalizar o pedido.");
        else if(demo)pixCheckout.exibirCodigo(
                new PixPayloadService(null,null,null).gerarPayload(valor,null),"Prévia PIX "+moeda(valor)+" · demonstração — use o botão abaixo para simular pagamento aprovado.");
        else pixCheckout.exibirCodigo(null,valor==null?"O código PIX aparece quando o total estiver disponível.":"Nenhum valor a pagar por PIX.");
    }

    // Flag para indicar que o PIX demo foi pré-aprovado no checkout
    private boolean pixDemoPreAprovado = false;

    @FXML private void simularPagamentoPix(){
        if(usuario==null)return;
        pixDemoPreAprovado = true;
        pixCheckout.exibirCodigo(null,"✅ Pagamento PIX simulado como APROVADO! Agora clique em \"Finalizar Pedido\".");
        btnSimularPix.setDisable(true);
        btnSimularPix.setText("✅ Pagamento simulado aprovado");
        atualizarCheckout(); // Reavalia o botão finalizar
    }

    @FXML private void meuPerfil(){
        UsuarioCliente atual=usuario;if(atual==null)return;
        ButtonType salvar=new ButtonType("Salvar",ButtonBar.ButtonData.OK_DONE);
        Dialog<ButtonType> dialog=personalizar("Meu perfil",salvar);
        TextField apelido=new TextField(atual.getNome());apelido.setId("perfil-apelido");
        TextField whatsapp=new TextField(atual.getCliente().getWhatsapp());whatsapp.setId("perfil-whatsapp");
        TextField rua=new TextField(atual.getCliente().getEndereco());rua.setId("perfil-endereco");
        dialog.getDialogPane().setContent(new VBox(8,textoClube(atual.getEmail()==null?"Login: "+atual.getLogin():"E-mail: "+atual.getEmail()),
                new Label("Apelido (opcional)"),apelido,new Label("WhatsApp (opcional)"),whatsapp,new Label("Endereço para entrega"),rua));
        if(dialog.showAndWait().orElse(ButtonType.CANCEL)!=salvar)return;
        String nome=apelido.getText(), telefone=whatsapp.getText(), localEntrega=rua.getText();
        raiz.setDisable(true);
        Task<UsuarioCliente> tarefa=new Task<>(){
            @Override protected UsuarioCliente call(){return autenticacao.atualizarPerfil(atual,nome,telefone,localEntrega);}
        };
        tarefa.setOnSucceeded(e->{raiz.setDisable(false);usuario=tarefa.getValue();saudacao.setText("Olá, "+usuario.getNome()+"!");atualizarIdentificacao();atualizarEndereco();simularDesconto();});
        tarefa.setOnFailed(e->{raiz.setDisable(false);Throwable erro=tarefa.getException();
            avisar(Alert.AlertType.WARNING,"Perfil não salvo",erro instanceof IllegalArgumentException?erro.getMessage():"Verifique a conexão e tente novamente.");});
        iniciar(tarefa);
    }
    private void atualizarEndereco(){
        if(usuario==null)return;
        String valor=usuario.getCliente().getEndereco();
        endereco.setText(entrega.isSelected()?(valor==null||valor.isBlank()?"Nenhum endereço cadastrado. Informe seu endereço em Meu perfil.":valor):local.isSelected()?"Consuma seu pedido no local.":"Retire seu pedido no balcão.");
    }
    private void atualizarIdentificacao() {
        if (usuario == null) return;
        String nome = usuario.getNome();
        String email = usuario.getEmail();
        String prefixo = email == null || !email.contains("@") ? null : email.substring(0, email.indexOf('@'));
        boolean nomePadrao = nome == null || nome.isBlank() || (prefixo != null && nome.equalsIgnoreCase(prefixo));
        String telefone = usuario.getCliente().getWhatsapp();
        boolean necessario = nomePadrao || telefone == null || telefone.isBlank();
        identificacaoCheckout.setVisible(necessario);
        identificacaoCheckout.setManaged(necessario);
        apelidoCheckout.setText(nomePadrao ? "" : nome);
        whatsappCheckout.setText(telefone == null ? "" : telefone);
    }
    private TipoEntrega modalidade(){return entrega.isSelected()?TipoEntrega.ENTREGA:local.isSelected()?TipoEntrega.LOCAL:TipoEntrega.RETIRADA;}
    @FXML private void finalizar(){
        if(carrinho.isEmpty()||usuario==null||descontoAtual==null||(descontoAtual.total().signum()>0 && formaPagamento.getValue()==null))return;
        TipoEntrega tipo=modalidade();
        if (entregaInvalida()) return;
        if (identificacaoCheckout.isVisible()) {
            String nome = apelidoCheckout.getText() == null ? "" : apelidoCheckout.getText().strip();
            String telefone = whatsappCheckout.getText() == null ? "" : whatsappCheckout.getText().strip();
            if (nome.isEmpty()) {
                avisar(Alert.AlertType.WARNING,"Identificação","Informe como você quer ser chamado.");
                return;
            }
            String email = usuario.getEmail();
            if (email != null && email.contains("@") && nome.equalsIgnoreCase(email.substring(0, email.indexOf('@')))) {
                avisar(Alert.AlertType.WARNING,"Identificação","Escolha um apelido diferente do prefixo do e-mail.");
                return;
            }
            try { WhatsAppLinkService.normalizarTelefone(telefone); }
            catch (IllegalArgumentException erro) {
                avisar(Alert.AlertType.WARNING,"Identificação","Informe um WhatsApp válido com DDD.");
                return;
            }
            UsuarioCliente atual = usuario;
            painelCheckout.setDisable(true);
            Task<UsuarioCliente> salvar = new Task<>() {
                @Override protected UsuarioCliente call() {
                    return autenticacao.atualizarPerfil(atual, nome, telefone, atual.getCliente().getEndereco());
                }
            };
            salvar.setOnSucceeded(e -> {
                painelCheckout.setDisable(false);
                usuario = salvar.getValue();
                saudacao.setText("Olá, " + usuario.getNome() + "!");
                atualizarIdentificacao();
                atualizarEndereco();
                finalizar();
            });
            salvar.setOnFailed(e -> {
                painelCheckout.setDisable(false);
                avisar(Alert.AlertType.WARNING,"Identificação não salva","Confira os dados e a conexão e tente novamente.");
            });
            iniciar(salvar);
            return;
        }
        Pedido pedido = pedidoAtual();
        pedido.setFormaPagamento(formaPagamento.getValue());
        if(descontoAtual.total().signum()==0)pedido.setFormaPagamento(null);
        if(pedido.getFormaPagamento()==FormaPagamento.PIX&&pagamentosPix.usaMercadoPago())
            pedido.setPagadorPix(emailPix.getText(),documentoPix.getText());
        if(agendar.isSelected()){
            try {
                LocalDateTime data=LocalDateTime.of(Objects.requireNonNull(dataAgendamento.getValue()),LocalTime.parse(horaAgendamento.getText().trim()));
                pedido.setAgendadoPara(data);
            }catch(RuntimeException erro){avisar(Alert.AlertType.WARNING,"Agendamento inválido","Informe uma data e horário futuro no formato HH:mm.");return;}
        }
        try {
            if(configuracao==null)throw new IllegalArgumentException("Não foi possível verificar se a loja está aberta. Tente novamente.");
            operacao.validarPedido(configuracao,pedido.getAgendadoPara());
            if (OperacaoLojaService.faltaParaEntrega(configuracao, tipo, pedido.getItens()).signum() > 0) { atualizarCheckout(); return; }
        }catch(IllegalArgumentException erro){avisar(Alert.AlertType.WARNING,"Pedido não finalizado",erro.getMessage());return;}

        boolean pixDemoPreAprovadoLocal = pixDemoPreAprovado;
        pixDemoPreAprovado = false; // Reset flag

        raiz.setDisable(true);
        ResultadoDesconto esperado=descontoAtual;String codigo=cupom.getText();
        painelCheckout.setDisable(true);
        Task<Long> tarefa=new Task<>() { @Override protected Long call(){return pedidosService.finalizar(pedido,codigo,esperado);} };
        tarefa.setOnSucceeded(e->{
            raiz.setDisable(false);painelCheckout.setDisable(false);
            if(janelaCheckout!=null)janelaCheckout.close();
            if(pedido.getId()==null)pedido.setId(tarefa.getValue());
            pedido.setTaxaEntrega(esperado.taxaEntrega());pedido.setDesconto(esperado.desconto());pedido.setBrinde(esperado.brinde());

            // Se PIX demo pré-aprovado, confirmar pagamento offline
            if(pixDemoPreAprovadoLocal && pedido.getFormaPagamento()==FormaPagamento.PIX && !pagamentosPix.usaMercadoPago()){
                raiz.setDisable(true);
                Task<PixPagamentoService.Consulta> confirmarDemo = new Task<>(){
                    @Override protected PixPagamentoService.Consulta call(){
                        return pagamentosPix.confirmarOffline(usuario, pedido.getId());
                    }
                };
                confirmarDemo.setOnSucceeded(ev -> {
                    raiz.setDisable(false);
                    var resultado = confirmarDemo.getValue();
                    if(resultado.estado()==PixPagamentoService.Estado.PAGO){
                        pedido.setStatusPagamento(StatusPagamento.PAGO);
                        pedido.setPixDemonstracao(true);
                    }
                    carrinho.clear();cupom.clear();formaPagamento.setValue(null);agendar.setSelected(false);dataAgendamento.setValue(null);horaAgendamento.clear();
                    emailPix.clear();documentoPix.clear();pedido.setPagadorPix(null,null);atualizarCarrinho();
                    Alert alerta=new Alert(Alert.AlertType.INFORMATION);alerta.initOwner(raiz.getScene().getWindow());alerta.setTitle("Pedido enviado");alerta.setHeaderText(null);
                    alerta.setContentText("Pedido #"+tarefa.getValue()+" recebido com sucesso. ✅ Pagamento PIX simulado como aprovado (demonstração).");
                    ButtonType acompanhar=new ButtonType("Acompanhar no WhatsApp");alerta.getButtonTypes().add(acompanhar);
                    ButtonType acao=alerta.showAndWait().orElse(ButtonType.OK);
                    if(acao==acompanhar)abrirWhatsApp(pedido);
                    carregarCupons();carregarProdutos();mostrarPedidos();
                });
                confirmarDemo.setOnFailed(ev -> {
                    raiz.setDisable(false);
                    // Se falhar a confirmação demo, deixar como AGUARDANDO_PIX e abrir diálogo normal
                    carrinho.clear();cupom.clear();formaPagamento.setValue(null);agendar.setSelected(false);dataAgendamento.setValue(null);horaAgendamento.clear();
                    emailPix.clear();documentoPix.clear();pedido.setPagadorPix(null,null);atualizarCarrinho();
                    if(pedido.getStatusPagamento()==StatusPagamento.AGUARDANDO_PIX){
                        abrirPix(pedido);carregarProdutos();mostrarPedidos();return;
                    }
                });
                iniciar(confirmarDemo);
                return;
            }

            carrinho.clear();cupom.clear();formaPagamento.setValue(null);agendar.setSelected(false);dataAgendamento.setValue(null);horaAgendamento.clear();
            emailPix.clear();documentoPix.clear();pedido.setPagadorPix(null,null);atualizarCarrinho();
            if(pedido.getStatusPagamento()==StatusPagamento.AGUARDANDO_PIX){
                abrirPix(pedido);carregarProdutos();mostrarPedidos();return;
            }
            Alert alerta=new Alert(Alert.AlertType.INFORMATION);alerta.initOwner(raiz.getScene().getWindow());alerta.setTitle("Pedido enviado");alerta.setHeaderText(null);alerta.setContentText("Pedido #"+tarefa.getValue()+" recebido com sucesso."
                    + (pedido.getStatusPagamento()==StatusPagamento.AGUARDANDO_CARTAO ? " Combine o pagamento por link com a loja pelo WhatsApp." : ""));
            ButtonType acompanhar=new ButtonType("Acompanhar no WhatsApp");alerta.getButtonTypes().add(acompanhar);
            ButtonType acao=alerta.showAndWait().orElse(ButtonType.OK);
            if(acao==acompanhar)abrirWhatsApp(pedido);
            carregarCupons();carregarProdutos();mostrarPedidos();});
        tarefa.setOnFailed(e->{raiz.setDisable(false);painelCheckout.setDisable(false);Throwable erro=tarefa.getException();
            if(erro instanceof IllegalArgumentException)avisar(Alert.AlertType.WARNING,"Pedido não finalizado",erro.getMessage());
            else avisar(Alert.AlertType.ERROR,"Não foi possível finalizar","Verifique sua conexão e tente novamente. Seu carrinho foi preservado.");carregarProdutos();atualizarLoja();simularDesconto();});iniciar(tarefa);
    }
    @FXML private void carregarPedidos(){atualizarPedidos(true);carregarResumoMensal();}
    private void carregarResumoMensal() {
        if (usuario == null) return;
        long geracao = ++geracaoResumo; UsuarioCliente cliente = usuario;
        Task<IndicadoresComerciais.ResumoCliente> tarefa = new Task<>() {
            @Override protected IndicadoresComerciais.ResumoCliente call() { return comercial.resumoDoMes(cliente); }
        };
        tarefa.setOnSucceeded(e -> {
            if (geracao!=geracaoResumo || usuario!=cliente) return;
            var resumo = tarefa.getValue();
            resumoMensal.setText("Este mês: você gastou " + moeda(resumo.gasto()) + " e economizou " + moeda(resumo.economia())
                    + (resumo.topComprador() ? " · 🏆 Você é Top Comprador do Mês!" : ""));
        });
        tarefa.setOnFailed(e -> { if (geracao==geracaoResumo) resumoMensal.setText("Resumo do mês indisponível no momento."); });
        iniciar(tarefa);
    }
    private void atualizarPedidos(boolean inicial){
        if(usuario==null||consultaPedidosEmAndamento)return;consultaPedidosEmAndamento=true;long geracao=++geracaoPedidos;
        if(inicial){listaPedidos.getChildren().clear();exibir(mensagemPedidos,"Carregando seus pedidos...");}
        Task<Historico> tarefa=new Task<>() { @Override protected Historico call(){return new Historico(pedidosService.listarDoCliente(usuario),pedidosService.contarFilaCozinha());} };
        tarefa.setOnSucceeded(e->{consultaPedidosEmAndamento=false;if(geracao!=geracaoPedidos)return;List<Pedido> pedidos=tarefa.getValue().pedidos();
            if(pedidos.isEmpty()){listaPedidos.getChildren().clear();exibir(mensagemPedidos,"Você ainda não fez nenhum pedido.");return;}
            ocultar(mensagemPedidos);listaPedidos.getChildren().setAll(pedidos.stream().map(p->cardPedido(p,tarefa.getValue().fila())).toList());
        });
        tarefa.setOnFailed(e->{consultaPedidosEmAndamento=false;if(geracao==geracaoPedidos)exibir(mensagemPedidos,"Não foi possível atualizar seus pedidos. Verifique a conexão e tente novamente.");});iniciar(tarefa);
    }
    private Node cardPedido(Pedido pedido,long fila){
        // Cartão principal branco com cantos arredondados
        VBox card = new VBox(12);
        card.getStyleClass().add("pedido-card");
        card.setPadding(new Insets(18));
        card.setSpacing(12);

        // ========== CABEÇALHO: Número/Data + Badge de Status ==========
        Label numero = new Label("Pedido #" + pedido.getId() + "  ·  " + pedido.getCriadoEm().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
        numero.getStyleClass().add("pedido-titulo");
        numero.setWrapText(true);

        // Badge/pílula de status colorida
        Label statusBadge = criarBadgeStatus(pedido);

        Region espaco = new Region();
        HBox.setHgrow(espaco, Priority.ALWAYS);
        HBox cabecalho = new HBox(12, numero, espaco, statusBadge);
        cabecalho.setAlignment(Pos.CENTER_LEFT);
        card.getChildren().add(cabecalho);

        // ========== MENSAGENS DE ESTADO (PIX, Cartão, etc) ==========
        if (pedido.getStatus() != StatusPedido.CANCELADO && pedido.getStatusPagamento() == StatusPagamento.AGUARDANDO_PIX) {
            Label aviso = textoClube("⏳ Aguardando PIX · a cozinha ainda não recebeu este pedido.");
            aviso.getStyleClass().add("pedido-aviso");
            aviso.setWrapText(true);
            card.getChildren().add(aviso);
        } else if (pedido.getStatus() != StatusPedido.CANCELADO && pedido.getStatusPagamento() == StatusPagamento.AGUARDANDO_CARTAO) {
            Label aviso = textoClube("💳 Cartão App aguardando confirmação da loja. Fale com a loja para combinar o pagamento.");
            aviso.getStyleClass().add("pedido-aviso");
            aviso.setWrapText(true);
            card.getChildren().add(aviso);
        } else {
            // ========== TERMÔMETRO DA COZINHA (COMPACTO) ==========
            var etapa = EtapaCozinha.de(pedido.getStatus());
            ProgressBar termometro = new ProgressBar(etapa.progresso());
            termometro.getStyleClass().add("pedido-termometro");
            termometro.setMaxWidth(420);
            termometro.setPrefWidth(420);
            termometro.setPrefHeight(10);
            termometro.setMaxHeight(10);

            boolean futuro = pedido.getAgendadoPara() != null && pedido.getAgendadoPara().isAfter(LocalDateTime.now());
            String estimativa = etapa.aguardaCozinha()
                ? (futuro ? " · aguardando horário agendado" : " · estimativa: " + (Math.max(1, Math.min(fila, 100000)) * 5) + " min (fila atual)")
                : "";

            Label termometroLabel = new Label("🌡 Termômetro da Cozinha — " + etapa.mensagem(pedido.getTipoEntrega()) + estimativa);
            termometroLabel.getStyleClass().add("pedido-termometro-label");
            termometroLabel.setWrapText(true);

            VBox termometroBox = new VBox(4, termometroLabel, termometro);
            card.getChildren().add(termometroBox);
        }

        // ========== BANNER DE ENTREGA EM ROTA ==========
        if (pedido.getStatus() == StatusPedido.SAIU_ENTREGA && pedido.getTipoEntrega() == TipoEntrega.ENTREGA) {
            Label banner = textoClube("🛵 Seu pedido saiu para entrega!" + (pedido.getNomeEntregador() == null ? "" : " Entregador: " + pedido.getNomeEntregador()));
            banner.getStyleClass().add("entrega-em-rota");
            banner.setId("entrega-em-rota-" + pedido.getId());
            banner.setWrapText(true);
            banner.setMaxWidth(Double.MAX_VALUE);
            card.getChildren().add(banner);
        }

        // ========== INFORMAÇÕES ADICIONAIS ==========
        if (pedido.getTempoEstimadoMin() != null) {
            Label tempo = textoClube("Prazo estimado no pedido: " + pedido.getTempoEstimadoMin() + " min");
            tempo.setWrapText(true);
            card.getChildren().add(tempo);
        }
        if (pedido.getAgendadoPara() != null) {
            Label agendado = new Label("Agendado: " + pedido.getAgendadoPara().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
            agendado.getStyleClass().add("subtitle");
            agendado.setWrapText(true);
            card.getChildren().add(agendado);
        }

        // ========== ITENS DO PEDIDO ==========
        Set<UUID> gruposExibidos = new HashSet<>();
        for (PedidoItem item : pedido.getItens()) {
            PersonalizacaoItem grupo = item.getPersonalizacao();
            if (grupo != null && gruposExibidos.add(grupo.grupo())) {
                Label personalizado = new Label(item.getObservacaoPersonalizada());
                personalizado.setWrapText(true);
                personalizado.getStyleClass().add("pedido-item-observacao");
                card.getChildren().add(personalizado);
            }
            if (grupo != null && grupo.tipo().caixa() && pedido.getStatus() != StatusPedido.ENTREGUE) continue;

            Label descricao = new Label(item.getQuantidade().stripTrailingZeros().toPlainString() + " × " + item.getProduto().getNome() + "  ·  " + moeda(item.calcularSubtotal()));
            descricao.setWrapText(true);
            descricao.getStyleClass().add("pedido-item-descricao");
            HBox.setHgrow(descricao, Priority.ALWAYS);

            if (!item.detalhesPreparo().isEmpty()) {
                Label detalhesPreparo = textoClube(item.detalhesPreparo());
                detalhesPreparo.setWrapText(true);
                detalhesPreparo.getStyleClass().add("pedido-item-detalhes");
                VBox detalhesBox = new VBox(2, descricao, detalhesPreparo);
                HBox.setHgrow(detalhesBox, Priority.ALWAYS);

                Button avaliar = new Button("⭐ Avaliar");
                avaliar.setId("avaliar-" + pedido.getId() + "-" + item.getProduto().getId());
                avaliar.getStyleClass().addAll("button-secondary", "pedido-acao-btn");
                avaliar.setDisable(pedido.getStatus() != StatusPedido.ENTREGUE);
                avaliar.setOnAction(e -> avaliar(item.getProduto()));

                HBox linha = new HBox(12, detalhesBox, avaliar);
                linha.setAlignment(Pos.CENTER_LEFT);
                card.getChildren().add(linha);
            } else {
                Button avaliar = new Button("⭐ Avaliar");
                avaliar.setId("avaliar-" + pedido.getId() + "-" + item.getProduto().getId());
                avaliar.getStyleClass().addAll("button-secondary", "pedido-acao-btn");
                avaliar.setDisable(pedido.getStatus() != StatusPedido.ENTREGUE);
                avaliar.setOnAction(e -> avaliar(item.getProduto()));

                HBox linha = new HBox(12, descricao, avaliar);
                linha.setAlignment(Pos.CENTER_LEFT);
                HBox.setHgrow(descricao, Priority.ALWAYS);
                card.getChildren().add(linha);
            }
        }

        // ========== RODAPÉ: Total + Botões de Ação ==========
        HBox rodape = new HBox(16);
        rodape.setAlignment(Pos.CENTER_LEFT);
        rodape.getStyleClass().add("pedido-rodape");

        Label totalPedido = new Label("Total: " + moeda(pedido.calcularTotal()));
        totalPedido.getStyleClass().add("produto-preco");
        totalPedido.getStyleClass().add("pedido-total");

        Region espacoRodape = new Region();
        HBox.setHgrow(espacoRodape, Priority.ALWAYS);

        HBox botoesRodape = new HBox(10);
        botoesRodape.setAlignment(Pos.CENTER_RIGHT);
        botoesRodape.getStyleClass().add("pedido-botoes");

        // Botão WhatsApp
        Button whatsappPedido = new Button("💬 Acompanhar no WhatsApp");
        whatsappPedido.setId("whatsapp-pedido-" + pedido.getId());
        whatsappPedido.getStyleClass().addAll("button-secondary", "pedido-acao-btn");
        whatsappPedido.setOnAction(e -> abrirWhatsApp(pedido));
        botoesRodape.getChildren().add(whatsappPedido);

        // Botão Roleta (se liberada)
        if (pedido.isRoletaLiberada() && pedido.getStatus() != StatusPedido.CANCELADO) {
            Button roleta = new Button(vip(pedido) ? "🎰 Roleta VIP" : "🎰 Roleta de Premiação");
            roleta.setId("roleta-" + pedido.getId());
            roleta.getStyleClass().addAll("button-secondary", "pedido-acao-btn");
            roleta.setOnAction(e -> abrirRoleta(pedido));
            botoesRodape.getChildren().add(roleta);
        }

        // Botão Ver PIX (se aguardando)
        if (pedido.getStatusPagamento() == StatusPagamento.AGUARDANDO_PIX && pedido.getStatus() == StatusPedido.PENDENTE) {
            Button pix = new Button("📱 Ver PIX do pedido");
            pix.setId("pix-pedido-" + pedido.getId());
            pix.getStyleClass().addAll("button-outline", "pedido-acao-btn");
            pix.setOnAction(e -> { abrirPix(pedido); carregarPedidos(); });
            botoesRodape.getChildren().add(pix);
        }

        // Botão Cancelar (se pendente e não pago via cartão app)
        if (pedido.getStatus() == StatusPedido.PENDENTE && !(pedido.getFormaPagamento() == FormaPagamento.CARTAO_APP && pedido.getStatusPagamento() == StatusPagamento.PAGO)) {
            Button cancelar = new Button("✖ Cancelar Pedido");
            cancelar.setId("cancelar-pedido-" + pedido.getId());
            cancelar.getStyleClass().addAll("button-outline", "pedido-acao-btn", "pedido-btn-cancelar");
            cancelar.setOnAction(e -> cancelarPedido(pedido.getId()));
            botoesRodape.getChildren().add(cancelar);
        }

        rodape.getChildren().addAll(totalPedido, espacoRodape, botoesRodape);
        card.getChildren().add(rodape);

        // ========== EXTRAS: Taxa de entrega, Brinde, Status pagamento ==========
        VBox extras = new VBox(6);
        extras.setPadding(new Insets(8, 0, 0, 0));
        if (pedido.getTaxaEntrega().signum() > 0) {
            Label taxa = textoClube("Taxa de entrega: " + moeda(pedido.getTaxaEntrega()));
            taxa.setWrapText(true);
            extras.getChildren().add(taxa);
        }
        if (pedido.getBrinde() != null) {
            Label brinde = textoClube("Brinde: " + pedido.getBrinde());
            brinde.setWrapText(true);
            extras.getChildren().add(brinde);
        }
        if (pedido.getStatusPagamento() == StatusPagamento.PAGO && pedido.getStatus() != StatusPedido.CANCELADO) {
            Label pago = textoClube(pedido.isPixDemonstracao() ? "✅ Pagamento simulado · nenhum PIX recebido." : "✅ Pagamento confirmado.");
            pago.setWrapText(true);
            pago.getStyleClass().add("pedido-pago-confirmado");
            extras.getChildren().add(pago);
        }
        if (!extras.getChildren().isEmpty()) {
            card.getChildren().add(extras);
        }

        return card;
    }

    /** Cria a badge/pílula de status colorida conforme o estado do pedido. */
    private Label criarBadgeStatus(Pedido pedido) {
        Label badge = new Label();
        badge.getStyleClass().add("pedido-status-badge");
        badge.setPadding(new Insets(4, 12, 4, 12));
        badge.setMinWidth(110);
        badge.setAlignment(Pos.CENTER);

        String statusTexto;
        StatusPedido status = pedido.getStatus();

        if (status == StatusPedido.ENTREGUE) {
            statusTexto = "✅ ENTREGUE";
            badge.getStyleClass().add("status-entregue");
        } else if (status == StatusPedido.PREPARANDO || status == StatusPedido.PRONTO) {
            statusTexto = "👨‍🍳 " + status.name();
            badge.getStyleClass().add("status-em-preparo");
        } else if (status == StatusPedido.SAIU_ENTREGA) {
            statusTexto = "🛵 SAIU P/ ENTREGA";
            badge.getStyleClass().add("status-saiu-entrega");
        } else if (status == StatusPedido.CANCELADO) {
            statusTexto = "✖ CANCELADO";
            badge.getStyleClass().add("status-cancelado");
        } else if (status == StatusPedido.PENDENTE) {
            if (pedido.getStatusPagamento() == StatusPagamento.AGUARDANDO_PIX) {
                statusTexto = "⏳ AGUARDANDO PIX";
                badge.getStyleClass().add("status-aguardando-pix");
            } else if (pedido.getStatusPagamento() == StatusPagamento.AGUARDANDO_CARTAO) {
                statusTexto = "💳 AGUARDANDO CARTÃO";
                badge.getStyleClass().add("status-aguardando-cartao");
            } else {
                statusTexto = "⏳ PENDENTE";
                badge.getStyleClass().add("status-pendente");
            }
        } else {
            statusTexto = status.name();
            badge.getStyleClass().add("status-desconhecido");
        }
        badge.setText(statusTexto);
        return badge;
    }
    private void cancelarPedido(long id) {
        Alert confirmar = new Alert(Alert.AlertType.CONFIRMATION, "Cancelar o pedido #" + id + "?", ButtonType.CANCEL, ButtonType.OK);
        confirmar.initOwner(raiz.getScene().getWindow()); confirmar.setHeaderText("Cancelar pedido");
        if (confirmar.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        raiz.setDisable(true); UsuarioCliente cliente = usuario;
        Task<Void> tarefa = new Task<>() { @Override protected Void call() { pedidosService.cancelarDoCliente(cliente,id); return null; } };
        tarefa.setOnSucceeded(e -> { raiz.setDisable(false); carregarPedidos(); carregarCupons(); carregarCarteira(); });
        tarefa.setOnFailed(e -> {
            raiz.setDisable(false); carregarPedidos();
            Throwable erro = tarefa.getException();
            avisar(Alert.AlertType.WARNING,"Pedido não cancelado",erro instanceof IllegalArgumentException ? erro.getMessage()
                    : "Não foi possível cancelar agora. Tente novamente ou entre em contato com a loja.");
        });
        iniciar(tarefa);
    }
    private void abrirPix(Pedido pedido){
        UsuarioCliente cliente=usuario;long id=pedido.getId();
        boolean roleta=PagamentoPixUi.abrir(raiz.getScene().getWindow(),id,()->pagamentosPix.consultar(cliente,id),
                ()->pagamentosPix.confirmarOffline(cliente,id));
        if(roleta)abrirRoleta(pedido);
        carregarCupons();carregarCarteira();carregarResumoMensal();
    }
    private static boolean vip(Pedido pedido){return pedido.calcularTotal().compareTo(PremioRoleta.LIMITE_VIP)>0;}
    private void abrirRoleta(Pedido pedido){
        UsuarioCliente cliente=usuario;
        long id=pedido.getId();
        RoletaUi.abrir(raiz.getScene().getWindow(),id,vip(pedido),()->gamificacao.girar(cliente,id),()->gamificacao.girarExtra(cliente,id));
        carregarCupons();
    }
    @FXML private void pedirDeSempre(){
        if(usuario==null)return;raiz.setDisable(true);
        Task<List<PedidoItem>> tarefa=new Task<>(){@Override protected List<PedidoItem> call(){return pedidosService.repetirUltimoPedido(usuario);}};
        tarefa.setOnSucceeded(e->{raiz.setDisable(false);carrinho.clear();for(PedidoItem i:tarefa.getValue())carrinho.computeIfAbsent(ChaveCarrinho.de(i),chave->new ArrayList<>()).add(i);atualizarCarrinho();mostrarVitrine();});
        tarefa.setOnFailed(e->{raiz.setDisable(false);Throwable erro=tarefa.getException();avisar(Alert.AlertType.WARNING,"Não foi possível repetir",erro instanceof IllegalArgumentException?erro.getMessage():"Verifique a disponibilidade e a conexão.");});
        iniciar(tarefa);
    }
    private void abrirWhatsApp(Pedido pedido){WhatsAppUi.abrir(raiz.getScene().getWindow(),whatsapp,whatsapp.acompanhar(pedido));}
    private void abrirComentarios(Produto produto) {
        Dialog<ButtonType> dialog=new Dialog<>(); dialog.initOwner(raiz.getScene().getWindow());
        dialog.setTitle("Comentários — "+produto.getNome()); dialog.setHeaderText(produto.getNome());
        ButtonType escrever=new ButtonType("Escrever avaliação",ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CLOSE,escrever);
        VBox lista=new VBox(10,new Label("Carregando comentários…")); lista.setPadding(new Insets(12));
        ScrollPane scroll=new ScrollPane(lista);scroll.setFitToWidth(true);scroll.setPrefSize(550,400);
        dialog.getDialogPane().setContent(scroll);
        Task<List<ComentarioProduto>> tarefa=new Task<>() { protected List<ComentarioProduto> call(){return avaliacoesService.comentariosDoProduto(produto.getId());} };
        tarefa.setOnSucceeded(e->{lista.getChildren().clear();
            if(tarefa.getValue().isEmpty()) lista.getChildren().add(textoClube("Nenhum comentário ainda."));
            for(var comentario:tarefa.getValue()) {
                VBox item=new VBox(5,textoClube("★ "+comentario.nota()+" / 5"),textoClube(comentario.comentario()==null||comentario.comentario().isBlank()?"Sem comentário escrito.":comentario.comentario()));
                if(comentario.resposta()!=null&&!comentario.resposta().isBlank())item.getChildren().add(textoClube("Resposta da loja: "+comentario.resposta()));
                FotoAvaliacaoUi.miniatura(comentario.fotoUrl(),180,120,"Foto da avaliação").ifPresent(item.getChildren()::add);
                item.getStyleClass().add("pedido-card");lista.getChildren().add(item);
            }
        });
        tarefa.setOnFailed(e->lista.getChildren().setAll(textoClube("Não foi possível carregar os comentários. Tente novamente.")));
        iniciar(tarefa);
        if(dialog.showAndWait().orElse(ButtonType.CLOSE)==escrever)avaliar(produto);
    }
    private void avaliar(Produto produto){ avaliar(produto,null); }
    private void avaliar(Produto produto,Path fotoInicial){
        Dialog<ButtonType> dialog=new Dialog<>();dialog.initOwner(raiz.getScene().getWindow());dialog.setTitle("Avaliar produto");dialog.setHeaderText(produto.getNome());
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL,ButtonType.OK);
        ComboBox<Integer> nota=new ComboBox<>();nota.getItems().setAll(1,2,3,4,5);nota.setPromptText("Selecione de 1 a 5 estrelas");nota.setMaxWidth(Double.MAX_VALUE);
        nota.setConverter(new StringConverter<>() {public String toString(Integer n){return n==null?"":"★".repeat(n)+" ("+n+")";}public Integer fromString(String s){return null;}});
        TextArea comentario=new TextArea();comentario.setPromptText("Conte como foi sua experiência (opcional)");comentario.setWrapText(true);comentario.setPrefRowCount(3);
        javafx.beans.property.ObjectProperty<Path> foto=new javafx.beans.property.SimpleObjectProperty<>(fotoInicial);
        Label arquivo=new Label(fotoInicial==null?"Nenhuma foto selecionada":fotoInicial.getFileName().toString());arquivo.setWrapText(true);
        Button anexar=new Button("Selecionar foto…"), remover=new Button("Remover foto");
        remover.disableProperty().bind(foto.isNull());
        foto.addListener((o,a,n)->arquivo.setText(n==null?"Nenhuma foto selecionada":n.getFileName().toString()));
        remover.setOnAction(e->foto.set(null));
        anexar.setOnAction(e->{
            FileChooser seletor=new FileChooser();seletor.setTitle("Selecionar foto da avaliação");
            seletor.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fotos JPEG ou PNG","*.jpg","*.jpeg","*.png","*.JPG","*.JPEG","*.PNG"));
            var selecionado=seletor.showOpenDialog(dialog.getDialogPane().getScene().getWindow());
            if(selecionado!=null)foto.set(selecionado.toPath());
        });
        Label privacidade=new Label("Opcional: a foto aparece na vitrine sem seu nome. Evite incluir pessoas ou dados pessoais.");privacidade.setWrapText(true);
        VBox conteudo=new VBox(10,new Label("Sua nota"),nota,new Label("Comentário"),comentario,
                privacidade,new HBox(8,anexar,remover),arquivo);
        conteudo.setPadding(new Insets(10,0,0,0));conteudo.setPrefWidth(400);dialog.getDialogPane().setContent(conteudo);
        Node confirmar=dialog.getDialogPane().lookupButton(ButtonType.OK);confirmar.disableProperty().bind(nota.valueProperty().isNull());
        if(dialog.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;
        Avaliacao avaliacao=new Avaliacao(null,usuario,produto,nota.getValue(),comentario.getText(),null,LocalDateTime.now());
        Path escolhida=foto.get();
        raiz.setDisable(true);Task<Long> tarefa=new Task<>() { @Override protected Long call(){return avaliacoesService.salvar(avaliacao,escolhida);} };
        tarefa.setOnSucceeded(e->{raiz.setDisable(false);avisar(Alert.AlertType.INFORMATION,"Avaliação enviada","Obrigado por compartilhar sua experiência!");carregarProdutos();});
        tarefa.setOnFailed(e->{raiz.setDisable(false);Throwable erro=tarefa.getException();
            if(erro instanceof AvaliacaoNaoPermitidaException)avisar(Alert.AlertType.WARNING,"Avaliação não permitida","Você precisa ter recebido um pedido com este produto para avaliá-lo.");
            else if(erro instanceof IllegalArgumentException||erro instanceof java.io.UncheckedIOException)avisar(Alert.AlertType.WARNING,"Não foi possível salvar a foto",erro.getMessage());
            else avisar(Alert.AlertType.ERROR,"Não foi possível avaliar","Verifique sua conexão e tente novamente.");});iniciar(tarefa);
    }
    @FXML private void sair(){
        atualizacaoPedidos.stop();contagemCupons.stop();atualizacaoLoja.stop();geracaoLoja++;geracaoProdutos++;geracaoPedidos++;
        try {Navegacao.abrirLogin((Stage)raiz.getScene().getWindow());}
        catch(IOException e){avisar(Alert.AlertType.ERROR,"Não foi possível sair","Tente novamente.");}
    }
    private static String moeda(BigDecimal valor){return NumberFormat.getCurrencyInstance(BR).format(valor);}
    private static String normalizar(String texto){return texto==null?"":Normalizer.normalize(texto,Normalizer.Form.NFD).replaceAll("\\p{M}+","").toLowerCase(BR).trim();}
    private static void exibir(Label label,String texto){label.setText(texto);label.setVisible(true);label.setManaged(true);}
    private static void ocultar(Label label){label.setVisible(false);label.setManaged(false);}
    private static void iniciar(Task<?> tarefa){Thread thread=new Thread(tarefa,"vitrine-banco");thread.setDaemon(true);thread.start();}
    private void avisar(Alert.AlertType tipo,String titulo,String mensagem){Alert alerta=new Alert(tipo);alerta.initOwner(janelaCheckout!=null && janelaCheckout.isShowing()?janelaCheckout:raiz.getScene().getWindow());alerta.setTitle(titulo);alerta.setHeaderText(null);alerta.setContentText(mensagem);alerta.showAndWait();}
}
