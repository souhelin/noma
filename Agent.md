# Agent.md — Regras do gerenciador de arquivos Android

Este arquivo define as regras obrigatórias para planejar, criar, implementar e manter o aplicativo. Siga estas instruções em todas as alterações.

## 1. Objetivo do produto

Desenvolva um gerenciador de arquivos Android nativo, leve, rápido, simples e confiável. O aplicativo deve resolver tarefas comuns de arquivos sem excesso de telas, opções, dependências ou efeitos visuais.

**Prioridade:** funcionamento correto, simplicidade, desempenho, privacidade e acessibilidade. Não adicione recursos apenas para aumentar a quantidade de funções.

O aplicativo deve funcionar localmente e offline. Não implemente contas, sincronização em nuvem, anúncios, rastreamento, analytics ou coleta de dados. Não solicite acesso à internet sem uma necessidade real e aprovada.

## 2. Regras inegociáveis

1. Antes de alterar o projeto, examine sua estrutura, tecnologias, dependências, convenções e estado atual. Preserve o que já funciona.
2. Não substitua arquivos, arquitetura ou funcionalidades existentes sem necessidade comprovada.
3. Não entregue telas falsas, botões sem ação, dados de demonstração ou funções que apenas aparentam funcionar.
4. Não marque uma função como concluída antes de implementá-la e testá-la.
5. Prefira APIs oficiais do Android e bibliotecas oficiais do Google. Verifique a documentação e a compatibilidade das APIs antes de usá-las.
6. Mantenha a quantidade de dependências pequena. Toda dependência nova precisa ter uma justificativa clara.
7. Não carregue arquivos grandes inteiros na memória. Faça leitura e gravação por fluxo (*streaming*) e use tarefas fora da thread principal.
8. Não bloqueie a interface durante cópias, movimentações, compactação, extração ou buscas demoradas. Mostre progresso quando necessário e permita cancelar operações compatíveis.
9. Nunca apague, sobrescreva ou mova arquivos silenciosamente. Informe conflitos e consequências antes de ações destrutivas.
10. Trate erros de permissão, armazenamento cheio, arquivo inexistente, conflito de nomes, mídia removida e falhas de leitura/gravação.
11. Não use acesso root, APIs ocultas, exploração de falhas ou mecanismos para contornar as proteções do Android.
12. Não invente compatibilidade. Quando o Android ou um provedor de documentos bloquear uma operação, explique o limite com clareza.
13. Não introduza funções, telas ou animações que não ajudem uma tarefa real do usuário.
14. Mantenha o código organizado, legível, modular na medida certa e fácil de manter. Não crie abstrações desnecessárias.
15. Não afirme que o projeto compila ou que os testes passaram sem executar as verificações correspondentes.

## 3. Identidade visual obrigatória: Google Material 3 Expressive

A interface deve seguir o **Material 3 Expressive oficial do Google**, respeitando a documentação e as APIs disponíveis para a versão do projeto.

### Componentes e identidade

- Use componentes oficiais do Material 3 para Android sempre que forem adequados.
- Use os princípios Expressive de forma intencional: hierarquia clara, formas, cores, componentes e movimento com personalidade, sem exageros.
- Use **Material Symbols oficiais do Google**. Escolha uma família visual consistente, mantenha alinhamento e tamanho coerentes e use rótulos acessíveis.
- Não use emojis como ícones da interface.
- Não desenhe imitações de componentes oficiais quando o componente oficial já atender à necessidade.
- Não misture estilos antigos do Material 2 com Material 3 sem uma razão técnica documentada.
- Não copie marcas, logotipos ou elementos de identidade de outros aplicativos. A interface deve ser original e seguir o sistema de design do Google.

### Tipografia

- Use a escala tipográfica oficial do Material 3 Expressive, com hierarquia clara entre títulos, conteúdo, rótulos e informações auxiliares.
- Prefira fontes oficiais e licenciadas do ecossistema Google, verificando a licença e a disponibilidade para uso no aplicativo. Use uma fonte compatível com Android e com boa cobertura de caracteres em português.
- Não escolha tamanhos, pesos ou fontes aleatoriamente em cada tela.
- Priorize legibilidade, escalabilidade do texto e boa leitura em telas pequenas.

### Cores e temas

- Implemente tema claro, tema escuro e opção **Seguir o sistema**.
- Use papéis semânticos de cor do Material 3; não espalhe valores de cor fixos pelo código.
- Considere cores dinâmicas do Android quando disponíveis, mantendo uma paleta de fallback coerente.
- Garanta contraste e legibilidade nos dois temas. Não comunique estados apenas por cor.

### Movimento Expressive

- Use animações do Material 3 Expressive para transições, feedback e mudanças de estado quando elas melhorarem a compreensão.
- Prefira animações curtas, suaves e consistentes. O movimento deve explicar o que aconteceu, não atrasar a tarefa.
- Evite animações contínuas, decorativas, excessivas ou que prejudiquem o desempenho.
- Respeite as configurações de redução de movimento do sistema sempre que aplicável.
- Não crie animações personalizadas antes de verificar se existe uma solução oficial adequada.

### Layout

- Mantenha a navegação previsível e a tela principal focada nos arquivos e pastas.
- Evite excesso de cartões, divisórias, chips, botões flutuantes e menus.
- Use ações por contexto e seleção múltipla quando isso simplificar operações.
- Garanta alvos de toque confortáveis, suporte a leitor de tela, foco adequado e adaptação a diferentes tamanhos de tela.

## 4. Escrita da interface — orientação oficial do Google

Siga o codelab oficial de comunicação do Material Design:

https://codelabs.developers.google.com/codelabs/material-communication-guidance?hl=pt-br#0

Regras obrigatórias de UX writing:

- Escreva em português do Brasil por padrão.
- Use frases curtas, naturais, simples e diretas.
- Seja conciso sem parecer robótico.
- Use palavras comuns e verbos claros: **Criar**, **Copiar**, **Mover**, **Renomear**, **Excluir**, **Extrair** e **Compartilhar**.
- Mantenha os mesmos nomes para as mesmas ações em todo o aplicativo.
- Escreva para a tarefa do usuário, não para explicar a tecnologia.
- Evite jargões, frases promocionais, mensagens vagas e textos longos.
- Mostre os detalhes importantes antes de uma ação destrutiva.
- Mensagens de erro devem explicar o que aconteceu e, quando possível, como resolver.
- Use o presente e identifique claramente o resultado de cada ação.

Exemplos de texto:

- Bom: **Não foi possível copiar o arquivo. Verifique o espaço disponível.**
- Ruim: **Ocorreu um erro inesperado durante o processamento da operação solicitada.**
- Bom: **Excluir 3 arquivos?**
- Ruim: **Tem certeza absoluta de que deseja prosseguir com esta ação?**

## 5. Plataforma e arquitetura

- Desenvolva para Android nativo.
- Use Kotlin e, se o projeto ainda não tiver uma interface definida, prefira Jetpack Compose com a biblioteca oficial AndroidX Material 3.
- Verifique as versões estáveis e compatíveis do Android Gradle Plugin, Kotlin, Compose e Material 3 antes de atualizar dependências.
- Respeite a arquitetura já existente. Se não houver arquitetura, use uma organização simples que separe interface, lógica de operações e acesso ao armazenamento.
- Isole operações de arquivos da interface. A interface não deve conter lógica de cópia, exclusão, compactação ou acesso direto ao armazenamento.
- Use corrotinas e dispatchers adequados para tarefas de I/O.
- Defina `minSdk` e `targetSdk` de acordo com os requisitos reais do projeto. Não escolha versões arbitrárias; confira as exigências atuais do Android e das lojas de distribuição.
- Não adicione bibliotecas grandes para tarefas que APIs nativas simples já resolvem.

## 6. Armazenamento e permissões Android

O acesso a arquivos varia conforme a versão do Android, o tipo de armazenamento, as permissões concedidas e as capacidades do provedor de documentos.

### Regras de acesso

- Use o **Storage Access Framework (SAF)** quando o usuário precisar escolher uma pasta ou conceder acesso a um local específico.
- Quando aplicável, preserve as permissões de URI concedidas pelo usuário para que ele não precise selecionar a mesma pasta repetidamente.
- Use `MediaStore` para os casos de uso de mídia em que essa API for apropriada.
- Avalie `MANAGE_EXTERNAL_STORAGE` somente se o aplicativo realmente se enquadrar nos casos de uso permitidos para gerenciamento de arquivos. Explique a finalidade e leve o usuário à tela oficial de configurações para conceder acesso. Não trate a permissão como automática.
- Solicite apenas as permissões necessárias, no momento em que forem necessárias.
- Ofereça suporte a armazenamento removível, como cartão SD, quando o dispositivo e o usuário disponibilizarem esse acesso.
- Trate cada pasta ou arquivo como potencialmente indisponível. Nem todo provedor oferece as mesmas operações.

### Limite obrigatório: `Android/data` e `Android/obb`

- Não prometa acesso irrestrito a `Android/data`, `Android/obb` ou aos dados privados de outros aplicativos.
- Em versões modernas do Android, existem restrições de acesso a diretórios específicos de outros aplicativos. O Storage Access Framework também bloqueia a seleção dessas pastas em versões compatíveis com essas restrições.
- `MANAGE_EXTERNAL_STORAGE` não deve ser apresentado como uma forma garantida de superar essas proteções.
- Se o acesso não for permitido pelo sistema, mostre uma mensagem honesta. Não use root, APIs ocultas ou métodos de contorno.
- Diferencie arquivos ocultos comuns de arquivos protegidos pelo Android. Mostrar arquivos ocultos não significa ter permissão para abrir diretórios protegidos.

Referência oficial: https://developer.android.com/about/versions/11/privacy/storage

### Arquivos ocultos

- Implemente uma opção **Mostrar arquivos ocultos** nas configurações.
- Quando o acesso concedido permitir, mostre ou oculte arquivos e pastas ocultos, incluindo nomes iniciados por ponto (`.`).
- Se o provedor disponibilizar um indicador próprio de arquivo oculto, considere esse indicador também.
- A opção não pode prometer revelar conteúdo que o Android não permite acessar.

## 7. Funções essenciais do aplicativo

Implemente primeiro as funções abaixo. Uma operação só está concluída quando funciona com arquivos reais e trata erros comuns.

### Navegação e visualização

- [ ] Listar arquivos e pastas dos locais aos quais o usuário concedeu acesso.
- [ ] Abrir pastas e voltar para a pasta anterior.
- [ ] Mostrar o nome e o caminho/local atual quando disponíveis.
- [ ] Distinguir visualmente pastas e tipos de arquivo com Material Symbols.
- [ ] Abrir arquivos com um visualizador interno simples quando viável ou oferecer **Abrir com** usando aplicativos compatíveis.
- [ ] Compartilhar arquivos usando o mecanismo seguro de compartilhamento do Android.
- [ ] Mostrar estados vazios, carregamento, erro e falta de permissão.

### Operações de arquivos e pastas

- [ ] Criar pasta.
- [ ] Criar arquivo de texto simples.
- [ ] Renomear arquivo e pasta.
- [ ] Copiar arquivo e pasta, incluindo subpastas quando o acesso permitir.
- [ ] Mover arquivo e pasta quando a origem e o destino permitirem.
- [ ] Excluir arquivo e pasta com confirmação clara.
- [ ] Selecionar vários arquivos e pastas para operações em lote.
- [ ] Tratar nomes duplicados com opções claras, sem sobrescrever silenciosamente.
- [ ] Informar quando uma operação não puder ser concluída por falta de permissão ou espaço.

### Compactação

- [ ] Criar arquivos ZIP a partir de arquivos e pastas selecionados.
- [ ] Extrair arquivos ZIP para uma pasta escolhida.
- [ ] Permitir definir o nome do arquivo compactado e da pasta de destino.
- [ ] Mostrar progresso e permitir cancelamento quando tecnicamente seguro.
- [ ] Tratar ZIP inválido, arquivo danificado, falta de espaço e conflitos de nomes.
- [ ] Ao extrair, impedir escrita fora da pasta de destino por caminhos malformados, como caminhos absolutos ou segmentos `../`.
- [ ] Nunca substituir arquivos existentes sem informar o usuário.

### Busca, organização e informações

- [ ] Pesquisar arquivos e pastas por nome nos locais acessíveis.
- [ ] Ordenar por nome, data de modificação, tamanho e tipo.
- [ ] Permitir ordem crescente e decrescente.
- [ ] Exibir informações básicas: nome, tipo, tamanho, data de modificação e localização, quando disponíveis.
- [ ] Exibir extensões de arquivo ou oferecer uma opção para mostrá-las.
- [ ] Mostrar o espaço usado e livre quando o Android disponibilizar esses dados.

## 8. Configurações

Mantenha as configurações curtas e úteis:

- [ ] Tema: Claro, Escuro ou Seguir o sistema.
- [ ] Mostrar arquivos ocultos.
- [ ] Ordenação padrão.
- [ ] Exibir extensões dos arquivos.
- [ ] Confirmar antes de excluir.
- [ ] Informações e versão do aplicativo.

Não transforme a tela de configurações em um painel cheio de opções raramente utilizadas. Salve as preferências localmente.

## 9. Recursos úteis para uma segunda etapa

Implemente somente depois que todas as operações essenciais estiverem estáveis:

- [ ] Favoritos para pastas acessadas com frequência.
- [ ] Histórico de arquivos recentes, armazenado localmente.
- [ ] Alternância entre visualização em lista e grade, se trouxer benefício real.
- [ ] Pré-visualização de imagens e arquivos de texto.
- [ ] Visualização de PDF por API ou aplicativo compatível, sem aumentar desnecessariamente o tamanho do aplicativo.
- [ ] Atalhos para categorias comuns, como Downloads, Imagens, Vídeos, Áudio e Documentos, respeitando as permissões disponíveis.
- [ ] Fila de operações para acompanhar cópias e movimentações longas.
- [ ] Ação de desfazer quando for tecnicamente segura e realmente possível.

Não implemente recursos avançados antes de concluir e testar o conjunto essencial.

## 10. Desempenho, privacidade e confiabilidade

- Mantenha a inicialização rápida e o consumo de memória baixo.
- Evite varrer todo o armazenamento desnecessariamente. Carregue listas conforme a navegação e pesquise somente nos locais autorizados.
- Use paginação ou carregamento incremental em pastas muito grandes.
- Atualize a interface sem travar a thread principal.
- Não armazene cópias ocultas dos arquivos do usuário.
- Não envie nomes, caminhos, conteúdo ou metadados de arquivos para servidores.
- Não registre conteúdo privado em logs.
- Não mantenha permissões ou dados além do necessário.
- Garanta que a remoção de um arquivo não seja confundida com a remoção de uma cópia temporária do aplicativo.
- Se uma operação for interrompida, informe o estado final e evite deixar arquivos incompletos com aparência de sucesso.

## 11. Segurança das operações

- Valide nomes de arquivos e pastas e trate caracteres inválidos para o destino.
- Antes de copiar ou mover uma pasta, evite operações recursivas que entrem no próprio destino.
- Evite duplicar um arquivo sobre ele mesmo.
- Ao extrair ZIP, valide cada caminho antes de gravar qualquer entrada.
- Não confie apenas na extensão para identificar o tipo real do arquivo.
- Use URIs e mecanismos de compartilhamento seguros do Android; não exponha caminhos privados do aplicativo.
- Peça confirmação clara para exclusões e substituições.
- Preserve dados originais quando uma operação falhar parcialmente, sempre que possível.

## 12. Nome e identidade do aplicativo

- O nome deve ser curto, original, fácil de pronunciar e adequado a um gerenciador de arquivos.
- Não use “Google”, “Material” ou nomes de aplicativos conhecidos como parte da marca.
- Não invente que o nome está disponível em lojas, domínios ou pacotes. Verifique antes de afirmar disponibilidade.
- Se o projeto já tiver um nome escolhido, preserve-o.
- Se ainda não houver nome definido, apresente sugestões ao usuário antes de alterar o nome visível do aplicativo, o identificador do pacote ou a identidade visual.
- Não confunda o nome exibido do aplicativo com o `applicationId`/identificador do pacote Android.

## 13. Processo obrigatório de desenvolvimento

Para cada tarefa:

1. **Inspecionar:** examine os arquivos relevantes e entenda o comportamento atual.
2. **Planejar:** identifique a menor alteração que resolve o problema e os riscos envolvidos.
3. **Implementar:** faça uma mudança funcional por vez, seguindo as regras deste documento.
4. **Verificar:** compile e execute testes adequados sempre que o ambiente permitir.
5. **Revisar:** procure regressões, permissões excessivas, telas desnecessárias, textos confusos e código duplicado.
6. **Relatar:** informe o que foi implementado, quais arquivos mudaram, o que foi testado e o que ainda está pendente.

Não refaça o aplicativo inteiro para corrigir um problema pequeno. Não misture várias mudanças sem relação na mesma tarefa.

## 14. Testes mínimos obrigatórios

Teste em emulador e, quando disponível, em aparelho físico:

- [ ] Primeira abertura sem permissões concedidas.
- [ ] Concessão, revogação e persistência de permissões.
- [ ] Navegação entre pastas e retorno.
- [ ] Criar, renomear, copiar, mover e excluir arquivos e pastas.
- [ ] Operações com vários itens selecionados.
- [ ] Conflitos de nomes e destinos sem espaço suficiente.
- [ ] Arquivos grandes e pastas com muitos itens.
- [ ] Compactar e extrair ZIP válido e inválido.
- [ ] Cancelamento e interrupção de operações.
- [ ] Arquivos e pastas ocultos.
- [ ] Diretórios bloqueados pelo Android, incluindo `Android/data` e `Android/obb`.
- [ ] Abrir com e compartilhar.
- [ ] Tema claro, escuro e seguir o sistema.
- [ ] Texto ampliado, leitor de tela e telas pequenas.
- [ ] Rotação, retorno do aplicativo ao primeiro plano e armazenamento removível, quando disponível.

## 15. Critério de conclusão

Uma versão só pode ser considerada pronta quando:

- As funções anunciadas realmente funcionarem.
- As operações com arquivos forem seguras e apresentarem erros compreensíveis.
- O aplicativo respeitar as permissões e restrições do Android.
- O visual estiver consistente com Material 3 Expressive oficial.
- Os temas claro e escuro estiverem completos.
- A interface estiver em português do Brasil, com escrita clara e consistente.
- O aplicativo continuar leve, sem recursos supérfluos.
- Compilação e testes relevantes tiverem sido executados, com resultados informados honestamente.

## 16. Documentação oficial de referência

- Material Design 3: https://m3.material.io/
- Material 3 Expressive: https://developer.android.com/develop/ui/compose/designsystems/material3?hl=pt-br
- Material 3 para Jetpack Compose: https://developer.android.com/develop/ui/compose/designsystems/material3
- Material Symbols: https://fonts.google.com/icons
- Guia de Material Symbols: https://developers.google.com/fonts/docs/material_symbols
- Codelab de comunicação do Material: https://codelabs.developers.google.com/codelabs/material-communication-guidance?hl=pt-br#0
- Armazenamento no Android 11+: https://developer.android.com/about/versions/11/privacy/storage
- Storage Access Framework: https://developer.android.com/guide/topics/providers/document-provider
