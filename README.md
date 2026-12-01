# TheDropper

Plugin de minigame Dropper para servidores Paper 26.2.

## Requisitos

- Paper 26.2
- Java 25+

## Build

```bash
./gradlew clean build
```

O JAR será criado em `build/libs/TheDropper-0.4.1.jar`.

## Instalação

1. Copie o JAR para a pasta `plugins/` do servidor.
2. Inicie o servidor uma vez para gerar `plugins/TheDropper/config.yml`.
3. Ajuste o lobby e a arena no arquivo de configuração ou use os comandos administrativos.
4. Reinicie o servidor depois de configurar o mapa.

## Comandos de jogador

- `/drop play` entra na arena.
- `/drop leave` sai da partida e restaura o estado original.
- `/drop stats` abre seu livro de estatísticas.
- `/drop menu` ou `/drop arenas` abre o menu com todas as arenas cadastradas.

## Comandos administrativos

Requer `thedropper.admin`:

- `/dropadmin setlobby`
- `/dropadmin setspawn`
- `/dropadmin setfinish`
- `/dropadmin setdeathy`
- `/dropadmin info`
- `/dropadmin start`
- `/dropadmin stop`
- `/dropadmin reload`

## Configuração

- `config.yml`: regras gerais, lobby e todas as arenas na seção `arenas:`.
- `items.yml`: título, materiais, nomes e lore dos itens do menu.
- `stats.yml`: criado automaticamente para salvar as estatísticas dos jogadores.

O menu possui um item `WRITTEN_BOOK` configurável em `menu.stats`. Ele abre um livro virtual com partidas, vitórias, quedas, melhor tempo e informações da arena atual. O mesmo livro pode ser aberto com `/drop stats`.

O item `menu.back` em `items.yml` usa `material: BARRIER` e pode voltar para o lobby ou para o spawn da arena ativa:

```yaml
menu:
  back:
    material: BARRIER
    name: "&cVoltar"
    action: lobby # lobby ou spawn
```

Use `action: lobby` para levar o jogador ao lobby configurado no `config.yml`. Use `action: spawn` para levá-lo ao spawn da arena ativa.

Para adicionar uma arena, copie uma entrada dentro de `arenas:`, dê a ela um nome único e configure `world`, `spawn`, `finish`, `death-y` e `enabled`. Depois use `/drop reload` ou reinicie o servidor.

O MVP possui arenas cadastráveis, seleção pelo menu, fila, contagem regressiva, scoreboard, detecção de chegada/queda, proteção básica e restauração do jogador.

## Permissões no LuckPerms

O plugin possui estas permissões:

- `thedropper.play`: permite usar `/drop play`, `/drop menu`, `/drop arenas`, `/drop stats` e abrir o menu de arenas. Ela é concedida por padrão aos jogadores.
- `thedropper.admin`: permite usar todos os comandos `/dropadmin`. Ela é concedida por padrão somente a operadores.

Para conceder acesso aos jogadores padrão:

```text
/lp group default permission set thedropper.play true
```

Para conceder acesso administrativo a um grupo chamado `staff`:

```text
/lp group staff permission set thedropper.admin true
```

Para conceder administração a um jogador específico:

```text
/lp user NOME_DO_JOGADOR permission set thedropper.admin true
```

Para remover uma permissão:

```text
/lp group staff permission unset thedropper.admin
```

O comando `/drop leave` continua disponível para que o jogador consiga sair de uma partida mesmo sem a permissão de jogar.

## Licença

Apache License 2.0.
