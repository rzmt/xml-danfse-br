# Changelog

## 0.10.0 — 2026-12-11

Correções de conformidade com a NT 008/2026 v1.02. Detalhes em `docs/nt008-checklist.md`.

### Mudanças de compatibilidade
- `Danfse.Servico` ganha o componente `codigoLocalPrestacao` e `Danfse.TributacaoMunicipal`
  ganha `codigoMunicipioIncidencia`, ambos ao lado do nome correspondente, seguindo o desenho
  que `IbsCbs` já usava. Quem apenas lê o modelo não é afetado; quem constrói os records
  posicionalmente precisa ajustar.
- Os valores textuais do modelo mudaram. As descrições de código passaram a ser acentuadas
  (`"Nao Optante"` → `"Não Optante"`), `identificacao().situacao()` (`cStat`),
  `identificacao().finalidade()` (`finNFSe`) e `tributacaoMunicipal().beneficioMunicipal()`
  (`tpBM`) passaram de código cru para a descrição do leiaute, e as descrições de
  `tpRetPisCofins` foram para o plural do leiaute (`"PIS/COFINS Não Retidos"`). Consumidores
  que comparam essas strings precisam ser revistos.

### Correções
- Margem inferior passa a respeitar o item 2.2.2 (a moldura ocupa a página).
- QR Code: o símbolo passa a medir os 1,52 cm do item 2.4.3 (antes 1,24 a 1,37 cm em homologação
  e produção), com a zona de silêncio como margem do elemento. A coordenada Y do item 2.4.3 não
  foi alterada: o QR segue o fluxo do documento e acompanha a altura do cabeçalho. Para isso o
  DANFSe usa o novo `QrCodeGenerator.dataUriSemMargem`; o `QrCodeGenerator.dataUri` continua como
  na 0.9.0, com a margem branca embutida e o lado exato, para quem imprime o QR fora do DANFSe.
- O quadro de Informações Complementares passa a usar a altura mínima da tabela do item 2.4.5
  (0,39 cm) e a crescer até o pé da página. Com a altura fixa de antes, somada à moldura de página
  inteira e ao QR maior, uma nota com todos os blocos preenchidos passava de uma página.
- Sigla da UF passa a aparecer em todos os blocos que a NT exige.
- `inscImobFisc` passa a ser lido também do bloco imóvel; `xPed` e `xItemPed` passam a ser
  lidos; `xInfComp` ganha o prefixo "Inf. Cont.: ".

## 0.9.0 — 2026-07-25

Primeira versão standalone, extraída do módulo `nfse-danfse` do
[nfse-java-mcp](https://github.com/rafael-matos-dev/nfse-java-mcp) (histórico git preservado).

### Novidades
- **Layout reescrito no modelo obrigatório do Anexo I da NT 008/2026 v1.02**: cabeçalho
  "DANFSe v2.0" com município/ambiente gerador/tipo de ambiente, identificação com
  Emitente/Situação/Finalidade, blocos Destinatário e Intermediário (com as bandas
  "NÃO IDENTIFICADO NA NFS-e"), margens de 2mm, borda 1pt, divisórias 0,5pt, sombreamento 5%.
- **QR Code de 1,52 × 1,52 cm** com a URL oficial (`nfse.gov.br/ConsultaPublica/?tpc=1&chave=`)
  e o texto de autenticidade do item 2.4.3.
- **Fonte Liberation Sans embutida** (OFL 1.1, métrica da Arial exigida pela NT) — o PDF
  renderiza igual em qualquer visualizador; adeus base-14/Helvetica.
- **Novos campos lidos do XML**: tributação federal (IRRF, Contrib. Previdenciária, CSLL,
  PIS/COFINS com a regra v1.02 do `tpRetPisCofins`), totais aproximados dos tributos
  (`vTotTrib`/`pTotTrib`/`pTotTribSN` → linha obrigatória da Lei 12.741/2012), intermediário,
  destinatário (NT 009), regime especial, imunidade, suspensão de exigibilidade, benefício
  municipal, BC/alíquota/ISSQN apurado/total de retenções, informações complementares
  unificadas com pipes.
- **Leitor com navegação por escopo** (filho direto) — elimina ambiguidade entre `valores`
  e `IBSCBS` de `infNFSe` vs `infDPS`.
- **Novo overload** `DanfseGenerator.gerarPdf(xml[, config])` que infere o ambiente do
  `tpAmb` do próprio XML.
- **CLI standalone** (`xml-danfse-br-cli.jar`): XML → PDF via linha de comando, sem Maven.
- **Testes golden-file visuais**: regressão de layout pixel a pixel com tolerância;
  referências versionadas; `-Dgolden.update=true` para regenerar.

### Mudanças de compatibilidade (vs. nfse-danfse 0.4.5)
- Pacote renomeado: `br.com.nfse.danfse` → `br.com.xmldanfse`.
- Coordenada Maven: `io.github.rafael-matos-dev:nfse-danfse` → `io.github.rzmt:xml-danfse-br`.
- Propriedade de sistema: `nfse.danfse.ibge` → `xmldanfse.ibge`.
- Records `Danfse.*` reestruturados nos blocos da NT 008 (a facade `DanfseGenerator` e a
  `DanfseConfig` mantêm as assinaturas anteriores).
- Java mínimo: 17 (antes 21).
