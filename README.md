# DINEX 2.1 — Gestão Financeira Pessoal

Aplicativo Android nativo em Kotlin, Jetpack Compose e Material 3, com cadastro financeiro manual e armazenamento local.

## Identidade e interface
- Tela inicial redesenhada com resumo do saldo, entradas e saídas do mês.
- Atalhos separados para nova receita, nova despesa e contas.
- Histórico recente com valores ocultáveis.
- Identidade visual DINEX em preto, grafite e vermelho, com ícone próprio.
- Navegação para Início, Análises, Adicionar, Contas e Perfil.

## Funcionalidades existentes
- Cadastro de contas e saldo inicial.
- Cadastro, edição e exclusão de movimentações.
- Receitas e despesas com categoria automática e data atual.
- Descrição opcional.
- Resumo mensal, análises, orçamentos e metas.
- Persistência local com Room/SQLite.
- Exportação de backup em JSON (a restauração ainda não está implementada).

## Tecnologias
- Kotlin / JVM 17
- Android Gradle Plugin 8.7.3 / Gradle 8.9
- Jetpack Compose + Material 3
- Room, ViewModel, StateFlow e Coroutines

## Compilação
O workflow `.github/workflows/android.yml` executa os testes unitários e compila o APK Debug usando Java 17 e Gradle 8.9. O artefato esperado é `DINEX-2.1.0-manual`.

## Importante
Não há integração bancária nem conexão com Pluggy. Os dados são armazenados no aparelho. A compilação precisa passar no GitHub Actions e as funções precisam ser testadas no dispositivo antes de considerar esta versão pronta para uso.
