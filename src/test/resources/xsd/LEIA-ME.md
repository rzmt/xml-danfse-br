# Esquemas XSD oficiais da NFS-e Nacional (só para os testes)

Cópias dos esquemas publicados em
<https://www.gov.br/nfse/pt-br/biblioteca/documentacao-tecnica/documentacao-atual>, baixados em 11/12/2026.
Não entram no jar da biblioteca.

| Pasta | Pacote oficial | Leiaute |
|---|---|---|
| `v1.01/` | `esquemas-xsd-v1.01-20260209.zip` (pasta `Schemas/1.01`) | NT 004 + NT 007 |
| `v1.02/` | `esquemas-xsd-v1.02-20261208.zip` (pasta `1.02`) | NT 009 |

Só estão aqui os arquivos que o esquema da NFS-e usa. `LeiautesTest` valida neles todos os XMLs de
`src/test/resources`.

## Ajustes em relação ao pacote oficial

Dois ajustes na pasta `v1.01/`, necessários para o validador do JDK:

1. `xmldsig-core-schema.xsd` é o arquivo do pacote 1.02. O do pacote 1.01 tem um `DOCTYPE` que aponta
   para um DTD externo, e os testes rodam sem acesso externo. O conteúdo do esquema é o mesmo.
2. Em `tiposSimples_v1.01.xsd`, o padrão de `TSSerieDPS` passou de `^0{0,4}\d{1,5}$` para
   `0{0,4}\d{1,5}`. Em XSD os caracteres `^` e `$` são literais, não âncoras. O pacote 1.02 já corrigiu
   esse padrão.
