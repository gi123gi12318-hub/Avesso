# Avesso · Fase 00

**Ponto de retomada em 13/12/2026.** A compilação e a instalação do APK de referência foram verificadas. A validação da interface e da exportação aguarda o teste no celular do proprietário. Retome a partir do relato desse teste, ainda na Fase 00.

## Build verificado

- Branch `avesso/fase-00`. Base OpenCut `89af7e7edeeebe432769064957f3d1a9deadcbb4`. Commit da compilação `172c2e275161236765050b0e42d5b4acb1b910cf`.
- O workflow instala `platform-tools` e usa `platforms;android-37.0`. As duas tarefas locais, `:app:testDebugUnitTest` e `:app:assembleDebug`, retornaram código 0. Foram 22 testes unitários, com zero falhas ou testes ignorados.
- O APK OpenCut 1.0.3 (`com.zaitxcode.opencut`, versionCode 4, minSdk 26) teve a assinatura v2 de depuração verificada e foi instalado no emulador Android 14. A abertura excedeu o tempo limite com um alerta de sistema sem resposta no emulador. A assinatura persistente do Avesso fica para o primeiro APK próprio.
- SHA-256 do APK `2dc6837f4033a94e776e3449a23ecad564ad88195b7d930b17897f3b48f4e0f2`.

[Baixar APK]([link interno omitido]) · [Fonte do build]([link interno omitido]) · [Evidências]([link interno omitido])

## Reutilizar o ambiente Cloud

O checkout está em `/workspace/avesso-opencut`. As ferramentas, o cache e os logs ficam em `/workspace/.avesso-build`. Os artefatos locais ficam em `/workspace/avesso-fase-00`. O mesmo ambiente contém Temurin 21.0.13.1, Gradle 9.6.0 via wrapper, SDK 37.0, Build Tools 37.0.0 e Platform Tools 37.0.3.

Se for necessário repetir o build nesse ambiente, reutilize os diretórios já configurados:

```sh
cd /workspace/avesso-opencut
export JAVA_HOME=/workspace/.avesso-build/jdk21
export ANDROID_HOME=/workspace/.avesso-build/android-sdk
export ANDROID_USER_HOME=/workspace/.avesso-build/android-user
export GRADLE_USER_HOME=/workspace/.avesso-build/gradle-home
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"
./gradlew :app:testDebugUnitTest :app:assembleDebug --offline --no-daemon
```

O build anterior usou o proxy autorizado do Cloud para preencher o cache. Se faltar uma dependência, use a rota autorizada para buscá-la. O keystore de depuração permanece no diretório local `ANDROID_USER_HOME`.

## Próxima tarefa

Interpretar o resultado do teste no celular. Para a triagem inicial, prefira `gpt-6.2-sol` com raciocínio baixo. Use raciocínio médio se o relato exigir reproduzir ou diagnosticar uma falha.
