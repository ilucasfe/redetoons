RedeToons TV

Aplicativo para Android TV e TV Box voltado para a experiência de streaming de séries e filmes a partir do catálogo do redetoons.co, adaptado para uso na tela da TV com controle remoto.

Sobre o Projeto

O RedeToons TV reúne o catálogo de séries e filmes em uma interface em tela cheia pensada para a sala de estar, com suporte a lançamento na Android TV (LEANBACK_LAUNCHER), modo paisagem, reprodução de mídia integrada e navegação controlada pelo controle remoto.

Principais recursos

Catálogo de séries e filmes na TV: Acesso direto ao site https://redetoons.co/ em WebView em modo imersivo.

Controle via controle remoto: Navegação por cursor com ponteiro em formato de bolinha preta (cursor_black_ball.png) e resposta visual ao clicar com OK/Enter.

Identidade visual para TV: Ícone e banner personalizados (RT) preparados para o lançador da Android TV.

Compilação automatizada: Pipeline configurado via GitHub Actions para gerar o APK (RedeToonsTV-apk).

Estrutura do Projeto

.github/workflows/build-apk.yml — Workflow de compilação automática do APK no GitHub Actions.

app/build.gradle — Configurações do módulo Android, SDK e versionamento.

app/src/main/AndroidManifest.xml — Permissões, configuração de TV (LEANBACK_LAUNCHER), orientação e recursos visuais.

app/src/main/java/com/redetoons/tv/MainActivity.java — Atividade principal com WebView, suporte a vídeo/tela cheia e controle de ponteiro/teclas.

app/src/main/res/drawable/ — Ícone (ic_launcher.png), banner da TV (tv_banner.png) e ponteiro (cursor_black_ball.png).

Como Compilar e Instalar

Envie os arquivos do projeto para o repositório no GitHub.

Acompanhe a execução do workflow Build APK na aba Actions.

Após a conclusão com sucesso, baixe o artefato RedeToonsTV-apk, extraia o arquivo .zip para obter o app-debug.apk e instale-o na sua Android TV ou TV Box.
