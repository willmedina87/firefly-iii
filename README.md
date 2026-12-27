# Julius — Controle Financeiro Pessoal

![Versão](https://img.shields.io/badge/Vers%C3%A3o-1.6.0-D4AF6A?labelColor=0A0C10)

**Julius** é um aplicativo de controle financeiro pessoal feito 100% em **Português do Brasil**, em **Real (`R$`)** e datas no formato **`DD/MM/AAAA`**. Ele reúne um visual elegante nos temas **escuro** (*Obsidiana & Champanhe*) e **claro** (*Porcelana & Champanhe*), funciona mesmo sem internet e pode ser sincronizado em tempo real entre mais de um celular.

---

## Capturas de Tela

<table>
  <tr>
    <td align="center">
      <img src="docs/screenshots/01-inicio.jpg" width="190" alt="Tela Inicial do Julius" />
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
      <sub>Cobrança para terceiros</sub>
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
      <sub>Gráficos &amp; ordem livre</sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/06-novo-lancamento.jpg" width="190" alt="Formulário de Novo Lançamento" />
      <br />
      <strong>Novo Lançamento</strong>
      <br />
      <sub>Fixas &amp; parcelamentos</sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/07-notificacoes-sync.jpg" width="190" alt="Notificações Bancárias e Sincronização" />
      <br />
      <strong>Notificações &amp; Sync</strong>
      <br />
      <sub>Estabelecimento &amp; final do cartão</sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/08-menu-ajustes.jpg" width="190" alt="Menu Lateral e Ajustes" />
      <br />
      <strong>Menu &amp; Ajustes</strong>
      <br />
      <sub>Tema, privacidade &amp; backup</sub>
    </td>
  </tr>
</table>

---

## Destaques e Novidades

- **Análise Financeira com IA (do Seu Jeito)**: acessível na aba **Relatórios** e no **Menu Lateral**, sempre usando o período filtrado (e sem misturar cartões de terceiro), com 3 opções à sua escolha:
  - **Local (Offline e Grátis)**: diagnóstico imediato no próprio aparelho (taxa de poupança, gastos fora do padrão, comprometimento com fixas/parcelas, previsão de caixa e sugestões de economia), sem internet e sem assinatura.
  - **Minha IA Favorita (Grátis)**: gera um resumo pronto com prévia antes de enviar, para **compartilhar direto** ou **copiar** para o app de IA que você já usa (*ChatGPT, Gemini, Claude, DeepSeek*, etc.), escolhendo se deseja enviar *somente o resumo* ou *resumo + lançamentos*.
  - **Conexão Direta (Opcional)**: conecte sua própria chave (incluindo opções com plano gratuito) para receber a análise e fazer perguntas livres dentro do próprio Julius.
- **Tutorial Guiado de Primeiro Acesso**: na primeira vez que você abre o app, um guia interativo em **6 passos** destaca cada área importante na própria tela (*Menu lateral*, *Economia mensal*, *Botão `+`*, *Minhas Contas*, *Planejar* e *Mais*). Você pode avançar, voltar, pular ou rever quando quiser em **Menu Lateral → Rever tutorial guiado** ou em **Mais → Ajustes**.
- **Importação Segura de Extratos com Prévia e Progresso**: ao importar arquivos de extrato ou fatura, o Julius mostra uma **pré-visualização** destacando lançamentos já existentes, impede duplicações acidentais e exibe uma **barra de progresso** enquanto salva. Também há a opção **Limpar lançamentos duplicados** nos Ajustes (com prévia antes de apagar).
- **Relatórios Organizados do Seu Jeito**: arraste cada card na aba **Relatórios** pela alça (`≡`) para escolher a ordem que preferir. A organização fica salva automaticamente, com botão rápido para voltar à ordem padrão.
- **Ordenação Unificada e Deslize nos Dois Sentidos**: no **Início** e no **Extrato**, os lançamentos avulsos aparecem do mais recente para o mais antigo no mês, seguidos pelo bloco **Fixas e Parceladas**. Deslize para a direita para alternar **Pendente ↔ Efetivada** (com aviso visual verde ou âmbar).
- **Configurador Completo de Parcelamento**: ao escolher **Parcelada** na criação ou edição, você define em qual parcela começar (ex.: começar na `4/10`), o total de parcelas (**2 a 60**), a frequência (*Mensal, Semanal, Bimestral, Trimestral, Anual* ou *Diária*) e se o valor informado é o **total da compra** (para dividir) ou o **valor de cada parcela**, com prévia na hora.
- **Visual Sofisticado e Navegação Prática**: temas escuro (*Obsidiana & Champanhe*) e claro (*Porcelana & Champanhe*), barra inferior flutuante com botão **`+`** integrado e números alinhados para facilitar a leitura dos valores.

---

## Como o App Funciona

O Julius é dividido em **5 abas principais** na barra inferior, um **menu lateral** (ao tocar no ícone **`J`** no topo esquerdo) e o botão **`+`** para registrar novos lançamentos de qualquer tela.

### 1. Início (Painel Principal)
- **Menu Lateral**: acesso rápido a tema, modo privacidade, bloqueio por biometria/PIN, lembretes, backup, importação, limpeza de duplicados, tutorial guiado e atalho para despesas e receitas fixas.
- **Economia Mensal**: mostra a estimativa do mês (`Receitas − Despesas`, incluindo itens efetivados e previstos), a taxa de poupança e quanto já foi efetivado até o momento.
- **Composição de Receitas e Despesas**: toque em **Receitas** ou **Despesas** dentro do cartão principal para ver todos os lançamentos que formam aquele resultado, podendo efetivar, editar ou abrir no Extrato.
- **Conta Corrente e Carteira**: cartão separado exibindo o saldo real disponível (apenas lançamentos efetivados) e, quando houver, o resumo de poupança e investimentos.
- **Modo Privacidade**: botão de olho no topo que esconde todos os valores em `R$` da tela com um toque.
- **Vencimentos Próximos**: avisa quando há despesas pendentes vencendo em breve ou atrasadas, além de mostrar um aviso quando existem notificações bancárias para revisar.
- **Movimentações do Mês**: lista os lançamentos mais recentes seguidos de **Fixas e Parceladas**, com deslize para a direita para marcar como **Efetivada** ou **Pendente**.

### 2. Extrato e Calendário
- **Avulsos + Fixas e Parceladas**: exibe primeiro os lançamentos avulsos (do mais recente para o mais antigo) e logo abaixo o bloco **Fixas e Parceladas**, agrupados por dia com cabeçalhos relativos (*Hoje*, *Ontem*, *Amanhã* e data) e saldo diário.
- **Gestos de Deslizar**:
  - **Direita**: alterna instantaneamente entre **Pendente** e **Efetivada**.
  - **Esquerda**: exclui o lançamento (com opção **Desfazer** para avulsos ou escolha de alcance para fixas/parceladas).
- **Lançamentos Fixos em Todos os Meses**: receitas e despesas fixas aparecem automaticamente nos meses seguintes como estimativa, podendo ter valor editado ou exclusão aplicada em **3 opções**: *Somente neste mês*, *Neste mês e nos próximos* ou *Todos os registros*.
- **Filtros Rápidos e Avançados**: filtre por `Todas`, `Fixas`, `Parceladas`, `Despesa`, `Receita`, `Transferência`, conta, categoria, período personalizado, status e etiquetas (`Tags`).
- **Formulário Completo**: valor em destaque, escolha da data no padrão `DD/MM/AAAA`, botão **Duplicar lançamento**, seção de detalhes extras e configurador de parcelamento ou recorrência fixa.

### 3. Planejar (Orçamentos e Cofrinhos)
- **Orçamentos Mensais por Categoria**: defina um limite mensal vinculado a uma categoria para acompanhar os gastos automaticamente (incluindo despesas fixas previstas), com barra de progresso, valor diário disponível e ritmo do mês.
- **Cofrinhos (Metas Financeiras)**: crie objetivos como reserva de emergência, viagens ou compras, registrando aportes, resgates e percentual concluído.

### 4. Relatórios e Exportação
- **Cards Reordenáveis**: reorganize a posição dos gráficos e resumos arrastando pela alça (`≡`), deixando os indicadores mais importantes no topo.
- **Comparativo Mensal**: mostra receitas, despesas, saldo líquido, taxa de poupança e variação percentual em relação ao período anterior.
- **Gráfico de Barras (`Receitas × Despesas`)**: toque em um mês para ver o resumo daquele período.
- **Gráfico de Rosca por Categoria**: toque em uma categoria para destacar e abrir os lançamentos correspondentes no Extrato.
- **Períodos Flexíveis**: analise o mês atual, 3, 6 ou 12 meses ou um intervalo personalizado, filtrando por conta ou categoria.
- **Exportação em PDF e Planilha**: gere relatórios em PDF prontos para compartilhar ou exporte seus dados em planilha.

### 5. Mais (Gestão e Ajustes)
Organizado em 6 abas: **`Contas`**, **`Categorias`**, **`Tags`**, **`Notificações`**, **`Sincronizar`** e **`Ajustes`**.
- **Contas e Cartões**: gerencie saldo inicial, limite, fechamento, vencimento, cor, marca do banco e opção de cartão de terceiro.
- **Categorias e Subcategorias**: personalize nomes, cores e ícones de receitas e despesas.
- **Etiquetas (`Tags`)**: agrupe gastos transversais entre diferentes categorias.
- **Notificações**: revise avisos bancários capturados, histórico, regras aprendidas e teste com o simulador.
- **Sincronizar**: conecte outros celulares usando um código de convite de 6 caracteres.
- **Ajustes**: tema (*Sistema, Claro ou Escuro*), modo privacidade, biometria/PIN, lembretes de contas a pagar, backup/restauração, exportação de planilha, importação de extratos, limpeza de duplicados e **Rever tutorial guiado**.

---

## Faturas e Cartões de Terceiro

- **Fatura do Mês**: toque em qualquer cartão de crédito no painel para ver o total da fatura, vencimento, limite utilizado e todos os gastos do ciclo.
- **Pagar Fatura em 1 Toque**: escolha a conta de origem para registrar o pagamento e marcar os lançamentos do ciclo como efetivados.
- **Cartão de Terceiro (Adicional)**: marque um cartão como de terceiro para continuar registrando os gastos **sem** misturá-los com sua Economia Mensal, Orçamentos, alertas ou Relatórios gerais.
- **Cobrança em PDF com Pix Copia e Cola**: cadastre a chave Pix no cartão e gere uma fatura em PDF separada contendo o código **Pix Copia e Cola** pronto para o devedor pagar no banco de preferência, além da opção **Pago por terceiro** para quitar sem debitar sua conta.
- **12 Marcas de Bancos Brasileiros**: *Nubank, Inter, Itaú, Bradesco, Santander, C6 Bank, Banco do Brasil, Caixa, Mercado Pago, BTG Pactual, XP e PicPay* (além de *Padrão* e *Outro Cartão*).

---

## Captura Automática de Notificações Bancárias e SMS

O Julius lê os avisos de compras, Pix e transferências recebidos no celular e cria rascunhos prontos para aprovação — **sem pedir senhas de banco**.

### Como funciona
1. Acesse **Mais → Notificações** e ative a permissão de leitura de notificações.
2. Escolha quais bancos e SMS deseja acompanhar e defina a conta padrão de cada um.
3. O Julius identifica automaticamente o **nome real do estabelecimento**, valor, tipo de transação, parcelas e o **final do cartão** (direcionando direto para o cartão certo, inclusive cartões de terceiro).
4. Revise tudo pelas 3 abas:
   - **Fila**: aprove, edite ou descarte individualmente — ou use **Confirmar todas** / **Ignorar todas**.
   - **Histórico**: consulte avisos já revisados e restaure algum descartado se precisar.
   - **Regras**: ao editar um rascunho, salve a categoria e a conta daquele estabelecimento para preenchimento automático nas próximas compras.
5. Inclui um **Simulador** para testar o reconhecimento de alertas quando quiser.

### Bancos e Fontes Suportadas
| Banco / Fonte | O que reconhece |
| :--- | :--- |
| **Nubank** | Compras no crédito, débito e Pix |
| **Banco Inter** | Cartão Inter, Pix e transferências |
| **Itaú / iti** | Itaú, Personnalité, cartões e iti |
| **Bradesco / Next** | Bradesco, cartões e Next |
| **Banco do Brasil** | App BB e Ourocard |
| **Caixa / Caixa Tem** | Caixa Econômica, Caixa Tem e cartões |
| **Santander / Way** | Santander Brasil e Way |
| **C6 Bank** | Cartão C6 e Pix |
| **Mercado Pago** | Pagamentos, Pix e cartão |
| **PicPay** | Carteira digital e Pix |
| **BTG Pactual / XP** | Conta digital e cartões |
| **SMS / Mensagens** | Alertas bancários recebidos por SMS |

---

## Backup, Exportação e Importação

- **Planilha para Excel**: exporte suas transações prontas para abrir no Excel ou Google Sheets.
- **Backup Completo e Restauração**: salve uma cópia de todas as suas contas, categorias, orçamentos, lançamentos, cofrinhos, séries fixas e etiquetas para restaurar quando precisar.
- **Importação de Extratos e Faturas**: importe arquivos do Nubank, Inter e outros bancos com **pré-visualização**, **barra de progresso**, **detecção de itens repetidos** e categorização automática pelas regras aprendidas.
- **Limpar Duplicados**: identifique e remova cópias repetidas com prévia clara (mantendo sempre o lançamento mais completo).
- **Relatórios em PDF**: gere PDFs de *Despesas*, *Receitas*, *Extrato* ou *Fatura de Cobrança* para salvar ou compartilhar.

---

## Segurança, Privacidade e Uso Sem Internet

- **Bloqueio por Biometria ou PIN**: proteja o acesso ao app com digital, reconhecimento facial ou senha do aparelho.
- **Modo Privacidade**: oculte os valores da tela com um único toque.
- **Uso Offline**: você pode usar o Julius totalmente sem criar conta e conectar sua conta Google depois, se quiser sincronizar na nuvem.

---

## Lembretes e Atalhos Rápidos

- **Lembretes Diários de Vencimentos**: receba avisos quando houver contas vencendo hoje ou amanhã (ativável nos Ajustes).
- **Atalhos no Ícone do App**: segure o ícone do Julius na tela inicial do celular para abrir rapidamente:
  - **Nova Despesa**
  - **Nova Receita**
  - **Notificações**

---

## Sincronização entre Celulares

1. Entre com sua **conta Google**.
2. Em **Mais → Sincronizar**, gere ou copie o **código de convite de 6 caracteres**.
3. No segundo celular, entre com a conta Google, vá em **Mais → Sincronizar** e digite o código para manter contas, lançamentos, orçamentos e cofrinhos atualizados em tempo real entre os aparelhos.
