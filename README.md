# NFC Reader (Android)

App em Kotlin que lê tags/cartões NFC, mostra os dados e salva as leituras no
dispositivo para uso posterior.

## O que a v1 faz

- Ativa a leitura NFC quando o app está aberto (modo *reader*).
- Ao aproximar uma tag, exibe:
  - **UID** (número de série do chip)
  - **Tecnologias** suportadas (NfcA, IsoDep, MifareClassic, etc.)
  - **Tipo** e **conteúdo NDEF** (texto, URL, etc.), quando houver
  - **NDEF em hexadecimal** (dados brutos)
- Botão **Salvar** grava a leitura em um banco local (Room/SQLite).
- Lista todas as leituras salvas, com data/hora, e permite excluir.

## Como abrir e rodar

1. Instale o **Android Studio** (versão recente).
2. Abra esta pasta (`NFC-READER`) em **File > Open**.
3. Na primeira vez o Android Studio baixa o Gradle e as dependências e gera o
   `gradlew` automaticamente. (Se preferir linha de comando e já tiver o Gradle
   instalado: rode `gradle wrapper` uma vez nesta pasta.)
4. Ligue o **modo desenvolvedor** e a **depuração USB** no celular, conecte por
   USB e autorize o computador.
5. Selecione o celular no topo do Android Studio e clique em **Run ▶**.
6. Com o app aberto, aproxime uma tag NFC da parte de trás do celular.

> O NFC precisa de **aparelho físico com chip NFC** — o emulador não lê NFC.

## Limites importantes (o que NÃO dá para "reusar em outro reader")

- O Android **não deixa emular um UID** arbitrário. Um celular sempre apresenta
  o próprio identificador ao leitor; não é possível "virar" o cartão lido.
- **Cartões cifrados** (transporte, crachá corporativo DESFire, cartões de
  pagamento/EMV) são protegidos por criptografia e **não podem ser clonados**.
- O que **funciona bem**: ler dados **NDEF** (texto, URL, vCard...) e depois
  **regravar em tags em branco** suas (ex.: NTAG213/215/216). A regravação
  ainda será implementada numa próxima etapa.

## Próximos passos (a definir)

- Gravar/escrever dados em tags em branco (NDEF write).
- Exportar/importar as leituras salvas.
- Avaliar emulação HCE para o caso de uso específico (depende do leitor-destino).

## Stack

- Kotlin + Jetpack Compose (Material 3)
- Room (persistência local)
- API `NfcAdapter.enableReaderMode`
- minSdk 24 / targetSdk 34
