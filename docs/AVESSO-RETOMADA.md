# Avesso — Retomada da base 0.2.1 Audio.2

Data: 13/12/2026. Este é um handoff de auditoria, não uma nova release. A especificação AVESSO.md e o AGENTS.md do fonte continuam válidos.

## Base oficial recuperada
- Fonte original: `Avesso-0.2.1-Audio.2-fonte.zip` — SHA-256 `b73ad51b8300ce7876fabbd70d4940270100302a732c9cd8e5d9a108f613bc17`.
- APK existente: `Avesso-Teste-0.2.1-audio.2.apk` — SHA-256 `aafdc58eb2f1fb573aef32398790a2e3fc13b5b8c6e2c9888ea4612207b1501e`.
- Ambos passaram na verificação de integridade ZIP. Isso não valida assinatura, correspondência fonte/APK ou funcionamento. O commit 569a984 não foi recuperado. Não atribuir esse hash à base atual.
- 102 entradas no ZIP, 44 arquivos Kotlin em app/src/main e 58 declarações @Test em app/src/test. Os testes não foram executados nesta auditoria.
- Android Kotlin/Compose/OpenGL ES; Gradle 9.6.0, AGP 9.4.1, Kotlin 2.5.0-Beta1, JDK 21, compile/target SDK 37, Build Tools 37.0.0, min SDK 26. Versões registradas no fonte, disponibilidade não reconfirmada.
- `br.com.rookworks.avesso` é o ID base; debug usa `.lab`, versionCode 5 e suffix `-audio.2`. Não alterar ID ou assinatura sem avaliar compatibilidade.

## Inventário para evitar reimplementação
Caminhos abaixo relativos a `app/src/main/java/com/zaitxcode/opencut/`.

| Área | Evidência de código | Estado |
|---|---|---|
| Home, projetos, autosave | ui/home/, core/store/ProjectStore.kt, ui/editor/EditorViewModel.kt | presente, validar dispositivo |
| Timeline, corte, divisão, duplicação, histórico, marcadores | core/editor/EditorStore.kt, ui/editor/TimelineView.kt | presente |
| Transformações e presets por propriedade | core/model/Keyframe.kt, ui/editor/panel/MotionPanel.kt | presente; curva livre pendente |
| Composição e MP4 | core/render/FrameComposer.kt, PreviewRenderer.kt, core/export/ExportEngine.kt | presente; testar paridade |
| Áudio PCM e AAC | core/export/AudioMixer.kt, GainAutomation.kt, PcmGain.kt, ui/editor/PreviewAudioPlayback.kt, AndroidPreviewAudio.kt | presente parcialmente; testar ligação à UI e projetos reais |
| Texto, efeitos, filtros, ajustes, transições | ui/editor/panel/Panels.kt e core/render/ | recursos básicos; escopo avançado pendente |
| Chroma | FrameComposer.kt fixa uChromaIntensity em 0 | não integrado; v3 isolada preservada na biblioteca, bytes inacessíveis nesta sessão |
| Máscaras, vetores, parenting, pré-composições, speed ramp, batidas, legendas | especificação e módulos isolados quando existentes | não considerar entregues; conferir antes de portar |
| Importar/exportar projeto, extração de áudio | não confirmados nesta auditoria | verificar antes de implementar |

## Primeiro marco: restaurar e validar, sem funcionalidades novas
1. Importar o ZIP intacto em um único repositório privado; revisar .gitignore, não incluir chaves ou caches. Criar commit inicial e registrar SHA real. O checkout desta auditoria é temporário; não é repositório remoto.
2. Reutilizar `.github/workflows/build.yml` e Gradle wrapper existentes. Confirmar SDK e versões disponíveis (`sdkmanager --list`) antes de alterar dependências. O CI existente pede `platforms;android-37.0` e `build-tools;37.0.0`.
3. Executar `./gradlew :app:testDebugUnitTest :app:assembleDebug --no-daemon` em runner com JDK 21/SDK instalado. Arquivar relatórios e APK. Não adicionar ktlint: não há configuração identificada no projeto.
4. Validar no Android: criar projeto, importar vídeo com áudio, cortar, adicionar uma faixa, testar volume e keyframes, salvar/reabrir, exportar MP4 e conferir áudio/imagem. Verificar assinatura antes de atualizar o APK anterior; não desinstalar se houver projetos a preservar. A prévia PCM tem limite explícito de 60 segundos; mixer seleciona faixas AUDIO, então verificar áudio do vídeo importado. Registrar falhas antes de corrigir.
5. Entregar fonte, APK e resultados efetivos. A seguir, integrar Chroma v3 em uma tarefa separada, reaproveitando o compositor comum e sem restaurar em massa patches antigos.

## Ferramentas
Coding Agent: plano de testes; Coder: revisão de escopo e código, sem builder novo. CodeAgent Mobile: nenhuma sessão encontrada. AppDeploy: nenhum app encontrado; plataforma web. Floot: nenhum projeto encontrado; stack web TypeScript/React. Firecrawl: documentação oficial de build e SDK. Nenhuma publicação, cobrança ou alteração de fonte executada.

## Referências oficiais
- https://developer.android.com/build/building-cmdline
- https://developer.android.com/tools/sdkmanager
- https://developer.android.com/studio/test/advanced-test-setup
