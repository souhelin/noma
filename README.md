# noma

**Seus arquivos, em ordem.**

noma é um gerenciador de arquivos nativo para Android, escrito em Kotlin com Jetpack
Compose e Material 3 (Expressive). Ele foi feito para o essencial: navegar, organizar,
copiar, mover, renomear, excluir, compactar e buscar — **sem internet, sem contas, sem
anúncios e sem rastreamento**.

## Recursos

- **Navegação por pastas** com o Storage Access Framework (SAF): volumes internos,
  cartão SD/USB e pastas adicionadas pelo usuário, com histórico persistente.
- **Criar** pastas e arquivos de texto; **renomear**, **copiar**, **mover** e
  **excluir** com confirmação (configurável).
- **Seleção múltipla** (toque longo), com barra de ações: copiar, mover, excluir,
  criar ZIP, renomear, informações e "abrir com…".
- **Conflitos de nome tratados**: "Substituir", "Manter ambos" ou "Cancelar" em
  cópias/movimentações; nomes "arquivo (1).txt" gerados automaticamente.
- **ZIP**: criar a partir de seleção e extrair para a pasta atual, com **proteção
  zip-slip**, **progresso** e **cancelamento**.
- **Busca** na pasta atual e **ordenação** por nome, data, tamanho ou tipo
  (crescente/decrescente), lembrada por pasta, com padrão configurável.
- **Informações** de arquivo/pasta (tipo, tamanho, data, caminho) e **espaço de
  armazenamento** exibido com barra de uso.
- **Modos de exibição** lista e grade; **arquivos ocultos** (ponto inicial) sob
  controle do usuário.
- **Configurações**: tema (sistema/claro/escuro), cores dinâmicas (Material You),
  ocultos, extensões, confirmação de exclusão, ordenação padrão e "Sobre".
- **100% offline**: o manifesto **não declara nenhuma permissão de rede**; o acesso a
  arquivos é feito só via SAF, sem permissões de armazenamento tradicionais.

## Limitações honestas

- Por restrições do Android (Scoped Storage), as pastas **`Android/data` e
  `Android/obb` de outros apps não são acessíveis** — o noma não promete o que o
  sistema não permite.
- Arquivos criados por outros apps só aparecem em pastas que você **adicionar** ao
  noma (botão "Adicionar pasta") ou nos volumes do sistema.
- O noma **não roda como root** e não usa APIs ocultas.

## Tecnologia

| Parte | Escolha |
| --- | --- |
| Linguagem | Kotlin 2.4 |
| UI | Jetpack Compose + Material 3 1.5 (Expressive) |
| Ícones | Material Symbols vetoriais incluídos no app (Apache-2.0) — sem `material-icons-extended` |
| Navegação | Navigation Compose |
| Assincronia | Coroutines + `Dispatchers.IO` em toda E/S |
| Persistência | SharedPreferences (configurações) via `Flow` |
| Min/Target SDK | 26 / 37 (compileSdk 37.1) |

## Estrutura

```
app/src/main/java/com/noma/filemanager/
├── MainActivity.kt          # Activity única, edge-to-edge
├── model/Models.kt          # Tipos de domínio (entradas, ordenação, ajustes)
├── data/SettingsRepository.kt
├── storage/
│   ├── StorageAccess.kt     # SAF: listar, criar, renomear, copiar, mover, excluir
│   └── ZipOps.kt            # ZIP com progresso, cancelamento e zip-slip guard
├── util/                    # Formatação, tipos, ordenação, nomes únicos, segurança
├── viewmodel/StorageStateViewModel.kt   # Estado global e orquestração
└── ui/                      # Telas, diálogos, tema e ícones
```

## Como compilar

**Android Studio (recomendado)**

1. Abra a pasta do projeto (JDK 17+; o AGP usa o Gradle wrapper automaticamente).
2. Deixe o sync terminar e clique em ▶ (variante `debug`).

**Linha de comando**

```bash
./gradlew assembleDebug     # APK de debug em app/build/outputs/apk/debug/
./gradlew test              # testes unitários (JVM)
./gradlew build             # lint + debug + release
```

**Integração contínua**

O workflow [`.github/workflows/ci.yml`](.github/workflows/ci.yml) compila o projeto em
cada push com JDK 21 (Temurin) e publica o APK de debug como artefato da execução.

## Verificação

O build **não pôde rodar no ambiente de escritório** deste projeto (sem acesso ao
Maven Central/Google Maven); a verificação real foi feita pelo **GitHub Actions**:

| Verificação | Resultado |
| --- | --- |
| `./gradlew build` (compilação Kotlin/Compose + lint + debug/release) | ✅ aprovado |
| `./gradlew test` — 36 testes unitários em 5 classes | ✅ todos aprovados |
| Artefato `noma-debug-apk` (~13 MB) publicado na execução do workflow | ✅ disponível em Actions → artifacts |

Cobertura dos testes (`app/src/test/`): nomes únicos em conflito, proteção
zip-slip, formatação pt-BR de tamanho/data, tipos de arquivo por extensão/MIME e
as regras de ordenação (pastas primeiro, nulls por último nos dois sentidos).

Para reproduzir: `./gradlew test` e `./gradlew assembleDebug` em uma máquina com
Android Studio/JDK 17+ e acesso à internet para baixar as dependências.

## Licença

[MIT](LICENSE). Ícones: [Material Symbols](https://fonts.google.com/icons)
(Apache-2.0), do repositório google/material-design-icons.
