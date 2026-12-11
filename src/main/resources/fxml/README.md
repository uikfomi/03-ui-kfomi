[🏠 Início](../../../../README.md) / [⬆️ resources](../README.md) / 📂 fxml

# 🪟 Telas FXML

Declara a estrutura visual das telas carregadas pelo JavaFX.

Mantenha as responsabilidades desta camada separadas das demais e consulte os arquivos relacionados antes de alterações.

A vitrine inclui o seletor de bairros; o painel administrativo dá acesso aos cadastros de logística.
A vitrine ocupa a largura disponível e o botão da sacola abre o checkout em uma janela modal; quando necessário, a identificação é solicitada antes do envio.
O cabeçalho identifica a loja como Ui K'Fomi e a tela é carregada pelo FXMLLoader.

## Explore as subpastas e arquivos

| Caminho | Conteúdo e responsabilidade |
|---|---|
| [.gitkeep](.gitkeep) | Marcador que mantém a pasta no controle de versão; não contém dados de aplicação. |
| [admin-dashboard.fxml](admin-dashboard.fxml) | Estrutura a navegação administrativa, incluindo expediente e confirmação do Clube VIP. |
| [agenda-contatos.fxml](agenda-contatos.fxml) | Estrutura visual da agenda. |
| [cliente-vitrine.fxml](cliente-vitrine.fxml) | Estrutura vitrine, perfil, checkout, acompanhamento e Clube VIP. |
| [login.fxml](login.fxml) | Estrutura as telas de login e cadastro com e-mail e senha. |
| [README.md](README.md) | Guia de navegação e explicações desta pasta. |
| [selecao-modulos.fxml](selecao-modulos.fxml) | Estrutura visual da seleção de módulos. |

## Árvore estrutural comentada

O ponto inicial é `src/main/resources/fxml/`.

```text
src/main/resources/fxml/  # Declara a estrutura visual das telas carregadas pelo JavaFX.
├── .gitkeep  # Marcador que mantém a pasta no controle de versão; não contém dados de aplicação.
├── admin-dashboard.fxml  # Estrutura a navegação administrativa, incluindo expediente e confirmação do Clube VIP.
├── agenda-contatos.fxml  # Estrutura visual da agenda.
├── cliente-vitrine.fxml  # Estrutura vitrine, perfil, checkout, acompanhamento e Clube VIP.
├── login.fxml  # Estrutura as telas de login e cadastro com e-mail e senha.
├── README.md  # Guia de navegação e explicações desta pasta.
└── selecao-modulos.fxml  # Estrutura visual da seleção de módulos.
```

[🏠 Voltar ao README principal](../../../../README.md)
