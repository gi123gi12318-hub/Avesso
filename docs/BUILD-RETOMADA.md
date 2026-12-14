# Retomada: Git e compilação

Base: Audio.2 recuperada do ZIP da biblioteca; tag `recovery-audio.2` registra um novo commit com todos os arquivos originais, não o commit perdido 569a984.

- Java 21 disponível. Android SDK, Gradle 9.6.0 e cache das dependências ausentes no ambiente atual.
- `./gradlew :app:testDebugUnitTest :app:assembleDebug --no-daemon` foi tentado; exit 1 antes de compilar, ao resolver services.gradle.org (`UnknownHostException`). O acesso a dl.google.com também falhou. Nenhum teste Android foi executado, nenhum APK novo foi gerado.
- Preservadas as versões do catálogo e o SDK 37.0 registrados na Fase 00. O workflow agora aceita execução manual e a branch de retomada, arquiva relatórios de testes e falha caso o APK esperado não seja encontrado. A execução no runner remoto ainda precisa ser verificada.
- APK antigo e fonte ZIP passaram em `unzip -t`. Isso verifica integridade dos arquivos, não execução, assinatura ou correspondência fonte/APK.
- Não há repositório acessível na conexão GitHub atual; a ferramenta não oferece criação de repositório. O bundle Git preserva o histórico offline. Nenhum serviço pago foi acionado.

## Reproduzir no runner

Em ambiente JDK 21 e Android SDK configurado, com rede autorizada:

```sh
sdkmanager --list
sdkmanager "platform-tools" "platforms;android-37.0" "build-tools;37.0.0"
./gradlew :app:testDebugUnitTest :app:assembleDebug --no-daemon
```

Se o SDK ou as dependências não forem encontrados, investigar a disponibilidade exata antes de alterar versões. O APK debug depende de assinatura; conferir compatibilidade com instalações antigas antes de atualizar. Não incluir chaves no Git. Não exigir teste manual do proprietário até a entrega final; testes automatizados e, quando disponível, emulador devem preceder a entrega.

## Restaurar Git

```sh
git clone --branch retomada/build Avesso-Audio2-retomada.bundle avesso
cd avesso
git remote remove origin
# Depois de criar um repositório PRIVADO vazio no GitHub:
git remote add origin https://github.com/SEU_USUARIO/Avesso.git
git push -u origin main
git push -u origin retomada/build
git push origin recovery-audio.2
```

Não substituir a base por um construtor web. Nenhuma funcionalidade do app foi alterada neste marco.
