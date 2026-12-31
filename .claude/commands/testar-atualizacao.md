---
description: Testa os 13 itens da atualização de janeiro uma vez, corrige o que falhar e entrega o APK
---

Teste a atualização de janeiro do Editando.ai e corrija os erros, de forma direta. Fale com o dono do app sempre em português simples; ele não lê inglês nem código.

Da última vez os testes passaram de 15 horas repetindo a mesma coisa sem resultado. Isso não pode acontecer de novo. As regras abaixo valem mais do que a vontade de conferir só mais uma vez.

## Regras contra repetição

1. **O que passou não é testado de novo.** Só se repete o que falhou, passando os nomes para o script.
2. **No máximo 3 rodadas de teste**: a completa e até 2 só com o que falhou.
3. **No máximo 2 correções por erro.** Se o mesmo erro continuar depois da segunda, anote o motivo e siga em frente.
4. **Limite total de 2 horas.** Chegou nele, pare e entregue o que tem.
5. **Junte as correções antes de testar.** Leia todos os erros, corrija todos, compile uma vez e só então rode de novo.
6. Um comando parado há mais de 10 minutos está travado: encerre só esse comando (que você mesmo abriu) e mude de caminho. Não rode o mesmo comando de novo esperando outro resultado.
7. **Um emulador só, um agente só mexendo nele.** O PC tem 16 GB de memória. Outros agentes podem ler e corrigir código em paralelo, cada um em arquivos diferentes; não abra agentes para conferir o trabalho uns dos outros.

## Passo a passo

1. Entre no ramo `atualizacao-janeiro` e atualize (`git fetch`, `git switch atualizacao-janeiro`, `git pull`). Se houver mudanças locais não salvas em outro ramo, não apague: guarde com `git stash` e avise no final.
2. Se faltarem, baixe o Whisper e o LAME como está em `.github/workflows/telas.yml` (passo "Whisper e LAME").
3. Compile uma vez, já com os testes de código:
   `gradle :app:assembleDebug :app:testDebugUnitTest -Pandroid.injected.build.abi=x86_64`
   (Java 17 ou o do Android Studio, Gradle 8.11.1). Se aparecerem erros de compilação, corrija todos de uma vez.
4. Ligue um emulador (Android 14, x86_64). Se a instalação reclamar de assinatura diferente, desinstale o app **do emulador**; nunca de um celular de verdade sem perguntar.
5. Rode a conferência completa, no Git Bash: `bash tools/bateria.sh`
   Ela testa tudo sozinha em cerca de 30 a 45 minutos, sem precisar tocar na tela, e segue adiante se o app fechar. Rode em segundo plano e, enquanto isso, corrija o que já apareceu com erro.
6. Tire as fotos das telas uma vez (a primeira parte de `tools/telas.sh`, com a lista de `tools/telas.txt`) e olhe cada uma: texto cortado, botão por cima de outro, tela vazia.
7. Olhe **um quadro do meio e um do final** de cada vídeo em `telas/bateria/` (tire com ffmpeg): legenda no lugar, nada cobrindo o rosto, Gameplay em pé com o borrado em cima e embaixo, imagem por cima com a pessoa ainda aparecendo, chamada de final inteira na tela.
8. Corrija tudo o que falhou, compile e repita só os que falharam: `bash tools/bateria.sh nome1,nome2`
9. Pare quando tudo passar ou quando bater num limite acima.

## O que é testado

| Item | Testes |
|---|---|
| 1. Sem o Noite | `01_sem_noite` |
| 2. Sem legenda quando ninguém fala | `02_sem_fala_sem_legenda` |
| 3. Adicionar e tirar palavras | `03_mexer_nas_palavras`, telas `corrigir` |
| 4. Modelos novos | `04_modelos`, tela `modelos` |
| 5. Os 15 estilos (Gameplay em pé) | `05_estilo_*` |
| 6. Análise de viral, com e sem fala | `06_analise_*`, telas `analise` |
| 7. Animações da interface | telas `preparando`, `montando`, `pronto` |
| 8. Editar tudo pra mim: todos os tamanhos e jeitos | `08_*` |
| 9. As 10 chamadas de final | `09_final_*` |
| 10. Imagem por cima do vídeo; juntar vídeos e foto | `10_*` |
| 11. Todos os efeitos sonoros; tirar um só | `11_*` |
| 12. Mudar só uma parte | `12_so_uma_parte`, tela `real_partes` |
| 13. Voltar e Desfazer | `13_desfazer`; toque uma vez em Voltar e em Desfazer no editor |

Não mude um teste só para ele passar. Se o teste estiver errado, corrija e diga isso no final.

## O que não fazer

- Não envie nada para `main` nem `kit-criador` e não publique na Play Store nem no site.
- As correções podem ir para o GitHub só no ramo `atualizacao-janeiro`.
- Não mexa no banco de dados, em contas nem em chaves.
- Não invente recursos novos: aqui é só testar e corrigir.

## Como terminar

Uma mensagem curta em português com: quantos testes passaram, o que foi corrigido, o que ainda falha e por quê, e onde está o APK de teste (na página de versões do GitHub, `previa-atualizacao-janeiro-N`, ou o que você compilou em `app/build`). Diga também o que só uma pessoa consegue julgar num celular de verdade: se os sons agradam e se o app fica leve.
