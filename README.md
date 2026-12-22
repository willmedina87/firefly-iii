# Julius — Controle Financeiro Pessoal (Android)

![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-0B6E53?logo=jetpackcompose&logoColor=white)
![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase-Auth%20%2B%20Firestore-FFCA28?logo=firebase&logoColor=black)
![GitHub Actions](https://img.shields.io/badge/GitHub%20Actions-APK%20Automatizado-2088FF?logo=githubactions&logoColor=white)

**Julius** é um aplicativo Android nativo de gestão financeira pessoal feito 100% em **Português do Brasil (`pt-BR`)**, com moeda **Real Brasileiro (`R$`)**, datas no padrão **`DD/MM/AAAA`**, funcionamento **offline-first** (Room SQLite), **sincronização em tempo real entre dispositivos** via Firebase e **captura automática de notificações bancárias e SMS**.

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

O Julius é organizado em **5 abas principais** na barra inferior (e barra lateral adaptativa em tablets/dobráveis), além de um botão flutuante **`+`** sempre acessível para novos lançamentos.

### 1. Início (Painel Principal)
- **Resumo do Patrimônio**: exibe patrimônio líquido, receitas, despesas e balanço do mês selecionado em `R$`.
- **Contas e Cartões Brasileiros**: já vem pronto com contas iniciais editáveis (Conta Corrente / Pix, Cartão Nubank, Cartão Inter, Carteira e Poupança / Reserva).
- **Alertas Inteligentes**: destaca contas a pagar próximas do vencimento ou atrasadas e exibe um banner rápido quando há notificações bancárias aguardando revisão.
- **Últimos Lançamentos**: acesso direto para editar transações ou marcar como pagas/pendentes.

### 2. Extrato e Calendário (`DD/MM/AAAA`)
- **Despesas, Receitas e Transferências**: controle completo de entradas, saídas e movimentações entre contas próprias.
- **Busca e Filtros Avançados**: filtre por texto, tipo de lançamento, conta, categoria, período personalizado, status (efetivado/pendente) e tags (`#pix`, `#fixo`, `#parcelado`, etc.).
- **Calendário Visual + Máscara Automática**: todos os campos de data formatam automaticamente enquanto você digita (`DD/MM/AAAA`) e contam com um ícone de calendário que abre o seletor nativo Material 3.

### 3. Planejar (Orçamentos, Cofrinhos e Contas a Pagar)
- **Orçamentos Mensais**: defina tetos de gasto em `R$` por categoria com barra de progresso semântica e cálculo de quanto você ainda pode gastar por dia no mês.
- **Cofrinhos (Metas Financeiras)**: acompanhe objetivos (reserva de emergência, viagens, compras) com registro de aportes, resgates e progresso percentual.
- **Contas a Pagar**: cadastre boletos e assinaturas e marque como pago com **1 toque** — o Julius cria automaticamente a despesa correspondente no extrato.

### 4. Relatórios e Exportação em PDF
- **Gráfico de Barras (`Receitas × Despesas`)**: evolução mensal para comparar entradas e saídas ao longo do tempo.
- **Gráfico de Rosca por Categoria**: mostra exatamente onde o dinheiro está indo em percentual e em `R$`.
- **Taxa de Poupança e Filtros**: analise mês, trimestre, ano ou intervalo personalizado.
- **Exportação em PDF**: gere relatórios formatados em PDF prontos para salvar no celular ou compartilhar por WhatsApp, e-mail ou Drive.

### 5. Mais (Contas, Categorias, Recorrências, Tags, Notificações e Sincronizar)
- **Contas, Categorias e Subcategorias**: personalize cores, ícones e saldos iniciais.
- **Transações Recorrentes**: configure lançamentos fixos (salário, aluguel, streaming) com disparo automático ou manual.
- **Etiquetas (Tags)**: organize gastos transversais entre diferentes categorias.

---

## Captura Automática de Notificações Bancárias e SMS

O Julius usa o serviço nativo `NotificationListenerService` do Android para ler alertas de compras, Pix e transferências recebidos no celular e transformar cada aviso em um rascunho pronto para aprovação — **sem pedir senhas de banco**.

### Como ativar e usar
1. Abra **Mais → Notificações**.
2. Toque em **Ativar acesso às notificações** e habilite o **Julius** nas configurações do Android.
   - *Android 13+ (APK instalado manualmente)*: se o sistema mostrar **"Configuração restrita"**, vá em **Configurações do aparelho → Apps → Julius → menu dos 3 pontinhos (topo direito) → Permitir configurações restritas** e repita o passo acima.
3. Escolha quais bancos/SMS deseja monitorar e associe a conta padrão de cada banco (ex.: notificações do Nubank vão direto para o cartão Nubank).
4. Sempre que chegar uma compra ou Pix, o alerta entra na **Fila de Revisão**:
   - **Aprovar (1 toque)**: lança imediatamente no extrato.
   - **Editar**: abre o formulário preenchido para ajustar categoria, data ou descrição antes de salvar.
   - **Descartar**: ignora o aviso sem criar transação.
5. Inclui um **Simulador de Notificação** na própria tela para testar o reconhecimento a qualquer momento.

### Fontes Brasileiras Suportadas (12)
| Banco / Fonte | Cobertura |
| :--- | :--- |
| **Nubank** | Compras no cartão, débito e Pix |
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

## Sincronização em Tempo Real (2 ou Mais Dispositivos)

O Julius funciona **offline-first** (tudo é gravado primeiro no banco local SQLite) e sincroniza automaticamente na nuvem com **Firebase Authentication + Cloud Firestore**:

1. **Login com Google**: autenticação segura via Jetpack Credential Manager.
2. **Espaço Financeiro Compartilhado**: em **Mais → Sincronizar**, cada espaço gera um **código de convite de 6 caracteres** (ex.: `JUL84K`).
3. **Conectar um segundo celular**: basta entrar com a conta Google no outro aparelho, abrir **Mais → Sincronizar** e informar o código de 6 caracteres. A partir daí, transações, contas, orçamentos, cofrinhos e contas a pagar passam a sincronizar em tempo real entre os dispositivos.
4. **Privacidade e Segurança**: as regras de segurança do Firestore (`firestore.rules`) garantem que apenas membros autorizados do mesmo espaço financeiro possam ler ou gravar dados.

---

## Como Baixar e Instalar o APK

Este repositório já possui um workflow do **GitHub Actions** (`.github/workflows/build-apk.yml`) que compila automaticamente o APK a cada push na branch principal (ou disparo manual).

1. Acesse a aba **Actions** deste repositório e abra a execução mais recente de **Gerar APK - Julius**.
2. Em **Artifacts**, baixe o arquivo **`Julius-APK`**.
3. Extraia o arquivo **`Julius.apk`** do `.zip` baixado.
   - *Dica*: em alguns aparelhos Android, abrir o APK diretamente pelo app *Files* do Google pode falhar; extrair e instalar usando **WinRAR** (ou outro gerenciador de arquivos) evita esse problema.
4. Permita a instalação de apps desconhecidos quando solicitado pelo Android e conclua a instalação.

---

## Compilação e Desenvolvimento

### Requisitos
- **JDK 21** (Temurin)
- **Gradle 9.3.1**
- **Android SDK 36** (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`)

### Secrets do GitHub Actions
Por segurança, as credenciais do Firebase e a chave de assinatura não ficam versionadas no Git. Para compilar no GitHub Actions, cadastre os dois secrets em **Settings → Secrets and variables → Actions**:
- `GOOGLE_SERVICES_JSON`: conteúdo do arquivo `app/google-services.json` do seu projeto Firebase.
- `DEBUG_KEYSTORE_BASE64`: arquivo `debug.keystore` codificado em Base64 (garante que o SHA-1 da assinatura coincida com o cadastrado no Firebase para o Login com Google funcionar).

### Build local
```bash
./gradlew :app:assembleRelease
```
O APK gerado ficará em `app/build/outputs/apk/release/app-release.apk`.

---

## Arquitetura e Tecnologias

- **Linguagem & UI**: Kotlin + Jetpack Compose + Material Design 3 (edge-to-edge e layout adaptativo).
- **Arquitetura**: MVVM com `ViewModel`, `StateFlow` e Navigation Compose com rotas tipadas (`@Serializable`).
- **Persistência Local**: Room Database (SQLite) com KSP.
- **Nuvem & Autenticação**: Firebase Authentication, Cloud Firestore e Jetpack Credential Manager (Google Sign-In).
- **Notificações**: `NotificationListenerService` + parser dedicado para padrões bancários brasileiros (`R$`, Pix, débito, crédito e SMS).
- **Relatórios**: gráficos nativos em Compose Canvas + exportação PDF com `FileProvider`.
- **Tipografia Local**: Plus Jakarta Sans, Inter e JetBrains Mono empacotadas no APK.

### Estrutura do Projeto
```text
├── .github/workflows/
│   └── build-apk.yml                  # Pipeline de build e publicação do Julius-APK
├── docs/screenshots/                  # Capturas de tela exibidas neste README
├── firestore.rules                    # Regras de segurança zero-trust do Firestore
└── app/src/main/java/com/example/
    ├── data/
    │   ├── cloud/                     # Autenticação Google e sincronização Firestore
    │   ├── local/                     # Entidades, DAOs e Room Database
    │   ├── model/                     # Modelos de domínio e filtros
    │   └── repository/                # Repositório offline-first unificado
    ├── notifications/                 # NotificationListenerService e parser dos 12 bancos
    ├── ui/
    │   ├── components/                # BrDateField, gráficos, diálogos, painéis de sync/notificações
    │   ├── screens/                   # Auth, Início, Extrato, Planejar, Relatórios e Mais
    │   └── theme/                     # Paleta Emerald/Amber, tipografia e formas Material 3
    └── util/                          # Formatadores BRL/DD-MM-AAAA e exportador PDF
```
