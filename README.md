# Julius — Controle Financeiro Pessoal (Android)

![Versão](https://img.shields.io/badge/Vers%C3%A3o-1.2.1-0B6E53)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-0B6E53?logo=jetpackcompose&logoColor=white)
![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&logoColor=white)
![Room](https://img.shields.io/badge/Room-SQLite%20v5-4285F4?logo=sqlite&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase-Auth%20%2B%20Firestore-FFCA28?logo=firebase&logoColor=black)
![GitHub Actions](https://img.shields.io/badge/GitHub%20Actions-APK%20Automatizado-2088FF?logo=githubactions&logoColor=white)

**Julius** é um aplicativo Android nativo de gestão financeira pessoal feito 100% em **Português do Brasil (`pt-BR`)**, com moeda **Real Brasileiro (`R$`)**, datas no padrão **`DD/MM/AAAA`**, arquitetura **offline-first** (Room SQLite), **sincronização em tempo real entre dispositivos** via Firebase (ou uso **100% offline**), **projeção automática de receitas e despesas fixas/parceladas**, **captura inteligente de notificações bancárias e SMS**, **gestão de faturas de cartão**, **bloqueio por biometria/PIN** e **backup/importação em CSV, JSON, OFX e PDF**.

---

## Novidades (`1.2.x`)

- **Extração Inteligente do Estabelecimento nas Notificações (`1.2.1`)**: extrai o nome real do estabelecimento em todos os 12 bancos + SMS (em vez de títulos genéricos como *"Compra no crédito aprovada"*), limpa ruídos de maquininha/duplicações (`Uber UBER * PENDING` → `Uber`, `RAIA DROGASIL SA` → `Raia Drogasil`), adiciona automaticamente a tag **`#finalXXXX`** para diferenciar cartões físicos/virtuais e reprocessa a fila pendente ao abrir o app.
- **Lançamentos Fixos Projetados em Todos os Meses Futuros**: ao registrar uma despesa ou receita como **Fixa** (mensal por padrão, ou semanal/bimestral/trimestral/anual em *Mais detalhes*), ela passa a constar automaticamente como **Prevista** em todos os meses futuros sob demanda — sem retroagir para meses anteriores e sem inflar o banco ou o Firestore.
- **Edição e Exclusão em 3 Escopos (Fixas e Parceladas)**: ao editar qualquer campo (valor real, data, conta, categoria, descrição) ou excluir um lançamento Fixo ou Parcelado, escolha entre:
  1. **Somente neste mês** (altera/pula apenas aquela ocorrência);
  2. **Neste mês e nos próximos** (atualiza/encerra daqui em diante, preservando o histórico passado);
  3. **Todos os registros** (aplica inclusive nos meses anteriores, mantendo o status de pagamento).
- **Fluxo Unificado (Fim da Duplicidade)**: `Mais → Recorr.` e `Planejar → Contas a Pagar` foram unificados nos **Lançamentos Fixos**, com migração automática de registros antigos. O alerta do Painel e os lembretes diários agora monitoram **todas as despesas pendentes vencendo ou atrasadas**.
- **Regra Clara de Saldos**: **Economia Mensal** soma efetivadas + pendentes/previstas (estimativa completa do mês, com linha *"Efetivado até agora"*), enquanto **Conta Corrente e Carteira** contabiliza **apenas lançamentos efetivados**.
- **Filtros Rápidos `Fixas` e `Parceladas`**: novos chips no topo do Extrato (e atalho no menu lateral) para localizar séries em 1 toque.
- **Base Arquitetural para IA (`com.example.ai`)**: contrato agnóstico (`FinancialAiProvider` + `FinancialContextSnapshot` em JSON com níveis de privacidade) pronto para plugar **Firebase AI Logic (Gemini)** ou **API Key própria (Gemini/OpenAI)** para análises, inferências e sugestões futuras.
- **Painel & Navegação (`1.1.x`)**: **Economia Mensal** com composição clicável de Receitas/Despesas, contêiner dedicado **Conta Corrente e Carteira**, **menu lateral expansivo** ao clicar no ícone do app, **Modo Escuro**, **Modo Privacidade ("Olho Mágico")**, fontes multi-peso, **Faturas de Cartão** (12 bancos BR), **Orçamentos por Categoria**, **Relatórios interativos**, **Notificações inteligentes com regras aprendidas**, **Biometria/PIN**, **Modo Offline**, **CSV/JSON/OFX/PDF** e **App Shortcuts**.

---

## Capturas de Tela

<table>
  <tr>
    <td align="center">
      <img src="docs/screenshots/01-inicio.jpg" width="200" alt="Tela Inicial do Julius" />
      <br />
      <strong>Início (Painel)</strong>
    </td>
    <td align="center">
      <img src="docs/screenshots/02-extrato-calendario.jpg" width="200" alt="Extrato e Calendário Brasileiro" />
      <br />
      <strong>Extrato & Calendário</strong>
    </td>
    <td align="center">
      <img src="docs/screenshots/03-relatorios.jpg" width="200" alt="Relatórios Gráficos e PDF" />
      <br />
      <strong>Relatórios & PDF</strong>
    </td>
    <td align="center">
      <img src="docs/screenshots/04-notificacoes-sync.jpg" width="200" alt="Notificações Bancárias e Sincronização" />
      <br />
      <strong>Notificações & Nuvem</strong>
    </td>
  </tr>
</table>

---

## Como o App Funciona

O Julius é organizado em **5 abas principais** na barra inferior (e barra lateral adaptativa em tablets/dobráveis), um **menu lateral expansivo** no ícone do app e o botão flutuante **`+`** sempre acessível para novos lançamentos.

### 1. Início (Painel Principal)
- **Menu Lateral no Ícone do App**: toque no ícone do Julius no topo esquerdo para expandir o menu lateral com tema, modo privacidade, biometria, lembretes, backup/importação e atalhos (incluindo *Despesas e receitas fixas*).
- **Economia Mensal (`Receitas − Despesas`)**: exibe a estimativa completa do mês (efetivadas + pendentes/previstas, iniciando zerada no primeiro mês), taxa de poupança e a linha *"Efetivado até agora"* quando houver itens pendentes.
- **Composição Clicável de Receitas e Despesas**: toque em **Receitas** ou **Despesas** dentro do cartão principal para abrir a relação completa de lançamentos que compõem o valor, com opção de efetivar, editar ou abrir no Extrato.
- **Conta Corrente e Carteira**: contêiner dedicado logo abaixo exibindo o saldo real disponível (somente lançamentos efetivados) em conta corrente/Pix e carteira, além de resumo de poupança/investimentos quando houver.
- **Modo Privacidade ("Olho Mágico")**: ícone no cabeçalho que mascara todos os valores em `R$` na tela.
- **Contas e Cartões Brasileiros**: já vem pronto com contas iniciais editáveis e abre a **fatura do mês** ao tocar em um cartão de crédito.
- **Alertas de Vencimentos Próximos**: destaca despesas pendentes (fixas, parceladas ou variáveis) vencendo em breve ou atrasadas, com botão **Efetivar** em 1 toque, além de banner para notificações bancárias pendentes.
- **Últimos Lançamentos**: acesso direto para editar transações ou alternar entre efetivadas e pendentes.

### 2. Extrato e Calendário (`DD/MM/AAAA`)
- **Despesas, Receitas, Transferências, Fixas e Parceladas**: controle completo com projeção ilimitada sob demanda das séries **Fixas** (marcadas como `Prevista` / `Fixa`) e agrupamento por série das **Parceladas**.
- **Agrupamento Diário com Subtotal**: cabeçalhos relativos (`Hoje`, `Ontem`, `Amanhã`, dia da semana) mostrando o saldo do dia.
- **Gestos de Swipe**: deslize para a **direita** para efetivar/pendente em 1 toque (materializando projeções automaticamente) ou para a **esquerda** para excluir (com seletor de **3 escopos** para séries Fixas/Parceladas ou **"Desfazer"** para lançamentos avulsos).
- **Chips Rápidos e Filtros Avançados**: chips `Todas`, `Fixas`, `Parceladas`, `Despesa`, `Receita` e `Transferência`, mais folha de filtros avançados (conta, **categoria**, período personalizado, status e tags) e exportação **CSV**.
- **Formulário Rápido de Lançamento**: valor em destaque, seção expansível **"Mais detalhes"** (incluindo periodicidade das Fixas), botão **"Duplicar lançamento"**, calendário `DD/MM/AAAA`, **parcelamento pelo Valor Total ou Valor da Parcela** e **edição/exclusão em 3 escopos**.

### 3. Planejar (Orçamentos e Cofrinhos)
- **Orçamentos Mensais por Categoria**: vincule um orçamento diretamente a uma categoria (`Auto: <Categoria>`) para contabilizar gastos automaticamente (incluindo projeções de despesas Fixas em meses futuros), com barra de progresso semântica, limite diário restante e **indicador de ritmo do mês (`%`)**.
- **Cofrinhos (Metas Financeiras)**: acompanhe objetivos (reserva de emergência, viagens, compras) com aportes, resgates e progresso percentual.

### 4. Relatórios e Exportação (PDF e CSV)
- **KPIs com Comparativo Mensal**: exibe variação percentual em relação ao período anterior (`% vs ant.`) e taxa de poupança, incluindo estimativas Fixas em meses futuros.
- **Gráfico de Barras Interativo (`Receitas × Despesas`)**: toque em qualquer barra para inspecionar o resumo do mês selecionado.
- **Gráfico de Rosca Interativo por Categoria**: destaque a fatia tocada e use **"Ver extrato"** para abrir os lançamentos filtrados diretamente na aba Extrato.
- **Filtros em Bottom Sheet**: analise mês atual, 3, 6, 12 meses ou período personalizado, filtrando por conta ou categoria.
- **Exportação em PDF e CSV**: gere relatórios em PDF formatados para compartilhar (WhatsApp, e-mail, Drive) ou exporte a planilha CSV.

### 5. Mais (6 Sub-abas de Gestão e Ajustes)
Em **Mais**, navegue pelas abas: **`Contas`**, **`Categorias`**, **`Tags`**, **`Notificações`**, **`Sincronizar`** e **`Ajustes`**.
- **Contas e Cartões**: configure limite, fechamento, vencimento, cores e bandeira/banco.
- **Categorias e Subcategorias**: personalize cores, ícones e subcategorias de despesa/receita.
- **Etiquetas (`Tags`)**: organize gastos transversais entre diferentes categorias.
- **Notificações**: gerencie a fila de captura, histórico, regras aprendidas e simulador de avisos.
- **Sincronizar**: conecte dispositivos via código de convite de 6 caracteres.
- **Ajustes**: tema (Sistema/Claro/Escuro), Modo Privacidade, Bloqueio por Biometria/PIN, Lembretes de vencimentos, Backup/Restauração JSON, Exportação CSV e Importação de extratos OFX/CSV (além da opção de vincular a conta Google para quem iniciou offline).

---

## Faturas de Cartão de Crédito

- Toque em qualquer cartão de crédito no painel para abrir a **Fatura do Mês** (`CreditCardInvoiceSheet`).
- Visualize o total da fatura, vencimento calculado automaticamente (incluindo meses curtos como fevereiro), limite utilizado e todos os lançamentos do ciclo.
- Use **"Pagar Fatura"** para quitar em 1 confirmação: o Julius cria a transferência da conta selecionada para o cartão e marca os lançamentos da fatura como efetivados.
- **12 marcas de bancos brasileiros** disponíveis no cadastro do cartão: *Nubank, Inter, Itaú, Bradesco, Santander, C6 Bank, Banco do Brasil, Caixa, Mercado Pago, BTG Pactual, XP e PicPay* (além de *Padrão* e *Outro Cartão*).

---

## Captura Automática de Notificações Bancárias e SMS

O Julius usa o serviço nativo `NotificationListenerService` do Android para ler alertas de compras, Pix e transferências recebidos no celular e transformar cada aviso em um rascunho pronto para aprovação — **sem pedir senhas de banco**.

### Como ativar e usar
1. Abra **Mais → Notificações**.
2. Toque em **Ativar acesso às notificações** e habilite o **Julius** nas configurações do Android.
   - *Android 13+ (APK instalado manualmente)*: se o sistema mostrar **"Configuração restrita"**, vá em **Configurações do aparelho → Apps → Julius → menu dos 3 pontinhos (topo direito) → Permitir configurações restritas** e repita o passo acima.
3. Escolha quais bancos/SMS deseja monitorar e associe a conta padrão de cada banco (ex.: notificações do Nubank vão direto para o cartão Nubank).
4. Gerencie tudo pelas **3 sub-abas**:
   - **Fila**: revise os alertas pendentes individualmente (*Aprovar*, *Editar* ou *Descartar*) ou em lote com **Confirmar todas** / **Ignorar todas**.
   - **Histórico**: consulte avisos já confirmados ou ignorados e use **Restaurar** para devolver um alerta descartado à fila.
   - **Regras**: ao editar um rascunho antes de aprovar, marque a opção para **lembrar a categoria e a conta para aquele estabelecimento** (`merchant_rules`). Nas próximas compras no mesmo local, o Julius preenche automaticamente (com prioridade sobre a heurística padrão).
5. A tela também inclui um **Simulador de Notificação** para testar o reconhecimento a qualquer momento (incluindo formatos atualizados do Nubank, parcelas e filtro que ignora códigos OTP).

### Fontes Brasileiras Suportadas (12)
| Banco / Fonte | Cobertura |
| :--- | :--- |
| **Nubank** | Compras no cartão (`Compra de R$ X aprovada em ...`), débito e Pix |
| **Banco Inter** | Cartão Inter, Pix e transferências |
| **Itaú / iti** | Itaú, Personnalité, Cartões e iti |
| **Bradesco / Next** | Bradesco, Cartões e Next |
| **Banco do Brasil** | App BB e Ourocard |
| **Caixa / Caixa Tem** | Caixa Econômica, Caixa Tem e Cartões |
| **Santander / Way** | Santander Brasil e Way |
| **C6 Bank** | Cartão C6 e Pix |
| **Mercado Pago** | Pagamentos, Pix e cartão |
| **PicPay** | Carteira digital e Pix |
| **BTG Pactual / XP** | Conta digital e cartões |
| **SMS / Mensagens** | Alertas bancários recebidos via SMS |

---

## Backup, Exportação e Importação (PDF, CSV, JSON e OFX)

Todos os recursos de portabilidade usam o seletor nativo de arquivos do Android (SAF) — sem exigir permissões amplas de armazenamento:

- **CSV (Excel Brasil)**: exporta transações em UTF-8 com BOM e separador `;`, pronto para abrir corretamente no Microsoft Excel e Google Sheets.
- **Backup e Restauração JSON**: salva uma cópia completa dos dados locais (contas, categorias, orçamentos, transações, cofrinhos, contas a pagar, recorrências, tags e regras) e permite restaurar quando precisar.
- **Importação de Extrato/Fatura (OFX ou CSV)**: importe arquivos exportados do Nubank, Banco Inter e outros bancos brasileiros diretamente para a conta escolhida, com **deduplicação automática** e **auto-categorização pelas regras aprendidas**.
- **PDF**: exportação de relatórios formatados (*Despesas*, *Receitas* ou *Extrato / Cartão*) via `FileProvider`.

---

## Segurança, Privacidade e Modo Offline

- **Bloqueio por Biometria / PIN**: ative em **Mais → Ajustes** para exigir digital, reconhecimento facial ou senha do aparelho ao abrir o Julius (`androidx.biometric`).
- **Modo Privacidade ("Olho Mágico")**: oculte todos os valores em `R$` na interface com 1 toque ou configure o padrão nos Ajustes.
- **Modo Offline Opcional**: na tela inicial de autenticação, toque em *"Continuar apenas offline neste aparelho"* para usar o Julius sem conta Google. Quando quiser sincronizar na nuvem, basta conectar sua conta Google em **Mais → Ajustes**.

---

## Lembretes e Atalhos do Android

- **Lembretes Diários de Contas a Pagar**: ativável em **Mais → Ajustes** (com solicitação da permissão `POST_NOTIFICATIONS` no Android 13+). Um `Worker` diário (`WorkManager`) notifica quando há boletos vencendo hoje ou amanhã.
- **App Shortcuts (Atalhos no Ícone)**: pressione e segure o ícone do Julius na tela inicial do Android para abrir rapidamente:
  - **Nova Despesa**
  - **Nova Receita**
  - **Notificações** (fila de captura bancária)

---

## Sincronização em Tempo Real (2 ou Mais Dispositivos)

O Julius grava tudo primeiro no banco local SQLite (Room) e sincroniza automaticamente na nuvem com **Firebase Authentication + Cloud Firestore**:

1. **Login com Google**: autenticação segura via Jetpack Credential Manager.
2. **Espaço Financeiro Compartilhado**: em **Mais → Sincronizar**, cada espaço gera um **código de convite de 6 caracteres** (ex.: `JUL84K`).
3. **Conectar um segundo celular**: entre com a conta Google no outro aparelho, abra **Mais → Sincronizar** e informe o código de 6 caracteres. Transações, contas, orçamentos (incluindo vínculo com categoria), cofrinhos e contas a pagar sincronizam em tempo real.
4. **Privacidade e Segurança**: as regras zero-trust do Firestore (`firestore.rules`) garantem que apenas membros autorizados do mesmo espaço financeiro acessem os dados.

---

## Como Baixar e Instalar o APK

Este repositório possui um workflow do **GitHub Actions** (`.github/workflows/build-apk.yml`) que compila automaticamente o APK a cada push na branch principal (ou disparo manual).

1. Acesse a aba **[Actions](https://github.com/willmedina87/firefly-iii/actions)** deste repositório e abra a execução mais recente de **Gerar APK - Julius**.
2. Em **Artifacts**, baixe o arquivo **`Julius-APK`**.
3. Extraia o arquivo **`Julius.apk`** do `.zip` baixado.
   - *Dica*: em alguns aparelhos Android, abrir o APK diretamente pelo app *Files* do Google pode falhar; extrair e instalar usando **WinRAR** (ou outro gerenciador de arquivos) evita esse problema.
4. Permita a instalação de apps desconhecidos quando solicitado pelo Android e conclua a instalação (pode instalar por cima da versão anterior mantendo dados e Login Google, pois a assinatura SHA-1 é preservada).

---

## Compilação e Desenvolvimento

### Requisitos
- **JDK 21** (Temurin)
- **Gradle 9.3.1** (via wrapper)
- **Android Gradle Plugin 9.1.1**, **Kotlin 2.4.21**, **KSP 2.3.14**
- **Android SDK 36** (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`)

### Secrets do GitHub Actions
Por segurança, as credenciais do Firebase e a chave de assinatura não ficam versionadas no Git. Para compilar no GitHub Actions, cadastre os dois secrets em **Settings → Secrets and variables → Actions**:
- `GOOGLE_SERVICES_JSON`: conteúdo do arquivo `app/google-services.json` do seu projeto Firebase.
- `DEBUG_KEYSTORE_BASE64`: arquivo `debug.keystore` codificado em Base64 (garante que o SHA-1 da assinatura coincida com o cadastrado no Firebase para o Login com Google funcionar).

### Testes e Build Local
```bash
# Executar testes unitários JVM (regras de negócio, saldos, parser e portabilidade)
./gradlew :app:testDebugUnitTest

# Compilar APK de release
./gradlew :app:assembleRelease
```
O APK gerado ficará em `app/build/outputs/apk/release/app-release.apk`.

---

## Arquitetura e Tecnologias

- **Linguagem & UI**: Kotlin `2.4.21` + Jetpack Compose + Material Design 3 (edge-to-edge, Dark Mode, menu lateral expansivo e layout adaptativo).
- **Arquitetura**: MVVM com `ViewModel`, `StateFlow` (cálculo de estado e projeção sob demanda em `Dispatchers.Default`) e Navigation Compose tipada (`@Serializable`).
- **Persistência Local**: Room Database `2.7.0` (SQLite, **schema v5** com migrações `MIGRATION_1_2` a `MIGRATION_4_5`) + KSP e `AppPreferences` (`SharedPreferences`).
- **Motor de Séries Fixas e Parceladas**: `SeriesProjectionEngine` projeta séries fixas ilimitadamente sob demanda sem inflar o banco/Firestore, com edição e exclusão em 3 escopos (`ONLY_THIS`, `THIS_AND_FOLLOWING`, `ALL`).
- **Camada Preparada para IA (`com.example.ai`)**: contrato agnóstico (`FinancialAiProvider`) + `FinancialContextBuilder` (JSON estruturado com privacidade `AGGREGATED_ONLY` ou `DETAILED_TRANSACTIONS`) pronto para plugar Firebase AI Logic (Gemini) ou BYOK (Gemini/OpenAI).
- **Nuvem & Autenticação**: Firebase BOM `34.1.0` (Authentication + Cloud Firestore) e Jetpack Credential Manager `1.5.0` (Google Sign-In).
- **Segurança & Background**: AndroidX Biometric `1.1.0` (`BiometricPrompt`) e WorkManager `2.10.0` (lembretes diários de despesas pendentes e fixas).
- **Notificações**: `NotificationListenerService` + parser dedicado para padrões bancários brasileiros e regras aprendidas por estabelecimento.
- **Relatórios & Portabilidade**: gráficos nativos interativos em Compose Canvas, exportação PDF (`FileProvider`), CSV, JSON e importador OFX/CSV.
- **Tipografia Local**: *Plus Jakarta Sans*, *Inter* e *JetBrains Mono* (4 pesos cada, 12 `.ttf` empacotados no APK).
- **Testes**: JUnit `4.13.2` (10 testes unitários cobrindo divisão de parcelas, projeção de séries fixas, saldos efetivados × economia mensal, vencimento de cartão, parser + regras aprendidas, CSV/JSON/OFX e contexto de IA).

### Estrutura do Projeto
```text
├── .github/workflows/
│   └── build-apk.yml                    # Pipeline de build e publicação do Julius-APK
├── docs/screenshots/                    # Capturas de tela exibidas neste README
├── firestore.rules                      # Regras de segurança zero-trust do Firestore
└── app/src/
    ├── main/
    │   ├── java/com/example/
    │   │   ├── ai/                      # Contrato agnóstico de IA (FinancialAiProvider, ContextSnapshot)
    │   │   ├── data/
    │   │   │   ├── cloud/               # Auth Google, erros e sync Firestore
    │   │   │   ├── local/               # AppPreferences, DAOs e Room Database (v5)
    │   │   │   ├── model/               # Entidades, enums (12 marcas de cartão, SeriesEditScope) e domínio
    │   │   │   └── repository/          # Repositório offline-first unificado + CRUD em 3 escopos
    │   │   ├── notifications/           # Listener, parser BR, registro e BillReminderWorker
    │   │   ├── ui/
    │   │   │   ├── components/          # Drawer de Ajustes, Composição Receitas/Despesas, 3-escopos, Fatura, Sync, PDF
    │   │   │   ├── screens/             # Auth, Início, Extrato, Planejar, Relatórios e Mais
    │   │   │   └── theme/               # Paleta clara/escura, tipografia multi-peso e formas M3
    │   │   └── util/                    # SeriesProjectionEngine, Formatadores BRL, PDF e DataPortabilityManager
    │   └── res/
    │       ├── font/                    # 12 arquivos .ttf (Regular/Medium/SemiBold/Bold)
    │       └── xml/                     # file_paths.xml e shortcuts.xml (App Shortcuts)
    └── test/java/com/example/
        └── JuliusCoreUnitTest.kt        # Testes unitários JVM das regras centrais (10 testes)
```
