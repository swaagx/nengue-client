# Nengue Client — Mod Forge 1.8.9

Client mod com menu **dentro do jogo**. Sem inject, sem `.exe`.

## Módulos

| Módulo | Descrição |
|--------|-----------|
| **Reach** | 3–6 blocos (scroll no menu) |
| **Velocity** | Horizontal / Vertical / Chance % |
| **AutoClick** | CPS dinâmico (min–max), **só fora de inventário/GUI** |
| **Speed** | Multiplicador no chão |
| **Fly** | Space = subir, Shift esquerdo = descer, toggle = flutuar |

## Controles

- **Right Shift** — abre/fecha o menu in-game
- **LMB** no módulo — liga/desliga
- **RMB** no módulo — expande ajustes
- **Scroll** — aumenta/diminui valores

## Build

Requisitos: **JDK 8**, conexão na primeira vez (baixa Forge).

```bat
cd mod_189
gradlew build
```

JAR gerado em: `mod_189/build/libs/NengueClient-1.8.9-1.0.jar`

## Instalar

1. Instale **Minecraft Forge 1.8.9** (11.15.1.2318)
2. Copie o `.jar` para `%appdata%\.minecraft\mods\`
3. Inicie o perfil Forge 1.8.9
4. Entre no mundo → **Right Shift** → menu

Config salva em `config/nengueclient-mod.cfg`.
