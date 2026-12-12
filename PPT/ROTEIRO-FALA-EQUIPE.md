# Ui K'Fomi — Roteiro N2

**Formato:** pitch de 10 minutos, em seis etapas, seguido por 3 minutos de demonstração. Os cinco integrantes participam. Ensaiem com cronômetro; o texto é uma base, não uma leitura obrigatória.

## Checklist antes da apresentação

- [ ] Abrir `apresentacao-uikfomi-n2.pptx` e testar projeção, áudio e legibilidade.
- [ ] Baixar a [Release v2.5.3](https://github.com/uikfomi/03-ui-kfomi/releases/tag/v2.5.3), conferir o JAR e instalar uma JVM Java 17+ de 64 bits compatível com o sistema.
- [ ] Testar **no computador da apresentação** o início do JAR, JavaFX e MySQL. O JAR contém nativos para macOS Intel/Apple Silicon, Windows x64 e Linux x64; nesta validação de desenvolvimento a execução ao vivo foi feita no Linux, não em Mac ou Windows.
- [ ] Deixar MySQL 8+ iniciado e ter usuário com permissão de criar banco e tabelas; o assistente configura a conexão, tenta iniciar o serviço e orienta a instalação, mas não instala o MySQL automaticamente.
- [ ] Usar banco de **desenvolvimento**, nunca dados de produção. Em banco novo, a aplicação cria o schema e, se a tabela de usuários estiver vazia, as contas `admin` / `admin123` e `cliente@uikfomi.com` / `cliente123`. Contas existentes não são substituídas.
- [ ] Preparar e conferir estoque, catálogo, funcionamento da loja e dados necessários para percorrer o carrinho; não inserir dados falsos nas telas. Se não houver registros, mostrar o estado vazio e explicar.
- [ ] Validar previamente a forma de pagamento disponível. O PIX real da vitrine depende de configuração e provedor; o QR local/de demonstração **não comprova pagamento**. Não efetuar pagamento real durante a apresentação.
- [ ] Guardar segredos fora dos slides e da tela compartilhada. Deixar prontas as alternativas: navegar sem concluir cobrança ou mostrar os mockups identificados como ilustrações.
- [ ] Referência da última validação completa da v2.5.3 neste ambiente: **91 testes executados, zero falhas**, com JavaFX e MySQL habilitados. O número não significa teste em todos os sistemas operacionais.

## Pitch — 10 minutos

### 1. John — Introdução (0:00–1:00)

> Olá! Nós somos a equipe Ui K'Fomi: John, Júlio, João, Luana e Arthur. Nosso projeto é uma aplicação desktop para integrar o atendimento e a operação de uma salgaderia. A ideia é reunir, em um mesmo sistema, a experiência de compra do cliente e as ferramentas de trabalho da equipe da loja.
>
> Participamos em frentes complementares: eu atuei no front-end e na integração das telas; Júlio, no GitHub e backend; João, na lógica, arquitetura e login; Luana, na identidade e experiência; e Arthur, no banco e persistência. Vamos apresentar o problema, a solução, a arquitetura, as funcionalidades, os desafios e os próximos passos. Em seguida, faremos uma demonstração prática de três minutos. Passo agora a palavra para Luana.

### 2. Luana — Problema e solução (1:00–3:00)

> Uma salgaderia precisa apresentar produtos, receber pedidos, calcular valores e acompanhar a preparação. Quando essas etapas ficam dispersas entre atendimento, anotações e operação, a equipe precisa repetir informações e tem mais dificuldade para acompanhar o pedido de ponta a ponta.
>
> Nossa proposta é organizar esses caminhos em uma interface coerente: o cliente encontra a vitrine e o carrinho, enquanto a loja trabalha com áreas voltadas à operação, administração e cozinha. Não estamos afirmando que o sistema elimina todos os erros; ele busca tornar o fluxo mais claro e centralizar informações relevantes.
>
> Na identidade visual escolhemos creme, vinho e dourado para criar uma comunicação acolhedora, coerente com a marca. Os mockups apresentados são estudos de interface, não capturas dos dados reais. No desenvolvimento, pensamos em navegação por perfis, feedback e estados vazios quando não há informações. A seguir, João explica como organizamos o código para sustentar essa experiência.

### 3. João — Tecnologias, arquitetura e POO (3:00–5:00)

> A aplicação usa Java e JavaFX para as telas. Para persistência, usamos MySQL com JDBC puro e HikariCP para gerenciar conexões, sem ORM. O Maven organiza dependências, testes e o empacotamento.
>
> Seguimos a separação MVC com services e DAOs. A interface aciona um controller; ele coordena a tela e encaminha operações ao service, onde ficam as regras de negócio. O DAO concentra consultas e gravações. Os models representam o domínio, como usuários e produtos. Para transportar dados entre operações, também usamos `records` com papel semelhante ao de DTO, por exemplo `PedidoDAO.Fluxo`; isso não significa que exista um pacote DTO separado.
>
> Há exemplos concretos de orientação a objetos. `Usuario` mantém campos privados, ilustrando encapsulamento; `UsuarioAdmin` e `UsuarioCliente` estendem essa classe, ilustrando herança. A interface `EstrategiaDesconto` tem implementações para cupom, fidelidade e assinante: a mesma abstração admite comportamentos diferentes, um exemplo de polimorfismo. Essa separação facilita entender e testar cada responsabilidade. Agora Arthur apresenta o que foi implementado.

### 4. Arthur — Funcionalidades (5:00–7:00)

> Na vitrine, o cliente pode explorar o catálogo, montar o carrinho e seguir para o checkout. O sistema também possui cupons e um Clube VIP com regras de desconto e benefícios. Na operação, existem áreas para acompanhar pedidos, cozinha e administração, além de recursos de estoque e vendas.
>
> Para pagamentos, o projeto distingue situações importantes: a vitrine pode integrar PIX ao Mercado Pago quando há configuração apropriada; em outros fluxos existe QR local e confirmação manual. Um QR de demonstração não representa pagamento confirmado. No banco, registros e relacionamentos são persistidos com JDBC; as senhas iniciais de desenvolvimento são armazenadas com BCrypt, não como texto puro.
>
> Para facilitar o primeiro acesso, o assistente permite configurar e testar o MySQL. Com as permissões necessárias, a aplicação cria o banco e as tabelas ao inicializar. Se o servidor não estiver pronto, o assistente tenta iniciá-lo e apresenta orientações. Ele não instala o servidor sozinho. Vou passar para Júlio, que explicará os desafios da integração e da entrega.

### 5. Júlio — Desafios, soluções e aprendizados (7:00–9:00)

> Um desafio foi conectar partes diferentes do sistema sem misturar tela, regra e banco. A divisão em controllers, services e DAOs ajudou a tornar as responsabilidades mais claras. Outro cuidado foi tratar operações de venda e estoque com transações, para confirmar alterações juntas ou revertê-las em caso de erro.
>
> Também enfrentamos o desafio da distribuição. O fat JAR v2.5.3 reúne dependências e bibliotecas nativas JavaFX separadas para macOS Intel, macOS Apple Silicon, Windows x64 e Linux x64. Verificamos a presença dos binários de cada plataforma e executamos o JAR no Linux; ainda precisamos validar a execução no Mac e no Windows. Isso é diferente de afirmar que testamos todas as plataformas.
>
> Na última execução completa, com JavaFX e MySQL habilitados, os 91 testes passaram. Eles ajudam a detectar regressões, mas não substituem uma avaliação manual nem garantem ausência de falhas. Com Git e GitHub, organizamos histórico, versões e releases. Aprendemos a integrar código, dados e interface e a apresentar também as limitações. John encerra o pitch.

### 6. John — Considerações finais (9:00–10:00)

> A Ui K'Fomi reúne uma vitrine e ferramentas de operação em uma aplicação orientada ao fluxo de uma salgaderia. O principal resultado para a equipe foi transformar necessidades de atendimento em telas, regras de negócio e persistência trabalhando juntas.
>
> Como evolução, pretendemos validar a distribuição em máquinas macOS e Windows, melhorar acessibilidade e ampliar testes e documentação. Antes de qualquer uso em produção, também seria necessária uma revisão de segurança, incluindo uma sessão autenticada confiável e controles de autorização mais fortes. Não tratamos as contas de demonstração como credenciais de produção.
>
> Obrigado! Agora, nos próximos três minutos, vamos mostrar o sistema funcionando e indicar claramente quando um recurso depender de configuração externa.

## Demonstração ao vivo — 3 minutos

| Tempo | Responsável | Ação e mensagem |
|---|---|---|
| 0:00–0:20 | John | Mostrar a aplicação já aberta e entrar com a conta de cliente de desenvolvimento. Apontar a navegação por perfil. |
| 0:20–0:50 | Luana | Apresentar a vitrine, categorias e organização visual. Se não houver dados, mostrar o estado vazio e explicar, sem inventar produtos. |
| 0:50–1:25 | Arthur | Selecionar produto disponível e abrir carrinho/checkout. Mostrar a opção PIX apenas se estiver disponível, **sem fazer pagamento real**; diferenciar integração real de demonstração. |
| 1:25–1:55 | João | Apontar subtotal/total e, se um cupom válido estiver preparado, mostrar sua aplicação. Explicar que o service revalida as regras; caso contrário, explicar sem prometer desconto. |
| 1:55–2:35 | Júlio | Sair da conta de cliente, entrar como `admin` e mostrar o painel e a área de cozinha. Mostrar um pedido apenas se houver um registro real de desenvolvimento; caso contrário, explicar o estado vazio. |
| 2:35–3:00 | John | Recapitular o fluxo e mencionar o assistente MySQL e o JAR. Não reiniciar ou instalar o servidor durante a demonstração. Encerrar e abrir para perguntas. |

**Plano B:** se MySQL, pagamento ou interface falhar, registrar a mensagem, não expor credenciais e mostrar os mockups do slide 4 como *propostas visuais*, explicando o fluxo sem simular um resultado real. Se o tempo apertar, priorizar vitrine, carrinho e painel; não tentar efetuar cobrança.
