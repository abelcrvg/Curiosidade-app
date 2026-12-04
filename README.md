# CurioMundo

Aplicativo Android de curiosidades gerais com leitura diária, quizzes, progresso pessoal e assinatura premium processada pela Google Play.

**Marca:** CurioMundo
**Slogan:** Um mundo inteiro para descobrir.
**Plataforma:** Android nativo com Kotlin e Jetpack Compose
**Idioma:** Português brasileiro

## O que o app oferece

- Catálogo com 16 curiosidades em temas como Espaço, Natureza, História, Tecnologia, Mente, Corpo humano, Oceanos, Mundo, Ciência e Cultura.
- Curadoria inicial de interesses e feed personalizado.
- Curiosidade do dia com rotação diária.
- Leitor com introdução, seções detalhadas, pontos-chave, fontes para aprofundamento e compartilhamento.
- Quiz de três perguntas por artigo com feedback imediato, explicação e pontos.
- Meta diária de 30 pontos, sequência de dias ativos e histórico dos últimos sete dias.
- Conquistas por leitura, quizzes, variedade de temas e dias consecutivos.
- Busca, filtros por categoria e artigos salvos.
- Tela de perfil com interesses editáveis e status da assinatura.

## Modelo de assinatura

O app usa **Google Play Billing** com uma assinatura e dois períodos:

| Plano | Product ID | Preço de referência | Período |
| --- | --- | --- | --- |
| Mensal | `curiomundo_premium_monthly` | R$ 19,90 | mensal |
| Anual | `curiomundo_premium_annual` | R$ 149,90 | anual |

- Teste grátis de 7 dias configurado como oferta na Play Console.
- Os preços exibidos no app vêm da Google Play quando a loja responde; os valores de referência são usados apenas em builds de depuração.
- A assinatura é reconhecida na inicialização do app, restaurada manualmente e confirmada após a compra.
- Usuários gratuitos leem os artigos abertos e o artigo gratuito do dia. Artigos premium abrem a tela de assinatura.
- Uma assinatura ativa libera todo o catálogo.

### Conteúdo gratuito e premium

- **Gratuitos:** 1, 2, 5, 8, 9, 11, 15 e 16.
- **Premium:** 3, 4, 6, 7, 10, 12, 13 e 14.
- O artigo do dia é sempre acessível para usuários gratuitos.

### Antes de publicar comercialmente

1. Criar os dois produtos de assinatura na Play Console com os IDs acima.
2. Configurar a oferta de teste grátis de 7 dias para novos assinantes elegíveis.
3. Revisar os preços e a comunicação de cobrança exibida na loja e no app.
4. Validar `purchaseToken` no backend com a Google Play Developer API antes de liberar acesso em produção. O app atual confia no estado retornado pelo cliente, o que é suficiente para testes, mas não para proteção comercial completa.
5. Publicar a política de privacidade e os termos de uso em URLs públicas e atualizar os links da tela premium.

## Privacidade e dados

Nesta versão, nome, interesses, artigos lidos, artigos salvos, quizzes, pontos e sequência ficam somente no aparelho, em `SharedPreferences`. Não há conta online, sincronização em nuvem, anúncios ou rastreamento.

Textos legais de referência:

- [`docs/privacy.md`](docs/privacy.md)
- [`docs/terms.md`](docs/terms.md)

Os documentos são modelos e devem ser revisados por responsável jurídico antes da publicação.

## Estrutura do projeto

```
app/src/main/java/br/com/abelcrvg/curiosidade/
├── MainActivity.kt          # estado, navegação, telas, conteúdo e persistência local
└── billing/
    └── BillingManager.kt    # integração com Google Play Billing
```

O catálogo editorial está embutido em `MainActivity.kt` nesta fase. A próxima evolução recomendada é separar conteúdo, dados e interface em módulos ou pacotes dedicados e mover o catálogo para um backend ou banco local versionado.

## Compilação

Requisitos: JDK 17 ou superior e Android SDK com a plataforma usada pelo projeto.

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.12.101-hotspot"
$env:ANDROID_HOME = "C:\Users\<usuario>\AppData\Local\Android\Sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME

gradle :app:assembleDebug
```

O APK de depuração é gerado em `app/build/outputs/apk/debug/`.

Cada push para `main` também executa o workflow **Android APK** e publica o artefato `CurioMundo-debug-apk`.

### Modo de teste do Premium

Em builds de depuração (`BuildConfig.DEBUG`), a tela premium exibe o botão **Ativar Premium (modo teste)**. Ele libera o catálogo localmente sem cobrança e existe apenas para avaliação. Esse botão não aparece em builds de lançamento.

## Conteúdo editorial

Os artigos são textos educativos de referência. As fontes indicadas são sugestões editoriais e devem ser verificadas, atualizadas e vinculadas a referências específicas antes da publicação comercial. O conteúdo dos quizzes é derivado dos pontos-chave de cada artigo e deve passar por revisão editorial.

## Próximos passos sugeridos

- Backend para validação de compras, sincronização de progresso e gestão de conta.
- Notificações diárias opcionais.
- Coleções temáticas e novos artigos com calendário editorial.
- Ilustrações originais para substituir os emojis provisórios.
- Testes instrumentados dos fluxos de compra, restauração e bloqueio de conteúdo.
