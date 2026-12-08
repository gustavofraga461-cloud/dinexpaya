# DINEX — Gestão Financeira Pessoal

Aplicativo Android nativo em Kotlin, Jetpack Compose e Material 3. O projeto foi reformulado a partir da base `dinexpaya-main`.

## Stack
- Kotlin 2.0.21 / JVM 17
- Android Gradle Plugin 8.7.3 / Gradle 8.9
- Jetpack Compose + Material 3
- Room (persistência local SQLite)
- ViewModel + StateFlow + Coroutines
- DataStore incluído como dependência para preferências futuras

## Estrutura
- `data/`: entidades Room, DAO, banco de dados e ViewModel
- `domain/`: regras de formatação e conversão monetária
- `ui/`: reservado para componentes de interface compartilhados

## Executar
Abra a pasta no Android Studio com SDK Android 35 instalado e JDK 17. Para compilar:

```bash
gradle testDebugUnitTest
 gradle assembleDebug
```

O APK Debug será gerado em `app/build/outputs/apk/debug/app-debug.apk`.

## GitHub Actions
O workflow `.github/workflows/android.yml` executa testes unitários, compila o APK Debug e publica `DINEX-2.0.0-debug` como Artifact.

## Modelo manual
O DINEX não possui integração bancária. Contas e movimentações são cadastradas manualmente e armazenadas localmente no SQLite por meio do Room. Ao adicionar uma movimentação, informe tipo, valor e conta; descrição é opcional, categoria é atribuída automaticamente e a data é registrada pelo aparelho.

## Estado da implementação
A base inclui persistência local com Room, cadastro de contas, receitas e despesas, categorias, orçamentos, metas, resumo e exportação JSON. O cadastro rápido foi simplificado: tipo, valor e conta; descrição opcional, categoria automática e data atual. Ainda precisam de implementação e validação: restauração de backup, filtros temporais completos, migrações de banco e testes instrumentados. A compilação deve ser validada pelo workflow do GitHub Actions antes de instalar o APK.
