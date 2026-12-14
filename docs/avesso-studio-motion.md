# Avesso · Studio e animação

O APK 0.2.1 usa `br.com.rookworks.avesso` e versionCode 3. A prévia em tela cheia ocupa a área útil do Studio vertical e reutiliza o mesmo renderizador. Ao voltar, a timeline recupera zoom, ímã e rolagem.

A timeline carrega miniaturas locais e, quando o codec está disponível, formas de onda de áudio. O cache é limitado aos arquivos acessados e a leitura ocorre fora da interface. O botão de marcador adiciona ou remove um ponto na posição atual. Os marcadores ficam no projeto, entram no histórico e funcionam como pontos de encaixe quando o ímã está ativo.

O painel de animação salva posição, escala, rotação e opacidade como uma pose por keyframe. Os presets Bézier Linear, Acelerar, Desacelerar, Suave e Impacto definem a curva até o próximo keyframe. Prévia e exportação compartilham o avaliador. Os projetos anteriores usam interpolação linear por padrão. A referência de interpolação por intervalo foi consultada no [Kadro](https://github.com/kadro-studio/kadro/blob/4074a1e84d81f3b0c1b0b8d97376ad12bdcac31a/src/renderer/core/keyframes.ts) e a interface usa os tokens e a grade da biblioteca aprovada do Avesso.

A validação visual no celular e a geração de MP4 com comparação de quadros permanecem pendentes. O editor livre de nós e alças, curvas independentes por propriedade e parenting ficam para os próximos incrementos.
