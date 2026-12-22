# xml-danfse-br

**Converte o XML autorizado da NFS-e Nacional no PDF do DANFSe, localmente, no modelo "DANFSe v2.0" da NT 008/2026 (v1.02).**

[![Maven Central](https://img.shields.io/maven-central/v/io.github.rzmt/xml-danfse-br)](https://central.sonatype.com/artifact/io.github.rzmt/xml-danfse-br)
[![CI](https://github.com/rzmt/xml-danfse-br/actions/workflows/ci.yml/badge.svg)](https://github.com/rzmt/xml-danfse-br/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
![Java 17+](https://img.shields.io/badge/Java-17%2B-orange)

> ⚠️ **A API oficial de geração do DANFSe está suspensa desde 03/08/2026** (NT SE/CGNFS-e nº 008/2026).
> Desde então, **cada sistema emissor/ERP é responsável por gerar o próprio PDF** a partir do XML da
> NFS-e. Esta biblioteca faz exatamente isso.

## Exemplo do PDF gerado

| Nota simples (Simples Nacional) | Nota completa (retenções, intermediário) |
|---|---|
| ![DANFSe simples](docs/gallery/danfse-ficticio.png) | ![DANFSe completo](docs/gallery/danfse-completo.png) |

Todos os exemplos usam XMLs **fictícios** (em [`src/test/resources`](src/test/resources)); gere os
seus com a CLI abaixo.

## Instalação (biblioteca Java)

```xml
<dependency>
    <groupId>io.github.rzmt</groupId>
    <artifactId>xml-danfse-br</artifactId>
    <version>0.10.2</version>
</dependency>
```

```kotlin
// Gradle
implementation("io.github.rzmt:xml-danfse-br:0.10.2")
```

## Uso

```java
import br.com.xmldanfse.DanfseGenerator;

String xml = Files.readString(Path.of("nfse.xml"));   // XML autorizado (<NFSe><infNFSe>...)
byte[] pdf = DanfseGenerator.gerarPdf(xml);           // ambiente inferido do tpAmb do XML
Files.write(Path.of("danfse.pdf"), pdf);
```

Com logo do prestador no cabeçalho:

```java
String logo = DanfseGenerator.dataUriImagem(Path.of("logo.png")); // PNG/JPG/SVG, redimensionado
byte[] pdf = DanfseGenerator.gerarPdf(xml, DanfseConfig.comLogoEmitente(logo));
```

## CLI (qualquer linguagem/sistema)

Baixe o `xml-danfse-br-cli-<versão>.jar` em [Releases](https://github.com/rzmt/xml-danfse-br/releases)
— não precisa de Maven, só Java 17+:

```bash
java -jar xml-danfse-br-cli.jar nota.xml                      # gera nota.pdf ao lado
java -jar xml-danfse-br-cli.jar nota.xml -o /tmp/danfse.pdf --logo-emitente logo.png
```

Útil para acoplar a sistemas PHP/Python/Node/legados via linha de comando enquanto o
port nativo não chega. Códigos de saída: `0` ok, `1` erro de uso, `2` erro de geração.

## Conformidade com a NT 008/2026 (v1.02)

> A [versão 1.03 da NT 008](https://www.gov.br/nfse/pt-br/biblioteca/documentacao-tecnica/rtc/nt-008-se-cgnfse-danfse-v1-03.pdf),
> de 02/12/2026, traz um modelo novo, o "DANFSe v2.1", com campos do Simples Nacional. Ela **ainda não
> está implementada**: a biblioteca gera o "DANFSe v2.0", da v1.02. O que falta está no
> [checklist](docs/nt008-checklist.md#nt-008-v103-o-que-falta).
>
> A [versão 1.03.01](https://www.gov.br/nfse/pt-br/biblioteca/documentacao-tecnica/rtc/nt-008-se-cgnfse-danfse-20261215-v-1-03-01.pdf),
> de 15/12/2026, só corrige a fórmula do total de ajustes do ISSQN. Desde a 0.10.2, as notas no
> leiaute 1.02 já seguem essa fórmula.

O PDF segue o **modelo do Anexo I da v1.02**: disposição de blocos, margens (0,2 cm), borda de
1pt, divisórias de 0,5pt, sombreamento cinza 5%, fontes mínimas de 6/7pt, QR Code de **1,52 × 1,52 cm**
com a URL oficial de consulta pública, texto de autenticidade, bandas "NÃO IDENTIFICADO NA NFS-e",
tratamento v1.02 de PIS/COFINS retidos, linha obrigatória dos **Totais Aproximados dos Tributos**
(Lei 12.741/2012) e página única. Fonte **Liberation Sans embutida** (métrica compatível com a
Arial exigida; OFL 1.1) — renderização idêntica em qualquer visualizador.

Status detalhado item a item: [`docs/nt008-checklist.md`](docs/nt008-checklist.md).

- ✅ Leiautes **1.01 e 1.02** (NT 009) da NFS-e Nacional, que convivem em produção desde 08/12/2026. Os
  testes usam notas fictícias validadas nos esquemas oficiais; ainda não houve teste com uma nota real
  no leiaute 1.02
- ✅ Notas de produção restrita estampam **"NFS-e SEM VALIDADE JURÍDICA"** (via `tpAmb` — não
  confunde com `ambGer`, um erro comum que marca nota válida como homologação)
- ✅ Bloco IBS/CBS lido dos dois leiautes
- ✅ 100% offline por padrão nos testes; em runtime, nomes de municípios podem ser resolvidos na
  API pública do IBGE (desative com `-Dxmldanfse.ibge=false`)
- ✅ Parser XML com proteção XXE; nenhum dado sai da sua máquina

## Alternativas em outras linguagens

| Projeto | Linguagem | Observações |
|---|---|---|
| **xml-danfse-br** (este) | **Java** | biblioteca dedicada só ao DANFSe, no Maven Central; CLI standalone |
| [BrazilFiscalReport](https://github.com/Engenere/BrazilFiscalReport) | Python | DANFE/DACTE/DANFSE |
| [danfse-nacional](https://github.com/CristianoMZN/danfse-nacional) | PHP | sem dependências de framework |
| [danfse-pdf-generator](https://www.npmjs.com/package/danfse-pdf-generator) | Node.js | via pdfmake |

## Limitações e roadmap

- **Página única** (exigência da NT): descrições muito longas são truncadas com reticências, como
  prevê a própria NT. Suporte a anexo de continuação está no roadmap.
- Código fora das tabelas oficiais de descrição sai no PDF como veio no XML.
- Marca d'água "CANCELADA"/"SUBSTITUÍDA" (o XML autorizado sozinho não carrega essa informação):
  roadmap.
- Modelo "DANFSe v2.1" da NT 008 v1.03, com os campos do Simples Nacional. Eles chegam ao XML na
  Release 4 da NT 009, prevista para 24/12/2026 no
  [cronograma oficial](https://www.gov.br/nfse/pt-br/biblioteca/documentacao-tecnica/atualizacoes-e-implantacoes/cronograma-das-releases-da-nota-tecnica-009).
- O "DANFSe Especial" (Anexo II da v1.03), das operações 99.02 a 99.05 com imóveis, bens móveis e
  condomínios, não é gerado.
- Port npm/TypeScript planejado.

## Desenvolvimento

```bash
mvn clean verify                      # build + testes (offline)
mvn test -Dgolden.update=true         # regenera as referências dos testes visuais
mvn -Pcli package                     # fat-jar da CLI em target/
```

Testes golden-file comparam o PDF rasterizado pixel a pixel com tolerância — mudanças de layout
quebram o build e ficam visíveis em `target/golden-diff/`.

## Licenças

Código **MIT**. Componentes de terceiros: OpenHTMLtoPDF (LGPL-2.1, dependência de runtime),
PDFBox/ZXing (Apache-2.0), Liberation Sans (OFL-1.1, embutida nos PDFs), logomarca oficial da
NFS-e (CC BY-ND 3.0, redistribuída sem modificações). Detalhes em [`NOTICE.md`](NOTICE.md) e
[`THIRD-PARTY.md`](THIRD-PARTY.md).

---

Extraído do [nfse-java-mcp](https://github.com/rzmt/nfse-java-mcp), SDK Java para emissão de NFS-e
Nacional, onde a geração local do DANFSe nasceu e foi refinada.
