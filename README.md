# Julius — Controle Financeiro Pessoal (Android)

![Versão](https://img.shields.io/badge/Vers%C3%A3o-1.5.0-D4AF6A?labelColor=0A0C10)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-0B6E53?logo=jetpackcompose&logoColor=white)
![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&logoColor=white)
![Room](https://img.shields.io/badge/Room-SQLite%20v6-4285F4?logo=sqlite&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase-Auth%20%2B%20Firestore-FFCA28?logo=firebase&logoColor=black)
![GitHub Actions](https://img.shields.io/badge/GitHub%20Actions-APK%20Automatizado-2088FF?logo=githubactions&logoColor=white)

**Julius** é um aplicativo Android nativo de gestão financeira pessoal feito 100% em **Português do Brasil (`pt-BR`)**, com moeda **Real Brasileiro (`R$`)**, datas no padrão **`DD/MM/AAAA`**, estética **Private Banking (*Obsidiana & Champanhe*)**, arquitetura **offline-first** (Room SQLite), **sincronização em tempo real entre dispositivos** via Firebase (ou uso **100% offline**), **projeção automática de receitas e despesas fixas/parceladas**, **cartões adicionais/de terceiros com fatura PDF + Pix Copia e Cola (BR Code)**, **captura inteligente de notificações bancárias e SMS**, **tutorial interativo de primeiro acesso**, **bloqueio por biometria/PIN** e **backup/importação em CSV, JSON, OFX e PDF**.

---

## Novidades (`1.5.0`)

- **Tutorial Interativo de Primeiro Acesso (Coachmarks em 6 passos)**: na primeira abertura do app, um tour guiado com holofote luminoso em **ouro champanhe (`#D4AF6A`)** sobre a interface real apresenta os 6 pilares do Julius (*Menu lateral `J`*, *Economia mensal*, *Botão `+` metálico*, *Carrossel Minhas Contas*, *Planejar* e *Mais / Notificações & Nuvem*) com navegação *Pular / Voltar / Próximo / Concluir*, auto-rolagem inteligente e opção **Rever tutorial guiado** no Menu Lateral e em Ajustes.

## Novidades (`1.4.x`)

- **Importação OFX/CSV com Prévia, Barra de Progresso, Deduplicação por `FITID` & Limpador de Duplicados (`1.4.3`)**: ao importar arquivos OFX/CSV, o Julius analisa o arquivo, exibe uma **pré-visualização** marcando itens já existentes (com proteção contra cliques repetidos e `FITID` bancário), grava com **barra de progresso em tempo real** e oferece em **Ajustes** a ferramenta **Limpar lançamentos duplicados** com prévia antes de apagar.
- **Relatórios Personalizáveis com Drag-and-Drop (`1.4.3`)**: reorganize a ordem dos cards na aba **Relatórios** arrastando pela alça (`≡`) de cada card, com salvamento automático no aparelho e botão rápido para restaurar a ordem padrão.
- **Ordenação Unificada & Deslize Bidirecional (`1.4.3`)**: tanto no **Início** quanto no **Extrato**, os lançamentos avulsos aparecem do mais recente para o mais antigo no mês, seguidos pelo bloco **Fixas e Parceladas**; deslizar para a direita agora alterna instantaneamente **Pendente ↔ Efetivada** (com feedback visual verde/âmbar) em ambas as telas.
- **Configurador Interativo de Parcelamento (`1.4.2`)**: ao selecionar **Parcelada** (na criação ou edição), abre a folha **Configurar repetição** com seletores `⌄ / ⌃` para **Começar na parcela** (ideal para compras já em andamento, ex.: `4/10` até `10/10`), **Total de parcelas (`2` a `60`)**, **Frequência** (*Mensal, Semanal, Bimestral, Trimestral, Anual* ou *Diária*) e modo **Valor total (dividir)** vs. **Valor por parcela** com prévia em tempo real.
- **Parcelamento Completo na Edição (`1.4.1`)**: converta lançamentos avulsos/fixos em séries parceladas ou recalcule séries existentes preservando o status de pagamento das parcelas anteriores.
- **Repaginação Visual *Obsidiana & Champanhe* (Private Banking)**: nova identidade visual escura em obsidiana profundo (`#0A0C10`) com superfícies grafite acetinadas, bordas luminosas ultrafinas (`1px`) e acentos em **ouro champanhe escovado (`#D4AF6A`)** — mantendo também contraparte clara refinada (*Porcelana & Champanhe*) configurável nos Ajustes.
- **Novo Ícone & Monograma `J` Geométrico**: ícone adaptativo do Android, cabeçalho do Painel, menu lateral e tela de login atualizados com o monograma geométrico **`J`** em gradiente champanhe sobre obsidiana metálica.
- **Barra Inferior Flutuante Translúcida + Botão `+` Metálico**: navegação redesenhada em pílula de vidro fosco flutuante com ícones de traço fino (`Outlined`), brilho radial champanhe na aba ativa e botão **`+`** metálico integrado à barra.
- **Cartão Hero *Economia mensal* & Tipografia Tabular**: acabamento acetinado com moldura em gradiente champanhe, números em **Plus Jakarta Sans tabular (`tnum`)**, sub-painéis translúcidos de Receitas/Despesas e ícones de categorias e ações rápidas em poços circulares duotone.

### Destaques Anteriores (`1.3.0` & `1.2.x`)

- **Cartões de Terceiro + Fatura PDF com Pix Copia e Cola (`BR Code`) (`1.3.0`)**: marque cartões adicionais como **Cartão de terceiro** para excluí-los da Economia Mensal, Orçamentos, alertas e Relatórios gerais, gere **PDF de cobrança** com código oficial **Pix Copia e Cola (EMVCo/CRC16)** pronto para WhatsApp, quite com **Pago por terceiro** sem debitar sua conta e roteie notificações automaticamente pelo **final do cartão (`cardLast4`)**.
- **Extração Inteligente do Estabelecimento nas Notificações (`1.2.1`)**: extrai o nome real do estabelecimento em todos os 12 bancos + SMS, limpa ruídos de maquininha/duplicações, adiciona a tag `#finalXXXX` e reprocessa a fila pendente ao abrir o app.
- **Lançamentos Fixos Projetados & Edição em 3 Escopos (`1.2.0`)**: projeção ilimitada sob demanda em meses futuros, edição/exclusão em 3 escopos (*Somente neste mês*, *Neste mês e nos próximos*, *Todos os registros*), fluxo unificado e contrato agnóstico para IA (`com.example.ai`).

---

## Capturas de Tela — *Obsidiana & Champanhe* (`v1.4.0`)

<table>
  <tr>
    <td align="center">
      <img src="docs/screenshots/01-inicio.jpg" width="190" alt="Tela Inicial Obsidiana e Champanhe do Julius" />
      <br />
      <strong>Início (Painel)</strong>
      <br />
      <sub>Economia mensal &amp; saldos</sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/02-extrato-calendario.jpg" width="190" alt="Extrato e Calendário do Julius" />
      <br />
      <strong>Extrato &amp; Calendário</strong>
      <br />
      <sub>Fixas, parceladas &amp; terceiro</sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/03-fatura-pix-terceiro.jpg" width="190" alt="Fatura de Cartão de Terceiro com Pix Copia e Cola" />
      <br />
      <strong>Fatura PDF &amp; Pix</strong>
      <br />
      <sub>Cobrança BR Code (terceiro)</sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/04-planejar-orcamentos.jpg" width="190" alt="Orçamentos por Categoria e Cofrinhos" />
      <br />
      <strong>Planejar</strong>
      <br />
      <sub>Orçamentos &amp; cofrinhos</sub>
    </td>
  </tr>
  <tr>
    <td align="center">
      <img src="docs/screenshots/05-relatorios.jpg" width="190" alt="Relatórios Gráficos e Exportação PDF" />
      <br />
      <strong>Relatórios &amp; PDF</strong>
      <br />
      <sub>Barras, rosca &amp; comparativo</sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/06-novo-lancamento.jpg" width="190" alt="Formulário de Novo Lançamento com 3 Escopos" />
      <br />
      <strong>Novo Lançamento</strong>
      <br />
      <sub>Edição em 3 escopos</sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/07-notificacoes-sync.jpg" width="190" alt="Notificações Bancárias Inteligentes e Sincronização" />
      <br />
      <strong>Notificações &amp; Sync</strong>
      <br />
      <sub>Estabelecimento &amp; #finalXXXX</sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/08-menu-ajustes.jpg" width="190" alt="Menu Lateral Expansivo e Ajustes" />
      <br />
      <strong>Menu &amp; Ajustes</strong>
      <br />
      <sub>Tema, privacidade &amp; backup</sub>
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
- **Persistência Local**: Room Database `2.7.0` (SQLite, **schema v6** com migrações `MIGRATION_1_2` a `MIGRATION_5_6`) + KSP e `AppPreferences` (`SharedPreferences`, tema escuro *Obsidiana & Champanhe* como padrão).
- **Motor de Séries Fixas e Parceladas**: `SeriesProjectionEngine` projeta séries fixas ilimitadamente sob demanda sem inflar o banco/Firestore, com edição e exclusão em 3 escopos (`ONLY_THIS`, `THIS_AND_FOLLOWING`, `ALL`).
- **Cobrança Pix BR Code (`PixBrCodeGenerator`)**: gerador oficial EMVCo / Banco Central do payload *Pix Copia e Cola* com valor exato e checksum CRC16-CCITT integrado às faturas de cartão em PDF (`CARD_BILLING`).
- **Camada Preparada para IA (`com.example.ai`)**: contrato agnóstico (`FinancialAiProvider`) + `FinancialContextBuilder` (JSON estruturado com privacidade `AGGREGATED_ONLY` ou `DETAILED_TRANSACTIONS`) pronto para plugar Firebase AI Logic (Gemini) ou BYOK (Gemini/OpenAI).
- **Nuvem & Autenticação**: Firebase BOM `34.1.0` (Authentication + Cloud Firestore) e Jetpack Credential Manager `1.5.0` (Google Sign-In).
- **Segurança & Background**: AndroidX Biometric `1.1.0` (`BiometricPrompt`) e WorkManager `2.10.0` (lembretes diários de despesas pendentes e fixas).
- **Notificações**: `NotificationListenerService` + parser dedicado para padrões bancários brasileiros, roteamento automático por `cardLast4` e regras aprendidas por estabelecimento.
- **Relatórios & Portabilidade**: gráficos nativos interativos em Compose Canvas, exportação PDF (`FileProvider`), CSV, JSON e importador OFX/CSV.
- **Tipografia Local**: *Plus Jakarta Sans* (com números tabulares `tnum`), *Inter* e *JetBrains Mono* (4 pesos cada, 12 `.ttf` empacotados no APK).
- **Testes**: JUnit `4.13.2` (12 testes unitários cobrindo divisão de parcelas, projeção de séries fixas, saldos efetivados × economia mensal, vencimento de cartão, parser + regras aprendidas, roteamento por `final XXXX`, Pix BR Code/CRC16, CSV/JSON/OFX e contexto de IA).

### Estrutura do Projeto
```text
├── .github/workflows/
│   └── build-apk.yml                    # Pipeline de build e publicação do Julius-APK
├── docs/screenshots/                    # 8 capturas de tela Obsidiana & Champanhe exibidas neste README
├── firestore.rules                      # Regras de segurança zero-trust do Firestore
└── app/src/
    ├── main/
    │   ├── java/com/example/
    │   │   ├── ai/                      # Contrato agnóstico de IA (FinancialAiProvider, ContextSnapshot)
    │   │   ├── data/
    │   │   │   ├── cloud/               # Auth Google, erros e sync Firestore
    │   │   │   ├── local/               # AppPreferences, DAOs e Room Database (v6)
    │   │   │   ├── model/               # Entidades, enums (12 marcas de cartão, SeriesEditScope) e domínio
    │   │   │   └── repository/          # Repositório offline-first unificado + CRUD em 3 escopos
    │   │   ├── notifications/           # Listener, parser BR, roteamento cardLast4 e BillReminderWorker
    │   │   ├── ui/
    │   │   │   ├── components/          # Drawer de Ajustes, Composição, 3-escopos, Fatura PDF/Pix, Sync, PDF
    │   │   │   ├── screens/             # Auth, Início, Extrato, Planejar, Relatórios e Mais
    │   │   │   └── theme/               # Paleta Obsidiana & Champanhe / Porcelana, tipografia tabular e formas M3
    │   │   └── util/                    # SeriesProjectionEngine, PixBrCodeGenerator, Formatadores BRL, PDF e JSON/OFX
    │   └── res/
    │       ├── drawable/                # ic_julius_monogram.xml, ícone adaptativo e logos bancários
    │       ├── font/                    # 12 arquivos .ttf (Regular/Medium/SemiBold/Bold)
    │       └── xml/                     # file_paths.xml e shortcuts.xml (App Shortcuts)
    └── test/java/com/example/
        └── JuliusCoreUnitTest.kt        # Testes unitários JVM das regras centrais (12 testes)
```
