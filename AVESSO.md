# Avesso — Especificação mestra e handoff para Codex

**Crie do avesso.**  
Consolidação de 13/12/2026 · Estado: design principal aprovado; fundação técnica em validação; nenhum APK próprio compilado até este checkpoint.

Este documento substitui os estados antigos dos READMEs de planejamento quando houver conflito. Preserva a identidade e os comportamentos aprovados; distingue propostas técnicas e pendências de implementação. Não reabrir decisões de produto já tomadas.

## 1. Produto e princípios

Avesso é um editor gratuito de vídeo e motion design para Android, destinado a edições rápidas, edits e projetos mais complexos. O nome remete aos RPGs do criador e à inversão de perspectivas. Um único Studio híbrido deve acomodar edição tradicional e animação, com controle criativo e ferramentas acessíveis. Interface em português brasileiro. Processamento e armazenamento locais como regra; sem conta obrigatória, servidor de renderização, API paga, assinatura necessária, marca-d'água ou cobrança pelas ferramentas do escopo. O aplicativo é exclusivamente vertical; a composição e o arquivo exportado podem ter proporção horizontal, vertical, quadrada ou personalizada. Não criar Studio horizontal.

### Lema do preguiçoso — regra de engenharia

- Resolver da forma mais simples que funcione de verdade (KISS, DRY, YAGNI). Ler a implementação existente antes de programar. Reutilizar código, testes, componentes e algoritmos licenciados que cumpram o requisito; se metade já funciona, preservar essa metade. Não sacrificar qualidade, estabilidade ou segurança por atalhos.
- Um único modelo de projeto, timeline, avaliador de propriedades, compositor e histórico de edição. Não juntar quatro aplicativos inteiros, nem manter caminhos duplicados que produzam resultados diferentes. Preferir mudanças pequenas, revisáveis e reversíveis.
- Usar Superpowers: investigação da causa raiz, testes de caracterização, TDD para novos comportamentos, plano curto, implementação incremental, revisão e verificação antes de declarar conclusão. Usar execução nativa quando suficiente; agentes adicionais só quando trabalho independente justificar custo. Não gastar tokens com perguntas de aprovação de detalhes já definidos ou micro-otimizações.
- Preservar o Figma aprovado. As nove telas secundárias restantes podem ser desenhadas durante a programação, aproveitando a biblioteca. Não bloquear a implementação por falta delas.
- Entrega principal de cada marco funcional: **APK Android instalável**, acompanhado de fonte, commit, resultado dos testes, limitações e link direto ou artefato do CI. O proprietário testa pelo celular; o computador dele não precisa ficar ligado. ZIP de fonte, imagem ou protótipo de navegador não substitui APK. Não afirmar que um build, teste de dispositivo ou exportação passou sem evidência. Não usar serviços pagos sem autorização explícita.

## 2. Fontes de verdade e materiais

| Material | Local |
|---|---|
| Pasta Avesso no Drive | [link interno omitido] |
| Design de Interface — SVGs e especificações | [link interno omitido] |
| Design System — README, tokens e referência Figma | [link interno omitido] |
| Figma — biblioteca editável, página 01 — Sistema | [link interno omitido] |
| Logotipo | [link interno omitido] |
| Elementos Gráficos | [link interno omitido] |
| LibreCuts | https://github.com/tharunbirla/LibreCuts e `LibreCuts-main.zip` |
| OpenCut Android | https://github.com/zaitxcode/opencut |
| ClearCut | https://github.com/SysAdminDoc/ClearCut |
| Kadro original | https://github.com/kadro-studio/kadro |
| Kadro Motion local | `Kadro_Motion_fase04_composicao.diff`, `Kadro_Motion_fase04_motion.diff`, relatórios correspondentes, `Kadro_Motion_AGENTS_roadmap_ffx.md` |
| Validação anterior | `Avesso-Fase-00.zip` (README, `validar.py`, `execucao-local.txt`) |

O Codex Cloud pode não herdar acesso ao Drive, Figma ou arquivos da conversa. Usar links e conectores quando disponíveis; anexar/copiar os materiais ao workspace quando necessário. Nunca supor que um arquivo está montado apenas porque seu nome aparece aqui. Este documento é autossuficiente para iniciar a validação do motor, mesmo sem os recursos gráficos. Os SVGs são referências estáticas, não evidência de implementação. As pastas de backup/staging do Drive não são referências vigentes.

## 3. Identidade e Design System

Direção aprovada: brutalismo digital técnico (Orange Voltage), Studio escuro, geometria moderada, ícones sólidos compactos, superfícies sólidas, animações discretas. Grid técnico, retículas, curvas de movimento, marcações e keyframes como grafismos; decoração principalmente em comunicação da marca, sem poluir o editor. Linguagem jovem, brasileira, irreverente e clara. Lettering minúsculo compacto; Archivo para marca/títulos e IBM Plex Sans para a interface. SVGs da marca ainda usam lettering aproximado em Arial: finalizar com Archivo quando os assets estiverem disponíveis, sem redesenhar o símbolo.

| Token | HEX | Uso |
|---|---|---|
| Voltage / accent | #FF642E | Ações, destaques, seleção |
| Carbon / bg | #141211 | Fundo |
| Graphite / surface | #272320 | Painéis e superfícies |
| Ivory / text | #F5F0EB | Texto principal |
| Ash / secondary | #B8AEA7 | Texto secundário |
| border | #393431 | Divisores e bordas |
| muted | #746A63 | Elementos atenuados |
| preview | #080808 | Área de preview |
| audio | #65AE91 | Faixa de áudio |
| vector | #585074 | Faixa de vetor |
| caption | #78523C | Faixa de texto |
| danger | #E54C4C | Erro/ação destrutiva |

As cores auxiliares de faixa são tokens da biblioteca atual; não redefinir a paleta institucional. Espaçamentos 4, 8, 12, 16, 24, 44; raios 4, 8, 12. Títulos Archivo Bold 20; painel Archivo Bold 16; corpo IBM Plex Sans Regular 14; rótulo IBM Plex Sans Medium 12; legenda IBM Plex Sans Regular 10. Usar unidades adequadas ao Android (dp/sp), alvos táteis apropriados e respeitar escalonamento de fonte. Componentes reutilizáveis na biblioteca local do Figma:

| Componente | Node ID |
|---|---|
| Cabeçalho de painel (título, reset, confirmar) | 2:42 |
| Slider com rótulo e valor | 2:45 |
| Linha de propriedade numérica/keyframe | 2:51 |
| Abrir seletor universal de cores | 2:56 |
| Card de preset e variantes | 2:60, 2:63, 2:66 |
| Botões primário/secundário/desativado | 2:67, 2:69, 2:71, 2:73 |
| Item de camada | 2:74 |
| Abas | 2:79 |
| Seletor SV/SB | 2:84 |
| Editor de curvas | 2:108 |

O símbolo aprovado são dois fones Bluetooth opostos, invertidos entre si, com inclinação espelhada. Versão principal: fundo Carbon, fones Voltage/Ivory; monocromática: fundo Voltage, fones Carbon; fundo claro: Ivory, fones Voltage/Carbon. Slogan **Crie do avesso.** SVG geométrico aprovado (viewBox 0 0 160 160, apenas símbolo):

```svg
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 160 160">
  <g transform="translate(160 0) scale(-1 1) rotate(-30 80 80)">
    <path d="M37 40Q37 23 54 23H63Q79 23 79 40V49Q79 63 65 68V120Q65 129 56 129H46Q37 129 37 120Z" fill="#FF642E"/>
    <path d="M37 40Q37 23 54 23H63Q79 23 79 40V49Q79 63 65 68V120Q65 129 56 129H46Q37 129 37 120Z" fill="#F5F0EB" transform="rotate(180 80 80)"/>
  </g>
</svg>
```

Biblioteca Figma aprovada pelo usuário como base. Revisão visual automatizada da biblioteca não concluída; o seletor desenhado precisa preservar plano SV/SB quadrado e acesso ao conta-gotas. O editor de curvas no Figma é representação visual, não implementação de arraste. Centralizar reprodução independentemente das laterais (há mockup anterior do Studio que ainda precisa desse ajuste; não replicar seu desalinhamento). Não há Code Connect/publicação de biblioteca comprovados.

## 4. Escopo funcional aprovado (23 itens)

| Área | Recursos |
|---|---|
| Vídeo (6) | Cortar, dividir e reorganizar clipes; timeline multicamadas; velocidade; transições; máscaras e recortes; chroma key. |
| Motion (7) | Keyframes; curvas Bézier; posição, escala, rotação e opacidade; formas vetoriais; animação de texto; parenting; pré-composições. |
| Áudio e efeitos (5) | Múltiplas faixas de áudio; extração de áudio; correção de cores; filtros e efeitos visuais; sincronização com batidas. |
| Projetos/exportação (4) | Autosave local; exportação sem marca-d'água; resolução e FPS personalizáveis; importar/exportar projetos. |
| Adicional (1) | Legendas automáticas locais, viabilidade/desempenho a validar. |

Mesclagem de camadas (blend modes avançados) e exportação com transparência não foram selecionadas. Alpha interno para composições/máscaras continua necessário. Não introduzir IA conversacional, cloud ou modelos sem necessidade. Não transformar todo o catálogo em um requisito de primeira versão; implementar de forma incremental, sem controles falsos.

## 5. Fluxos principais e regras globais

### 01 — Home
Logo no topo esquerdo, configurações à direita; banner laranja com grid técnico, “Crie do avesso.” e “Sua ideia. Seu ritmo.”. Botão Novo projeto claro, Importar em Graphite. Meus projetos com busca/filtro, alternância grid/lista, cards locais (duas colunas no grid), miniatura, nome, data, duração e metadados de resolução/FPS, menu de ações. Rodapé indica armazenamento local. Estados vazios sem projetos falsos.

### 02 — Novo projeto
Nome padrão Sem título; título Novo projeto, subtítulo “Toda ideia começa em algum lugar.”. Prévia com grid, moldura laranja, cruz central e dimensões reais. Proporções 9:16, 16:9, 1:1, 4:5, 21:9, Personalizar. Presets 720p, 1080p (padrão), 1440p e 4K, tomando o lado curto como referência e preservando proporção. FPS 24/25/30 (padrão)/50/60; dimensões personalizadas em pixels, inversão largura/altura, proporção reduzida calculada. Validar dimensões e suporte ao codec/dispositivo. Fundo inicial #141211, sem seletor na criação (alterável no Studio). Resumo de parâmetros e botão laranja Criar projeto.

### 03 — Studio
Topo: fechar, configurações, desfazer/refazer (ícones geometricamente espelhados), resolução e exportar (laranja). Preview central com composição na proporção real. Reprodução: tempo atual/total à esquerda; quadro anterior, play/pause e quadro seguinte centralizados no eixo da tela; fullscreen à direita. Sem slider de busca inferior. Cabeçalho Timeline: camadas, ímã, marcador, zoom menos/mais. Timeline híbrida livre: rolar horizontalmente as faixas sob playhead branco FIXO no centro; clipes com início e duração próprios, ordem de sobreposição, miniaturas de vídeo, formas, texto e áudio com waveform. Seleção laranja com puxadores. Encaixe magnético opcional; ativá-lo nunca muda posições existentes, atua em novas manipulações. Ferramentas inferiores horizontais, totalmente contextuais à camada selecionada; quando nada selecionado, inserir mídia/texto/forma/áudio e ferramentas gerais. Painéis inferiores expansíveis, com composição e parte da timeline visíveis, rolagem interna em telas pequenas. Uma única operação por gesto; histórico de 10 ações, nova edição após desfazer invalida refazer. Autosave local após alteração confirmada, inclusive reabrir projetos e vínculos de mídia de maneira segura. Definir formato de projeto versionado e migrações.

### 04 — Exportação
Prévia e resumo de duração, resolução, proporção e FPS. Presets 720p/1080p/1440p/4K preservam proporção; FPS 24/25/30/50/60. Slider de bitrate (estudo 2–80 Mbps, exemplo 12 Mbps) e tamanho estimado com base na duração/bitrate. Avançado recolhido: MP4/MOV/MKV, H.264/H.265, AAC 192 kbps são propostas sujeitas à compatibilidade. Começar pelo formato MP4 H.264/AAC funcional; não listar formatos não suportados como ativos. Processamento local. Sem linha publicitária de ausência de marca-d'água na UI; exportação continua sem marca-d'água. Botão Exportar.

### 05 — Renderização
Fones orbitam o centro e giram simultaneamente sobre os próprios eixos, loop suave; respeitar redução de movimento. Anel e barra de progresso reais, percentual, quadros processados/total, resolução/FPS, tempo restante estimado pela velocidade medida, cancelar. Alternar frases a cada quatro segundos, transição suave, sem ponto final:

- Exportando suas decisões questionáveis
- Dando sentido a tantos keyframes
- A arte de complicar 15 segundos
- Organizando sua bagunça criativa
- Fazendo os pixels trabalharem
- Seu processador também é artista
- Do primeiro corte ao último pixel
- Deixando tudo estranhamente certo

Conclusão: título central “Do avesso para o mundo.”, subtítulo “Seu vídeo está pronto”, Compartilhar vídeo (laranja) e Voltar ao Studio (Graphite). Mostrar sucesso somente após arquivo real gravado/verificado; cancelamento e erro devem limpar saídas parciais e liberar recursos.

### Regra universal de cores
Um único componente de seleção manual para todas as propriedades (texto, contorno, efeitos, formas, fundo etc.): plano SV/SB quadrado (saturação/valor), barra horizontal de matiz, opacidade, HEX editável, RGB informativo, recentes, predefinidas e conta-gotas de pixel da composição. Sem roda de cores ou paletas concorrentes. Confirmar guarda cor recente e retorna à propriedade de origem; cancelar não altera a propriedade. Chroma Key tem atalho direto de conta-gotas amostrando a mídia original antes do efeito e ignora opacidade da cor-alvo; branco/preto e demais presets ficam no seletor universal. Correção cromática e curvas RGB são ferramentas de processamento, não seletores. Reaproveitar `HSVColorPickerView.kt` do LibreCuts se a integração fizer sentido; não criar duas lógicas de cor.

## 6. Painéis contextuais aprovados

### 06–07 — Transformação e curvas

Aprovados: Transformação e Curvas de animação (revisão 03).

#### Padrão compartilhado
Painel inferior expansível; composição e timeline visíveis. Reprodução, retrocesso e avanço centralizados no eixo da tela, independentemente dos elementos laterais. Histórico de dez ações, com desfazer/refazer.

#### 06 — Transformação
Disponível para vídeo, imagem, texto e formas. Abas Transformar e Opacidade. Posição X/Y em pixels, escala em porcentagem com vínculo de proporções, rotação em graus e opacidade em porcentagem. Valores precisos, sliders, restauração e confirmação. Cada propriedade tem seu diamante de keyframe.

#### 07 — Curvas de animação
Editor de progresso normalizado entre dois keyframes, com seleção de propriedade e navegação entre keyframes. Presets Linear, Acelerar, Desacelerar, Suave e Impacto (overshoot). Toque no gráfico para inserir pontos intermediários; arraste para alterar tempo e valor; selecione e exclua pontos internos. Pontos intermediários não criam keyframes na timeline. Alças Bézier ocultáveis, ajustáveis manualmente. A prévia aprovada utiliza comprimento fixo e inclinação vinculada; ajuste de comprimento e desvinculação previstos para implementação real. Preservar os extremos e a ordem temporal.

Os SVGs são mockups estáticos editáveis, reconstruídos a partir das prévias aprovadas; interações são especificadas aqui, não implementadas nos SVGs.

### 08 — Texto

Painel inferior compacto, aproximadamente 40% da altura, com rolagem interna; composição visível e timeline compactada. Controles de reprodução centralizados no eixo da tela. Abas: Tipografia, Cor, Contorno e Efeitos.

Tipografia: edição multilinha, família, peso, tamanho, alinhamento, espaçamento entre letras, altura de linha, importação TTF/OTF. Transformação e animação nos painéis próprios.

#### 08.1 — Seletor universal
Cores predefinidas e recentes, plano SV/SB, barra de matiz, opacidade, HEX editável e RGB informativo. Conta-gotas captura pixel da composição. Confirmar guarda cor recente. Reutilizar em texto, formas, contorno e efeitos.

#### 08.2 — Efeitos
Projetada, Flutuante, Longa, Eco, Neon, Contorno. Sem Glitch e sem opção Nenhuma. Checkbox Ativar efeito; desligar preserva parâmetros, selecionar um efeito ativa-o. Ajustes contextuais de distância, desfoque, ângulo, opacidade e cor quando aplicáveis. Contorno limpo, geometria dos caracteres preservada, junções suaves e espessura uniforme: acabamento técnico na implementação.

SVGs são referências estáticas; interação e fontes dependem da implementação.

### 09 — Transições

Painel contextual aberto pelo botão entre clipes consecutivos. Studio vertical, reprodução centralizada, timeline compacta, catálogo com rolagem interna, busca e favoritos por ícones, categorias horizontais sublinhadas. Miniaturas com borda laranja e check na seleção. Sem botão de ativação, sem aplicação em massa, sem rótulo ou nome repetido da transição selecionada. Rodapé: duração e parâmetros específicos (direção quando aplicável). Nenhum: primeira opção de Básicas, corte direto, oculta parâmetros. Duração proposta 0,10–3 s, limitada pelo material disponível; não deslocar outros clipes automaticamente. Prévia dos efeitos no Studio. Catálogo gratuito, implementação a validar.

#### Catálogo (60 efeitos + Nenhum)
- Básicas: Nenhum, Dissolver, Fade preto, Fade branco, Misturar, Escurecer, Clarear, Cortina, Divisão, Revelar, Sobreposição.
- Movimento: Deslizar, Empurrar, Zoom in, Zoom out, Girar, Giro 3D, Chicote, Balanço, Queda, Salto.
- Máscaras: Circular, Diagonal, Diamante, Espiral, Coração, Estrela, Persiana, Ondas, Íris, Mosaico.
- Distorção: Glitch, Pixelizar, Liquefazer, Ondulação, Lente, Esticar, Torção, Fragmentar, Aberração cromática, Turbulência.
- Luz e foco: Flash, Desfoque, Desfoque radial, Desfoque direcional, Vazamento de luz, Exposição, Brilho, Reflexo, Neon, Estouro de luz.
- Estilizadas: Papel rasgado, Página virando, Filme queimado, Obturador, Pincelada, Tinta, Ruído analógico, Colagem, Quadrinhos, Fotografia.

### 10 — Máscaras e recortes

Máscaras não destrutivas por camada. Presets em três colunas largas: Nenhuma, Retângulo, Elipse, Linear, Espelhada, Diamante, Estrela, Coração e Livre. Rolagem interna.
Manipulação direta: arrastar interior reposiciona; puxadores laterais e de canto redimensionam largura e altura independentemente. A prévia redimensiona a partir do centro. Gestos de dois dedos e edição de vértices da máscara livre previstos para implementação.
Controles inferiores: suavização, arredondamento contextual para retângulo, inverter máscara. Ajuste preciso recolhido: largura, altura, X/Y e rotação. Keyframes independentes para propriedades animáveis, integrados ao editor de curvas. Nenhuma remove a máscara. Reset restaura ajustes; confirmar fecha o painel. Recorte dos limites da mídia é ferramenta separada e não destrutiva.
Studio vertical, reprodução centralizada, timeline com cursor fixo. SVG é referência estática, não implementação.

### 11 — Chroma Key

Painel contextual, não destrutivo, individual por camada. Ativar/desativar preserva parâmetros. Conta-gotas seleciona pixel da mídia original, antes do efeito; presets verde, azul, vermelho, branco e preto disponíveis dentro do seletor universal (sem paleta paralela). Cor selecionada exibida em HEX. Reset restaura valores iniciais.

- Tolerância 0–100%, exemplo 75%; determina intervalo cromático removido, não apenas opacidade global.
- Suavização 0–100%, exemplo 15%; transição da máscara alfa nas bordas.
- Remoção de reflexo 0–100%, exemplo 50%; reduz contaminação cromática sem apagar cores legítimas do objeto.
- Ajustes avançados recolhidos: contração/expansão de bordas −10 a +10 px, padrão 0.
- Visualização: Original, Composição, Transparência (xadrez), Máscara (alfa em escala de cinza).

#### Requisitos de qualidade
Preservar detalhes finos (cabelo, pelos, transparências), minimizar halos e instabilidade temporal. Preferir aceleração GPU quando disponível; validar desempenho e qualidade em Android com vídeos reais, iluminação irregular, sombras, movimento, compressão e fundos verdes/azuis. O algoritmo precisa ser validado durante implementação; a prévia SVG é estática e não demonstra qualidade real. Não prometer remoção perfeita em todo material. Controles de reprodução centralizados; painel adaptável com rolagem interna em telas menores.

### 12 — Correção de cores e filtros

Três abas: Ajustes, Curvas e Filtros. Edição não destrutiva por camada, coexistindo com filtros; comparação antes/depois e restauração individual. Painel compacto com rolagem interna e reprodução centralizada.

#### Ajustes
Exposição, contraste, realces, sombras, brancos, pretos, saturação, temperatura, matiz, nitidez, vinheta e granulação. Valores independentes.

#### Curvas
RGB, vermelho, verde e azul independentes; histograma real e pontos manipuláveis diretamente. A prévia aprovada não implementa o processamento final.

#### Filtros
Original + 60 filtros gratuitos, busca, favoritos, intensidade e Meus filtros.
- Cinema: Cinema, Teal & Orange, Blockbuster, Drama, Suspense, Indie, Épico, Distopia, Neo Noir, Golden Hour.
- Analógicos: Vintage, Analógico, Filme 35mm, Super 8, Polaroid, Retrô 70, Retrô 90, VHS, Desbotado, Nostalgia.
- Naturais: Natural, Vibrante, Quente, Frio, Floresta, Oceano, Deserto, Outono, Tropical, Primavera.
- Retratos: Suave, Pastel, Pele quente, Pele fria, Editorial, Matte, Rosado, Creme, Luz natural, Estúdio.
- Monocromáticos: P&B, Noir, Prata, Sépia, Carvão, Alto contraste, Grafite, Dramático, Azulado, Infravermelho.
- Criativos: Cyberpunk, Y2K, Dreamcore, Duotone, Noturno, Neon, Lavanda, Carmesim, Ácido, Solar.

#### Presets personalizados
Salvar como filtro personalizado exclusivamente nas abas Ajustes e Curvas. Solicitar nome e guardar tratamento cromático completo: ajustes, curvas, filtro e intensidade. Após salvar, disponível em Meus filtros, localmente entre projetos. Aba Filtros apenas seleciona, favorita, importa e gerencia presets; importar LUT .cube e exportar presets do Avesso para compartilhamento. Não duplicar o botão de criação nesta aba.

SVGs são referências estáticas; fórmulas de cor, persistência, histograma, LUTs e exportação dependem da implementação e validação técnica.

### 13 — Formas vetoriais

Formas paramétricas: retângulo, elipse, triângulo, polígono, estrela, linha, seta, coração e livre. Arredondamento, lados/pontas e raio interno contextuais. Cada forma é camada independente; transformação, keyframes, parenting e pré-composições nos painéis próprios.

Preenchimento e contorno independentes, ativação própria e espessura do contorno ajustável. Todo controle de escolha de cor abre 08-1-seletor-cores.svg (plano SV/SB, matiz, opacidade, HEX/RGB, predefinidas, recentes e conta-gotas). Sem paletas paralelas. Confirmação retorna à propriedade que abriu o seletor.

Forma Livre abre tela dedicada, sem timeline: selecionar, adicionar, excluir, curvar pontos; alças Bézier independentes na implementação; traçado aberto/fechado, zoom, encaixe magnético, desfazer/refazer (10 ações) e visualização do preenchimento. Confirmar retorna ao Studio com geometria editável. Começar vazio ou editar forma existente. Os SVGs são referências estáticas, sem manipulação real.

Detalhes de referência das prévias aprovadas: transformação com vínculo de proporções; formas com raio de retângulo 0–100% (exemplo 12%), polígono 3–20 lados (exemplo 6), estrela 3–20 pontas (exemplo 5), raio interno 5–95% (exemplo 45%), contorno 1–30 px (exemplo 3), zoom do editor livre 50–300%. São referências de controles e valores iniciais de UI; limites podem exigir ajuste técnico fundamentado. Curvas de animação: pontos internos quadrados e alças circulares; tempo ordenado, valor pode ultrapassar 0–100% em overshoot. Curvas RGB independentes com histograma real; Ajustes em faixa -100..100 onde bipolar, Detalhes 0..100; intensidade dos filtros 0–100%. Não misturar os domínios de curva de velocidade, curva de animação e curva tonal: reutilizar o componente gráfico, com regras matemáticas próprias.

## 7. Nove painéis restantes — desenvolver junto da implementação

O usuário autorizou adiá-los para a programação. As propostas a seguir são guias de escopo, não layouts validados. Reutilizar os componentes do Design System, mostrar funções somente quando reais e resolver detalhes específicos durante cada marco.

| Nº | Painel | Comportamento esperado / proposta inicial |
|---|---|---|
| 14 | Velocidade | Velocidade constante e speed ramp; presets, controle preciso, curva e mapeamento tempo de composição → tempo de mídia. Validar áudio, duração e limites de clipe. |
| 15 | Efeitos visuais | Catálogo, busca/favoritos, ativação e intensidade, parâmetros contextuais e animação quando suportada; não duplicar biblioteca de filtros. |
| 16 | Áudio | Multifaixas, extração, waveform, volume, fades e mixagem; sincronismo com vídeo. |
| 17 | Animação de texto | Presets e keyframes/curvas; reutilizar motor de transformações, não um segundo sistema de animação. |
| 18 | Legendas automáticas | Transcrição local, edição/correção do texto e estilo; importar/gerar segmentos com timestamps; avaliar Whisper offline, tamanho de modelo, RAM e desempenho. |
| 19 | Parenting | Vincular/desvincular em gerenciador de camadas, impedir ciclos, preservar pose no quadro atual quando aplicável; objeto nulo e transformações relativas conforme adaptação. |
| 20 | Pré-composições | Agrupar camadas em composição aninhada, editar em timeline própria, reutilizar o modelo/renderizador; prevenir referências cíclicas. |
| 21 | Sincronização de batidas | Detecção de batidas e marcadores na timeline, controle do usuário para encaixe/edição; testar com áudio real. |
| 22 | Importação de mídia | Seletor de arquivos Android e navegação por tipos; permissões persistentes ou cópia controlada, metadados, miniaturas e tratamento de arquivos indisponíveis. |

## 8. Arquitetura técnica e reaproveitamento

**Decisão de direção:** Android nativo, Kotlin e Jetpack Compose (UI nova); OpenCut Android é o candidato principal à fundação. ClearCut como alternativa se o gate do OpenCut falhar de forma estrutural; aproveitar funcionalidades selecionadas do ClearCut e LibreCuts, e portar matemática/testes do Kadro Motion. Não escolher um framework web/Expo, Electron ou React Native apenas para obter um executável. Android MediaCodec/MediaExtractor, OpenGL ES e FFmpeg apenas onde necessários, com licenças verificadas. A estrutura final de dependências depende da base comprovada; não adicionar Media3, FFmpeg, bibliotecas de transcrição ou outro motor automaticamente se a base já resolve a necessidade.

| Projeto | O que reaproveitar (validar interfaces e licença no checkout) |
|---|---|
| OpenCut | Modelo Track/Segment/Material, EditorStore, FrameComposer, PreviewRenderer, ExportEngine e AudioMixer. Um avaliador temporal, compositor compartilhado GL e codificação Android. |
| LibreCuts | Utilitários de mídia, importação, proxies, áudio, análise de batidas, histórico (somente se necessário), seletor HSV/SV. `customviews/HSVColorPickerView.kt`, `utils/AudioWaveformExtractor.kt`, `utils/AudioAnalyzer.kt`, `services/ProxyGenerationService.kt`. Reutilizar lógica independente e adaptar Android Views a Compose quando apropriado. |
| ClearCut | Speed ramp Bézier, ferramentas de edição, efeitos/filtros, áudio e legendas; identificar arquivos reais e testes antes de portar. FFmpegKitNext LGPL documentado no projeto, avaliar só se preciso. |
| Kadro Motion | `core/keyframes.ts`, `core/effectAnimation.ts`, `core/maskAnimation.ts`, `core/parenting.ts`, `core/motionBlur.ts` e testes de composição. Portar matemática para Kotlin (incluindo convenções de tempo/ângulo/matrizes), não a infraestrutura Electron/WebGL2 inteira. Motion blur avançado é referência técnica, não requisito extra aprovado. |

Fluxo conceitual:

```mermaid
flowchart TD
    UI[Avesso UI / Compose] --> Store[Modelo de projeto e histórico únicos]
    Store --> Eval[Avaliador temporal e propriedades]
    Eval --> Scene[Cena ordenada por camadas]
    Media[Importação, decode, proxies, áudio] --> Scene
    Scene --> Composer[Compositor GL compartilhado]
    Composer --> Preview[Prévia]
    Composer --> Export[Codificação / exportação]
    Media --> Mixer[Mixagem de áudio]
    Mixer --> Export
```

Preservar o modelo existente sempre que compatível; preferir estendê-lo em vez de escrever uma segunda timeline. Camadas independentes com ID estável, referência de mídia, início/duração na composição, intervalo fonte, ordenação, transformação, keyframes e propriedades não destrutivas. Separar identidades de material e de instância de segmento, principalmente quando o mesmo arquivo aparece simultaneamente com tempos diferentes. Definir regras de tempo precisas e testáveis (evitar deriva de FPS/timestamps). Prévia e exportação compartilham avaliação temporal, transformações, efeitos e composição; proxies não podem mudar o conteúdo temporal. Garantir mixagem de áudio e sinalização de erros, gerenciamento de memória e liberação de GL/decoders. Persistência local robusta, projeto versionado, sem sobrescrever projeto incompatível. Guardar dados existentes ao atualizar APKs.

### Licenças e versões conhecidas — verificar antes de distribuir

- OpenCut MIT: commit examinado `89af7e7edeeebe432769064957f3d1a9deadcbb4`; Java 21, SDK 37, Build Tools 37.0.0, AGP 9.4.1, Kotlin 2.5.0-Beta1 no catálogo consultado. Confirmar disponibilidade das versões antes de mexer nelas; build do commit não comprovado.
- LibreCuts MIT: arquivo `LibreCuts-main.zip`, SHA-256 confirmado `4456e1adb0a5281b3ea3ec53e3530a0022eed7b73fabdab93f13fca312bf16dc`; SDK 34, Java 17, Gradle wrapper 8.9, ExoPlayer 2.19.1 e FFmpeg Kit Full GPL 2.1.0. Evitar incorporar distribuição GPL sem decisão consciente e cumprimento de obrigações. Se precisar migrar reprodução, avaliar AndroidX Media3 sem refatoração gratuita.
- ClearCut MIT: referência de teste proposta `v3.82.0`; Java source/target 17 (verificar JDK de execução), SDK 37 observado no master. NOTICE do master relata FFmpegKitNext 8.1.0 LGPL-3.0-or-later e AAR com SHA-256/código correspondente; confirmar no checkout escolhido. Não copiar o app inteiro nem dependências desnecessárias.
- Kadro upstream MIT: referência local 0.4.1 `4074a1e84d81f3b0c1b0b8d97376ad12bdcac31a`. Os diffs e relatórios da fase 04 são materiais locais adicionais, não o ZIP mais recente integral. Verificar permissões/licenças dos patches e assets. O relatório da fase 04 registra 72 testes de motion + 12 de composição, Chromium/llvmpipe para efeitos/máscaras/parenting/shutter. Build e typecheck completos do Electron, undo integrado, desempenho real e exportação completa não aprovados. Não transplantar limitações sem examiná-las; parenting de referência só permite um nível, preserva pose atual ao vincular/desvincular, não transfere opacidade. Pré-composições aninhadas, máscara livre e captions completas não estão validadas pelos relatórios.
- Preservar licenças MIT, avisos de copyright, condições LGPL/GPL e licenças de fontes, codecs, shaders, assets e modelos. Registrar origem (repo/commit/arquivo, licença, alteração) por módulo importado. Decisão de licença final do Avesso ainda não registrada; manter o repositório privado por padrão se o usuário não decidir torná-lo público, respeitando obrigações de redistribuição. Não confundir gratuito com licença permissiva.

## 9. Fase 00 — primeiro objetivo do Codex

### Estado comprovado e bloqueios

- Ambiente do chat anterior: Java 21 disponível, sem SDK Android/adb/sdkmanager. Clones de OpenCut e ClearCut falharam por DNS e LibreCuts não baixou Gradle 8.9. Não houve APK próprio, integração funcional ou fork criado. Codex Cloud precisa de ambiente de rede autorizado para GitHub, Gradle, Google Maven/SDK etc. ou dependências provisionadas pelo setup do ambiente. Não burlar bloqueios de rede.
- GitHub: autenticação retornou a conta do usuário, mas a consulta de instalações do conector retornou lista vazia e nenhum repositório acessível. Criar/selecionar um fork ou repo autorizado em https://github.com/zaitxcode/opencut/fork e permitir acesso em https://github.com/apps/chatgpt-codex-connector/installations/select_target quando necessário. Se já existir, usar o repo autorizado e evitar duplicatas. Não modificar o upstream público.
- Cinco builds públicos do OpenCut haviam falhado. O último run consultado (https://github.com/zaitxcode/opencut/actions/runs/39714129988, job `119612089865`) falha na etapa Set up Android SDK, antes de compilar Kotlin. Log: `Warning: Failed to find package 'tools'`; `sdkmanager tools` retorna exit 1. O `action.yml` da action `android-actions/setup-android@v3` tem `packages` padrão `tools platform-tools`. Causa confirmada desse erro: pacote obsoleto `tools`.
- Correção mínima proposta e testada em configuração local, **não aplicada no GitHub**. Alterar somente o bloco da action primeiro:

```yaml
      - name: Set up Android SDK
        uses: android-actions/setup-android@v3
        with:
          packages: platform-tools
```

Manter a etapa que instala `platforms;android-37` e `build-tools;37.0.0` se esses pacotes estiverem disponíveis. O teste Python de configuração (`test_ci.py` em etapa anterior) falhou no YAML original por conter o pacote `tools` e passou após a alteração, inclusive repetição nesta consolidação: 1 teste executado, 0 falhas depois. Isso **não** prova sucesso de SDK, Gradle, dependências ou compilação Android. O workflow ainda precisa rodar realmente. Se necessário, revisar versão da action e fixar suas dependências por SHA verificável em etapa separada (usar GitHub Actions Pin Check para auditoria, não para compilar). Não mudar várias versões ao mesmo tempo por tentativa e erro.

### Procedimento de execução, em ordem

1. Inspecionar o workspace e o repositório autorizado. Registrar commit, licenças, Gradle wrapper, SDK/Build Tools, JDK, catálogos e workflow. Usar checkout isolado/branch no fork. Não criar app novo do zero nem reescrever a UI ainda. Preservar os fontes originais.
2. Reproduzir falha e aplicar só a correção mínima comprovada. Validar configuração e disponibilidade do SDK. Executar CI no GitHub Actions ou ambiente Android completo. Comandos do OpenCut atual: `./gradlew :app:testDebugUnitTest --no-daemon` e `./gradlew :app:assembleDebug --no-daemon`; ler códigos de saída e logs. Resolver o próximo bloqueio real antes de avançar. O pipeline original tem `actions/upload-artifact` para `app/build/outputs/apk/debug/app-debug.apk`. Acrescentar disparo manual `workflow_dispatch` e nome de artefato previsível quando necessário, sem duplicar pipeline. Em builds privados, observar cota do GitHub e não autorizar cobrança extra automaticamente.
3. Se OpenCut falhar por problema estrutural que não compensa corrigir, validar ClearCut no seu próprio checkout e aplicar o mesmo gate; manter LibreCuts como fonte de utilitários. Não integrar dois motores. Justificar decisão com código e logs, não popularidade.
4. APK debug inicial da base deve ser entregue como **base de referência (ainda não Avesso)** se mantiver marca e ID originais. Ao confirmar o motor, preparar o primeiro APK Avesso com identidade visual, package ID próprio e assinatura de desenvolvimento estável (proposta de ID `br.com.rookworks.avesso`, confirmar disponibilidade/adequação antes de fixar). `versionCode` monotônico e `versionName` semver. Chaves privadas fora do repositório, armazenadas com segurança em infraestrutura controlada pelo proprietário; nunca publicar keystore de produção nem usar segredo fixo em workflow. APKs de CI com chave debug efêmera não garantem atualização entre runners: resolver assinatura persistente antes de prometer upgrades. Verificar APK com `apksigner verify`, metadados/ID e versão; publicar artefato/Release autorizado com SHA-256 e link para download (se privado, acesso autenticado). Não publicar publicamente sem autorização. Não chamar AAB, ZIP ou HTML de APK.

### Gate de aceitação do motor (mesmo material em todos os candidatos)

- Compilação e testes unitários com exit 0. Instalar APK debug em Android físico compatível (minSdk 26 no OpenCut consultado). Se só houver emulador, registrar isso; teste físico fica pendente para o proprietário.
- Projeto de teste 1080×1920 / 30 fps / 10 s: dois vídeos simultâneos, duas instâncias do mesmo arquivo em tempos-fonte diferentes, texto e áudio. Exercitar sobreposição, ordem de camadas, corte, scrubbing para trás, duplicação, undo/redo e exportação. Comparar quadros preview/export em 0, 1, 3, 5 e 9 s com tolerância de codec explícita; verificar duração, áudio, timestamps, ausência de quadros incorretos, memória e desempenho. Repetir após alterar texto e com áudio indisponível. Usar mídia sintética/licenciada.
- Investigar três riscos observados no fonte OpenCut antes de refatorar: decoders indexados por materialId (conflito potencial entre instâncias); cache de textura por segmentId (texto editado pode não invalidar cache); `getOrNull` no áudio do ExportEngine (falha pode produzir vídeo silencioso). Testar reprodução de cada problema e só corrigir se confirmado. Esses riscos são hipóteses, não bugs comprovados em dispositivo.
- Conferir licenças/NOTICE e dependências. Um APK compilado não equivale à validação completa. Só aprovar a integração após evidência suficiente do motor; não congelar indefinidamente por falta de telefone se o APK puder ser entregue claramente como build de teste.

## 10. Roadmap incremental — depois da fundação

| Marco | Entrega funcional e condição mínima |
|---|---|
| 00 — Fundação | Build reproduzível e APK de referência; teste de motor; decidir base. |
| 01 — Avesso inicial | APK com branding, tokens, Home e Novo projeto reais; abrir/criar/reabrir projeto local. Manter o motor original funcional. |
| 02 — Studio | Edição vertical, importação real, timeline livre multicamadas, corte/divisão/reorganização, seleção, snapping, histórico 10 ações, preview/export MP4 sem marca-d'água. |
| 03 — Motion | Transformações, keyframes, curvas Bézier e parenting; testes matemáticos portados e comparação preview/export. |
| 04 — Ferramentas | Incrementos independentes: texto, vetores, máscaras/recorte, chroma, transições, correção de cores, filtros/efeitos, speed ramp, áudio, beat detection e pré-composições. Desenhar painéis secundários no ritmo da implementação. |
| 05 — Legendas | Transcrição local, timestamps e edição/estilo; confirmar tamanho, RAM, privacidade, licença e tempo de inferência. |
| 06 — Validação | Paridade de exportação, cancelamento, memória, recursos, persistência/upgrade, testes de dispositivos, licenças e distribuição. |

Marcos podem ser subdivididos em APKs menores para feedback. Não prometer catálogo completo, codecs avançados, desempenho ou legendas antes de implementar e testar. Não bloquear entrega de corte/export básico para programar 60 filtros e 60 transições de uma vez.

## 11. Critérios permanentes de qualidade e entrega

- Começar cada tarefa lendo o código atual e as decisões deste documento; se houver teste existente, estendê-lo em vez de duplicar. Escrever primeiro um teste de caracterização/regressão quando houver comportamento a alterar; demonstrar falha e sucesso quando possível. Para tarefas de UI, validar comportamento e referência visual. Testar build integral e registrar limites de emulador/dispositivo.
- Reproduzir problemas, examinar logs e consertar causa raiz isoladamente. Após três hipóteses malsucedidas, revisar a abordagem e explicar o bloqueio; não repetir a mesma operação indefinidamente. Evitar mudanças em dependências/lockfiles que não sejam necessárias.
- Persistência: teste de interrupção/reabertura, conteúdo local e permissões URI, fontes externas ausentes, migração entre versões, undo/redo e cancelamento. Não destruir projeto do usuário por falha de importação ou upgrade.
- Render: caso de mídia repetida, resolução/FPS variados, seek e scrub, alpha interno, cor e máscara, áudio com falha ou ausente, liberar decoders/GL, estimativa de progresso real. Chroma deve preservar fios e bordas, testar vídeos reais; não prometer remoção perfeita.
- Entregar link do APK real, commit/branch e lista curta de mudanças, testes realmente executados com resultados, limitações e o que testar no aparelho. Assinatura/compatibilidade de atualizações verificada ou explicitamente pendente. Não disparar despesas, publicar informações privadas, enviar mídias pessoais para nuvem ou fazer alterações destrutivas sem autorização.
- Encerrar quando o objetivo do marco estiver satisfeito. Se já funciona, está pronto. As próximas funcionalidades são marcos futuros, não uma justificativa para refatoração interminável.

## 12. Resumo de retomada para o agente

O proprietário já aprovou identidade visual, Studio exclusivamente vertical, escopo funcional, biblioteca Figma e combinação de OpenCut + LibreCuts + ClearCut + Kadro. Não repetir briefing ou perguntar se deseja continuar com cada painel. O problema imediato não é de design: é gerar o primeiro build Android nativo reproduzível. Começar pela Fase 00, solucionar o `sdkmanager tools` no fork autorizado, compilar, testar e disponibilizar APK. Se os acessos ou a rede impedirem, registrar o erro exato, entregar o progresso concreto permitido e indicar somente a ação indispensável do proprietário. Sem inventar executáveis ou alegar testes não realizados.
