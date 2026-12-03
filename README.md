# CubãoLogic

Jogo de labirinto 3D desenvolvido em Kotlin com Jetpack Compose para Android, como trabalho da disciplina de Programação Mobile (Ciência da Computação — UNIVALI).

## Sobre o jogo

O objetivo é guiar o jogador pelas faces de um cubo 3D (grade 4x4 por face) até alcançar a **Chegada**, respeitando as regras de direção, cores e portais entre os lados do cubo.

### Mecânicas
- **Cubo 3D interativo e rotação manual:** arraste na tela para girar o cubo livremente e toque em casas vizinhas (ou use os botões direcionais) para se mover. De forma intencional, a câmera não gira automaticamente ao mudar de face ou atravessar portais — o jogador precisa rotacionar o cubo manualmente com os dedos para localizar seu personagem e mapear o trajeto, aumentando o desafio de percepção espacial.
- **Giro:** ao parar em uma casa de giro, o jogador pode tocar nela ou no botão **Girar ↻** para rotacionar sua direção em 90°.
- **Passagens com Seta:** só permitem passagem quando a direção atual do jogador corresponde à seta indicada.
- **Cores:** casas coloridas alteram a cor atual do jogador, liberando passagens que exigem aquela cor.
- **Portais:** conectam diferentes faces do cubo através de pares com a mesma letra, exigindo que o jogador gire o cubo para acompanhar a continuação do caminho na face de destino.

## Estrutura do projeto

- **12 fases** divididas em 3 níveis de dificuldade (*Iniciante*, *Intermediário* e *Avançado*), carregadas dinamicamente via JSON em `app/src/main/assets/labirintos/`.
- **Persistência com Room:** salva automaticamente as fases concluídas e o recorde de menor número de passos em cada fase.
- **Layout responsivo:** adaptação automática para modo retrato e paisagem.
- **Modo Teste:** botão na tela inicial que permite liberar todas as fases para facilitar a avaliação.

## Tecnologias utilizadas

- Kotlin
- Jetpack Compose
- Architecture Components (ViewModel + StateFlow)
- Room Database + KSP
- Gson (leitura dos labirintos em JSON)
- JUnit (testes unitários do motor do jogo e validador BFS das 12 fases)

## Como executar

1. Clone o repositório:
   ```bash
   git clone [https://github.com/Willsonseg/CubaoLogic.git](https://github.com/Willsonseg/CubaoLogic.git)
   ```
2. Abra a pasta no **Android Studio**.
3. Aguarde o **Gradle Sync** finalizar.
4. Execute o módulo `app` em um emulador ou dispositivo físico Android.

### Rodando os testes unitários
Os testes do motor de regras (`MotorJogoTest`) e a validação de solucionabilidade das 12 fases via BFS (`ValidacaoLabirintosTest`) ficam em `app/src/test/java/br/univali/cubaologic/domain/` e podem ser executados diretamente pelo Android Studio.

## Melhorias futuras

- **Sistema de áudio:** adição de efeitos sonoros para movimentação, rotação do cubo, ativação de portais, bloqueios e conclusão de fases, além de trilha sonora de fundo com opção de silenciar.
- **Feedback visual e acessibilidade:** inclusão de indicadores visuais sutis (como destaque temporário ao sair de um portal) e opção de dica de orientação para jogadores iniciantes, preservando a rotação manual como mecânica principal.
- **Editor de fases:** criação de uma interface dentro do próprio aplicativo para montar, testar e exportar novos labirintos em JSON sem precisar editar arquivos manualmente.

## Autor

- Wilson Ferreira Lisboa Segundo
