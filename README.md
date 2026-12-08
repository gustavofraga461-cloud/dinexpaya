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
- `integration/`: contratos independentes para um futuro provedor Open Finance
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

## Open Finance
O app não realiza conexões bancárias nesta versão. `OpenFinanceProvider` define o contrato para integrar futuramente um provedor autorizado. Nenhuma senha bancária é solicitada ou armazenada.

## Estado da implementação
A base inclui persistência local, cadastro e edição de lançamentos, contas e cartões, categorias, orçamentos, metas e resumos. Recursos avançados como parcelamento/faturas com ciclo completo, restauração de backup, sincronização recorrente automática, filtros temporais completos, migrações de banco e testes instrumentados ainda precisam de implementação e validação antes de distribuição comercial.
