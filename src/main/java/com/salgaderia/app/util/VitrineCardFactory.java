package com.salgaderia.app.util;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

public class VitrineCardFactory {

    public static VBox criarCardProduto(
            String nome,
            String precoFormatado,
            double nota,
            int totalAvaliacoes,
            boolean maisVendido,
            Image imagemProduto,
            Runnable acaoAdicionar,
            Runnable acaoAbrirDetalhes
    ) {
        VBox card = new VBox();
        card.getStyleClass().add("produto-card-premium");
        card.setOnMouseClicked(e -> {
            if (acaoAbrirDetalhes != null) acaoAbrirDetalhes.run();
        });

        // 1. Container da Imagem (245 x 155) com recorte arredondado no topo
        double larguraCard = 245.0;
        double alturaImg = 155.0;

        StackPane mediaContainer = new StackPane();
        mediaContainer.setPrefSize(larguraCard, alturaImg);
        mediaContainer.setMinSize(larguraCard, alturaImg);
        mediaContainer.setMaxSize(larguraCard, alturaImg);
        mediaContainer.setStyle("-fx-background-color: #EFECE6;");

        ImageView imageView = new ImageView();
        imageView.setFitWidth(larguraCard);
        imageView.setFitHeight(alturaImg);
        imageView.setPreserveRatio(false);
        imageView.setSmooth(true);
        if (imagemProduto != null) {
            imageView.setImage(imagemProduto);
        }

        // Clip com cantos superiores arredondados (16px) e inferiores retos
        Rectangle clip = new Rectangle(larguraCard, alturaImg);
        clip.setArcWidth(32);
        clip.setArcHeight(32);
        mediaContainer.setClip(clip);

        mediaContainer.getChildren().add(imageView);

        // Badge "🔥 Mais Vendido" no canto superior esquerdo
        if (maisVendido) {
            Label badge = new Label("🔥 Mais Vendido");
            badge.getStyleClass().add("card-badge-destaque");
            StackPane.setAlignment(badge, Pos.TOP_LEFT);
            StackPane.setMargin(badge, new Insets(10, 0, 0, 10));
            mediaContainer.getChildren().add(badge);
        }

        // 2. Corpo do Card (Título, Estrelas, Preço + Botão '+')
        VBox body = new VBox();
        body.getStyleClass().add("card-body-premium");

        Label lblNome = new Label(nome);
        lblNome.getStyleClass().add("card-titulo-premium");

        HBox ratingRow = new HBox();
        ratingRow.getStyleClass().add("card-rating-row");
        Label star = new Label("★ " + String.format("%.1f", nota).replace(".", ","));
        star.getStyleClass().add("card-star-icon");
        Label qtd = new Label(totalAvaliacoes > 0 ? "★ (" + totalAvaliacoes + "+)" : "★");
        qtd.getStyleClass().add("card-rating-text");
        ratingRow.getChildren().addAll(star, qtd);

        HBox footerRow = new HBox();
        footerRow.getStyleClass().add("card-footer-row");

        Label lblPreco = new Label(precoFormatado);
        lblPreco.getStyleClass().add("card-preco-premium");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnAdd = new Button("+");
        btnAdd.getStyleClass().add("card-btn-plus");
        btnAdd.setOnAction(e -> {
            e.consume(); // Não dispara o clique do card
            if (acaoAdicionar != null) acaoAdicionar.run();
        });

        footerRow.getChildren().addAll(lblPreco, spacer, btnAdd);
        body.getChildren().addAll(lblNome, ratingRow, footerRow);

        card.getChildren().addAll(mediaContainer, body);
        return card;
    }
}