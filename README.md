# 📚 Estante Virtual — Sistema de Gerenciamento de Leituras

Projeto desenvolvido para a disciplina de **Linguagem de Programação II**, do Bacharelado em Tecnologia da Informação da Universidade Federal do Rio Grande do Norte (UFRN).

## 📖 Sobre o projeto

A **Estante Virtual** é uma aplicação em Java voltada ao gerenciamento de leituras, permitindo que usuários organizem e acompanhem livros e audiolivros em uma biblioteca pessoal.

O sistema também contará com elementos de gamificação, incentivando o progresso por meio do acúmulo de pontos de experiência (XP) e da evolução de níveis.

## ⚙️ Funcionalidades previstas

- Cadastro de livros e audiolivros no catálogo compartilhado.
- Inclusão de obras do catálogo na estante pessoal pelo botão **Adicionar à estante**.
- Registro do progresso de leitura ou escuta.
- Gerenciamento do status das mídias.
- Avaliação das mídias cadastradas.
- Sistema de XP e níveis baseado no progresso.
- Interface gráfica desenvolvida com Java Swing.
- Salvamento automático da estante, do catálogo e das capas.

## 🛠️ Tecnologias

| Tecnologia | Utilização |
|---|---|
| Java | Desenvolvimento da aplicação |
| Java Swing | Interface gráfica |
| FlatLaf | Tema da interface Swing |
| Gson | Leitura e gravação do arquivo JSON |
| Git e GitHub | Versionamento e colaboração |
| VS Code / IntelliJ IDEA | Ambiente de desenvolvimento |
| Assert (Java) | Testes das regras de negócio |

## 🏗️ Arquitetura e conceitos de POO

O projeto busca aplicar os principais conceitos de Programação Orientada a Objetos, incluindo abstração, encapsulamento, herança, polimorfismo e interfaces.

### Modelagem inicial

- **`MediaModel`**: classe abstrata responsável pelas características e comportamentos comuns às mídias.
- **`BookModel`**: representa livros e suas características específicas.
- **`AudioBookModel`**: representa audiolivros e suas características específicas.
- **`UserModel`**: representa os usuários e suas informações.
- **`UserMediaModel`**: gerencia o relacionamento entre usuários e mídias, incluindo progresso, avaliação e status.

### Diagrama de classes UML

O diagrama apresenta as classes principais, seus relacionamentos, as estratégias de XP e o salvamento local. A visualização está dividida em quatro partes.

[Abrir diagrama completo em SVG](docs/uml/diagrama-de-classes.svg) · [Abrir PNG em alta resolução](docs/uml/diagrama-de-classes.png) · [Código Mermaid](docs/uml/diagrama-de-classes.mmd)

#### Mídias

![Herança entre Media, Book e AudioBook](docs/uml/diagrama-midias.svg)

#### Usuários e acompanhamento

A classe `MediaModel` aparece em formato compacto (sem listar atributos e métodos, conforme permitido pela UML), pois já está detalhada na visualização de mídias acima.

![Usuários, progresso, avaliação e status das mídias](docs/uml/diagrama-acompanhamento.svg)

#### Serviço e cálculo de XP

O `LibraryService` pede a estratégia de XP à mídia por meio de `getXpCalculator()` e chama `calculateXp()` pela interface `XPCalculator`. `BookModel` fornece a calculadora de livros e `AudioBookModel` fornece a de audiolivros.

![LibraryService e as estratégias de cálculo de XP](docs/uml/diagrama-xp.svg)

#### Interface Swing e armazenamento

`EstanteVirtual` abre os dados e inicializa o `MainFrame`. A janela usa `LibraryService` para aplicar as regras e entrega um `LibraryData` ao `JsonLibraryRepository` para salvar as alterações.

![Interface Swing e persistência em JSON](docs/uml/diagrama-interface-persistencia.svg)

<details>
<summary>Visualizar o diagrama completo</summary>

![Diagrama de classes UML completo da Estante Virtual](docs/uml/diagrama-de-classes.svg)

</details>

### Diagrama de sequência UML

O diagrama abaixo detalha o fluxo completo de atualização de progresso de uma obra — desde a entrada do usuário no `MainFrame`, passando pelo cálculo polimórfico de XP via `XPCalculator` no `LibraryService`, atualização de nível no `UserModel`, persistência no `JsonLibraryRepository` e tratamento de valores inválidos.

[Abrir diagrama de sequência em SVG](docs/uml/diagrama-de-sequencia.svg) · [Abrir PNG em alta resolução](docs/uml/diagrama-de-sequencia.png) · [Código Mermaid](docs/uml/diagrama-de-sequencia.mmd)

![Diagrama de sequência UML — Registrar progresso e calcular XP](docs/uml/diagrama-de-sequencia.svg)

### Padrão de projeto — Strategy

O cálculo de XP usa o padrão **Strategy** por meio da interface `XPCalculator` e de duas implementações.

- **`BookXPCalculator`**: cálculo de XP baseado no progresso de leitura.
- **`AudioBookXPCalculator`**: cálculo de XP baseado no progresso de escuta.

Cada mídia fornece sua estratégia, e as fórmulas ficam nas implementações de `XPCalculator`.

## 📁 Estrutura de pastas

```text
Estante-Virtual/
├── src/
│   ├── main/
│   │   └── java/
│   │       └── estantevirtual/
│   │           ├── EstanteVirtual.java
│   │           ├── model/
│   │           ├── repository/
│   │           ├── service/
│   │           ├── strategy/
│   │           └── view/
│   └── test/
│       └── java/
│           └── estantevirtual/
│               ├── TestSuite.java
│               ├── TestSupport.java
│               ├── model/
│               ├── repository/
│               ├── service/
│               └── strategy/
├── docs/
│   ├── apresentacao-lp2.pdf
│   └── uml/
├── test.ps1
└── README.md
```

| Pasta | Responsabilidade |
|---|---|
| `src/main/java/estantevirtual/model` | Classes de usuários, mídias e acompanhamento de leitura. |
| `src/main/java/estantevirtual/repository` | Armazenamento de dados em JSON e das capas em arquivos locais. |
| `src/main/java/estantevirtual/service` | Coordenação das operações da estante. |
| `src/main/java/estantevirtual/strategy` | Interface e implementações do cálculo de XP. |
| `src/main/java/estantevirtual/view` | Janelas e componentes da interface Swing. |
| `src/test/java/estantevirtual` | Testes organizados conforme os pacotes das classes. |
| `docs/uml` | Diagramas UML do projeto. |

O arquivo [EstanteVirtual.java](src/main/java/estantevirtual/EstanteVirtual.java) é o ponto de entrada da interface Swing.

## 🚀 Instalação e execução

Use o JDK 21 e baixe o FlatLaf e o Gson na pasta `lib` do projeto. No PowerShell:

```powershell
New-Item -ItemType Directory -Force -Path lib | Out-Null
Invoke-WebRequest 'https://repo.maven.apache.org/maven2/com/formdev/flatlaf/3.8/flatlaf-3.8.jar' -OutFile 'lib/flatlaf-3.8.jar'
Invoke-WebRequest 'https://repo.maven.apache.org/maven2/com/google/code/gson/gson/2.15.0/gson-2.15.0.jar' -OutFile 'lib/gson-2.15.0.jar'
```

No IntelliJ, adicione os dois JARs ao módulo em **File → Project Structure → Modules → Dependencies** e execute o `main()` de `estantevirtual.EstanteVirtual`. Use a raiz do projeto como **Working directory**.

Para compilar e executar pelo PowerShell a partir da raiz do projeto:

```powershell
$sources = @(Get-ChildItem src/main/java -Recurse -Filter *.java | Select-Object -ExpandProperty FullName)
javac -encoding UTF-8 -cp 'lib/*' -d out @sources
if ($LASTEXITCODE -eq 0) {
    java -cp 'out;lib/*' estantevirtual.EstanteVirtual
}
```

### Dados salvos

A aplicação salva automaticamente as alterações em `dados/estante.json` e copia as capas para `dados/capas/`. Na próxima abertura pela mesma pasta, recupera usuários, catálogo, estantes, avaliações, progresso, XP e recompensas de obras removidas.

Para fazer uma cópia dos dados, feche a aplicação e copie a pasta `dados` inteira. Se o JSON estiver inválido, a aplicação informa o problema e preserva o arquivo.

### Testes automatizados

Na raiz do projeto, execute a suíte pelo PowerShell com o JDK 21.

```powershell
./test.ps1
```

O script usa o JDK configurado em `JAVA_HOME` ou os comandos `javac` e `java` do terminal. Para indicar outra instalação, passe `-JdkHome` com o caminho da pasta do JDK. A suíte usa o Gson para os testes de persistência e roda sem abrir a interface.

A execução cobre validações dos modelos, cadastro de mídias, XP de livros e audiolivros, mudanças de nível e status, avaliações e recuperação dos dados após reabrir. O script usa `java -ea` para ativar os `assert` e retorna um código diferente de zero se a compilação ou algum teste falhar. Pelo IntelliJ, execute `estantevirtual.TestSuite` em `src/test/java` com `-ea` nas opções da JVM.

Cada cenário conta como um teste. A suíte executa os cenários restantes quando um falha e exibe o total no formato `Testes aprovados: x/y`.

## 🎞️ Apresentação

[Slides da apresentação final (PDF)](docs/apresentacao-lp2.pdf)

## 👥 Desenvolvedores

- **Acírio Gabriel Ferreira Barbosa**
- **Gabriel Augusto Gomes Pinheiro**

**Instituição:** Universidade Federal do Rio Grande do Norte (UFRN)

**Disciplina:** Linguagem de Programação II
