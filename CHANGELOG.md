# Changelog

## 0.10.2 — 2026-12-22

Duas correções. O modelo impresso continua o "DANFSe v2.0" da NT 008 v1.02.

### Total de ajustes do ISSQN no leiaute 1.02 (NT 008 v1.03.01)
A v1.03.01 da NT 008, de 15/12/2026, corrigiu a fórmula do "Total de Ajustes (Deduções/Reduções)". No leiaute
1.02, ele passa a ser `vAjusteBCISSQN` + `vCalcAjusteBCISSQN`, sem o ajuste do IBS/CBS: é a mesma conta da base de
cálculo do ISSQN no Anexo I v1.02. Até a 0.10.1, saía o `vAjusteBCISSQN` (ou, sem ele, o `vCalcAjusteBCISSQN`)
mais o `vCalcAjusteBCIBSCBS`. Numa nota 1.02, comparado com a 0.10.1 (campo ausente conta como zero):
- sem `vAjusteBCISSQN`, o total perde o `vCalcAjusteBCIBSCBS`;
- com `vAjusteBCISSQN`, o `vCalcAjusteBCIBSCBS` dá lugar ao `vCalcAjusteBCISSQN`: o total fica igual quando os
  dois trazem o mesmo valor e, quando não, sobe ou desce pela diferença;
- sem `vAjusteBCISSQN` nem `vCalcAjusteBCISSQN`, o total fica sem valor, mesmo com o `vCalcAjusteBCIBSCBS`. Sem
  benefício municipal e sem desconto, a linha "Benefício Municipal / Cálculo do BM / Total Deduções/Reduções /
  Desconto Incondicionado" deixa de sair no PDF (Nota 5 da NT 008 v1.02); com um deles, o total sai com traço.

A base de cálculo e o ISSQN apurado não mudam: vêm do XML. No leiaute 1.01 nada muda. Detalhes em
`docs/nt008-checklist.md`.

Para quem lê `tributacaoMunicipal().totalDeducoesReducoes()` direto: numa nota 1.02, o valor muda como acima e
vem nulo quando a nota não tem `vAjusteBCISSQN` nem `vCalcAjusteBCISSQN`.

### Consulta ao IBGE
- Uma falha da consulta deixava o código no lugar do nome do município até o processo reiniciar. Agora uma
  falha suspende as consultas de todos os códigos por cinco minutos, e depois elas voltam. Numa queda do IBGE,
  um lote de PDFs espera no máximo um timeout a cada cinco minutos, seja quantos forem os municípios.
- Uma consulta interrompida (`Thread.interrupt()`) não conta como falha do IBGE, e a thread continua com o
  sinal de interrupção, que antes se perdia.

### Limites conhecidos
- A NT 008 v1.03 traz o modelo "DANFSe v2.1" e ainda não está implementada. O que falta está em
  `docs/nt008-checklist.md`.

## 0.10.1 — 2026-12-15

Correções na leitura do XML. O modelo impresso continua o "DANFSe v2.0" da NT 008 v1.02.

### Para quem usa os records `Danfse.*` direto
Os campos são os mesmos da 0.10.0, mas três valores podem surpreender:
- `tributacaoMunicipal()` vem nulo quando a nota não traz `tribMun` nem ISSQN calculado;
- `ibsCbs().exclusoesReducoesBase()` pode vir negativo, por causa do ajuste de comércio exterior do leiaute
  1.02. O PDF imprime sem o sinal, como pede a NT;
- `destinatario()` repete o tomador quando `indDest` = 0, em vez de vir nulo.

### Leiaute 1.02 (NT 009)
O leiaute 1.02 está em produção desde 08/12/2026, ao lado do 1.01, e mudou campos de lugar ou de nome. A
0.10.0 só conhecia os caminhos do 1.01: numa nota 1.02, finalidade, destinatário, CST/cClassTrib e
inscrição do imóvel saíam em branco, e os totais de ajuste saíam errados. Agora o leitor aceita os dois:
- `finNFSe`, `indDest` e `dest` em `infDPS`;
- `CST` e `cClassTrib` direto em `IBSCBS/valores/trib`;
- `vAjusteBC`, `vCalcAjusteBCISSQN` e `vCalcAjusteBCIBSCBS` nos totais de ajuste de base;
- `inscImobFisc` por unidade do imóvel (`gUnidImob`);
- nota sem o grupo `valores/trib`, que ficou opcional: sai a linha "OPERAÇÃO NÃO SUJEITA AO ISSQN";
- CNPJ alfanumérico impresso com máscara.

### Correções nos dois leiautes
- A informação do município (`xOutInf`) não aparecia nas Informações Complementares. Esse defeito existe
  desde a 0.9.0.
- O valor de reembolso, repasse ou ressarcimento (`vCalcReeRepRes`) não entrava em "Total
  Deduções/Reduções" nem em "Exclusões e Reduções da Base de Cálculo". Também desde a 0.9.0.
- Com `indDest` = 0, o PDF dizia "DESTINATÁRIO DA OPERAÇÃO NÃO IDENTIFICADO". Agora sai "O DESTINATÁRIO É
  O PRÓPRIO TOMADOR/ADQUIRENTE DA OPERAÇÃO", como pede a Nota 3 do item 2.4.5.
- Endereço no exterior passa a mostrar a cidade (`xCidade`).
- Na nota emitida pelo tomador ou pelo intermediário, o bloco do prestador trazia os dados de quem emitiu.
- Inscrição municipal, telefone e e-mail do prestador informados só na DPS passam a aparecer.
- Nome de município vindo da API do IBGE sai como "Município / UF", igual aos demais, e não "Município - UF".

### Dependências
- PDFBox, FontBox e XmpBox 2.0.37. Até a 0.10.0, quem usava a biblioteca recebia a 2.0.24, embora os
  testes rodassem com a 2.0.36.

### Testes
- Todos os XMLs de exemplo são validados nos esquemas oficiais. Os quatro que existiam não seguiam o
  esquema; dois traziam `xOutInf` no lugar errado, o que escondeu o defeito do leitor.
- Duas notas fictícias com os mesmos dados, uma em cada leiaute, precisam gerar o mesmo documento.

### Limites conhecidos
- A NT 008 v1.03, de 02/12/2026, traz o modelo "DANFSe v2.1" e ainda não está implementada. O que falta
  está em `docs/nt008-checklist.md`.
- Ainda não houve teste com uma NFS-e real no leiaute 1.02.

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
[nfse-java-mcp](https://github.com/rzmt/nfse-java-mcp) (histórico git preservado).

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
