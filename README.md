# X99 — Controle de permissões (câmera e microfone)

Projeto para auditar e revogar, no SEU aparelho Android, as permissões de câmera,
microfone (e opcionalmente localização em segundo plano) de apps como Uber Driver e 99 Motorista.

## Como funciona (resumo honesto)

O Android não deixa um app comum revogar permissões de outro app — isso exige
privilégio de sistema. Por isso o projeto tem duas partes:

| Parte | O que faz | Precisa de |
|---|---|---|
| `scripts/` (PC Windows) | Revoga de verdade via ADB: `pm revoke` + `appops ... ignore` (o app passa a receber câmera/mic "vazios", mesmo se pedir de novo) | Cabo USB + Depuração USB ativada |
| `android/` (app X99) | Painel no celular: mostra quais permissões cada app tem, se está concedida, e abre direto a tela de permissões do sistema para desligar com 1 toque | Android Studio para compilar |

## Passo a passo — scripts (bloqueio mais forte)

1. No celular: Configurações > Sobre o telefone > toque 7x em "Número da versão" > Opções do desenvolvedor > ative **Depuração USB**.
2. Instale o Android Platform Tools no PC (tem `adb.exe`). Se já tiver o SDK em `D:\SDK`, os scripts procuram lá.
3. Conecte o celular, aceite a chave RSA na tela.
4. Rode `scripts\auditar.bat` para ver os pacotes e o estado atual.
5. Rode `scripts\revogar.bat` para bloquear câmera e microfone.
6. Para desfazer: `scripts\restaurar.bat`.

## App Android

Abra a pasta `android/` no Android Studio (ele gera o Gradle wrapper sozinho), conecte o celular e rode.

## Atenção

- O Uber pede **selfie de verificação** antes de ficar online. Sem câmera, essa checagem falha e o app
  pode não liberar o motorista até você reativar. Use `restaurar.bat` (ou o botão no app) quando precisar.
- Este projeto **não** mexe em regras de chamadas, limites ou penalidades por recusa da plataforma.
- Nomes de pacote usados: `com.ubercab.driver` (Uber Driver) e `com.app99.driver` (99 Motorista).
  Confirme com `auditar.bat` — se o seu for diferente, edite a variável `APPS` nos scripts e `ALVOS` no app.
