# Firefly Brasil (Android)

Aplicativo Android nativo de gestão financeira pessoal inspirado no **Firefly III**, totalmente adaptado para **Português do Brasil (pt-BR)**, moeda **Real Brasileiro (R$ / BRL)**, datas no padrão **DD/MM/AAAA** e funcionamento **100% offline** no dispositivo.

## Funcionalidades

- **Painel Principal**: Patrimônio líquido, receitas, despesas, balanço mensal em R$, acesso rápido às contas, alertas de contas a pagar e resumo dos orçamentos.
- **Extrato e Transações**: Despesas, receitas e transferências entre contas com busca, filtros por tipo, conta, categoria, período e tags.
- **Contas Brasileiras Prontas**: Conta Corrente (Pix), Cartão de Crédito, Carteira (Dinheiro) e Poupança / Reserva já configuradas no primeiro acesso com saldo inicial editável.
- **Orçamentos Mensais e Categorias**: Tetos de gasto em R$ com barra de progresso semântica e sugestão de gasto diário restante.
- **Cofrinhos (Metas)**: Controle de objetivos financeiros com aportes, resgates e progresso percentual.
- **Contas a Pagar**: Gerenciamento de boletos e assinaturas com pagamento em um toque que cria automaticamente a despesa no extrato.
- **Relatórios Gráficos**: Gráfico de barras Receitas x Despesas, gráfico de rosca de despesas por categoria, taxa de poupança e patrimônio por conta.
- **Transações Recorrentes e Tags**: Lançamentos periódicos automáticos ou manuais e organização por etiquetas (`#pix`, `#fixo`, `#parcelado`, etc.).

## Stack Técnica

- Kotlin + Jetpack Compose (Material Design 3)
- Room Database (SQLite local com KSP)
- Navigation Compose + MVVM (`ViewModel` + `StateFlow`)
- Fontes empacotadas localmente: Plus Jakarta Sans, Inter e JetBrains Mono
