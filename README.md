# TheDropper

Plugin de minigame Dropper para servidores Paper 26.2.

## Requisitos

- Paper 26.2
- Java 25+

## Build

```bash
./gradlew clean build
```

O JAR será criado em `build/libs/TheDropper-0.1.0.jar`.

## Instalação

1. Copie o JAR para a pasta `plugins/` do servidor.
2. Inicie o servidor uma vez para gerar `plugins/TheDropper/config.yml`.
3. Ajuste o lobby e a arena no arquivo de configuração ou use os comandos administrativos.
4. Reinicie o servidor depois de configurar o mapa.

## Comandos de jogador

- `/drop play` entra na arena.
- `/drop leave` sai da partida e restaura o estado original.
- `/drop stats` mostra o estado atual de estatísticas (persistência será adicionada em versão futura).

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

O MVP possui uma arena configurável, fila, contagem regressiva, scoreboard, detecção de chegada/queda, proteção básica e restauração do jogador.

## Licença

Apache License 2.0.
