# Balance HUD (Fabric 1.21.11, client-side)

## Build
Easiest: push this folder to a GitHub repo -> Actions tab -> "build" -> download the `balance-hud` artifact (the jar).
Or locally: install JDK 21 + Gradle 9.2.1, then run `gradle build`. Jar ends up in build/libs/ (use the one WITHOUT -sources).

## Install
Put the jar in .minecraft/mods/ together with Fabric API (0.141.1+1.21.11).

## Use
Right Shift (rebindable) or /bhud opens the menu: Twitch name, balance, min/max/payout per game, giveaway buttons.
Commands: /bhud balance 2.86B | /bhud twitch <name> | /bhud twitch off | /bhud gw open|close|pick|clear
          /bhud game paper|blackjack|noarrow <min> <max> [mult] | /bhud profit reset | /bhud pos <x> <y> | /bhud toggle | /bhud test
